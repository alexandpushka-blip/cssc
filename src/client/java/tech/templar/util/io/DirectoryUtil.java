package tech.templar.util.io;
import tech.templar.util.text.ClientText;
import tech.templar.render.Clip;
import tech.templar.render.ModelConverter;
import tech.templar.render.ModelEntry;
import tech.templar.world.Path;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;

public final class DirectoryUtil {
   public static final long MAX_FILE_BYTES = 268435456L;
   public static final Map<java.nio.file.Path, List<String>> ANIMATION_NAMES = new LinkedHashMap<>(80, 0.75F, true);
   public static final ExecutorService IMPORT_WORKER = Executors.newSingleThreadExecutor(task -> {
      Thread thread = new Thread(task, "Templar-Blend-Import");
      thread.setDaemon(true);
      return thread;
   });

   public static java.nio.file.Path directory() {
      return Minecraft.getInstance().gameDirectory.toPath().resolve("config/templar/custommodels");
   }

   public static List<ModelEntry> scan() throws IOException {
      java.nio.file.Path directory = directory();
      if (!Files.isDirectory(directory)) {
         return List.of();
      }

      try (Stream<java.nio.file.Path> files = Files.list(directory)) {
         return files.filter(x$0 -> Files.isRegularFile(x$0))
            .filter(path -> extension(path).equals("glb"))
            .sorted(Comparator.comparing(path -> path.getFileName().toString().toLowerCase(Locale.ROOT)))
            .map(path -> new ModelEntry(displayName(path), path))
            .toList();
      }
   }

   public static synchronized ModelEntry importModel(java.nio.file.Path source) throws IOException {
      if (extension(source).equals("blend")) {
         return convertBlend(source);
      }

      if (Files.isRegularFile(source) && extension(source).equals("glb")) {
         long size = Files.size(source);
         if (size > 0L && size <= 268435456L) {
            java.nio.file.Path directory = directory();
            Files.createDirectories(directory);
            String base = cleanName(displayName(source));
            String name = base;
            int suffix = 2;

            while (exists(name)) {
               name = base + " (" + suffix++ + ")";
            }

            java.nio.file.Path destination = directory.resolve(name + ".glb");
            java.nio.file.Path temporary = Files.createTempFile(directory, ".import-", ".glb");

            try {
               Files.copy(source, temporary, StandardCopyOption.REPLACE_EXISTING);
               if (Files.size(temporary) != size) {
                  throw new IOException(ClientText.label("Файл изменился во время импорта"));
               }

               try (InputStream input = Files.newInputStream(temporary)) {
                  AssetReader rig = AssetReader.read(input);
                  if (rig.skins.isEmpty()) {
                     throw new IOException(ClientText.label("В GLB нет skeletal skin; нужен персонаж со скелетом"));
                  }
               }

               try {
                  Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE);
               } catch (AtomicMoveNotSupportedException ignored) {
                  Files.move(temporary, destination);
               }
            } finally {
               Files.deleteIfExists(temporary);
            }

            return new ModelEntry(name, destination);
         } else {
            throw new IOException(ClientText.label("Файл должен быть меньше 256 МБ"));
         }
      } else {
         throw new IOException(ClientText.label("Выбери GLB-файл с моделью и анимациями"));
      }
   }

   public static synchronized List<String> animationNames(java.nio.file.Path file) throws IOException {
      java.nio.file.Path key = file.toAbsolutePath().normalize();
      List<String> cached = ANIMATION_NAMES.get(key);
      if (cached != null) {
         return cached;
      }

      try (InputStream input = Files.newInputStream(file)) {
         List<String> names = AssetReader.read(input).animations.stream().map(Clip::name).toList();
         ANIMATION_NAMES.put(key, names);

         while (ANIMATION_NAMES.size() > 64) {
            ANIMATION_NAMES.remove(ANIMATION_NAMES.keySet().iterator().next());
         }

         return names;
      }
   }

   public static ModelEntry convertBlend(java.nio.file.Path source) throws IOException {
      String name = cleanName(displayName(source));
      java.nio.file.Path converted = ModelConverter.convert(source, directory().resolve(".converted"));

      try (InputStream input = Files.newInputStream(converted)) {
         AssetReader rig = AssetReader.read(input);
         if (rig.skins.isEmpty()) {
            throw new IOException("Blend export has no skeletal skin; a rigged character is required");
         }
      }

      return new ModelEntry(name, converted);
   }

   public static List<ModelEntry> safeScan() {
      try {
         return scan();
      } catch (IOException iOException) {
         return List.of();
      }
   }

   public static boolean exists(String name) {
      return Files.exists(directory().resolve(name + ".glb"));
   }

   public static String extension(java.nio.file.Path path) {
      String name = path.getFileName().toString();
      int dot = name.lastIndexOf(46);
      return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
   }

   public static String displayName(java.nio.file.Path path) {
      String name = path.getFileName().toString();
      int dot = name.lastIndexOf(46);
      return dot <= 0 ? name : name.substring(0, dot);
   }

   public static String cleanName(String input) throws IOException {
      String result = input.strip().replaceAll("[<>:\"/\\\\|?*\\p{Cntrl}]", "_");
      if (!result.isBlank() && !result.equals(".") && !result.equals("..")) {
         if (result.length() > 48) {
            result = result.substring(0, 48).stripTrailing();
         }

         return result;
      } else {
         throw new IOException(ClientText.label("У файла некорректное имя"));
      }
   }
}
