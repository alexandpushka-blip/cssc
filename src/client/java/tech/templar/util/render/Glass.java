package tech.templar.util.render;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.setting.Glow;
import tech.templar.base.setting.Setting;
import tech.templar.base.setting.Size;
import tech.templar.ui.Theme;
import tech.templar.render.BlurSettings;
import tech.templar.render.CustomColor;
import tech.templar.ui.ThemeManager;
import tech.templar.world.TargetUtil;

import com.mojang.blaze3d.pipeline.TextureTarget;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

public final class Glass {
   public final BooleanSupplier active;
   public List<Setting<?>> settings;
   public static Glass instance;
   public final Glow enableBlur = new Glow("Стекло · Блюр").defaultValue(true);
   public final Size blurRadius = new Size("Стекло · Сила размытия").defaultValue(2.5F).mmi(1.0F, 5.0F, 0.1F);
   public final Size blurIterations = new Size("Стекло · Качество").defaultValue(3.0F).mmi(1.0F, 8.0F, 1.0F);
   public final Size saturation = new Size("Стекло · Насыщенность").defaultValue(1.0F).mmi(0.0F, 2.0F, 0.1F);
   public final Size tintIntensity = new Size("Стекло · Сила оттенка").defaultValue(0.2F).mmi(0.0F, 1.0F, 0.01F);
   public final Size edgeSoftness = new Size("Стекло · Сглаживание краёв").defaultValue(0.0F).mmi(0.0F, 28.0F, 1.0F);
   public final ColorMode colorMode = new ColorMode("Стекло · Цвет").values("Theme", "Custom").defaultValue("Theme");
   public final CustomColor tintColor = new CustomColor("Стекло · Свой цвет").defaultValue(-16711681);
   public final Glow enableIce = new Glow("Стекло · Искажение").defaultValue(false);
   public final Size iceIntensity = new Size("Стекло · Сила искажения").defaultValue(1.0F).mmi(0.0F, 2.0F, 0.05F);
   public final Size refractReach = new Size("Стекло · Ширина искажения").defaultValue(25.0F).mmi(0.0F, 80.0F, 1.0F);
   public final Glow enableFire = new Glow("Стекло · Огонь").defaultValue(false);
   public final Size fireIntensity = new Size("Стекло · Сила огня").defaultValue(1.18F).mmi(0.2F, 2.0F, 0.02F);
   public final Size fireRadius = new Size("Стекло · Размер пламени").defaultValue(15.0F).mmi(4.0F, 40.0F, 1.0F);
   public final Size fireSpeed = new Size("Стекло · Скорость огня").defaultValue(1.1F).mmi(0.2F, 3.0F, 0.05F);
   public final Size fireHeight = new Size("Стекло · Высота дыма").defaultValue(28.0F).mmi(5.0F, 56.0F, 1.0F);
   public final Size fireTrail = new Size("Стекло · Сила дыма").defaultValue(1.16F).mmi(0.0F, 2.0F, 0.02F);
   public final ColorMode fireColorMode = new ColorMode("Стекло · Цвет огня").values("Предмет", "Тема", "Свой").defaultValue("Предмет");
   public final CustomColor fireCustomColor = new CustomColor("Стекло · Свой цвет огня").defaultValue(-32730);
   public final Glow fireBurnThrough = new Glow("Стекло · Прожиг").defaultValue(false);
   public final Glow enableEdgeGlow = new Glow("Стекло · Свечение краёв").defaultValue(true);
   public final Size edgeGlowIntensity = new Size("Стекло · Сила свечения").defaultValue(0.2F).mmi(0.0F, 1.0F, 0.01F);
   public final ColorMode edgeGlowColorMode = new ColorMode("Стекло · Цвет свечения").values("Theme", "Custom").defaultValue("Theme");
   public final CustomColor edgeGlowCustom = new CustomColor("Стекло · Свой цвет свечения").defaultValue(-16711681);
   public final Glow shimmer = new Glow("Стекло · Шиммер").defaultValue(true);
   public final Size shimmerWidth = new Size("Стекло · Ширина шиммера").defaultValue(0.04F).mmi(0.01F, 0.15F, 0.01F);
   public final Size shimmerPeriod = new Size("Стекло · Период шиммера").defaultValue(5.0F).mmi(1.0F, 15.0F, 0.5F);
   public final BlurSettings params = new BlurSettings();

