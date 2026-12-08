package tech.templar.util.script;
import tech.templar.base.event.HmiScriptReloadListener;
import tech.templar.world.Path;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

public final class HmiScriptLoader {
   public static final java.nio.file.Path DIRECTORY = FabricLoader.getInstance().getConfigDir().resolve("templar/hmi");
   public static final List<String> NAMES = List.of(
      "hand_pose.lua",
      "item_pose.lua",
      "hand_relative_pose.lua",
      "item_model.lua",
      "hand_addon.lua",
      "hand_relative_addon.lua",
      "item_addon.lua",
      "item_model_addon.lua"
   );
   public static WatchService watcher;
   public static long changedAt;
   public static boolean initialized;

   public static void initialize() {
      if (!initialized) {
         initialized = true;

         try {
            Files.createDirectories(DIRECTORY);
            java.nio.file.Path marker = DIRECTORY.resolve(".initialized");
            if (!Files.exists(marker)) {
               java.nio.file.Path example = DIRECTORY.resolve("item_addon.lua");
               if (!Files.exists(example)) {
                  try (InputStream input = HmiScriptLoader.class.getResourceAsStream("/assets/templar/hmi/item_addon.lua")) {
                     if (input != null) {
                        Files.copy(input, example);
                     }
                  }
               }

               Files.createFile(marker);
            }

            watcher = DIRECTORY.getFileSystem().newWatchService();
            DIRECTORY.register(watcher, StandardWatchEventKinds.ENTRY_CREATE, StandardWatchEventKinds.ENTRY_MODIFY, StandardWatchEventKinds.ENTRY_DELETE);
         } catch (IOException e) {
            HmiInitializer.LOGGER.error("Cannot initialize local HMI scripts at {}", DIRECTORY, e);
         }
      }
   }

   public static void tick(Minecraft mc) {
      if (watcher != null) {
         WatchKey key;
         while ((key = watcher.poll()) != null) {
            for (WatchEvent<?> event : key.pollEvents()) {
               if (event.kind() == StandardWatchEventKinds.OVERFLOW || NAMES.contains(event.context().toString())) {
                  changedAt = System.nanoTime();
               }
            }

            if (!key.reset()) {
               close();
               return;
            }
         }

         if (changedAt != 0L && HmiPackManager.active() && System.nanoTime() - changedAt >= 350000000L) {
            changedAt = 0L;
            HmiScriptReloadListener.INSTANCE.onResourceManagerReload(mc.getResourceManager());
            HmiInitializer.LOGGER.info("Reloaded local HMI scripts from {}", DIRECTORY);
         }
      }
   }

   public static void close() {
      if (watcher != null) {
         try {
            watcher.close();
         } catch (IOException iOException) {
         }

         watcher = null;
      }
   }
}
