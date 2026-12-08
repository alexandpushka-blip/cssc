package tech.templar.features.module.visuals;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import org.joml.Vector4f;
import tech.templar.base.event.Event;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.setting.Glow;
import tech.templar.base.setting.Size;
import tech.templar.render.CustomColor;
import tech.templar.render.hands.HandsRenderPipeline;
import tech.templar.ui.ThemeManager;

import java.util.function.BooleanSupplier;

@ModuleInfo(name = "Hands", desc = "Визуальные эффекты рук от первого лица", category = Category.Visuals)
public class Hands extends Module {
   private static final String FILL = "Заливка";
   private static final String SHADER = "Шейдер";
   private static final String MIRROR = "Зеркало";
   private static final String SHADER_MIRROR = "Шейдер + Зеркало";
   private static final String NOTHING = "Nothing";
   private static final String NORMAL = "Обычный";
   private static final String ENERGY = "Энергия";
   private static final String RIBBONS = "Ленты";
   public static volatile boolean HANDS_CAPTURING;
   public static RenderTarget HANDS_CAPTURE_TARGET;
   private final HandsMode modeChoice;
   private final HandsToggle autoThemeColorToggle;
   private final HandsToggle autoItemColorToggle;
   private final HandsSlider blendStrength;
   private final HandsSlider mirrorDistortion;
   private final HandsSlider blurStrength;
   private final HandsToggle rainbowToggle;
   private final HandsSlider rainbowSpeed;
   private final HandsSlider rainbowScale;
   private final HandsColor fillColor;
   private final HandsSlider fillOpacity;
   private final HandsToggle keepShadowsToggle;
   private final HandsSlider shadowStrength;
   private final HandsMode shaderStyleChoice;
   private final HandsColor shaderColor1;
   private final HandsToggle secondColorToggle;
   private final HandsColor shaderColor2;
   private final HandsSlider shaderSpeed;
   private final HandsSlider shaderScale;
   private final HandsSlider shaderGlow;
   private final HandsSlider shaderQuality;
   private final HandsToggle starsToggle;
   private final HandsSlider shaderOpacity;
   private final HandsToggle keepShaderShadowsToggle;
   private final HandsSlider shaderShadowStrength;
   private final HandsToggle glowToggle;
   private final HandsSlider glowBlur;
   private final HandsSlider glowBrightness;
   private final HandsColor glowColor1;
   private final HandsColor glowColor2;
   private final HandsSlider innerGlowStrength;
   private final HandsToggle outlineToggle;
   private final HandsColor outlineColor;
   private final HandsSlider outlineThickness;
   private final HandsToggle trailToggle;
   private final HandsMode trailModeChoice;
   private final HandsSlider energyLength;
   private final HandsSlider energyBrightness;
   private final HandsSlider energyMovement;
   private final HandsSlider energyPulse;
   private final HandsSlider trailBehindCamera;
   private final HandsSlider ribbonLength;
   private final HandsSlider ribbonWidth;
   private final HandsSlider ribbonBrightness;
   private final HandsSlider ribbonBehindCameraForce;
   private final HandsSlider ribbonRise;
   private final HandsSlider ribbonBend;
   private final HandsSlider waveSpeed;
   private final HandsToggle ribbonOnHitToggle;
   private final HandsSlider hitLength;
   private final HandsSlider hitForce;
   private final HandsToggle ribbonOnEatToggle;
   private final HandsSlider eatLength;
   private final HandsSlider eatForce;
   private final HandsSlider fadeSpeed;
   private final HandsSlider riseSlider;
   private final HandsSlider swaySlider;
   private final HandsSlider cameraTrailOffset;
   private final HandsSlider turbulence;
   private final HandsSlider flicker;
   private final HandsToggle blowOnHitToggle;
   private final HandsSlider blowForce;
   private TextureTarget captureTarget;
   private boolean captureRequested;
   private GpuTextureView previousColorTarget;
   private GpuTextureView previousDepthTarget;
   private long enableTimeMillis;
   private static final String MODULE_NAME = "Hands";
   private static final String MODULE_DESCRIPTION = "Визуальные эффекты рук от первого лица";
   private static final String MODE_LABEL = "Режим";
   private static final String OPT_NOTHING = "Nothing";
   private static final String OPT_FILL = "Заливка";
   private static final String OPT_SHADER = "Шейдер";
   private static final String OPT_MIRROR = "Зеркало";
   private static final String OPT_SHADER_MIRROR = "Шейдер + Зеркало";
   private static final String AUTO_THEME_COLOR_LABEL = "Авто цвет под тему";
   private static final String AUTO_ITEM_COLOR_LABEL = "Авто цвет под предмет";
   private static final String BLEND_LABEL = "Смешивание";
   private static final float BLEND_DEFAULT = 0.5F;
   private static final float BLEND_STEP = 0.01F;
   private static final String MIRROR_DISTORTION_LABEL = "Искажение зеркала";
   private static final float MIRROR_DISTORTION_STEP = 0.05F;
   private static final String BLUR_STRENGTH_LABEL = "Сила размытия";
   private static final float BLUR_STRENGTH_MIN = 0.1F;
   private static final float BLUR_STRENGTH_MAX = 3.0F;
   private static final float BLUR_STRENGTH_STEP = 0.05F;
   private static final String RAINBOW_LABEL = "Радужная";
   private static final String RAINBOW_SPEED_LABEL = "Скорость радуги";
   private static final float RAINBOW_SPEED_DEFAULT = 0.4F;
   private static final float RAINBOW_SPEED_STEP = 0.05F;
   private static final String RAINBOW_SCALE_LABEL = "Масштаб радуги";
   private static final float RAINBOW_SCALE_MIN = 0.2F;
   private static final float RAINBOW_SCALE_MAX = 3.0F;
   private static final float RAINBOW_SCALE_STEP = 0.1F;
   private static final String FILL_COLOR_LABEL = "Цвет заливки";
   private static final int FILL_COLOR_DEFAULT = -48060;
   private static final String FILL_OPACITY_LABEL = "Прозрачность заливки";
   private static final float FILL_OPACITY_DEFAULT = 0.8F;
   private static final float FILL_OPACITY_STEP = 0.05F;
   private static final String KEEP_SHADOWS_LABEL = "Сохранить тени";
   private static final String SHADOW_STRENGTH_LABEL = "Сила теней";
   private static final float SHADOW_STRENGTH_DEFAULT = 0.3F;
   private static final float SHADOW_STRENGTH_STEP = 0.05F;
   private static final String SHADER_STYLE_LABEL = "Стиль шейдера";
   private static final String OPT_STYLE_SHADER = "Шейдер";
   private static final String OPT_STYLE_HAND_SHADER = "HandShader";
   private static final String OPT_STYLE_NEBULA = "Туманность";
   private static final String OPT_STYLE_COSMOS = "Космос";
   private static final String OPT_STYLE_GRADIENT = "Градиент";
   private static final String OPT_STYLE_HOMIE = "Homie";
   private static final String SHADER_COLOR1_LABEL = "Цвет шейдера 1";
   private static final int SHADER_COLOR1_DEFAULT = -3632385;
   private static final String SECOND_COLOR_LABEL = "Второй цвет";
   private static final String SHADER_COLOR2_LABEL = "Цвет шейдера 2";
   private static final int SHADER_COLOR2_DEFAULT = -11534136;
   private static final String SHADER_SPEED_LABEL = "Скорость шейдера";
   private static final float SHADER_SPEED_DEFAULT = 1.5F;
   private static final float SHADER_SPEED_MIN = 0.05F;
   private static final float SHADER_SPEED_MAX = 2.5F;
   private static final float SHADER_SPEED_STEP = 0.05F;
   private static final String SHADER_SCALE_LABEL = "Масштаб шейдера";
   private static final float SHADER_SCALE_DEFAULT = 1.5F;
   private static final float SHADER_SCALE_MIN = 0.2F;
   private static final float SHADER_SCALE_MAX = 5.0F;
   private static final float SHADER_SCALE_STEP = 0.1F;
   private static final String SHADER_GLOW_LABEL = "Свечение шейдера";
   private static final float SHADER_GLOW_DEFAULT = 1.2F;
   private static final float SHADER_GLOW_MAX = 3.0F;
   private static final float SHADER_GLOW_STEP = 0.05F;
   private static final String SHADER_QUALITY_LABEL = "Качество шейдера";
   private static final float SHADER_QUALITY_MAX = 3.0F;
   private static final String STARS_LABEL = "Звёзды";
   private static final String SHADER_OPACITY_LABEL = "Прозрачность шейдера";
   private static final float SHADER_OPACITY_STEP = 0.05F;
   private static final String KEEP_SHADER_SHADOWS_LABEL = "Сохранить тени шейдера";
   private static final String SHADER_SHADOW_STRENGTH_LABEL = "Сила теней шейдера";
   private static final float SHADER_SHADOW_STRENGTH_DEFAULT = 0.5F;
   private static final float SHADER_SHADOW_STRENGTH_STEP = 0.05F;
   private static final String GLOW_LABEL = "Глов";
   private static final String GLOW_BLUR_LABEL = "Размытие";
   private static final float GLOW_BLUR_DEFAULT = 3.0F;
   private static final float GLOW_BLUR_MAX = 5.0F;
   private static final String GLOW_BRIGHTNESS_LABEL = "Яркость";
   private static final float GLOW_BRIGHTNESS_MIN = 0.5F;
   private static final float GLOW_BRIGHTNESS_MAX = 5.0F;
   private static final float GLOW_BRIGHTNESS_STEP = 0.1F;
   private static final String GLOW_COLOR1_LABEL = "Цвет глова 1";
   private static final String GLOW_COLOR2_LABEL = "Цвет глова 2";
   private static final int GLOW_COLOR2_DEFAULT = -54784;
   private static final String INNER_GLOW_LABEL = "Внутреннее свечение";
   private static final float INNER_GLOW_DEFAULT = 0.65F;
   private static final float INNER_GLOW_MAX = 1.5F;
   private static final float INNER_GLOW_STEP = 0.05F;
   private static final String OUTLINE_LABEL = "Обводка";
   private static final String OUTLINE_COLOR_LABEL = "Цвет обводки";
   private static final String OUTLINE_THICKNESS_LABEL = "Толщина обводки";
   private static final float OUTLINE_THICKNESS_MIN = 0.5F;
   private static final float OUTLINE_THICKNESS_STEP = 0.5F;
   private static final String TRAIL_LABEL = "Шлейф";
   private static final String TRAIL_MODE_LABEL = "Режим шлейфа";
   private static final String OPT_TRAIL_NORMAL = "Обычный";
   private static final String OPT_TRAIL_ENERGY = "Энергия";
   private static final String OPT_TRAIL_RIBBONS = "Ленты";
   private static final String ENERGY_LENGTH_LABEL = "Длина энергии";
   private static final float ENERGY_LENGTH_MIN = 0.4F;
   private static final float ENERGY_LENGTH_STEP = 0.05F;
   private static final String ENERGY_BRIGHTNESS_LABEL = "Яркость энергии";
   private static final float ENERGY_BRIGHTNESS_DEFAULT = 1.35F;
   private static final float ENERGY_BRIGHTNESS_MIN = 0.5F;
   private static final float ENERGY_BRIGHTNESS_MAX = 2.5F;
   private static final float ENERGY_BRIGHTNESS_STEP = 0.05F;
   private static final String ENERGY_MOVEMENT_LABEL = "Движение энергии";
   private static final float ENERGY_MOVEMENT_DEFAULT = 1.3F;
   private static final float ENERGY_MOVEMENT_STEP = 0.05F;
   private static final String ENERGY_PULSE_LABEL = "Пульсация энергии";
   private static final float ENERGY_PULSE_STEP = 0.05F;
   private static final String TRAIL_BEHIND_CAMERA_LABEL = "Шлейф за камерой";
   private static final float TRAIL_BEHIND_CAMERA_DEFAULT = 0.05F;
   private static final float TRAIL_BEHIND_CAMERA_STEP = 0.05F;
   private static final String RIBBON_LENGTH_LABEL = "Длина лент";
   private static final float RIBBON_LENGTH_DEFAULT = 0.3F;
   private static final float RIBBON_LENGTH_MIN = 0.15F;
   private static final float RIBBON_LENGTH_MAX = 3.0F;
   private static final float RIBBON_LENGTH_STEP = 0.05F;
   private static final String RIBBON_WIDTH_LABEL = "Ширина лент";
   private static final float RIBBON_WIDTH_DEFAULT = 0.55F;
   private static final float RIBBON_WIDTH_MIN = 0.25F;
   private static final float RIBBON_WIDTH_MAX = 1.5F;
   private static final float RIBBON_WIDTH_STEP = 0.05F;
   private static final String RIBBON_BRIGHTNESS_LABEL = "Яркость лент";
   private static final float RIBBON_BRIGHTNESS_MAX = 2.5F;
   private static final float RIBBON_BRIGHTNESS_STEP = 0.05F;
   private static final String RIBBON_BEHIND_CAMERA_LABEL = "Сила лент за камерой";
   private static final float RIBBON_BEHIND_CAMERA_DEFAULT = 0.1F;
   private static final float RIBBON_BEHIND_CAMERA_STEP = 0.05F;
   private static final String RIBBON_RISE_LABEL = "Подъём лент";
   private static final float RIBBON_RISE_DEFAULT = 0.32F;
   private static final float RIBBON_RISE_STEP = 0.01F;
   private static final String RIBBON_BEND_LABEL = "Изгиб лент";
   private static final float RIBBON_BEND_STEP = 0.05F;
   private static final String WAVE_SPEED_LABEL = "Скорость волн";
   private static final float WAVE_SPEED_DEFAULT = 1.5F;
   private static final float WAVE_SPEED_MAX = 3.0F;
   private static final float WAVE_SPEED_STEP = 0.05F;
   private static final String RIBBON_ON_HIT_LABEL = "Ленты при ударе";
   private static final String HIT_LENGTH_LABEL = "Длина при ударе";
   private static final float HIT_LENGTH_MIN = 0.15F;
   private static final float HIT_LENGTH_MAX = 3.0F;
   private static final float HIT_LENGTH_STEP = 0.05F;
   private static final String HIT_FORCE_LABEL = "Сила при ударе";
   private static final float HIT_FORCE_DEFAULT = 1.15F;
   private static final float HIT_FORCE_MAX = 2.5F;
   private static final float HIT_FORCE_STEP = 0.05F;
   private static final String RIBBON_ON_EAT_LABEL = "Ленты при еде";
   private static final String EAT_LENGTH_LABEL = "Длина при еде";
   private static final float EAT_LENGTH_DEFAULT = 0.65F;
   private static final float EAT_LENGTH_MIN = 0.15F;
   private static final float EAT_LENGTH_MAX = 3.0F;
   private static final float EAT_LENGTH_STEP = 0.05F;
   private static final String EAT_FORCE_LABEL = "Сила при еде";
   private static final float EAT_FORCE_DEFAULT = 0.7F;
   private static final float EAT_FORCE_MAX = 2.5F;
   private static final float EAT_FORCE_STEP = 0.05F;
   private static final String FADE_SPEED_LABEL = "Скорость затухания";
   private static final float FADE_SPEED_DEFAULT = 0.04F;
   private static final float FADE_SPEED_MIN = 0.002F;
   private static final float FADE_SPEED_MAX = 0.2F;
   private static final float FADE_SPEED_STEP = 0.002F;
   private static final String RISE_LABEL = "Подъём";
   private static final float RISE_DEFAULT = 0.2F;
   private static final float RISE_MAX = 1.5F;
   private static final float RISE_STEP = 0.05F;
   private static final String SWAY_LABEL = "Качание";
   private static final float SWAY_MAX = 0.2F;
   private static final float SWAY_STEP = 0.005F;
   private static final String CAMERA_TRAIL_LABEL = "Шлейф от камеры";
   private static final float CAMERA_TRAIL_STEP = 0.05F;
   private static final String TURBULENCE_LABEL = "Турбулентность";
   private static final float TURBULENCE_DEFAULT = 0.02F;
   private static final float TURBULENCE_MAX = 0.6F;
   private static final float TURBULENCE_STEP = 0.01F;
   private static final String FLICKER_LABEL = "Мерцание";
   private static final float FLICKER_DEFAULT = 0.2F;
   private static final float FLICKER_MAX = 0.2F;
   private static final float FLICKER_STEP = 0.01F;
   private static final String BLOW_ON_HIT_LABEL = "Сдув при ударе";
   private static final String BLOW_FORCE_LABEL = "Сила сдува";
   private static final float BLOW_FORCE_DEFAULT = 4.0F;
   private static final float BLOW_FORCE_MAX = 10.0F;
   private static final float BLOW_FORCE_STEP = 0.5F;
   private static final String CAPTURE_TARGET_NAME = "hands-capture";
   private static final String MODE_FILL = "Заливка";
   private static final String MODE_SHADER = "Шейдер";
   private static final String MODE_MIRROR = "Зеркало";
   private static final String MODE_SHADER_MIRROR = "Шейдер + Зеркало";
   private static final String MODE_NOTHING = "Nothing";
   private static final String MODE_SHADER_INDEX_CMP = "Шейдер";
   private static final String MODE_MIRROR_INDEX_CMP = "Зеркало";
   private static final String STYLE_HAND_SHADER_CMP = "HandShader";
   private static final String STYLE_NEBULA_CMP = "Туманность";
   private static final String STYLE_COSMOS_CMP = "Космос";
   private static final String STYLE_GRADIENT_CMP = "Градиент";
   private static final String STYLE_HOMIE_CMP = "Homie";
   private static final float MILLIS_PER_SECOND = 1000.0F;
   private static final String TRAIL_NORMAL = "Обычный";
   private static final String TRAIL_ENERGY = "Энергия";
   private static final String TRAIL_RIBBONS = "Ленты";
   private static final String STYLE_GRADIENT_QUALITY = "Градиент";

