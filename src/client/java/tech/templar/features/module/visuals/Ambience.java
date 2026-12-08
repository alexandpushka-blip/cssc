package tech.templar.features.module.visuals;

import net.minecraft.client.multiplayer.ClientLevel;
import tech.templar.base.event.Event;
import tech.templar.base.event.TickEvent;
import tech.templar.base.event.WorldRenderEvent;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.setting.Size;
import tech.templar.render.ambience.AmbienceScene;
import tech.templar.render.ambience.AmbienceSurfaces;
import tech.templar.render.ambience.OceanRenderer;

@ModuleInfo(name = "Ambience", desc = "Сезоны, погода и процедурное небо", category = Category.Visuals)
public class Ambience extends Module {
   public static final String VANILLA = "Обычная";
   public static final String AUTUMN = "Осень";
   public static final String SNOW = "Зима";
   public static final String OCEAN = "Океан";
   private static Ambience instance;

   public enum Weather {
      AUTUMN, SNOW, OCEAN
   }

   public final ColorMode weather = new ColorMode("Погода") {
      @Override
      public void setValue(String value) {
         String selected = switch (value == null ? "" : value.trim().toLowerCase(java.util.Locale.ROOT)) {
            case "normal", "vanilla", "обычная" -> VANILLA;
            case "winter", "snow", "зима", "снегопад" -> SNOW;
            case "autumn", "fall", "осень" -> AUTUMN;
            // Keep loading old configs safe without retaining Ocean as a selectable mode.
            case "ocean", "океан" -> VANILLA;
            default -> VANILLA;
         };
         super.setValue(selected);
      }
    }.values(VANILLA, AUTUMN, SNOW).defaultValue(VANILLA);

   public final ColorMode sky = new ColorMode("Небо")
      .values("По сезону", "Закат", "Северное сияние", "Космос").defaultValue("По сезону")
      .setVisible(() -> !this.weather.is(OCEAN));
   public final Size skySpeed = new Size("Скорость неба")
      .mmi(0.0F, 2.0F, 0.05F).defaultValue(0.4F).setVisible(() -> !this.weather.is(OCEAN));
   public final Size oceanDepth = new Size("Глубина океана")
      .mmi(3.0F, 24.0F, 0.5F).defaultValue(7.0F).setVisible(() -> this.weather.is(OCEAN));
   public final Size oceanVisibility = new Size("Прозрачность воды")
      .mmi(24.0F, 128.0F, 1.0F).defaultValue(64.0F).setVisible(() -> this.weather.is(OCEAN));
   public final Size causticStrength = new Size("Сила каустики")
      .mmi(0.0F, 1.5F, 0.05F).defaultValue(1.0F).setVisible(() -> this.weather.is(OCEAN));
   public final Size waveSpeed = new Size("Скорость волн")
      .mmi(0.0F, 2.0F, 0.05F).defaultValue(0.65F).setVisible(() -> this.weather.is(OCEAN));

   public static int skyStyle() {
      if (instance == null) return 0;
      return switch (instance.sky.getValue()) {
         case "Закат" -> 1;
         case "Северное сияние" -> 2;
         case "Космос" -> 3;
         default -> 0;
      };
   }

    public static float skySpeed() {
       return instance == null ? 0.4F : instance.skySpeed.getValue();
    }

    /** Custom sky styles can be rendered while the world keeps vanilla weather and lighting. */
    public static boolean customSkyActive() {
       Ambience module = instance;
       return module != null && module.isEnabled() && mc.level != null
          && !module.weather.is(OCEAN) && skyStyle() != 0;
    }

   public static float oceanDepth() {
      return instance == null ? 7.0F : instance.oceanDepth.getValue();
   }

   public static float oceanVisibility() {
      return instance == null ? 64.0F : instance.oceanVisibility.getValue();
   }

   public static float causticStrength() {
      return instance == null ? 1.0F : instance.causticStrength.getValue();
   }

   public static float oceanTime() {
      if (instance == null) return 0.0F;
      float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
      return (instance.oceanTicks + partial) * 0.05F;
   }

   public static float waveSpeed() {
      return instance == null ? 0.65F : instance.waveSpeed.getValue();
   }

   private final AmbienceScene scene = new AmbienceScene();
   private final AmbienceSurfaces surfaces = new AmbienceSurfaces();
   private ClientLevel level;
   private Weather appliedWeather;
   private long oceanTicks;

   public Ambience() {
      instance = this;
   }

   public static Weather weather() {
      Ambience module = instance;
      if (module == null || !module.isEnabled() || mc.level == null) {
         return null;
      }

      if (module.weather.is(VANILLA)) {
         return null;
      }
      if (module.weather.is(SNOW)) {
         return Weather.SNOW;
      }
      if (module.weather.is(OCEAN)) {
         return Weather.OCEAN;
      }
      return Weather.AUTUMN;
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.synchronizeWorld();
   }

   @Override
   public void onDisable() {
      this.reset();
      this.level = null;
      this.appliedWeather = null;
      this.rebuildTerrain();
      super.onDisable();
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof TickEvent) {
         this.synchronizeWorld();
         Weather mode = weather();
         if (mode == null || mc.player == null || mc.isPaused()) {
            return;
         }

         if (mode == Weather.OCEAN) {
            this.oceanTicks++;
            return;
         }
         this.scene.tick(mc.level, mode);
         if (mode == Weather.SNOW) {
            this.surfaces.tick(mc.level);
         }
      } else if (event instanceof WorldRenderEvent) {
         this.synchronizeWorld();
         Weather mode = weather();
         if (mode != null && mc.player != null) {
            if (mode == Weather.OCEAN) {
               OceanRenderer.render();
               return;
            }
            if (mode == Weather.SNOW) {
               this.surfaces.render();
            }
            this.scene.render(mode);
         }
      }
   }

   private void synchronizeWorld() {
      Weather mode = weather();
      if (this.level != mc.level || this.appliedWeather != mode) {
         this.reset();
         this.level = mc.level;
         this.appliedWeather = mode;
         this.rebuildTerrain();
      }
   }

   private void reset() {
      this.scene.reset();
      this.surfaces.reset();
      OceanRenderer.close();
      this.oceanTicks = 0;
   }

   private void rebuildTerrain() {
      if (mc.level != null) {
         mc.level.clearTintCaches();
         mc.levelRenderer.invalidateCompiledGeometry(mc.level, mc.options, mc.gameRenderer.mainCamera(), mc.getBlockColors());
      }
   }
}
