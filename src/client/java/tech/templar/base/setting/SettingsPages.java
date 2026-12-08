package tech.templar.base.setting;
import tech.templar.ui.TemplarScreen;
import tech.templar.ui.Screen;
import tech.templar.util.ui.Page;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.network.chat.Component;
import org.slf4j.LoggerFactory;

public final class SettingsPages {
   public static boolean warned;

   public static List<Page> pages() {
      List<Page> result = new ArrayList<>();
      if (!FabricLoader.getInstance().isModLoaded("modmenu")) {
         return result;
      }

      try {
         Class<?> api = Class.forName("com.terraformersmc.modmenu.ModMenu");
         Method has = api.getMethod("hasConfigScreen", String.class);
         Method open = api.getMethod("getConfigScreen", String.class, net.minecraft.client.gui.screens.Screen.class);

         for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            String id = mod.getMetadata().getId();

            try {
               if (Boolean.TRUE.equals(has.invoke(null, id))) {
                  result.add(new Page(id, Component.literal(mod.getMetadata().getName()), parent -> {
                     try {
                        return open.invoke(null, id, parent) instanceof net.minecraft.client.gui.screens.Screen settings ? settings : null;
                     } catch (ReflectiveOperationException | LinkageError error) {
                        LoggerFactory.getLogger("TemplarSettings").warn("Cannot open Mod TemplarScreen configuration for {}", id, error);
                        return null;
                     }
                  }));
               }
            } catch (ReflectiveOperationException | LinkageError error) {
               LoggerFactory.getLogger("TemplarSettings").warn("Cannot discover Mod TemplarScreen configuration for {}", id, error);
            }
         }
      } catch (ReflectiveOperationException | LinkageError error) {
         if (!warned) {
            warned = true;
            LoggerFactory.getLogger("TemplarSettings").warn("Mod TemplarScreen settings API unavailable; native mod buttons remain available", error);
         }
      }

      return result;
   }
}
