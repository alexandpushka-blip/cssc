package tech.templar.render;
import tech.templar.util.io.ExecutableFinder;
import tech.templar.util.io.GlbReader;
import tech.templar.util.render.Program;
import tech.templar.util.render.Programs;
import tech.templar.world.AssetPath;
import tech.templar.world.Path;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

public final class ModelConverter {
   public static final long MAX_BLEND_BYTES = 1073741824L;
   public static final Duration TIMEOUT = Duration.ofMinutes(5L);
   public static final String CONVERSION_REVISION = "diffuse-v2";

   public static java.nio.file.Path convert(java.nio.file.Path source, java.nio.file.Path cacheDirectory) throws IOException {
      java.nio.file.Path input = source.toAbsolutePath().normalize();
      if (Files.isRegularFile(input) && input.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".blend")) {
         long size = Files.size(input);
         if (size > 0L && size <= 1073741824L) {
            AssetPath id = AssetPath.fromFile(input);
            java.nio.file.Path revisionDirectory = cacheDirectory.resolve("diffuse-v2");
            Files.createDirectories(revisionDirectory);
            java.nio.file.Path output = revisionDirectory.resolve(id.value() + ".glb");
            if (Files.isRegularFile(output) && validGlb(output)) {
               return output;
            }

            Files.deleteIfExists(output);
            java.nio.file.Path executable = findBlender();
            if (executable == null) {
               throw new IOException("Blender was not found. Install Blender or set TEMPLAR_BLENDER to blender.exe to import .blend projects.");
            }

            java.nio.file.Path scriptDirectory = Files.createTempDirectory("templar-blend-export-");
            java.nio.file.Path script = scriptDirectory.resolve("export_blend_to_glb.py");
            java.nio.file.Path materialScript = scriptDirectory.resolve("blend_materials.py");
            java.nio.file.Path log = Files.createTempFile("templar-blend-export-", ".log");
            java.nio.file.Path temporaryOutput = Files.createTempFile(revisionDirectory, ".blend-export-", ".glb");

            try {
               try (InputStream stream = ModelConverter.class.getResourceAsStream("/assets/templar/scripts/export_blend_to_glb.py")) {
                  if (stream == null) {
                     throw new IOException("Blender export script is missing from the client resources");
                  }

                  Files.copy(stream, script, StandardCopyOption.REPLACE_EXISTING);
               }

               try (InputStream stream = ModelConverter.class.getResourceAsStream("/assets/templar/scripts/blend_materials.py")) {
                  if (stream == null) {
                     throw new IOException("Blender material preparation script is missing from the client resources");
                  }

                  Files.copy(stream, materialScript, StandardCopyOption.REPLACE_EXISTING);
               }

               List<String> command = new ArrayList<>(
                  List.of(
                     executable.toString(),
                     "--background",
                     "--disable-autoexec",
                     input.toString(),
                     "--python",
                     script.toString(),
                     "--",
                     temporaryOutput.toString()
                  )
               );
               Process process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile()).start();

               boolean finished;
               try {
                  finished = process.waitFor(TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
               } catch (InterruptedException interrupted) {
                  process.destroyForcibly();
                  Thread.currentThread().interrupt();
                  throw new IOException("Blend import was interrupted", interrupted);
               }

               if (!finished) {
                  process.destroyForcibly();
                  throw new IOException("Blender export timed out after " + TIMEOUT.toMinutes() + " minutes");
               }

               if (process.exitValue() != 0) {
                  throw new IOException("Blender could not export this project: " + tail(log));
               }

               if (!validGlb(temporaryOutput)) {
                  throw new IOException("Blender did not produce a valid GLB: " + tail(log));
               }

               try {
                  Files.move(temporaryOutput, output, StandardCopyOption.ATOMIC_MOVE);
               } catch (AtomicMoveNotSupportedException ignored) {
                  Files.move(temporaryOutput, output, StandardCopyOption.REPLACE_EXISTING);
               }

               return output;
            } finally {
               try (Stream<java.nio.file.Path> paths = Files.walk(scriptDirectory)) {
                  for (java.nio.file.Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                     Files.deleteIfExists(path);
                  }
               } catch (IOException iOException) {
               }

               Files.deleteIfExists(log);
               Files.deleteIfExists(temporaryOutput);
            }
         } else {
            throw new IOException("Blend project must be between 1 byte and 1 GiB");
         }
      } else {
         throw new IOException("Choose a Blender .blend project");
      }
   }

   public static boolean validGlb(java.nio.file.Path file) {
      try {
         GlbReader.read(file);
         return true;
      } catch (IOException | RuntimeException runtimeException) {
         return false;
      }
   }

   public static java.nio.file.Path findBlender() {
      String configured = System.getProperty("templar.blender");
      if (configured == null || configured.isBlank()) {
         configured = System.getenv("TEMPLAR_BLENDER");
      }

      String exe = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win") ? "blender.exe" : "blender";
      java.nio.file.Path home = java.nio.file.Path.of(System.getProperty("user.home", "."));
      List<java.nio.file.Path> roots = new ArrayList<>(
         List.of(
            home.resolve("Desktop"),
            home.resolve("Downloads"),
            home.resolve(".codex/tmp/fortnite-model-tools"),
            java.nio.file.Path.of("C:/Program Files/Blender Foundation"),
            java.nio.file.Path.of("C:/Program Files/Blender")
         )
      );
      String localAppData = System.getenv("LOCALAPPDATA");
      if (localAppData != null && !localAppData.isBlank()) {
         roots.add(java.nio.file.Path.of(localAppData).resolve("Programs/Blender Foundation"));
      }

      return ExecutableFinder.find(configured, System.getenv("PATH"), File.pathSeparator, roots, exe);
   }

   public static String tail(java.nio.file.Path log) {
      try {
         List<String> lines = Files.readAllLines(log);
         return String.join("\n", lines.subList(Math.max(0, lines.size() - 24), lines.size()));
      } catch (IOException ignored) {
         return "See Blender output log for details.";
      }
   }
}