   public float getRainbowSpeed() {
      return this.rainbowSpeed.getValue();
   }

   public int getShaderQualityLevel() {
      int var1 = Math.round(this.shaderQuality.getValue());
      return var1 == 1 ? 3 : (var1 == 3 ? 8 : 5);
   }

   public int getShaderColor1() {
      return this.autoThemeColorToggle.getValue() ? ThemeManager.primary() : this.shaderColor1.getValue();
   }

   public float getShaderGlow() {
      return this.shaderGlow.getValue();
   }

   public float getEnergyPulse() {
      return this.energyPulse.getValue();
   }

   public float getRibbonLength() {
      return this.ribbonLength.getValue();
   }

   public float getBlendStrength() {
      return this.blendStrength.getValue();
   }

   public void startCapture() {
      if (this.isCaptureNeededOrModuleActive() && !this.captureRequested && mc.player != null && mc.level != null) {
         RenderTarget var1 = mc.gameRenderer.mainRenderTarget();
         int var2 = Math.max(1, var1.width);
         int var3 = Math.max(1, var1.height);
         if (this.captureTarget == null) {
            this.captureTarget = new TextureTarget(CAPTURE_TARGET_NAME, var2, var3, true, GpuFormat.RGBA8_UNORM);
         } else if (this.captureTarget.width != var2 || this.captureTarget.height != var3) {
            this.captureTarget.resize(var2, var3);
         }

         RenderSystem.getDevice()
            .createCommandEncoder()
            .clearColorAndDepthTextures(this.captureTarget.getColorTexture(), new Vector4f(0.0F), this.captureTarget.getDepthTexture(), 0.0);
          HANDS_CAPTURE_TARGET = this.captureTarget;
          this.previousColorTarget = RenderSystem.outputColorTextureOverride;
          this.previousDepthTarget = RenderSystem.outputDepthTextureOverride;
          RenderSystem.outputColorTextureOverride = this.captureTarget.getColorTextureView();
          RenderSystem.outputDepthTextureOverride = this.captureTarget.getDepthTextureView();
          HANDS_CAPTURING = true;
         this.captureRequested = true;
      }
   }

