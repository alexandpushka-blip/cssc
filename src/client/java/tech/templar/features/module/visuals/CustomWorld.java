package tech.templar.features.module.visuals;
import tech.templar.render.Bloom;
import tech.templar.util.render.Stars;

import java.util.List;
import lombok.Generated;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import tech.templar.render.BlizzardRenderer;
import tech.templar.render.StormCloudsRenderer;
import tech.templar.render.WetWorldRenderer;
import tech.templar.render.WetSurfaceRenderer;
import tech.templar.render.WetProRenderer;
import tech.templar.util.render.BlizzardParams;
import tech.templar.base.module.Category;
import tech.templar.base.event.TickEvent;
import tech.templar.util.render.CloudParams;
import tech.templar.base.setting.ColorMode;
import tech.templar.ui.ThemeManager;
import tech.templar.render.CustomColor;
import tech.templar.base.event.Event;
import tech.templar.util.render.FogClock;
import tech.templar.base.setting.Glow;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.util.render.ProParams;
import tech.templar.util.render.RainWetParams;
import tech.templar.render.SkyRenderer;
import tech.templar.base.setting.Setting;
import tech.templar.base.setting.Size;
import tech.templar.render.FogAtmosphereRenderer;

@ModuleInfo(name = "CustomWorld", category = Category.Visuals)
public class CustomWorld extends Module {
   public static CustomWorld instance;
   public static final float DEG_TO_RAD = (float) (Math.PI / 180.0);
   public static final String OPTIMIZED = "Optimized";
   public static final String POWERFUL = "Powerful";
   public static final String THEME = "Цвет клиента";
   public final Glow customSky = new Glow("Своё небо").defaultValue(true);
   public final ColorMode skyMode = new ColorMode("Sky mode")
      .values(
         "Aurora",
         "Liquid",
         "Void",
         "Meteors",
         "Solar",
         "Bloom",
         "Veil",
         "Halo",
         "Rift",
         "Eclipse",
         "Stars",
         "Aether",
         "Pearl",
         "Caustic",
         "Nebula",
         "Storm",
         "Sakura",
         "Celestial",
         "Sunset",
         "Dreamscape",
         "Emerald",
         "Galaxy",
         "Twilight",
         "Frost",
         "Mirage"
      )
      .defaultValue("Aurora");
   public final Glow themeColors = new Glow("Цвета темы").defaultValue(false);
   public final Size skyScale = new Size("Масштаб неба").defaultValue(1.15F).mmi(0.25F, 4.0F, 0.05F);
   public final Size skySpeed = new Size("Скорость неба").defaultValue(0.85F).mmi(0.1F, 4.0F, 0.05F);
   public final ColorMode timeMode = new ColorMode("Время").values("Day", "Midnight", "Night", "Custom", "Off").defaultValue("Off");
   public final Size customTime = new Size("Своё время").defaultValue(1000.0F).mmi(0.0F, 24000.0F, 100.0F);
   public final ColorMode weatherMode = new ColorMode("Погода").values("Clear", "Rain", "Thunder", "Пурга", "Off").defaultValue("Off");
   public final Size blizzardIntensity = new Size("Интенсивность пурги").mmi(0.0F, 1.0F, 0.05F).defaultValue(0.65F);
   public final Size blizzardStart = new Size("Начало пурги").mmi(0.0F, 127.0F, 1.0F).defaultValue(0.0F);
   public final Size blizzardDistance = new Size("Конец пурги").mmi(4.0F, 128.0F, 1.0F).defaultValue(32.0F);
   public final Size blizzardFade = new Size("Плавность границ пурги").mmi(0.25F, 24.0F, 0.25F).defaultValue(6.0F);
   public final Size blizzardWind = new Size("Ветер пурги").mmi(0.0F, 12.0F, 0.1F).defaultValue(1.5F);
   public final Glow blizzardAdaptiveDirection = new Glow("Адаптивное направление").defaultValue(true);
   public final Size blizzardDirection = new Size("Направление пурги").mmi(-180.0F, 180.0F, 5.0F).defaultValue(0.0F);
   public final Glow blizzardGusts = new Glow("Порывы пурги").defaultValue(true);
   public final Size blizzardMist = new Size("Сила дымки пурги").mmi(0.0F, 2.0F, 0.05F).defaultValue(1.0F);
   public final Glow blizzardTheme = new Glow("Пурга по теме").defaultValue(false);
   public final CustomColor blizzardColor = new CustomColor("Цвет пурги").defaultValue(-1);
   public final Glow wetWorld = new Glow("Мокрый мир").defaultValue(false);
   public final ColorMode wetMode = new ColorMode("Вариант мокрого мира").values("1 · Классика", "2 · Rain", "3 · Лужи Pro").defaultValue("1 · Классика");
   public final Size wetReflection = new Size("Отражение").mmi(0.0F, 100.0F, 5.0F).defaultValue(70.0F);
   public final Size wetAmount = new Size("Влажность").mmi(0.0F, 100.0F, 5.0F).defaultValue(60.0F);
   public final ColorMode wetQuality = new ColorMode("Качество отражений").values("Низкое", "Среднее", "Высокое", "Ультра").defaultValue("Среднее");
   public final Size wetDistance = new Size("Дальность отражений").mmi(8.0F, 192.0F, 4.0F).defaultValue(80.0F);
   public final Size puddleCoverage = new Size("Покрытие лужами").mmi(0.0F, 100.0F, 1.0F).defaultValue(65.0F);
   public final Glow wetRipples = new Glow("Рябь в лужах").defaultValue(true);
   public final Size wetRippleStrength = new Size("Сила ряби").mmi(0.0F, 100.0F, 1.0F).defaultValue(35.0F);
   public final ColorMode puddleStyle = new ColorMode("Форма луж").values("Островки", "Разливы", "После ливня").defaultValue("Островки");
   public final Size puddleSize = new Size("Размер луж").mmi(2.0F, 48.0F, 1.0F).defaultValue(14.0F);
   public final Size puddleSoftness = new Size("Мягкость краёв луж").mmi(0.0F, 100.0F, 1.0F).defaultValue(40.0F);
   public final Size wetFilm = new Size("Влажная плёнка").mmi(0.0F, 100.0F, 1.0F).defaultValue(35.0F);
   public final Size wetRoughness = new Size("Шероховатость луж").mmi(0.0F, 100.0F, 1.0F).defaultValue(16.0F);
   public final Size wetRippleSpeed = new Size("Скорость ряби").mmi(0.0F, 200.0F, 5.0F).defaultValue(85.0F);
   public final Size wetWind = new Size("Ветер на воде").mmi(0.0F, 100.0F, 1.0F).defaultValue(20.0F);
   public final CustomColor puddleTint = new CustomColor("Оттенок луж").defaultValue(-7294261);
   public final Size puddleTintStrength = new Size("Сила оттенка луж").mmi(0.0F, 50.0F, 1.0F).defaultValue(8.0F);
   public final ColorMode wetResolution = new ColorMode("Разрешение отражений").values("Авто", "100%", "75%", "50%", "33%").defaultValue("Авто");
   public final Size targetFps = new Size("Целевой FPS эффектов").mmi(30.0F, 144.0F, 5.0F).defaultValue(60.0F);
   public final Glow stormClouds = new Glow("Объёмные облака").defaultValue(false);
   public final ColorMode cloudStyle = new ColorMode("Вид облаков").values("Кучевые", "Грозовой фронт", "Слоистые", "Мамматус").defaultValue("Кучевые");
   public final Size cloudCoverage = new Size("Покрытие неба").mmi(0.0F, 100.0F, 1.0F).defaultValue(58.0F);
   public final Size cloudDensity = new Size("Плотность облаков").mmi(0.0F, 150.0F, 1.0F).defaultValue(80.0F);
   public final Size cloudHeight = new Size("Высота облаков").mmi(-32.0F, 512.0F, 4.0F).defaultValue(160.0F);
   public final Size cloudThickness = new Size("Толщина облаков").mmi(8.0F, 128.0F, 4.0F).defaultValue(64.0F);
   public final Size cloudScale = new Size("Размер облачных масс").mmi(0.3F, 3.0F, 0.05F).defaultValue(1.5F);
   public final Size cloudSpeed = new Size("Скорость облаков").mmi(0.0F, 30.0F, 0.5F).defaultValue(3.0F);
   public final Size cloudDirection = new Size("Направление облаков").mmi(0.0F, 360.0F, 5.0F).defaultValue(25.0F);
   public final Size cloudDistance = new Size("Дальность облаков").mmi(256.0F, 4096.0F, 128.0F).defaultValue(2048.0F);
   public final Glow cloudTheme = new Glow("Облака по теме").defaultValue(false);
   public final CustomColor cloudColor = new CustomColor("Свет облаков").defaultValue(-920586);
   public final CustomColor cloudShadow = new CustomColor("Тени облаков").defaultValue(-9865850);
   public final Size cloudLighting = new Size("Освещение облаков").mmi(0.0F, 200.0F, 5.0F).defaultValue(100.0F);
   public final Size cloudSilver = new Size("Серебристый край").mmi(0.0F, 200.0F, 5.0F).defaultValue(95.0F);
   public final ColorMode cloudQuality = new ColorMode("Качество облаков").values("Низкое", "Среднее", "Высокое", "Ультра").defaultValue("Среднее");
   public final ColorMode cloudResolution = new ColorMode("Разрешение облаков").values("Авто", "100%", "75%", "50%", "33%").defaultValue("Авто");
   public final Glow vegetationWind = new Glow("Покачивание растений").defaultValue(true);
   public final Size windGrassStrength = new Size("Сила травы").mmi(0.0F, 100.0F, 1.0F).defaultValue(60.0F);
   public final Size windLeavesStrength = new Size("Сила листвы").mmi(0.0F, 100.0F, 1.0F).defaultValue(45.0F);
   public final Size windSpeed = new Size("Скорость ветра").mmi(0.0F, 100.0F, 1.0F).defaultValue(50.0F);
   public final Glow windGusts = new Glow("Порывы ветра").defaultValue(true);
   public final Glow customLight = new Glow("Свой свет").defaultValue(false);
   public final CustomColor worldTint = new CustomColor("Оттенок мира").defaultValue(-3631361);
   public final Glow worldBrightnessEnabled = new Glow("Яркость мира").defaultValue(true);
   public final Size worldBrightness = new Size("Уровень яркости").defaultValue(1.0F).mmi(0.0F, 1.0F, 0.05F);
   public final Glow worldSaturationEnabled = new Glow("Насыщенность мира").defaultValue(true);
   public final Size worldSaturation = new Size("Уровень насыщенности").defaultValue(1.0F).mmi(0.0F, 3.0F, 0.05F);
   public final Glow useFog = new Glow("Свой туман").defaultValue(false);
   public final ColorMode fogVariant = new ColorMode("Вариант тумана").values("Классический", "Optimized", "Powerful").defaultValue("Классический");
   public final Glow fogTheme = new Glow("Туман по теме").defaultValue(false);
   public final CustomColor fogColor = new CustomColor("Цвет тумана").defaultValue(-20561);
   public final Size fogStart = new Size("Начало тумана").defaultValue(32.0F).mmi(0.0F, 512.0F, 4.0F);
   public final Size fogEnd = new Size("Конец тумана").defaultValue(96.0F).mmi(4.0F, 512.0F, 4.0F);
   public final Glow atmosphereFogOnly = new Glow("Только туман").defaultValue(false);
   public final ColorMode atmosphereStyle = new ColorMode("Стиль лёгкой атмосферы").values("Объёмный туман", "Ночная дымка").defaultValue("Объёмный туман");
   public final Size atmosphereDensity = new Size("Густота лёгкого тумана").defaultValue(1.0F).mmi(0.05F, 1.5F, 0.05F);
   public final Size atmosphereHeight = new Size("Высота лёгкого тумана").defaultValue(14.0F).mmi(2.0F, 64.0F, 1.0F);
   public final Glow atmosphereRays = new Glow("Быстрые лучи").defaultValue(true);
   public final Size atmosphereRayBrightness = new Size("Яркость быстрых лучей").defaultValue(1.0F).mmi(0.05F, 2.0F, 0.05F);
   public final Glow atmosphereRayShadows = new Glow("Затенение быстрых лучей").defaultValue(true);
   public final Glow atmosphereMoonMist = new Glow("Лунная дымка").defaultValue(true);
   public final Size atmosphereSoftness = new Size("Мягкость лёгкого тумана").defaultValue(0.7F).mmi(0.1F, 1.5F, 0.05F);
   public final Glow atmosphereThemeColors = new Glow("Цвета клиента для лёгкого тумана").defaultValue(true);
   public final CustomColor atmosphereCoolColor = new CustomColor("Холодный оттенок лёгкого тумана").defaultValue(-4273942);
   public final CustomColor atmosphereWarmColor = new CustomColor("Тёплый оттенок лёгкого тумана").defaultValue(-21126);
   public final ColorMode atmospherePalette = new ColorMode("Палитра").values("Рассвет", "Сумерки", "Цвет клиента").defaultValue("Рассвет");
   public final Size atmosphereSaturation = new Size("Насыщенность атмосферы").defaultValue(0.35F).mmi(0.05F, 0.8F, 0.01F);
   public final Size atmosphereUpperFog = new Size("Верхняя граница дымки").defaultValue(76.0F).mmi(60.0F, 120.0F, 1.0F);
   public final Size atmospherePowerfulRays = new Size("Сияние солнечных лучей").defaultValue(0.75F).mmi(0.0F, 1.0F, 0.01F);
   public final Size atmospherePowerfulSoftness = new Size("Мягкость").defaultValue(0.6F).mmi(0.0F, 1.0F, 0.01F);
   public final CustomColor atmosphereDawnColor = new CustomColor("Оттенок линии рассвета").defaultValue(-21126);
   public final Glow hideClouds = new Glow("Скрыть облака").defaultValue(true);
   public float animatedTime = 1000.0F;
   public int lastWindState;
   public long windChangedAt;
   public ClientLevel effectsLevel;
   public final RainWetParams rainWetParams = new RainWetParams();
   public final ProParams proParams = new ProParams();
   public final CloudParams cloudParams = new CloudParams();
   public final BlizzardParams blizzardParams = new BlizzardParams();
   public final Matrix4f fogInverseProjection = new Matrix4f();
   public final Matrix4f fogInverseView = new Matrix4f();
   public final FogClock fogClock = new FogClock();
   public ClientLevel fogGroundLevel;
   public int fogGroundX;
   public int fogGroundZ;
   public float fogGroundY = Float.NaN;

