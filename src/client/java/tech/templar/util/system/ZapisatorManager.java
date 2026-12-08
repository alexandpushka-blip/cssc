package tech.templar.util.system;
import tech.templar.util.io.Recording;
import tech.templar.util.math.Delta;
import tech.templar.world.Path;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

public final class ZapisatorManager {
   public final java.nio.file.Path directory;

   public ZapisatorManager() {
      this(java.nio.file.Path.of("Templar", "zapisator"));
   }

   public ZapisatorManager(java.nio.file.Path directory) {
      this.directory = directory.toAbsolutePath().normalize();
   }

   public java.nio.file.Path ensureDirectory() throws IOException {
      Files.createDirectories(this.directory);
      return this.directory;
   }

   public int save(String name, List<Delta> deltas) throws IOException {
      java.nio.file.Path destination = this.recordingPath(name);
      StringBuilder csv = new StringBuilder("x,y\n");

      for (Delta delta : deltas) {
         if (delta == null || !Float.isFinite(delta.x()) || !Float.isFinite(delta.y())) {
            throw new IllegalArgumentException("Recording contains invalid deltas");
         }

         csv.append(Float.toString(delta.x())).append(',').append(Float.toString(delta.y())).append('\n');
      }

      this.ensureDirectory();
      java.nio.file.Path temporary = Files.createTempFile(this.directory, ".recording-", ".tmp");

      try {
         Files.writeString(temporary, csv, StandardCharsets.UTF_8);

         try {
            Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
         } catch (AtomicMoveNotSupportedException ignored) {
            Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
         }
      } finally {
         Files.deleteIfExists(temporary);
      }

      return deltas.size();
   }

   public List<Delta> load(String name) throws IOException {
      List<Delta> result = new ArrayList<>();

      try (BufferedReader reader = Files.newBufferedReader(this.recordingPath(name), StandardCharsets.UTF_8)) {
         if (!"x,y".equals(reader.readLine())) {
            throw new IOException("Invalid recording header (expected x,y)");
         }

         int row = 1;

         String line;
         while ((line = reader.readLine()) != null) {
            row++;
            String[] values = line.split(",", -1);
            if (values.length != 2) {
               throw new IOException("Invalid recording row " + row);
            }

            try {
               float x = Float.parseFloat(values[0]);
               float y = Float.parseFloat(values[1]);
               if (!Float.isFinite(x) || !Float.isFinite(y)) {
                  throw new NumberFormatException();
               }

               result.add(new Delta(x, y));
            } catch (NumberFormatException exception) {
               throw new IOException("Invalid recording row " + row, exception);
            }
         }
      }

      return List.copyOf(result);
   }

   public boolean remove(String name) throws IOException {
      return Files.deleteIfExists(this.recordingPath(name));
   }

   public List<Recording> getRecordings() {
      if (!Files.exists(this.directory)) {
         return List.of();
      }

      try (Stream<java.nio.file.Path> files = Files.list(this.directory)) {
         return files.filter(x$0 -> Files.isRegularFile(x$0))
            .map(path -> path.getFileName().toString())
            .filter(name -> name.endsWith(".csv"))
            .map(name -> name.substring(0, name.length() - 4))
            .filter(ZapisatorManager::validName)
            .sorted(String.CASE_INSENSITIVE_ORDER.thenComparing(Comparator.naturalOrder()))
            .map(Recording::new)
            .toList();
      } catch (IOException exception) {
         throw new UncheckedIOException("Cannot read recording directory", exception);
      }
   }

   public java.nio.file.Path recordingPath(String name) {
      if (!validName(name)) {
         throw new IllegalArgumentException("Invalid recording name");
      } else {
         return this.directory.resolve(name + ".csv");
      }
   }

   public static boolean validName(String name) {
      if (name != null && name.matches("[\\p{L}\\p{N}_-][\\p{L}\\p{N}_.-]{0,63}") && !name.endsWith(".")) {
         String base = name.split("\\.", 2)[0].toUpperCase(Locale.ROOT);
         return !base.matches("CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9]");
      } else {
         return false;
      }
   }
}