   public float getGlowBrightness() {
      return this.glowBrightness.getValue();
   }

   public float getHitLength() {
      return this.hitLength.getValue();
   }

   public int getModeIndex() {
      if (this.isNothingMode()) {
         return 4;
      } else {
         return this.isFillMode() ? 0 : (this.modeChoice.isSelected(MODE_SHADER_INDEX_CMP) ? 1 : (this.modeChoice.isSelected(MODE_MIRROR_INDEX_CMP) ? 2 : 3));
      }
   }

   public int getShaderColor2OrMain() {
      if (this.autoThemeColorToggle.getValue()) {
         return this.secondColorToggle.getValue()
            ? ThemeManager.secondary()
            : ThemeManager.primary();
      } else {
         return this.secondColorToggle.getValue() ? this.shaderColor2.getValue() : this.shaderColor1.getValue();
      }
   }

   public float getEatLength() {
      return this.eatLength.getValue();
   }

   public int getFillColor() {
      return this.autoThemeColorToggle.getValue() ? ThemeManager.primary() : this.fillColor.getValue();
   }

   public boolean isKeepShadows() {
      return this.keepShadowsToggle.getValue();
   }

   public boolean isRibbonOnHit() {
      return this.ribbonOnHitToggle.getValue();
   }

   public boolean isFillMode() {
      return this.modeChoice.isSelected(MODE_FILL);
   }