   public CustomWorld() {
      instance = this;
      this.skyMode.setVisible(this.customSky::getValue);
      this.themeColors.setVisible(this.customSky::getValue);
      this.skyScale.setVisible(this.customSky::getValue);
      this.skySpeed.setVisible(this.customSky::getValue);
      this.customTime.setVisible(() -> this.timeMode.is("Custom"));

      for (Setting setting : List.of(
         this.blizzardIntensity,
         this.blizzardStart,
         this.blizzardDistance,
         this.blizzardFade,
         this.blizzardWind,
         this.blizzardAdaptiveDirection,
         this.blizzardGusts,
         this.blizzardMist,
         this.blizzardTheme
      )) {
         setting.setVisible(() -> this.weatherMode.is("Пурга"));
      }

      this.blizzardDirection.setVisible(() -> this.weatherMode.is("Пурга") && !this.blizzardAdaptiveDirection.getValue());
      this.blizzardColor.setVisible(() -> this.weatherMode.is("Пурга") && !this.blizzardTheme.getValue());
      this.wetMode.setVisible(this.wetWorld::getValue);
      this.wetReflection.setVisible(this.wetWorld::getValue);
      this.wetAmount.setVisible(this.wetWorld::getValue);
      this.wetQuality.setVisible(this.wetWorld::getValue);
      this.wetDistance.setVisible(this::advancedWetControls);
      this.puddleCoverage.setVisible(this::advancedWetControls);
      this.wetRipples.setVisible(this::advancedWetControls);
      this.wetRippleStrength.setVisible(() -> this.advancedWetControls() && this.wetRipples.getValue());

      for (Setting setting : List.of(
         this.puddleStyle,
         this.puddleSize,
         this.puddleSoftness,
         this.wetFilm,
         this.wetRoughness,
         this.wetWind,
         this.puddleTint,
         this.puddleTintStrength,
         this.wetResolution
      )) {
         setting.setVisible(this::proWetControls);
      }

      this.wetRippleSpeed.setVisible(() -> this.proWetControls() && this.wetRipples.getValue());
      this.targetFps.setVisible(() -> this.proWetControls() && this.wetResolution.is("Авто") || this.stormClouds.getValue() && this.cloudResolution.is("Авто"));

      for (Setting setting : List.of(
         this.cloudStyle,
         this.cloudCoverage,
         this.cloudDensity,
         this.cloudHeight,
         this.cloudThickness,
         this.cloudScale,
         this.cloudSpeed,
         this.cloudDirection,
         this.cloudDistance,
         this.cloudTheme,
         this.cloudLighting,
         this.cloudSilver,
         this.cloudQuality,
         this.cloudResolution
      )) {
         setting.setVisible(this.stormClouds::getValue);
      }

      this.cloudColor.setVisible(() -> this.stormClouds.getValue() && !this.cloudTheme.getValue());
      this.cloudShadow.setVisible(() -> this.stormClouds.getValue() && !this.cloudTheme.getValue());
      this.windGrassStrength.setVisible(this.vegetationWind::getValue);
      this.windLeavesStrength.setVisible(this.vegetationWind::getValue);
      this.windSpeed.setVisible(this.vegetationWind::getValue);
      this.windGusts.setVisible(this.vegetationWind::getValue);
      this.worldTint.setVisible(this.customLight::getValue);
      this.worldBrightness.setVisible(this.worldBrightnessEnabled::getValue);
      this.worldSaturation.setVisible(this.worldSaturationEnabled::getValue);
      this.fogVariant.setVisible(this.useFog::getValue);
      this.atmosphereFogOnly.setVisible(this::atmosphericFogControls);
      this.atmosphereStyle.setVisible(() -> this.optimizedFogControls());
      this.atmosphereDensity.setVisible(() -> this.optimizedFogControls());
      this.atmosphereHeight.setVisible(() -> this.optimizedFogControls());
      this.atmosphereRays.setVisible(() -> this.optimizedFogControls() && !this.atmosphereFogOnly.getValue());
      this.atmosphereRayBrightness.setVisible(() -> this.optimizedFogControls() && !this.atmosphereFogOnly.getValue() && this.atmosphereRays.getValue());
      this.atmosphereRayShadows.setVisible(() -> this.optimizedFogControls() && !this.atmosphereFogOnly.getValue() && this.atmosphereRays.getValue());
      this.atmosphereMoonMist.setVisible(() -> this.optimizedFogControls());
      this.atmosphereSoftness.setVisible(() -> this.optimizedFogControls());
      this.atmosphereThemeColors.setVisible(() -> this.optimizedFogControls());
      this.atmosphereCoolColor.setVisible(() -> this.optimizedFogControls() && !this.atmosphereThemeColors.getValue());
      this.atmosphereWarmColor.setVisible(() -> this.optimizedFogControls() && !this.atmosphereThemeColors.getValue());
      this.atmospherePalette.setVisible(() -> this.powerfulFogControls());
      this.atmosphereSaturation.setVisible(() -> this.powerfulFogControls());
      this.atmosphereUpperFog.setVisible(() -> this.powerfulFogControls());
      this.atmospherePowerfulRays.setVisible(() -> this.powerfulFogControls() && !this.atmosphereFogOnly.getValue());
      this.atmospherePowerfulSoftness.setVisible(() -> this.powerfulFogControls() && !this.atmosphereFogOnly.getValue());
      this.atmosphereDawnColor.setVisible(() -> this.powerfulFogControls() && this.atmospherePalette.is("Рассвет"));
      this.fogTheme.setVisible(() -> this.useFog.getValue() && this.fogVariant.is("Классический"));
      this.fogColor.setVisible(() -> this.useFog.getValue() && this.fogVariant.is("Классический") && !this.fogTheme.getValue());
      this.fogStart.setVisible(() -> this.useFog.getValue() && this.fogVariant.is("Классический"));
      this.fogEnd.setVisible(() -> this.useFog.getValue() && this.fogVariant.is("Классический"));
      this.hideClouds.setVisible(() -> !this.stormClouds.getValue());
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof TickEvent) {
         if (this.effectsLevel != mc.level) {
            this.effectsLevel = mc.level;
            WetWorldRenderer.reset();
            WetProRenderer.reset();
            StormCloudsRenderer.reset();
            BlizzardRenderer.reset();
            this.resetAtmosphere();
            WetSurfaceRenderer.reset();
         }

         this.animatedTime = Mth.lerp(0.05F, this.animatedTime, this.targetTime());
         this.updateWindMeshes();
      }
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.lastWindState = this.windState();
      WetWorldRenderer.reset();
      WetProRenderer.reset();
      StormCloudsRenderer.reset();
      BlizzardRenderer.reset();
      this.resetAtmosphere();
      WetSurfaceRenderer.reset();
      this.rebuildChunks();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      SkyRenderer.reset();
      WetWorldRenderer.reset();
      WetProRenderer.reset();
      StormCloudsRenderer.reset();
      BlizzardRenderer.reset();
      this.resetAtmosphere();
      WetSurfaceRenderer.reset();
      this.effectsLevel = null;
      this.windChangedAt = 0L;
      this.rebuildChunks();
   }

   public void updateWindMeshes() {
      int state = this.windState();
      if (state != this.lastWindState) {
         this.lastWindState = state;
         this.windChangedAt = System.currentTimeMillis();
      }

      if (this.windChangedAt != 0L && System.currentTimeMillis() - this.windChangedAt >= 180L) {
         this.windChangedAt = 0L;
         this.rebuildChunks();
      }
   }

   public int windState() {
      int state = this.vegetationWind.getValue() ? 1 : 0;
      state = state * 31 + Math.round(this.windGrassStrength.getValue());
      state = state * 31 + Math.round(this.windLeavesStrength.getValue());
      state = state * 31 + Math.round(this.windSpeed.getValue());
      return state * 31 + (this.windGusts.getValue() ? 1 : 0);
   }

   public void rebuildChunks() {
      if (mc.level != null && mc.levelRenderer != null) {
         mc.levelExtractor.allChanged();
      }
   }

   public float targetTime() {
      String text = this.timeMode.getValue();
      byte data = -1;
      switch (text.hashCode()) {
         case -1576218896:
            if (text.equals("Midnight")) {
               boolean flag = true;
               return 18000.0F;
            }
            break;
         case 68476:
            if (text.equals("Day")) {
               boolean localFlag = false;
               return 1000.0F;
            }
            break;
         case 75265016:
            if (text.equals("Night")) {
               data = 2;
               return 12800.0F;
            }
            break;
         case 2029746065:
            if (text.equals("Custom")) {
               data = 3;
            }
      }

      switch (data) {
         case 0:
            return 1000.0F;
         case 1:
            return 18000.0F;
         case 2:
            return 12800.0F;
         case 3:
            return this.customTime.getValue();
         default:
            return this.animatedTime;
      }
   }

   public static boolean active() {
      return instance != null && instance.isEnabled();
   }

   public static boolean windActive() {
      return active() && instance.vegetationWind.getValue() && (instance.windGrassStrength.getValue() > 0.0F || instance.windLeavesStrength.getValue() > 0.0F);
   }

   public static float windGrassStrength() {
      return instance == null ? 0.0F : instance.windGrassStrength.getValue() / 100.0F;
   }

   public static float windLeavesStrength() {
      return instance == null ? 0.0F : instance.windLeavesStrength.getValue() / 100.0F;
   }

   public static float windSpeed() {
      return instance == null ? 0.0F : instance.windSpeed.getValue() / 100.0F;
   }

   public static boolean windGusts() {
      return instance != null && instance.windGusts.getValue();
   }

   public static void applyWetWorld(Matrix4fc modelView, Matrix4f projection) {
      if (!wetWorldActive()) {
         WetWorldRenderer.clear();
         WetProRenderer.clear();
         WetSurfaceRenderer.clear();
      } else {
         if (instance.wetMode.is("1 · Классика")) {
            WetProRenderer.clear();
            WetSurfaceRenderer.clear();
            if (instance.wetAmount.getValue() > 0.001F) {
               WetWorldRenderer.apply(
                  modelView,
                  projection,
                  instance.wetReflection.getValue() / 100.0F,
                  instance.wetAmount.getValue() / 100.0F,
                  instance.wetQuality.getValue().equals("Ультра") ? "Высокое" : instance.wetQuality.getValue()
               );
            } else {
               WetWorldRenderer.clear();
            }
         } else if (instance.wetMode.is("2 · Rain")) {
            WetWorldRenderer.clear();
            WetProRenderer.clear();
            RainWetParams p = instance.rainWetParams;
            p.wetness = instance.wetAmount.getValue() / 50.0F;
            p.reflectionStrength = instance.wetReflection.getValue() / 50.0F;
            p.puddleCoverage = instance.puddleCoverage.getValue() / 100.0F;
            p.maxDistance = instance.wetDistance.getValue();
            p.ripples = instance.wetRipples.getValue();
            p.rippleStrength = instance.wetRippleStrength.getValue() / 50.0F;
            p.reflectionSteps = qualitySteps(instance.wetQuality.getValue(), 6, 10, 16, 16);
            WetSurfaceRenderer.apply(modelView, projection, p);
         } else {
            WetWorldRenderer.clear();
            WetSurfaceRenderer.clear();
            WetProRenderer.apply(modelView, projection, instance.resolveWetPro());
         }
      }
   }

   public static boolean wetWorldActive() {
      return active() && instance.wetWorld.getValue();
   }

   public static void applyBlizzard(Matrix4fc view, Matrix4f projection) {
      if (active() && instance.weatherMode.is("Пурга")) {
         BlizzardParams p = instance.blizzardParams;
         p.intensity = instance.blizzardIntensity.getValue();
         p.distance = instance.blizzardDistance.getValue();
         p.start = instance.blizzardStart.getValue();
         p.fade = instance.blizzardFade.getValue();
         p.wind = instance.blizzardWind.getValue();
         p.direction = instance.blizzardDirection.getValue();
         p.adaptive = instance.blizzardAdaptiveDirection.getValue();
         p.gusts = instance.blizzardGusts.getValue();
         p.mist = instance.blizzardMist.getValue();
         p.color = instance.blizzardTheme.getValue() ? ThemeManager.primary() : instance.blizzardColor.getValue();
         BlizzardRenderer.apply(view, projection, p);
      } else {
         BlizzardRenderer.clear();
      }
   }

   public boolean advancedWetControls() {
      return this.wetWorld.getValue() && !this.wetMode.is("1 · Классика");
   }

   public boolean proWetControls() {
      return this.wetWorld.getValue() && this.wetMode.is("3 · Лужи Pro");
   }

   public ProParams resolveWetPro() {
      ProParams p = this.proParams;
      p.wetness = this.wetAmount.getValue() / 100.0F;
      p.reflection = this.wetReflection.getValue() / 100.0F;
      p.distance = this.wetDistance.getValue();
      p.coverage = this.puddleCoverage.getValue() / 100.0F;
      p.size = this.puddleSize.getValue();
      p.softness = this.puddleSoftness.getValue() / 100.0F;
      p.film = this.wetFilm.getValue() / 100.0F;
      p.roughness = this.wetRoughness.getValue() / 100.0F;
      p.ripple = this.wetRipples.getValue() ? this.wetRippleStrength.getValue() / 100.0F : 0.0F;
      p.rippleSpeed = this.wetRippleSpeed.getValue() / 100.0F;
      p.wind = this.wetWind.getValue() / 100.0F;
      p.tint = this.puddleTint.getValue();
      p.tintStrength = this.puddleTintStrength.getValue() / 100.0F;
      p.style = this.puddleStyle.is("Разливы") ? 1 : (this.puddleStyle.is("После ливня") ? 2 : 0);
      p.steps = qualitySteps(this.wetQuality.getValue(), 10, 18, 28, 40);
      p.resolution = this.wetResolution.getValue();
      p.targetFps = this.targetFps.getValue();
      return p;
   }

   public static int qualitySteps(String quality, int low, int balanced, int high, int ultra) {
      String text = quality;
      byte data = -1;
      switch (text.hashCode()) {
         case -496292517:
            if (text.equals("Высокое")) {
               boolean flag = true;
               return high;
            }
            break;
         case 1112346645:
            if (text.equals("Низкое")) {
               boolean localFlag = false;
               return low;
            }
            break;
         case 1287525470:
            if (text.equals("Ультра")) {
               data = 2;
            }
      }

      switch (data) {
         case 0:
            return low;
         case 1:
            return high;
         case 2:
            return ultra;
         default:
            return balanced;
      }
   }

   public static void renderClouds(Matrix4fc view, Matrix4f projection) {
       if (active() && instance.stormClouds.getValue() && mc.level != null && mc.level.dimensionType().hasSkyLight()) {
         CloudParams p = instance.cloudParams;
         p.style = instance.cloudStyle.is("Кучевые") ? 0 : (instance.cloudStyle.is("Слоистые") ? 2 : (instance.cloudStyle.is("Мамматус") ? 3 : 1));
         p.coverage = instance.cloudCoverage.getValue() / 100.0F;
         p.density = instance.cloudDensity.getValue() / 100.0F;
         p.height = instance.cloudHeight.getValue();
         p.thickness = instance.cloudThickness.getValue();
         p.scale = instance.cloudScale.getValue();
         p.speed = instance.cloudSpeed.getValue();
         p.direction = instance.cloudDirection.getValue();
         p.distance = instance.cloudDistance.getValue();
         p.light = instance.cloudTheme.getValue() ? ThemeManager.primary() : instance.cloudColor.getValue();
         p.shadow = instance.cloudTheme.getValue() ? ThemeManager.secondary() : instance.cloudShadow.getValue();
         p.lighting = instance.cloudLighting.getValue() / 100.0F;
         p.silver = instance.cloudSilver.getValue() / 100.0F;
         p.steps = qualitySteps(instance.cloudQuality.getValue(), 16, 28, 40, 56);
         p.resolution = instance.cloudResolution.getValue();
         p.targetFps = instance.targetFps.getValue();
         StormCloudsRenderer.apply(view, projection, p);
      } else {
         StormCloudsRenderer.clear();
      }
   }

   public static String patchSodiumWindShader(String path, String source) {
      if (source == null || path == null || !path.contains("block_layer") || !path.endsWith(".vsh")) {
         return null;
      }

      if (source.contains("_templarWindTagged")) {
         return source;
      }

      String anchor = "gl_Position = u_ProjectionMatrix";
      int at = source.indexOf(anchor);
      if (at < 0) {
         return null;
      }

      String wave = "\n    bool _templarWindTagged = false;\n    int _templarWindTag = int(round(_vert_color.a * 255.0));\n    if (_templarWindTag >= 128 && _templarWindTag <= 253) {\n        float _templarStrength = _templarWindTag < 192\n            ? float(_templarWindTag - 128) / 62.0\n            : float(_templarWindTag - 192) / 61.0;\n        vec3 _templarP = mod(position, 50.2654824574);\n        float _templarT = float(u_CurrentTime) * 0.17;\n        float _templarMag = sin(_templarT * 0.0027 + _templarP.x + _templarP.y) * 0.04 + 0.04;\n        float _templarD0 = sin(_templarT * 0.0127);\n        float _templarD1 = sin(_templarT * 0.0089);\n        float _templarD2 = sin(_templarT * 0.0114);\n        vec3 _templarWave;\n        _templarWave.x = _templarMag * sin(_templarT * 0.0224 + _templarD1 + _templarD2 + _templarP.x - _templarP.z + _templarP.y);\n        _templarWave.y = _templarMag * sin(_templarT * 0.0015 + _templarD2 + _templarD0 + _templarP.x);\n        _templarWave.z = _templarMag * sin(_templarT * 0.0063 + _templarD0 + _templarD1 - _templarP.x + _templarP.z + _templarP.y);\n        if (_templarWindTag < 192) {\n            _templarWave = vec3(_templarWave.x * 3.0, 0.0, _templarWave.z * 8.0 + _templarWave.y * 4.0) * 0.1;\n        } else {\n            _templarWave *= vec3(0.4, 0.3, 0.8);\n        }\n        position += _templarWave * _templarStrength;\n        _templarWindTagged = true;\n    }\n    ";
      String patched = source.substring(0, at) + wave + source.substring(at);
      String color = "v_Color = _vert_color * texture(u_LightTex, _vert_tex_light_coord);";
      String replacement = "v_Color = vec4(_vert_color.rgb, _templarWindTagged ? 1.0 : _vert_color.a) * texture(u_LightTex, _vert_tex_light_coord);";
      return patched.replace(color, replacement);
   }

   public static boolean skyShaderActive() {
      return active() && instance.customSky.getValue();
   }

   public static boolean skyEnvironmentActive() {
       return skyShaderActive() && mc.level != null && mc.level.dimensionType().hasSkyLight();
   }

   public static int skyEnvironmentColor() {
      return SkyRenderer.reflectionTint(instance.skyModeIndex(), instance.skySpeed.getValue(), instance.themeColors.getValue());
   }

   public static int reflectionSkyColor(int vanilla) {
       return skyShaderActive()
         ? SkyRenderer.reflectionTint(instance.skyModeIndex(), instance.skySpeed.getValue(), instance.themeColors.getValue())
         : vanilla;
   }

   public static void renderSkyShader() {
      SkyRenderer.render(instance.skyModeIndex(), instance.skyScale.getValue(), instance.skySpeed.getValue(), instance.themeColors.getValue());
   }

   public int skyModeIndex() {
      String text = this.skyMode.getValue();
      byte data = -1;
      switch (text.hashCode()) {
         case -2073142414:
            if (text.equals("Caustic")) {
               data = 12;
               return 13;
            }
            break;
         case -2018699940:
            if (text.equals("Liquid")) {
               boolean flag = false;
               return 1;
            }
            break;
         case -1990060279:
            if (text.equals("Mirage")) {
               data = 23;
            }
            break;
         case -1965582497:
            if (text.equals("Nebula")) {
               data = 13;
               return 14;
            }
            break;
         case -1825862521:
            if (text.equals("Sakura")) {
               data = 15;
               return 16;
            }
            break;
         case -1807305034:
            if (text.equals("Sunset")) {
               data = 17;
               return 18;
            }
            break;
         case -1674868697:
            if (text.equals("Meteors")) {
               data = 2;
               return 3;
            }
            break;
         case -1315838013:
            if (text.equals("Dreamscape")) {
               data = 18;
               return 19;
            }
            break;
         case -842721352:
            if (text.equals("Celestial")) {
               data = 16;
               return 17;
            }
            break;
         case -249489881:
            if (text.equals("Eclipse")) {
               data = 8;
               return 9;
            }
            break;
         case 2241628:
            if (text.equals("Halo")) {
               data = 6;
               return 7;
            }
            break;
         case 2547045:
            if (text.equals("Rift")) {
               data = 7;
               return 8;
            }
            break;
         case 2662450:
            if (text.equals("Veil")) {
               data = 5;
               return 6;
            }
            break;
         case 2672052:
            if (text.equals("Void")) {
               boolean localFlag = true;
               return 2;
            }
            break;
         case 30590468:
            if (text.equals("Emerald")) {
               data = 19;
               return 20;
            }
            break;
         case 64280035:
            if (text.equals("Bloom")) {
               data = 4;
               return 5;
            }
            break;
         case 68152996:
            if (text.equals("Frost")) {
               data = 22;
               return 23;
            }
            break;
         case 76987430:
            if (text.equals("Pearl")) {
               data = 11;
               return 12;
            }
            break;
         case 80065953:
            if (text.equals("Solar")) {
               data = 3;
               return 4;
            }
            break;
         case 80204865:
            if (text.equals("Stars")) {
               data = 9;
               return 10;
            }
            break;
         case 80218313:
            if (text.equals("Storm")) {
               data = 14;
               return 15;
            }
            break;
         case 1714967216:
            if (text.equals("Twilight")) {
               data = 21;
               return 22;
            }
            break;
         case 1957729381:
            if (text.equals("Aether")) {
               data = 10;
               return 11;
            }
            break;
         case 2125565744:
            if (text.equals("Galaxy")) {
               data = 20;
               return 21;
            }
      }

      switch (data) {
         case 0:
            return 1;
         case 1:
            return 2;
         case 2:
            return 3;
         case 3:
            return 4;
         case 4:
            return 5;
         case 5:
            return 6;
         case 6:
            return 7;
         case 7:
            return 8;
         case 8:
            return 9;
         case 9:
            return 10;
         case 10:
            return 11;
         case 11:
            return 12;
         case 12:
            return 13;
         case 13:
            return 14;
         case 14:
            return 15;
         case 15:
            return 16;
         case 16:
            return 17;
         case 17:
            return 18;
         case 18:
            return 19;
         case 19:
            return 20;
         case 20:
            return 21;
         case 21:
            return 22;
         case 22:
            return 23;
         case 23:
            return 24;
         default:
            return 0;
      }
   }

   public static long clockTime(long original) {
      return active() && !instance.timeMode.getValue().equals("Off") ? (long)instance.animatedTime : original;
   }

   public static float rainLevel() {
      if (!active()) {
         return -1.0F;
      }

      String text = instance.weatherMode.getValue();
      byte data = -1;
      switch (text.hashCode()) {
         case 2539444:
            if (text.equals("Rain")) {
               data = 2;
               return 1.0F;
            }
            break;
         case 65193517:
            if (text.equals("Clear")) {
               boolean flag = false;
               return 0.0F;
            }
            break;
         case 329757892:
            if (text.equals("Thunder")) {
               data = 3;
            }
            break;
         case 1007896601:
            if (text.equals("Пурга")) {
               boolean localFlag = true;
               return 0.0F;
            }
      }

      switch (data) {
         case 0:
         case 1:
            return 0.0F;
         case 2:
         case 3:
            return 1.0F;
         default:
            return -1.0F;
      }
   }

   public static float thunderLevel() {
      if (!active()) {
         return -1.0F;
      }

      String text = instance.weatherMode.getValue();
      byte data = -1;
      switch (text.hashCode()) {
         case 2539444:
            if (text.equals("Rain")) {
               boolean flag = true;
               return 0.0F;
            }
            break;
         case 65193517:
            if (text.equals("Clear")) {
               boolean localFlag = false;
               return 0.0F;
            }
            break;
         case 329757892:
            if (text.equals("Thunder")) {
               data = 3;
            }
            break;
         case 1007896601:
            if (text.equals("Пурга")) {
               data = 2;
               return 0.0F;
            }
      }

      switch (data) {
         case 0:
         case 1:
         case 2:
            return 0.0F;
         case 3:
            return 1.0F;
         default:
            return -1.0F;
      }
   }

   public static boolean customLight() {
      return active() && instance.customLight.getValue();
   }

   public static int lightTintRgb() {
      return instance.worldTint.getValue();
   }

   public static boolean worldBrightnessActive() {
      return active() && instance.worldBrightnessEnabled.getValue();
   }

   public static float worldBrightness() {
      return instance == null ? 1.0F : instance.worldBrightness.getValue();
   }

   public static boolean worldSaturationActive() {
      return active() && instance.worldSaturationEnabled.getValue();
   }

   public static float worldSaturation() {
      return instance == null ? 1.0F : instance.worldSaturation.getValue();
   }

   public static boolean hideClouds() {
      return active() && (instance.hideClouds.getValue() || instance.stormClouds.getValue());
   }

   public static boolean customFog() {
      return active() && instance.useFog.getValue() && instance.fogVariant.is("Классический");
   }

   public boolean atmosphericFogControls() {
      return this.optimizedFogControls() || this.powerfulFogControls();
   }

   public boolean optimizedFogControls() {
      return this.useFog.getValue() && this.fogVariant.is("Optimized");
   }

   public boolean powerfulFogControls() {
      return this.useFog.getValue() && this.fogVariant.is("Powerful");
   }

   public static boolean atmosphericFogActive() {
      return active() && instance.atmosphericFogControls() && !FogAtmosphereRenderer.failed();
   }

   public void resetAtmosphere() {
      FogAtmosphereRenderer.reset();
      this.fogGroundLevel = null;
      this.fogGroundY = Float.NaN;
      this.fogClock.reset();
   }

   public float fogGroundHeight(Vec3 camera) {
      int x = Mth.floor(mc.player.getX());
      int z = Mth.floor(mc.player.getZ());
      float fallback = (float)mc.player.getY() - Math.max(8.0F, this.atmosphereHeight.getValue() * 0.85F);
      if (mc.player.onGround()) {
         this.fogGroundY = (float)mc.player.getY();
      } else if (this.fogGroundLevel != mc.level || Math.abs(x - this.fogGroundX) > 8 || Math.abs(z - this.fogGroundZ) > 8 || !Float.isFinite(this.fogGroundY)) {
         this.fogGroundY = Float.NEGATIVE_INFINITY;

         for (int dx = -4; dx <= 4; dx += 4) {
            for (int dz = -4; dz <= 4; dz += 4) {
               float height = mc.level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz);
               if (height <= camera.y + 4.0) {
                  this.fogGroundY = Math.max(this.fogGroundY, height);
               }
            }
         }

         if (!Float.isFinite(this.fogGroundY)) {
            this.fogGroundY = fallback;
         }

         this.fogGroundX = x;
         this.fogGroundZ = z;
      }

      if (this.fogGroundLevel != mc.level || mc.player.onGround()) {
         this.fogGroundX = x;
         this.fogGroundZ = z;
      }

      this.fogGroundLevel = mc.level;
      return mc.player.onGround() ? this.fogGroundY : Math.max(this.fogGroundY, fallback);
   }

   public static void applyAtmosphere(Matrix4fc modelView, Matrix4f projection) {
      CustomWorld self = instance;
      Minecraft mc = Minecraft.getInstance();
      if (atmosphericFogActive() && mc.level != null && mc.player != null && mc.gameRenderer.mainCamera().getFluidInCamera() == FogType.NONE) {
         self.fogInverseProjection.set(projection).invert();
         Vec3 camera = mc.gameRenderer.mainCamera().position();
         self.fogInverseView.set(modelView).invert().m30((float)camera.x).m31((float)camera.y).m32((float)camera.z);
         float sunAngle = (Float)mc.level.environmentAttributes().getValue(EnvironmentAttributes.SUN_ANGLE, camera) * (float) (Math.PI / 180.0);
         float sx = -((float)Math.sin(sunAngle));
         float sy = (float)Math.cos(sunAngle);
         float sunlight = (float)Mth.smoothstep(Math.clamp((sy + 0.08F) / 0.28F, 0.0F, 1.0F));
         float moonlight = self.atmosphereMoonMist.getValue() ? (float)Mth.smoothstep(Math.clamp((-sy + 0.08F) / 0.28F, 0.0F, 1.0F)) * 0.75F : 0.0F;
         boolean day = sunlight >= moonlight;
         float time = self.fogClock.advance(System.nanoTime(), mc.isPaused());
         float renderDistance = mc.options.getEffectiveRenderDistance() * 16.0F;
         if (self.fogVariant.is("Optimized")) {
            int cold = self.atmosphereThemeColors.getValue() ? ThemeManager.primary() : self.atmosphereCoolColor.getValue();
            int warm = self.atmosphereThemeColors.getValue() ? ThemeManager.secondary() : self.atmosphereWarmColor.getValue();
            FogAtmosphereRenderer.renderOptimized(
               self.fogInverseProjection,
               self.fogInverseView,
               (float)camera.x,
               (float)camera.y,
               (float)camera.z,
               self.fogGroundHeight(camera),
               day ? sx : -sx,
               day ? sy : -sy,
               day ? sunlight : moonlight,
               !self.atmosphereFogOnly.getValue() && self.atmosphereRays.getValue() ? self.atmosphereRayBrightness.getValue() : 0.0F,
               self.atmosphereRayShadows.getValue(),
               self.atmosphereStyle.is("Ночная дымка") ? 1.0F : 0.0F,
               day ? 1.0F : 0.0F,
               moonlight,
               self.atmosphereDensity.getValue(),
               self.atmosphereHeight.getValue(),
               self.atmosphereSoftness.getValue(),
               time,
               renderDistance,
               cold,
               warm
            );
         } else {
            int atmospherePalette = self.atmospherePalette.is("Цвет клиента") ? 2 : (self.atmospherePalette.is("Сумерки") ? 1 : 0);
            float elevation = atmospherePalette == 1 ? -0.045F : (atmospherePalette == 2 ? 0.13F : 0.11F);
            float lightX = Math.copySign((float)Math.cos(elevation), sx);
            float lightY = (float)Math.sin(elevation);
            FogAtmosphereRenderer.renderPowerful(
               self.fogInverseProjection,
               self.fogInverseView,
               (float)camera.x,
               (float)camera.y,
               (float)camera.z,
               lightX,
               lightY,
               self.atmosphereSaturation.getValue(),
               self.atmosphereUpperFog.getValue() - 18.0F,
               self.atmosphereUpperFog.getValue(),
               renderDistance,
               time,
               self.atmospherePowerfulRays.getValue(),
               self.atmospherePowerfulSoftness.getValue(),
               atmospherePalette,
               atmospherePalette == 2 ? ThemeManager.primary() : self.atmosphereDawnColor.getValue(),
               self.atmosphereFogOnly.getValue()
            );
         }
      } else {
         FogAtmosphereRenderer.clear();
         if (self != null) {
            self.fogClock.suspend();
         }
      }
   }

   public static void applyFog(FogData data) {
      int argb = instance.fogTheme.getValue() ? ThemeManager.primary() : instance.fogColor.getValue();
      data.color.set((argb >> 16 & 0xFF) / 255.0F, (argb >> 8 & 0xFF) / 255.0F, (argb & 0xFF) / 255.0F, 1.0F);
      float start = Math.min(instance.fogStart.getValue(), instance.fogEnd.getValue() - 4.0F);
      float end = instance.fogEnd.getValue();
      data.environmentalStart = start;
      data.environmentalEnd = end;
      data.renderDistanceStart = start;
      data.renderDistanceEnd = end;
   }

   @Generated
   public static CustomWorld getInstance() {
      return instance;
   }
}
