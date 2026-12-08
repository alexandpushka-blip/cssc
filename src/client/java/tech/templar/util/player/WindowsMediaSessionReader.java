package tech.templar.util.player;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WindowsMediaSessionReader {
   public static final WindowsMediaSessionReader INSTANCE = new WindowsMediaSessionReader();
   public static final Logger LOGGER = LoggerFactory.getLogger("Templar/MusicBar");
   public static final long RETRY_INTERVAL_MS = 5000L;
   public static final long ERROR_LOG_INTERVAL_MS = 10000L;
   private static final long STOP_CONFIRMATION_TIMEOUT_NANOS = 3_000_000_000L;
   public volatile boolean running;
   public volatile Thread worker;
   public volatile Process process;
   public volatile Snapshot snapshot = Snapshot.empty();
   public volatile long nextErrorLogAt;
   private final AtomicBoolean controlCommandRunning = new AtomicBoolean();
   private volatile boolean preserveStoppedTrack;
   private volatile long stopRequestedAtNanos;

   private WindowsMediaSessionReader() {
   }

   public synchronized void start() {
      if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")) {
         LOGGER.info("Music Bar media reader is Windows-only");
         return;
      }

      if (!this.running) {
         this.running = true;
         Thread thread = new Thread(this::run, "Templar-MusicBar");
         thread.setDaemon(true);
         this.worker = thread;
         thread.start();
      }
   }

   public synchronized void stop() {
      this.running = false;
      this.preserveStoppedTrack = false;
      Process current = this.process;
      if (current != null) {
         current.destroy();
         try {
            if (!current.waitFor(500L, java.util.concurrent.TimeUnit.MILLISECONDS)) {
               current.destroyForcibly();
            }
         } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            current.destroyForcibly();
         }
      }

      Thread thread = this.worker;
      if (thread != null) {
         thread.interrupt();
         if (thread != Thread.currentThread()) {
            try {
               thread.join(1000L);
            } catch (InterruptedException interrupted) {
               Thread.currentThread().interrupt();
            }
         }
      }

      this.worker = null;
      this.process = null;
       this.clearOrRetainStoppedSnapshot();
   }

   public Snapshot snapshot() {
      return this.snapshot;
   }

   public boolean trackStoppedByUser() {
      return this.preserveStoppedTrack;
   }

   public void run() {
      Thread self = Thread.currentThread();
      while (this.running && this.worker == self) {
         Process child = null;
         try {
            child = this.launchReader();
            this.process = child;
            this.drainErrors(child.getErrorStream());
            try (BufferedReader output = new BufferedReader(new InputStreamReader(child.getInputStream(), StandardCharsets.UTF_8))) {
               String line;
               while (this.running && this.worker == self && (line = output.readLine()) != null) {
                  this.readState(line);
               }
            }
            if (this.running && this.worker == self) {
               this.logError("Windows media reader exited");
            }
         } catch (IOException | RuntimeException error) {
            if (this.running && this.worker == self) {
               this.logError("Cannot read Windows media session: " + error.getMessage());
            }
         } finally {
            if (this.process == child) {
               this.process = null;
            }
       this.clearOrRetainStoppedSnapshot();
            if (child != null && child.isAlive()) {
               child.destroyForcibly();
            }
         }

         if (this.running && this.worker == self) {
            try {
               Thread.sleep(RETRY_INTERVAL_MS);
            } catch (InterruptedException interrupted) {
               Thread.currentThread().interrupt();
               break;
            }
         }
      }

      if (this.worker == self) {
         this.worker = null;
      }
      this.process = null;
       this.clearOrRetainStoppedSnapshot();
   }

   public Process launchReader() throws IOException {
      return this.launchScript("");
   }

   public void seekTo(double positionSeconds) {
      if (!Double.isFinite(positionSeconds)) {
         return;
      }
      this.launchControl("seek", Math.max(0.0, positionSeconds));
   }

   public void stopPlayback() {
      Snapshot current = this.snapshot;
      if (current.active()) {
         this.preserveStoppedTrack = true;
         this.stopRequestedAtNanos = System.nanoTime();
         this.snapshot = current.stoppedCopy();
      }
      this.launchControl("stop", 0.0);
   }

   private void launchControl(String command, double positionSeconds) {
      if ((!command.equals("seek") && !command.equals("stop")) || !this.controlCommandRunning.compareAndSet(false, true)) {
         return;
      }

      Thread thread = new Thread(() -> {
         Process child = null;
         try {
            child = this.launchScript("$Control = '" + command + "'\n$PositionSeconds = " + positionSeconds + "\n");
            if (!child.waitFor(15L, TimeUnit.SECONDS)) {
               child.destroyForcibly();
               this.logError("Windows media " + command + " command timed out");
               return;
            }
            String output;
            try (InputStream stream = child.getInputStream()) {
               output = new String(stream.readAllBytes(), StandardCharsets.UTF_8).trim();
            }
            if (child.exitValue() != 0) {
               this.logError("Windows media " + command + " command failed" + (output.isBlank() ? "" : ": " + output));
            }
         } catch (IOException | InterruptedException | RuntimeException error) {
            if (error instanceof InterruptedException) {
               Thread.currentThread().interrupt();
            }
            this.logError("Cannot send Windows media " + command + " command: " + error.getMessage());
         } finally {
            if (child != null && child.isAlive()) {
               child.destroyForcibly();
            }
            this.controlCommandRunning.set(false);
         }
      }, "Templar-MusicBar-Control");
      thread.setDaemon(true);
      thread.start();
   }

   private Process launchScript(String appendedScript) throws IOException {
      String script;
      try (InputStream input = WindowsMediaSessionReader.class.getResourceAsStream("/tech/templar/util/player/WindowsMediaReader.ps1")) {
         if (input == null) {
            throw new IOException("Missing bundled Windows media reader");
         }
         script = new String(input.readAllBytes(), StandardCharsets.UTF_8);
      }

      String insertionPoint = "# TEMPLAR_CONTROL_OPTIONS";
      if (!script.contains(insertionPoint)) {
         throw new IOException("Missing Windows media control insertion point");
      }
      script = script.replace(insertionPoint, appendedScript);
      String encoded = Base64.getEncoder().encodeToString(script.getBytes(StandardCharsets.UTF_16LE));
      String systemRoot = System.getenv("SystemRoot");
      Path powershell = systemRoot == null || systemRoot.isBlank()
         ? Path.of("C:\\Windows\\System32\\WindowsPowerShell\\v1.0\\powershell.exe")
         : Path.of(systemRoot, "System32", "WindowsPowerShell", "v1.0", "powershell.exe");
      if (!Files.isRegularFile(powershell)) {
         throw new IOException("Windows PowerShell was not found");
      }

      return new ProcessBuilder(
         powershell.toString(),
         "-NoLogo",
         "-NoProfile",
         "-NonInteractive",
         "-WindowStyle",
         "Hidden",
         "-EncodedCommand",
         encoded
      ).start();
   }

   public void drainErrors(InputStream errorStream) {
      Thread reader = new Thread(() -> {
         try (BufferedReader errors = new BufferedReader(new InputStreamReader(errorStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = errors.readLine()) != null) {
               if (!line.isBlank()) {
                  this.logError(line);
               }
            }
         } catch (IOException ignored) {
         }
      }, "Templar-MusicBar-Errors");
      reader.setDaemon(true);
      reader.start();
   }

   public void readState(String line) {
      try {
         JsonObject object = JsonParser.parseString(line).getAsJsonObject();
         if (!object.has("active") || !object.get("active").getAsBoolean()) {
            this.clearOrRetainStoppedSnapshot();
            return;
         }

          String trackKey = string(object, "trackKey", "");
          boolean playing = bool(object, "playing", false);
          double reportedPosition = finiteDouble(object, "position");
          double position = reportedPosition;
          long positionSampleNanos = System.nanoTime();
          Snapshot previous = this.snapshot;
          if (!trackKey.equals(previous.trackKey())
             || playing && System.nanoTime() - this.stopRequestedAtNanos >= STOP_CONFIRMATION_TIMEOUT_NANOS) {
             this.preserveStoppedTrack = false;
          }
          if (previous.active() && trackKey.equals(previous.trackKey())) {
             double estimatedPosition = previous.positionSeconds();
             double elapsed = Math.max(0L, positionSampleNanos - previous.positionSampleNanos()) / 1_000_000_000.0;
             double reportedDelta = Math.abs(reportedPosition - previous.reportedPositionSeconds());
             boolean reportedPositionChanged = reportedDelta > Math.max(0.1, elapsed * 0.35);
             double predictionError = Math.abs(reportedPosition - estimatedPosition);
             boolean explicitSeek = reportedDelta > Math.max(1.25, elapsed * 3.0);
             if (!reportedPositionChanged || predictionError > Math.max(1.0, elapsed * 2.0) && !explicitSeek) {
                position = estimatedPosition;
             }
          }

          byte[] artwork = Objects.equals(trackKey, previous.trackKey()) ? previous.artwork() : null;
         if (object.has("artChanged") && object.get("artChanged").getAsBoolean()) {
            String encoded = string(object, "artBase64", "");
            try {
               artwork = encoded.isEmpty() ? null : Base64.getDecoder().decode(encoded);
            } catch (IllegalArgumentException invalidImage) {
               artwork = null;
            }
         }

         this.snapshot = new Snapshot(
             true,
             playing,
            string(object, "source", "Медиа"),
            string(object, "title", ""),
             string(object, "artist", ""),
             trackKey,
              position,
           finiteDouble(object, "duration"),
             artwork,
             reportedPosition,
             positionSampleNanos
         );
      } catch (RuntimeException invalidJson) {
         if (!line.isBlank() && line.charAt(0) == '{') {
            LOGGER.debug("Ignoring invalid Windows media reader output", invalidJson);
         }
      }
   }

   private void clearOrRetainStoppedSnapshot() {
      Snapshot current = this.snapshot;
      this.snapshot = this.preserveStoppedTrack && current.active() ? current.stoppedCopy() : Snapshot.empty();
   }

   public void logError(String message) {
      long now = System.currentTimeMillis();
      if (now >= this.nextErrorLogAt) {
         this.nextErrorLogAt = now + ERROR_LOG_INTERVAL_MS;
         LOGGER.warn("{}", message);
      }
   }

   public static String string(JsonObject object, String name, String fallback) {
      return object.has(name) && !object.get(name).isJsonNull() ? object.get(name).getAsString() : fallback;
   }

   public static boolean bool(JsonObject object, String name, boolean fallback) {
      return object.has(name) && !object.get(name).isJsonNull() ? object.get(name).getAsBoolean() : fallback;
   }

   public static double finiteDouble(JsonObject object, String name) {
      if (!object.has(name) || object.get(name).isJsonNull()) {
         return 0.0;
      }
      double value = object.get(name).getAsDouble();
      return Double.isFinite(value) ? Math.max(0.0, value) : 0.0;
   }

   public static final class Snapshot {
      private static final Snapshot EMPTY = new Snapshot(false, false, "", "", "", "", 0.0, 0.0, null);
      private final boolean active;
      private final boolean playing;
      private final String source;
      private final String title;
      private final String artist;
      private final String trackKey;
      private final double positionSeconds;
      private final double durationSeconds;
      private final byte[] artwork;
      private final double reportedPositionSeconds;
      private final long positionSampleNanos;

      public Snapshot(boolean active, boolean playing, String source, String title, String artist, String trackKey, double positionSeconds, double durationSeconds, byte[] artwork) {
         this(active, playing, source, title, artist, trackKey, positionSeconds, durationSeconds, artwork, positionSeconds, System.nanoTime());
      }

      private Snapshot(boolean active, boolean playing, String source, String title, String artist, String trackKey,
                       double positionSeconds, double durationSeconds, byte[] artwork, double reportedPositionSeconds, long positionSampleNanos) {
         this.active = active;
         this.playing = playing;
         this.source = Objects.requireNonNullElse(source, "");
         this.title = Objects.requireNonNullElse(title, "");
         this.artist = Objects.requireNonNullElse(artist, "");
         this.trackKey = Objects.requireNonNullElse(trackKey, "");
         this.positionSeconds = Double.isFinite(positionSeconds) ? Math.max(0.0, positionSeconds) : 0.0;
         this.durationSeconds = Double.isFinite(durationSeconds) ? Math.max(0.0, durationSeconds) : 0.0;
         this.artwork = artwork;
         this.reportedPositionSeconds = Double.isFinite(reportedPositionSeconds) ? Math.max(0.0, reportedPositionSeconds) : 0.0;
         this.positionSampleNanos = positionSampleNanos;
      }

      public static Snapshot empty() {
         return EMPTY;
      }

      public boolean active() {
         return this.active;
      }

      public boolean playing() {
         return this.playing;
      }

      public String source() {
         return this.source;
      }

      public String title() {
         return this.title;
      }

      public String artist() {
         return this.artist;
      }

      public String trackKey() {
         return this.trackKey;
      }

      public double positionSeconds() {
         double position = this.positionSeconds;
         if (this.active && this.playing) {
            position += Math.max(0L, System.nanoTime() - this.positionSampleNanos) / 1_000_000_000.0;
         }
         return this.durationSeconds > 0.0 ? Math.min(position, this.durationSeconds) : position;
      }

      private double reportedPositionSeconds() {
         return this.reportedPositionSeconds;
      }

      private long positionSampleNanos() {
         return this.positionSampleNanos;
      }

      private Snapshot stoppedCopy() {
         double position = this.positionSeconds();
         return new Snapshot(true, false, this.source, this.title, this.artist, this.trackKey, position,
            this.durationSeconds, this.artwork, position, System.nanoTime());
      }

      public double durationSeconds() {
         return this.durationSeconds;
      }

      public byte[] artwork() {
         return this.artwork;
      }
   }
}