   public boolean isNothingMode() {
      return this.modeChoice.isSelected(MODE_NOTHING);
   }

   public boolean isOutlineEnabled() {
      return this.outlineToggle.getValue();
   }

   public void stopCapture() {
      if (this.captureRequested) {
          this.restoreTargets();
          HANDS_CAPTURING = false;
         HANDS_CAPTURE_TARGET = null;
         this.captureRequested = false;
         if (this.isEnabled() && this.captureTarget != null && mc.gameRenderer.mainRenderTarget() != null) {
            HandsRenderPipeline.INSTANCE.render(this.captureTarget, mc.gameRenderer.mainRenderTarget(), this);
         }
      }
   }

   private void restoreTargets() {
      RenderSystem.outputColorTextureOverride = this.previousColorTarget;
      RenderSystem.outputDepthTextureOverride = this.previousDepthTarget;
      this.previousColorTarget = null;
      this.previousDepthTarget = null;
   }

   public boolean isShaderMode() {
      return this.modeChoice.isSelected(MODE_SHADER) || this.isShaderMirrorMode();
   }

   public boolean isKeepShaderShadows() {
      return this.keepShaderShadowsToggle.getValue();
   }

   public float getGlowBlur() {
      return this.glowBlur.getValue();
   }

   public boolean isEnergyTrail() {
      return this.isTrailActive() && this.trailModeChoice.isSelected(TRAIL_ENERGY);
   }

   public float getEnergyBrightness() {
      return this.energyBrightness.getValue();
   }

