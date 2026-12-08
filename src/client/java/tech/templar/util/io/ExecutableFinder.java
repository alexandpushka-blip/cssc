package tech.templar.util.io;
import tech.templar.world.Path;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class ExecutableFinder {
   public static java.nio.file.Path find(String configured, String pathValue, String pathSeparator, List<java.nio.file.Path> searchRoots, String executableName) {
      java.nio.file.Path explicit = executable(configured, executableName);
      if (explicit != null) {
         return explicit;
      }

      if (pathValue != null) {
         for (String entry : pathValue.split(Pattern.quote(pathSeparator))) {
            java.nio.file.Path candidate = executable(
               entry != null && !entry.isBlank() ? java.nio.file.Path.of(entry).resolve(executableName).toString() : null, executableName
            );
            if (candidate != null) {
               return candidate;
            }
         }
      }

      for (java.nio.file.Path root : searchRoots) {
         String rootName = root.getFileName() == null ? "" : root.getFileName().toString().toLowerCase(Locale.ROOT);
         if (rootName.startsWith("blender")) {
            java.nio.file.Path direct = executable(root.resolve(executableName).toString(), executableName);
            if (direct != null) {
               return direct;
            }
         }

         if (Files.isDirectory(root)) {
            try (Stream<java.nio.file.Path> entries = Files.list(root)) {
               java.nio.file.Path versioned = entries.filter(x$0 -> Files.isDirectory(x$0))
                  .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).startsWith("blender"))
                  .sorted(Comparator.comparing(path -> path.getFileName().toString().toLowerCase(Locale.ROOT)))
                  .map(path -> executable(path.resolve(executableName).toString(), executableName))
                  .filter(Objects::nonNull)
                  .findFirst()
                  .orElse(null);
               if (versioned != null) {
                  return versioned;
               }
            } catch (IOException | RuntimeException runtimeException) {
            }
         }
      }

      return null;
   }

   public static java.nio.file.Path executable(String value, String executableName) {
      if (value != null && !value.isBlank()) {
         try {
            java.nio.file.Path path = java.nio.file.Path.of(value).toAbsolutePath().normalize();
            return Files.isRegularFile(path) && path.getFileName().toString().equalsIgnoreCase(executableName) ? path : null;
         } catch (RuntimeException ignored) {
            return null;
         }
      } else {
         return null;
      }
   }
}
