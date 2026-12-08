package tech.templar.config;
import tech.templar.base.setting.SettingsStyle;
import tech.templar.base.setting.SettingsTabScreen;
import tech.templar.ui.RegisterNativeScreenUtil;
import tech.templar.util.system.Access;
import tech.templar.util.ui.Controller;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SettingsStyleStore {
   public static final Logger LOG = LoggerFactory.getLogger("TemplarSettings");
   public static SettingsStyle style;

   public static SettingsStyle get() {
      if (style == null) {
         style = SettingsStyle.VANILLA;
         java.nio.file.Path file = file();
         if (Files.isRegularFile(file)) {
            try {
               JsonObject object = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
               style = SettingsStyle.valueOf(object.get("style").getAsString().toUpperCase(Locale.ROOT));
            } catch (RuntimeException | IOException exception) {
               LOG.warn("Cannot read settings UI style; using Vanilla", exception);
            }
         }
      }

      return style;
   }

   public static boolean modern() {
      return get() == SettingsStyle.MODERN;
   }

   public static java.nio.file.Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("templar/settings-ui.json");
   }

   public static void initialized(net.minecraft.client.gui.screens.Screen screen) {
      RegisterNativeScreenUtil.loadIntegrations();
      Access access = (Access)screen;
      if (!modern()) {
         if (access.templar$settings() != null) {
            access.templar$settings().restorePresentation();
         }

         access.templar$restoreSettingsWidgets();
         access.templar$setSettings(null);
      } else if (supports(screen)) {
         Controller previous = access.templar$settings();
         if (previous != null && previous.widgetsStillInstalled()) {
            previous.layout();
         } else {
            try {
               Controller controller = new Controller(screen);
               access.templar$setSettings(controller);
               controller.install();
            } catch (RuntimeException exception) {
               LOG.error("Cannot initialize Modern settings; retaining native screen", exception);
               access.templar$restoreSettingsWidgets();
               access.templar$setSettings(null);
            }
         }
      }
   }

   public static boolean supports(net.minecraft.client.gui.screens.Screen screen) {
      return screen != null && (builtIn(screen) || RegisterNativeScreenUtil.supports(screen));
   }

   public static boolean builtIn(net.minecraft.client.gui.screens.Screen screen) {
      String name = screen.getClass().getName();
      return screen instanceof OptionsScreen
         || screen instanceof PauseScreen pause && pause.showsPauseMenu()
         || screen instanceof OptionsSubScreen
         || name.startsWith("net.minecraft.client.gui.screens.options.")
         || name.equals("net.minecraft.client.gui.screens.packs.PackSelectionScreen")
         || name.equals("net.minecraft.client.gui.screens.telemetry.TelemetryInfoScreen")
         || name.equals("net.minecraft.client.gui.screens.CreditsAndAttributionScreen")
         || screen instanceof SettingsTabScreen;
   }

   public static Controller current() {
      return modern() && Minecraft.getInstance().gui.screen() instanceof Access access ? access.templar$settings() : null;
   }
}