   public Hands() {
      super();
      this.modeChoice = new HandsMode(
         MODE_LABEL,
         OPT_NOTHING,
         OPT_FILL,
         OPT_SHADER,
         OPT_MIRROR,
         OPT_SHADER_MIRROR
      );
      this.autoThemeColorToggle = new HandsToggle(AUTO_THEME_COLOR_LABEL, true);
      this.autoItemColorToggle = new HandsToggle(AUTO_ITEM_COLOR_LABEL, false);
      this.blendStrength = new HandsSlider(BLEND_LABEL, BLEND_DEFAULT, 0.0F, 1.0F).setStep(BLEND_STEP).withCondition(this::isMirrorMode);
      this.mirrorDistortion = new HandsSlider(MIRROR_DISTORTION_LABEL, 0.0F, 0.0F, 1.0F).setStep(MIRROR_DISTORTION_STEP).withCondition(this::isMirrorMode);
      this.blurStrength = new HandsSlider(BLUR_STRENGTH_LABEL, 1.0F, BLUR_STRENGTH_MIN, BLUR_STRENGTH_MAX).setStep(BLUR_STRENGTH_STEP).withCondition(this::isMirrorMode);
      this.rainbowToggle = new HandsToggle(RAINBOW_LABEL, false).withCondition(this::isFillMode);
      this.rainbowSpeed = new HandsSlider(RAINBOW_SPEED_LABEL, RAINBOW_SPEED_DEFAULT, 0.0F, 2.0F).setStep(RAINBOW_SPEED_STEP).withCondition(() -> this.isFillMode() && this.rainbowToggle.getValue());
      this.rainbowScale = new HandsSlider(RAINBOW_SCALE_LABEL, 1.0F, RAINBOW_SCALE_MIN, RAINBOW_SCALE_MAX).setStep(RAINBOW_SCALE_STEP).withCondition(() -> this.isFillMode() && this.rainbowToggle.getValue());
      this.fillColor = new HandsColor(FILL_COLOR_LABEL, false, FILL_COLOR_DEFAULT).withCondition(() -> this.isFillMode() && !this.rainbowToggle.getValue() && !this.autoThemeColorToggle.getValue());
      this.fillOpacity = new HandsSlider(FILL_OPACITY_LABEL, FILL_OPACITY_DEFAULT, 0.0F, 1.0F).setStep(FILL_OPACITY_STEP).withCondition(this::isFillMode);
      this.keepShadowsToggle = new HandsToggle(KEEP_SHADOWS_LABEL, true).withCondition(this::isFillMode);
      this.shadowStrength = new HandsSlider(SHADOW_STRENGTH_LABEL, SHADOW_STRENGTH_DEFAULT, 0.0F, 1.0F).setStep(SHADOW_STRENGTH_STEP).withCondition(() -> this.isFillMode() && this.keepShadowsToggle.getValue());
      this.shaderStyleChoice = new HandsMode(
            SHADER_STYLE_LABEL,
            OPT_STYLE_SHADER,
            OPT_STYLE_HAND_SHADER,
            OPT_STYLE_NEBULA,
            OPT_STYLE_COSMOS,
            OPT_STYLE_GRADIENT,
            OPT_STYLE_HOMIE
         )
         .withCondition(this::isShaderMode);
      this.shaderColor1 = new HandsColor(SHADER_COLOR1_LABEL, false, SHADER_COLOR1_DEFAULT).withCondition(() -> this.isShaderMode() && !this.autoThemeColorToggle.getValue());
      this.secondColorToggle = new HandsToggle(SECOND_COLOR_LABEL, false).withCondition(this::isShaderMode);
      this.shaderColor2 = new HandsColor(SHADER_COLOR2_LABEL, false, SHADER_COLOR2_DEFAULT).withCondition(() -> this.isShaderMode() && this.secondColorToggle.getValue() && !this.autoThemeColorToggle.getValue());
      this.shaderSpeed = new HandsSlider(SHADER_SPEED_LABEL, SHADER_SPEED_DEFAULT, SHADER_SPEED_MIN, SHADER_SPEED_MAX).setStep(SHADER_SPEED_STEP).withCondition(this::isTimedShaderStyle);
      this.shaderScale = new HandsSlider(SHADER_SCALE_LABEL, SHADER_SCALE_DEFAULT, SHADER_SCALE_MIN, SHADER_SCALE_MAX).setStep(SHADER_SCALE_STEP).withCondition(this::isTimedShaderStyle);
      this.shaderGlow = new HandsSlider(SHADER_GLOW_LABEL, SHADER_GLOW_DEFAULT, 0.0F, SHADER_GLOW_MAX).setStep(SHADER_GLOW_STEP).withCondition(this::isTimedShaderStyle);
      this.shaderQuality = new HandsSlider(SHADER_QUALITY_LABEL, 2.0F, 1.0F, SHADER_QUALITY_MAX).setStep(1.0F).withCondition(this::isShaderQualityVisible);
      this.starsToggle = new HandsToggle(STARS_LABEL, true).withCondition(this::isStarShaderStyle);
      this.shaderOpacity = new HandsSlider(SHADER_OPACITY_LABEL, 1.0F, 0.0F, 1.0F).setStep(SHADER_OPACITY_STEP).withCondition(this::isShaderMode);
      this.keepShaderShadowsToggle = new HandsToggle(KEEP_SHADER_SHADOWS_LABEL, false).withCondition(this::isShaderMode);
      this.shaderShadowStrength = new HandsSlider(SHADER_SHADOW_STRENGTH_LABEL, SHADER_SHADOW_STRENGTH_DEFAULT, 0.0F, 1.0F).setStep(SHADER_SHADOW_STRENGTH_STEP).withCondition(() -> this.isShaderMode() && this.keepShaderShadowsToggle.getValue());
      this.glowToggle = new HandsToggle(GLOW_LABEL, true);
      this.glowBlur = new HandsSlider(GLOW_BLUR_LABEL, GLOW_BLUR_DEFAULT, 1.0F, GLOW_BLUR_MAX).setStep(1.0F).withCondition(this.glowToggle::getValue);
      this.glowBrightness = new HandsSlider(GLOW_BRIGHTNESS_LABEL, 1.0F, GLOW_BRIGHTNESS_MIN, GLOW_BRIGHTNESS_MAX).setStep(GLOW_BRIGHTNESS_STEP).withCondition(this.glowToggle::getValue);
      this.glowColor1 = new HandsColor(GLOW_COLOR1_LABEL, false, -11713).withCondition(() -> this.glowToggle.getValue() && !this.autoThemeColorToggle.getValue() && !this.autoItemColorToggle.getValue());
      this.glowColor2 = new HandsColor(GLOW_COLOR2_LABEL, false, GLOW_COLOR2_DEFAULT).withCondition(() -> this.glowToggle.getValue() && !this.autoThemeColorToggle.getValue() && !this.autoItemColorToggle.getValue());
      this.innerGlowStrength = new HandsSlider(INNER_GLOW_LABEL, INNER_GLOW_DEFAULT, 0.0F, INNER_GLOW_MAX).setStep(INNER_GLOW_STEP).withCondition(this.glowToggle::getValue);
      this.outlineToggle = new HandsToggle(OUTLINE_LABEL, true);
      this.outlineColor = new HandsColor(OUTLINE_COLOR_LABEL, true, -1).withCondition(() -> this.outlineToggle.getValue() && !this.autoThemeColorToggle.getValue() && !this.autoItemColorToggle.getValue());
      this.outlineThickness = new HandsSlider(OUTLINE_THICKNESS_LABEL, 1.0F, OUTLINE_THICKNESS_MIN, 2.0F).setStep(OUTLINE_THICKNESS_STEP).withCondition(this.outlineToggle::getValue);
      this.trailToggle = new HandsToggle(TRAIL_LABEL, true).withCondition(this.glowToggle::getValue);
      this.trailModeChoice = new HandsMode(
            TRAIL_MODE_LABEL, OPT_TRAIL_NORMAL, OPT_TRAIL_ENERGY, OPT_TRAIL_RIBBONS
         )
         .withCondition(this::isTrailActive);
      this.energyLength = new HandsSlider(ENERGY_LENGTH_LABEL, 1.0F, ENERGY_LENGTH_MIN, 2.0F).setStep(ENERGY_LENGTH_STEP).withCondition(this::isEnergyTrail);
      this.energyBrightness = new HandsSlider(ENERGY_BRIGHTNESS_LABEL, ENERGY_BRIGHTNESS_DEFAULT, ENERGY_BRIGHTNESS_MIN, ENERGY_BRIGHTNESS_MAX).setStep(ENERGY_BRIGHTNESS_STEP).withCondition(this::isEnergyTrail);
      this.energyMovement = new HandsSlider(ENERGY_MOVEMENT_LABEL, ENERGY_MOVEMENT_DEFAULT, 0.0F, 2.0F).setStep(ENERGY_MOVEMENT_STEP).withCondition(this::isEnergyTrail);
      this.energyPulse = new HandsSlider(ENERGY_PULSE_LABEL, 1.0F, 0.0F, 2.0F).setStep(ENERGY_PULSE_STEP).withCondition(this::isEnergyTrail);
      this.trailBehindCamera = new HandsSlider(TRAIL_BEHIND_CAMERA_LABEL, TRAIL_BEHIND_CAMERA_DEFAULT, 0.0F, 2.0F).setStep(TRAIL_BEHIND_CAMERA_STEP).withCondition(this::isEnergyTrail);
      this.ribbonLength = new HandsSlider(RIBBON_LENGTH_LABEL, RIBBON_LENGTH_DEFAULT, RIBBON_LENGTH_MIN, RIBBON_LENGTH_MAX).setStep(RIBBON_LENGTH_STEP).withCondition(this::isRibbonTrail);
      this.ribbonWidth = new HandsSlider(RIBBON_WIDTH_LABEL, RIBBON_WIDTH_DEFAULT, RIBBON_WIDTH_MIN, RIBBON_WIDTH_MAX).setStep(RIBBON_WIDTH_STEP).withCondition(this::isRibbonTrail);
      this.ribbonBrightness = new HandsSlider(RIBBON_BRIGHTNESS_LABEL, 1.0F, 0.0F, RIBBON_BRIGHTNESS_MAX).setStep(RIBBON_BRIGHTNESS_STEP).withCondition(this::isRibbonTrail);
      this.ribbonBehindCameraForce = new HandsSlider(RIBBON_BEHIND_CAMERA_LABEL, RIBBON_BEHIND_CAMERA_DEFAULT, 0.0F, 2.0F).setStep(RIBBON_BEHIND_CAMERA_STEP).withCondition(this::isRibbonTrail);
      this.ribbonRise = new HandsSlider(RIBBON_RISE_LABEL, RIBBON_RISE_DEFAULT, 0.0F, 1.0F).setStep(RIBBON_RISE_STEP).withCondition(this::isRibbonTrail);
      this.ribbonBend = new HandsSlider(RIBBON_BEND_LABEL, 2.0F, 0.0F, 2.0F).setStep(RIBBON_BEND_STEP).withCondition(this::isRibbonTrail);
      this.waveSpeed = new HandsSlider(WAVE_SPEED_LABEL, WAVE_SPEED_DEFAULT, 0.0F, WAVE_SPEED_MAX).setStep(WAVE_SPEED_STEP).withCondition(this::isRibbonTrail);
      this.ribbonOnHitToggle = new HandsToggle(RIBBON_ON_HIT_LABEL, true).withCondition(this::isRibbonTrail);
      this.hitLength = new HandsSlider(HIT_LENGTH_LABEL, 0.65F, HIT_LENGTH_MIN, HIT_LENGTH_MAX).setStep(HIT_LENGTH_STEP).withCondition(() -> this.isRibbonTrail() && this.ribbonOnHitToggle.getValue());
      this.hitForce = new HandsSlider(HIT_FORCE_LABEL, HIT_FORCE_DEFAULT, 0.0F, HIT_FORCE_MAX).setStep(HIT_FORCE_STEP).withCondition(() -> this.isRibbonTrail() && this.ribbonOnHitToggle.getValue());
      this.ribbonOnEatToggle = new HandsToggle(RIBBON_ON_EAT_LABEL, true).withCondition(this::isRibbonTrail);
      this.eatLength = new HandsSlider(EAT_LENGTH_LABEL, EAT_LENGTH_DEFAULT, EAT_LENGTH_MIN, EAT_LENGTH_MAX).setStep(EAT_LENGTH_STEP).withCondition(() -> this.isRibbonTrail() && this.ribbonOnEatToggle.getValue());
      this.eatForce = new HandsSlider(EAT_FORCE_LABEL, EAT_FORCE_DEFAULT, 0.0F, EAT_FORCE_MAX).setStep(EAT_FORCE_STEP).withCondition(() -> this.isRibbonTrail() && this.ribbonOnEatToggle.getValue());
      this.fadeSpeed = new HandsSlider(FADE_SPEED_LABEL, FADE_SPEED_DEFAULT, FADE_SPEED_MIN, FADE_SPEED_MAX).setStep(FADE_SPEED_STEP).withCondition(this::isNormalTrail);
      this.riseSlider = new HandsSlider(RISE_LABEL, RISE_DEFAULT, 0.0F, RISE_MAX).setStep(RISE_STEP).withCondition(this::isNormalTrail);
      this.swaySlider = new HandsSlider(SWAY_LABEL, 0.0F, 0.0F, SWAY_MAX).setStep(SWAY_STEP).withCondition(this::isNormalTrail);
      this.cameraTrailOffset = new HandsSlider(CAMERA_TRAIL_LABEL, 0.0F, 0.0F, 2.0F).setStep(CAMERA_TRAIL_STEP).withCondition(this::isNormalTrail);
      this.turbulence = new HandsSlider(TURBULENCE_LABEL, TURBULENCE_DEFAULT, 0.0F, TURBULENCE_MAX).setStep(TURBULENCE_STEP).withCondition(this::isNormalTrail);
      this.flicker = new HandsSlider(FLICKER_LABEL, FLICKER_DEFAULT, 0.0F, FLICKER_MAX).setStep(FLICKER_STEP).withCondition(this::isNormalTrail);
      this.blowOnHitToggle = new HandsToggle(BLOW_ON_HIT_LABEL, false).withCondition(this::isNormalTrail);
      this.blowForce = new HandsSlider(BLOW_FORCE_LABEL, BLOW_FORCE_DEFAULT, 1.0F, BLOW_FORCE_MAX).setStep(BLOW_FORCE_STEP).withCondition(() -> this.isNormalTrail() && this.blowOnHitToggle.getValue());
   }


