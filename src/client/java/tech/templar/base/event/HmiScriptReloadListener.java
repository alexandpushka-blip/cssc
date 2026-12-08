package tech.templar.base.event;
import tech.templar.render.HandRenderOverrides;
import tech.templar.render.ItemModelCache;
import tech.templar.util.cache.HandAddonCaches;
import tech.templar.util.script.HmiInitializer;
import tech.templar.util.script.HmiScriptLoader;
import tech.templar.util.cache.ItemAddonsCache;
import tech.templar.util.script.LuaGlobals;
import tech.templar.world.Path;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

public class HmiScriptReloadListener implements SimpleSynchronousResourceReloadListener {
   public static final HmiScriptReloadListener INSTANCE = new HmiScriptReloadListener();
   public final Map<String, String> lastGoodLocal = new HashMap<>();

   public String localScript(String resourcePath) {
      String name = resourcePath.substring(resourcePath.lastIndexOf(47) + 1);
      java.nio.file.Path file = HmiScriptLoader.DIRECTORY.resolve(name);
      if (!Files.isRegularFile(file)) {
         this.lastGoodLocal.remove(name);
         return null;
      }

      try {
         String source = this.preprocessScript(Files.readString(file, StandardCharsets.UTF_8));
         LuaGlobals.getInstance().sharedGlobals.load(source, name);
         this.lastGoodLocal.put(name, source);
         return source;
      } catch (Exception e) {
         HmiInitializer.LOGGER.error("Invalid HMI script {}: {}", file, e.getMessage());
         return this.lastGoodLocal.get(name);
      }
   }

   public Identifier getFabricId() {
      return Identifier.fromNamespaceAndPath("holdmyitems", "lua_animation_loader");
   }

   public String preprocessScript(String script) {
      if (script != null && !script.isEmpty()) {
         Pattern globalPattern = Pattern.compile("global\\.(\\w+)\\s*=\\s*([^;]+)\\s*;");
         Pattern placeholderPattern = Pattern.compile("\\$\\{(\\w+)\\}");
         Set<String> persistVars = new HashSet<>();
         StringBuilder processed = new StringBuilder();
         boolean respackoptsLoaded = FabricLoader.getInstance().isModLoaded("respackopts");

         for (String line : script.split("\\r?\\n")) {
            if (!respackoptsLoaded) {
               Matcher placeholderMatcher = placeholderPattern.matcher(line);
               StringBuffer placeholderBuffer = new StringBuffer();

               while (placeholderMatcher.find()) {
                  placeholderMatcher.appendReplacement(placeholderBuffer, "0");
               }

               placeholderMatcher.appendTail(placeholderBuffer);
               line = placeholderBuffer.toString();
            }

            Matcher globalMatcher = globalPattern.matcher(line);
            StringBuffer lineBuffer = new StringBuffer();

            boolean found;
            for (found = false; globalMatcher.find(); found = true) {
               String varName = globalMatcher.group(1);
               String value = globalMatcher.group(2).trim();
               persistVars.add(varName);
               globalMatcher.appendReplacement(lineBuffer, "local " + varName + " = registry:getOrDefault('" + varName + "', " + value + ")");
            }

            globalMatcher.appendTail(lineBuffer);
            if (found) {
               processed.append(lineBuffer.toString());
            } else {
               processed.append(line);
            }

            processed.append("\n");
         }

         if (!persistVars.isEmpty()) {
            processed.append("\n-- PERSIST VARIABLES\n");

            for (String varName : persistVars) {
               processed.append("registry:put('").append(varName).append("', ").append(varName).append(")\n");
            }
         }

         return processed.toString();
      } else {
         return script;
      }
   }