   public Glass(BooleanSupplier active) {
      this.active = active;
      instance = this;
      this.blurRadius.setVisible(this.enableBlur::getValue);
      this.blurIterations.setVisible(this.enableBlur::getValue);
      this.saturation.setVisible(this.enableBlur::getValue);
      this.tintIntensity.setVisible(this.enableBlur::getValue);
      this.edgeSoftness.setVisible(this.enableBlur::getValue);
      this.tintColor.setVisible(() -> this.colorMode.is("Custom"));
      this.iceIntensity.setVisible(this.enableIce::getValue);
      this.refractReach.setVisible(this.enableIce::getValue);
      this.fireIntensity.setVisible(this.enableFire::getValue);
      this.fireRadius.setVisible(this.enableFire::getValue);
      this.fireSpeed.setVisible(this.enableFire::getValue);
      this.fireHeight.setVisible(this.enableFire::getValue);
      this.fireTrail.setVisible(this.enableFire::getValue);
      this.fireColorMode.setVisible(this.enableFire::getValue);
      this.fireCustomColor.setVisible(() -> this.enableFire.getValue() && this.fireColorMode.is("Свой"));
      this.fireBurnThrough.setVisible(this.enableFire::getValue);
      this.edgeGlowIntensity.setVisible(this.enableEdgeGlow::getValue);
      this.edgeGlowColorMode.setVisible(this.enableEdgeGlow::getValue);
      this.edgeGlowCustom.setVisible(() -> this.enableEdgeGlow.getValue() && this.edgeGlowColorMode.is("Custom"));
      this.shimmer.setVisible(this.enableEdgeGlow::getValue);
      this.shimmerWidth.setVisible(() -> this.enableEdgeGlow.getValue() && this.shimmer.getValue());
      this.shimmerPeriod.setVisible(() -> this.enableEdgeGlow.getValue() && this.shimmer.getValue());
   }

   public static boolean isActive() {
      return instance != null && instance.active.getAsBoolean();
   }

   public static void captureBeforeHands() {
      if (isActive()) {
         instance.applyParams();
         CaptureBeforeUtil.captureBefore();
      }
   }

   public static void compositeAfterHands() {
      if (isActive()) {
         instance.applyParams();
         TextureTarget hands = TargetUtil.target();
         if (hands != null) {
            CaptureBeforeUtil.renderAfter(instance.params, hands.getColorTextureView());
         }
      }
   }

   public void applyParams() {
      this.params.blurEnabled = this.enableBlur.getValue();
      this.params.blurRadius = this.blurRadius.getValue();
      this.params.blurIterations = Math.round(this.blurIterations.getValue());
      this.params.saturation = this.saturation.getValue();
      this.params.tintIntensity = this.tintIntensity.getValue();
      this.params.edgeSoftness = this.edgeSoftness.getValue();
      this.params.tintColor = this.colorMode.is("Custom") ? this.tintColor.getValue() : ThemeManager.primary();
      this.params.iceEnabled = this.enableIce.getValue();
      this.params.iceIntensity = this.iceIntensity.getValue();
      this.params.frostScale = this.refractReach.getValue();
      this.params.crackIntensity = this.enableIce.getValue() ? 0.4F : 0.0F;
      this.params.smokeAmount = this.enableIce.getValue() ? 0.3F : 0.0F;
      this.params.fireEnabled = this.enableFire.getValue();
      this.params.fireIntensity = this.fireIntensity.getValue();
      this.params.fireRadius = this.fireRadius.getValue();
      this.params.fireSpeed = this.fireSpeed.getValue();
      this.params.fireHeight = this.fireHeight.getValue();
      this.params.fireTrail = this.fireTrail.getValue();
      this.params.fireBurnThrough = this.fireBurnThrough.getValue();
      this.params.fireDecay = 0.94F;
      if (this.fireColorMode.is("Свой")) {
         this.params.fireColor = this.fireCustomColor.getValue();
         this.params.fireColorMix = 1.0F;
      } else if (this.fireColorMode.is("Тема")) {
         this.params.fireColor = ThemeManager.primary();
         this.params.fireColorMix = 1.0F;
      } else {
         this.params.fireColor = -32730;
         this.params.fireColorMix = 0.0F;
      }

      this.params.outlineEnabled = this.enableEdgeGlow.getValue();
      this.params.outlineStrength = this.edgeGlowIntensity.getValue();
      this.params.outlineColor = this.edgeGlowColorMode.is("Custom") ? this.edgeGlowCustom.getValue() : ThemeManager.primary();
      this.params.shimmer = this.shimmer.getValue();
      this.params.shimmerWidth = this.shimmerWidth.getValue();
      this.params.shimmerPeriod = this.shimmerPeriod.getValue();
   }

   public List<Setting<?>> getSettings() {
      if (this.settings != null) {
         return this.settings;
      }

      this.settings = new ArrayList<>();

      for (java.lang.reflect.Field field : this.getClass().getDeclaredFields()) {
         try {
            if (field.get(this) instanceof Setting<?> setting) {
               this.settings.add(setting);
            }
         } catch (IllegalAccessException failure) {
            throw new IllegalStateException(failure);
         }
      }

      return this.settings;
   }
}