   public float getShaderScale() {
      return this.shaderScale.getValue();
   }

   public float getEatForce() {
      return this.eatForce.getValue();
   }

   @Override
   public void onEvent(Event event) {
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.enableTimeMillis = System.currentTimeMillis();
   }

   public float getSway() {
      return this.swaySlider.getValue();
   }

   public float getFillOpacity() {
      return this.fillOpacity.getValue();
   }

   public int getThemeMainColorInt() {
      return ThemeManager.primary();
   }

   public float getRibbonBend() {
      return this.ribbonBend.getValue();
   }

   public boolean isBlowOnHitEnabled() {
      return this.blowOnHitToggle.getValue();
   }

   public boolean isRibbonOnEat() {
      return this.ribbonOnEatToggle.getValue();
   }

   public float getTrailBehindCamera() {
      return this.trailBehindCamera.getValue();
   }

   public float getCameraTrailOffset() {
      return this.cameraTrailOffset.getValue();
   }

   public float getRise() {
      return this.riseSlider.getValue();
   }

   public float getHitForce() {
      return this.hitForce.getValue();
   }

   public boolean isMirrorMode() {
      return this.modeChoice.isSelected(MODE_MIRROR) || this.isShaderMirrorMode();
   }

   public float getShaderSpeed() {
      return this.shaderSpeed.getValue();
   }