   public void onResourceManagerReload(ResourceManager manager) {
      HandRenderOverrides.renderAsBlock.clear();
      HandRenderOverrides.translateItem.clear();
      HandRenderOverrides.registry.clear();
      HandRenderOverrides.useDuration.clear();
      HandRenderOverrides.applyBlockRotation.clear();
      HandRenderOverrides.itemSwingSpeed.clear();
      HandRenderOverrides.usingItem.clear();
      HandRenderOverrides.particles.clear();
      HandRenderOverrides.modelPartAnimator.clear();
      this.loadSingle(manager, "holdmyitems/hand_pose.lua", script -> {
         try {
            HandAddonCaches.handScriptCache = new ItemAddonsCache(script);
         } catch (IOException iOException) {
            throw new RuntimeException(iOException);
         }
      });
      this.loadSingle(manager, "holdmyitems/item_pose.lua", script -> {
         try {
            HandAddonCaches.itemScriptCache = new ItemAddonsCache(script);
         } catch (IOException localIOException) {
            throw new RuntimeException(localIOException);
         }
      });
      this.loadSingle(manager, "holdmyitems/hand_relative_pose.lua", script -> {
         try {
            HandAddonCaches.handRelativeScriptCache = new ItemAddonsCache(script);
         } catch (IOException iOException2) {
            throw new RuntimeException(iOException2);
         }
      });
      this.loadSingle(manager, "holdmyitems/item_model.lua", script -> {
         try {
            HandAddonCaches.itemModelCache = new ItemModelCache(script);
         } catch (IOException iOException3) {
            throw new RuntimeException(iOException3);
         }
      });
      HandAddonCaches.handAddonsCache = this.loadMultiple(manager, "holdmyitems/hand_addon.lua");
      HandAddonCaches.handRelativeAddonsCache = this.loadMultiple(manager, "holdmyitems/hand_relative_addon.lua");
      HandAddonCaches.itemAddonsCache = this.loadMultiple(manager, "holdmyitems/item_addon.lua");
      HandAddonCaches.itemModelAddonsCache = this.loadMultipleModel(manager, "holdmyitems/item_model_addon.lua");
   }

   public void loadSingle(ResourceManager manager, String path, Consumer<String> consumer) {
      String local = this.localScript(path);
      if (local != null) {
         consumer.accept(local);
      } else {
         Identifier id = Identifier.fromNamespaceAndPath("minecraft", path);

         try {
            Resource resource = (Resource)manager.getResource(id).orElse(null);
            if (resource == null) {
               consumer.accept("");
               return;
            }

            try (InputStream stream = resource.open()) {
               String content = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
               content = this.preprocessScript(content);
               consumer.accept(content);
            }
         } catch (Exception exception) {
            consumer.accept("");
            exception.printStackTrace();
         }
      }
   }

   public ArrayList<ItemAddonsCache> loadMultiple(ResourceManager manager, String path) {
      Identifier id = Identifier.fromNamespaceAndPath("minecraft", path);
      ArrayList<ItemAddonsCache> caches = new ArrayList<>();

      try {
         for (Resource resource : manager.getResourceStack(id)) {
            try (InputStream stream = resource.open()) {
               String content = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
               content = this.preprocessScript(content);
               caches.add(new ItemAddonsCache(content));
            }
         }
      } catch (Exception exception) {
         exception.printStackTrace();
      }

      String local = this.localScript(path);
      if (local != null) {
         try {
            caches.add(new ItemAddonsCache(local));
         } catch (IOException e) {
            HmiInitializer.LOGGER.error("Cannot load local HMI addon", e);
         }
      }

      return caches;
   }

   public ArrayList<ItemModelCache> loadMultipleModel(ResourceManager manager, String path) {
      Identifier id = Identifier.fromNamespaceAndPath("minecraft", path);
      ArrayList<ItemModelCache> caches = new ArrayList<>();

      try {
         for (Resource resource : manager.getResourceStack(id)) {
            try (InputStream stream = resource.open()) {
               String content = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
               content = this.preprocessScript(content);
               caches.add(new ItemModelCache(content));
            }
         }
      } catch (Exception exception) {
         exception.printStackTrace();
      }

      String local = this.localScript(path);
      if (local != null) {
         try {
            caches.add(new ItemModelCache(local));
         } catch (IOException e) {
            HmiInitializer.LOGGER.error("Cannot load local HMI model addon", e);
         }
      }

      return caches;
   }
}
