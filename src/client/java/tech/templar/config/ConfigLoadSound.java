package tech.templar.config;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;

/** Keep the decoded sample and audio line ready before the user loads a config. */
public final class ConfigLoadSound {
   public static final String RESOURCE = "/assets/templar/sounds/ui/config_load.wav";
   public static final float GAIN_DB = -5.0F;
   private static final ExecutorService AUDIO_THREAD = Executors.newSingleThreadExecutor(task -> {
      Thread thread = new Thread(task, "Templar config load sound");
      thread.setDaemon(true);
      return thread;
   });
   private static Clip activeClip;
   private static int firstFrame;
   private static boolean preparing;
   private static boolean pending;
   private static boolean closed;
   private static boolean warned;

   private ConfigLoadSound() {
   }

   public static synchronized void preload() {
      if (closed || preparing || activeClip != null) {
         return;
      }
      preparing = true;
      AUDIO_THREAD.execute(ConfigLoadSound::prepare);
   }

   public static synchronized void play() {
      if (closed) {
         return;
      }
      if (activeClip == null) {
         pending = true;
         preload();
         return;
      }
      // No executor queue, disk read, decoder or mixer opening on the command path.
      activeClip.stop();
      activeClip.setFramePosition(firstFrame);
      activeClip.start();
   }

   private static void prepare() {
      Clip clip = null;
      try (InputStream resource = ConfigLoadSound.class.getResourceAsStream(RESOURCE)) {
         if (resource == null) {
            throw new IllegalStateException("Missing " + RESOURCE);
         }
         int start;
         try (AudioInputStream stream = AudioSystem.getAudioInputStream(new BufferedInputStream(resource))) {
            AudioFormat format = stream.getFormat();
            byte[] pcm = stream.readAllBytes();
            start = firstAudibleFrame(pcm, format);
            clip = AudioSystem.getClip();
            clip.open(format, pcm, 0, pcm.length);
         }
         if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl)clip.getControl(FloatControl.Type.MASTER_GAIN);
            gain.setValue(Math.clamp(GAIN_DB, gain.getMinimum(), gain.getMaximum()));
         }
         synchronized (ConfigLoadSound.class) {
            if (closed) {
               clip.close();
               return;
            }
            activeClip = clip;
            firstFrame = start;
            if (pending) {
               pending = false;
               play();
            }
         }
      } catch (Exception exception) {
         if (clip != null) {
            clip.close();
         }
         synchronized (ConfigLoadSound.class) {
            if (activeClip == clip) {
               activeClip = null;
            }
            pending = false;
            if (!warned) {
               warned = true;
               System.err.println("[Templar] Failed to prepare config sound: " + exception.getMessage());
            }
         }
      } finally {
         synchronized (ConfigLoadSound.class) {
            preparing = false;
         }
      }
   }

   static int firstAudibleFrame(byte[] pcm, AudioFormat format) {
      if (format.getEncoding() != AudioFormat.Encoding.PCM_SIGNED || format.getSampleSizeInBits() != 16) {
         return 0;
      }
      int frameSize = format.getFrameSize();
      for (int frame = 0; frame < pcm.length / frameSize; frame++) {
         for (int channel = 0; channel < format.getChannels(); channel++) {
            int offset = frame * frameSize + channel * 2;
            int sample = format.isBigEndian() ? (short)((pcm[offset] << 8) | (pcm[offset + 1] & 255))
               : (short)((pcm[offset + 1] << 8) | (pcm[offset] & 255));
            if (Math.abs(sample) >= 64) {
               // Retain 2 ms of preroll to avoid clipping the attack of the sound.
               return Math.max(0, frame - Math.round(format.getFrameRate() * 0.002F));
            }
         }
      }
      return 0;
   }

   public static synchronized void close() {
      closed = true;
      pending = false;
      if (activeClip != null) {
         activeClip.stop();
         activeClip.close();
         activeClip = null;
      }
      AUDIO_THREAD.shutdown();
   }
}