   public boolean isRibbonTrail() {
      return this.isTrailActive() && this.trailModeChoice.isSelected(TRAIL_RIBBONS);
   }

   public int getOutlineColorOrMinus1() {
      if (this.autoItemColorToggle.getValue()) {
         return -1;
      } else {
         return this.autoThemeColorToggle.getValue() ? ThemeManager.primary() : this.outlineColor.getValue();
      }
   }

   public float getRainbowScale() {
      return this.rainbowScale.getValue();
   }

   public float getMirrorDistortionOrBlur() {
      return this.mirrorDistortion.getValue();
   }

   public int getShaderStyleIndex() {
      if (this.shaderStyleChoice.isSelected(STYLE_HAND_SHADER_CMP)) {
         return 4;
      } else if (this.shaderStyleChoice.isSelected(STYLE_NEBULA_CMP)) {
         return 1;
      } else if (this.shaderStyleChoice.isSelected(STYLE_COSMOS_CMP)) {
         return 2;
      } else if (this.shaderStyleChoice.isSelected(STYLE_GRADIENT_CMP)) {
         return 3;
      } else {
         return this.shaderStyleChoice.isSelected(STYLE_HOMIE_CMP) ? 5 : 0;
      }
   }

   public float getOutlineThickness() {
      return this.outlineThickness.getValue();
   }

   public float getFadeSpeed() {
      return this.fadeSpeed.getValue();
   }

   public float getRibbonRiseOr2() {
      return this.ribbonRise.getValue();
   }

   public float getRibbonBrightness() {
      return this.ribbonBrightness.getValue();
   }

   public float getWaveSpeed() {
      return this.waveSpeed.getValue();
   }

   public boolean isNormalTrail() {
      return this.isTrailActive() && this.trailModeChoice.isSelected(TRAIL_NORMAL);
   }

   public int getGlowColor1() {
      return this.autoThemeColorToggle.getValue() ? ThemeManager.primary() : this.glowColor1.getValue();
   }

   public float getEnergyLength() {
      return this.energyLength.getValue();
   }

   public float getBlurStrength() {
      return this.blurStrength.getValue();
   }

   public float getFlicker() {
      return this.flicker.getValue();
   }

   public float getRibbonWidth() {
      return this.ribbonWidth.getValue();
   }

   public int getGlowColor2OrMain() {
      return this.autoThemeColorToggle.getValue() ? ThemeManager.secondary() : this.glowColor2.getValue();
   }

   public float getShadowStrengthOr0() {
      return this.shadowStrength.getValue();
   }

   public boolean isShaderMirrorMode() {
      return this.modeChoice.isSelected(MODE_SHADER_MIRROR);
   }

   public float getRibbonBehindCameraForce() {
      return this.ribbonBehindCameraForce.getValue();
   }

   public float getBlowForce() {
      return this.blowForce.getValue();
   }

   @Override
   public void onDisable() {
       if (this.captureRequested) this.restoreTargets();
      HANDS_CAPTURING = false;
      HANDS_CAPTURE_TARGET = null;
      this.captureRequested = false;
      if (this.captureTarget != null) {
         this.captureTarget.destroyBuffers();
         this.captureTarget = null;
      }

      HandsRenderPipeline.INSTANCE.dispose();
      super.onDisable();
   }

   public float getTurbulenceOr0() {
      return this.turbulence.getValue();
   }

   public boolean isCaptureNeededOrModuleActive() {
      return this.isEnabled() && (!this.isNothingMode() || this.glowToggle.getValue() || this.outlineToggle.getValue());
   }

   public float getInnerGlowStrength() {
      return this.innerGlowStrength.getValue();
   }

   public float getTimeSecondsOr0() {
      return (float)(System.currentTimeMillis() - this.enableTimeMillis) / MILLIS_PER_SECOND;
   }

   public boolean isTrailActive() {
      return this.glowToggle.getValue() && this.trailToggle.getValue();
   }

   public float getShaderOpacityOr1() {
      return this.shaderOpacity.getValue();
   }

   public boolean isAutoItemColor() {
      return this.autoItemColorToggle.getValue();
   }

   public boolean isStarsEnabled() {
      return this.starsToggle.getValue();
   }

   public boolean isSecondShaderColorEnabled() {
      return this.secondColorToggle.getValue();
   }

   public boolean isRainbowEnabled() {
      return this.rainbowToggle.getValue();
   }

   public int getTrailModeIndexOr2() {
      return this.isRibbonTrail() ? 2 : (this.isEnergyTrail() ? 1 : 0);
   }

   private boolean isTimedShaderStyle() {
      return this.isShaderMode() && !this.shaderStyleChoice.isSelected(STYLE_GRADIENT_CMP);
   }

   private boolean isShaderQualityVisible() {
      return this.isShaderMode() && !this.shaderStyleChoice.isSelected(STYLE_GRADIENT_CMP);
   }

   private boolean isStarShaderStyle() {
      return this.isTimedShaderStyle() && !this.shaderStyleChoice.isSelected(STYLE_HAND_SHADER_CMP);
   }

   public float getShaderShadowStrength() {
      return this.shaderShadowStrength.getValue();
   }

   public boolean isGlowEnabled() {
      return this.glowToggle.getValue();
   }

   public float getEnergyMovement() {
      return this.energyMovement.getValue();
   }


   private static final class HandsToggle extends Glow {
      private HandsToggle(String name, boolean value) {
         super(name);
         this.defaultValue(value);
      }

      private HandsToggle withCondition(BooleanSupplier condition) {
         this.setVisible(condition);
         return this;
      }
   }

   private static final class HandsSlider extends Size {
      private HandsSlider(String name, float value, float min, float max) {
         super(name);
         this.mmi(min, max, 0.0F);
         this.defaultValue(value);
      }

      private HandsSlider setStep(float step) {
         this.increment = step;
         this.defaultValue = this.normalize(this.defaultValue);
         this.setValue(this.getValue());
         this.bindValue = this.normalize(this.bindValue);
         return this;
      }

      @Override
      public void setValue(Float value) {
         super.setValue(this.normalize(value));
      }

      private HandsSlider withCondition(BooleanSupplier condition) {
         this.setVisible(condition);
         return this;
      }
   }

   private static final class HandsColor extends CustomColor {
      private final boolean supportsAlpha;

      private HandsColor(String name, boolean supportsAlpha, int value) {
         super(name);
         this.supportsAlpha = supportsAlpha;
         this.defaultValue(value);
      }

      @Override
      public void setValue(Integer value) {
         super.setValue(this.supportsAlpha ? value : value | 0xFF000000);
      }

      private HandsColor withCondition(BooleanSupplier condition) {
         this.setVisible(condition);
         return this;
      }
   }

   private static final class HandsMode extends ColorMode {
      private HandsMode(String name, String... options) {
         super(name);
         this.values(options);
         if (options.length > 0) {
            this.defaultValue(options[0]);
         }
      }

      private boolean isSelected(String value) {
         return this.is(value);
      }

      private HandsMode withCondition(BooleanSupplier condition) {
         this.setVisible(condition);
         return this;
      }
   }
}
