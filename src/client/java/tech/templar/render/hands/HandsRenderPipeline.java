package tech.templar.render.hands;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import tech.templar.features.module.visuals.Hands;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemUseAnimation;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

public final class HandsRenderPipeline {
   public static final HandsRenderPipeline INSTANCE = new HandsRenderPipeline();
   private static final int GAUSSIAN_UBO_BYTES = 48;
   private static final int GLOW_UBO_BYTES = 80;
   private static final float UNUSED_EPSILON = 0.001F;
   private final RenderPipeline baseCompositePipeline = buildCompositePipeline(-1);
   private final RenderPipeline[] compositeStylePipelines = new RenderPipeline[6];
   private final RenderPipeline nothingCompositePipeline;
   private final RenderPipeline maskPipeline;
   private final RenderPipeline downsampleScenePipeline;
   private final RenderPipeline downsampleMaskPipeline;
   private final RenderPipeline upsampleMaskPipeline;
   private final RenderPipeline gaussianScenePipeline;
   private final RenderPipeline gaussianMaskPipeline;
   private final RenderPipeline supportPipeline;
   private final RenderPipeline downsampleItemPipeline;
   private final RenderPipeline upsampleItemPipeline;
   private final RenderPipeline gaussianItemPipeline;
   private final RenderPipeline itemColorPipeline;
   private final RenderPipeline outerGlowPipeline;
   private final RenderPipeline outlinePipeline;
   private final RenderPipeline glowOutlinePipeline;
   private final RenderPipeline trailDisplacePipeline;
   private final RenderPipeline trailEnergyDisplacePipeline;
   private final RenderPipeline trailFlamePipeline;
   private final RenderPipeline trailEnergyPipeline;
   private final RenderPipeline trailRibbonDisplacePipeline;
   private final RenderPipeline trailRibbonPipeline;
   private final RenderPipeline trailBlitPipeline;
   private RenderTarget handMaskTarget;
   private RenderTarget handSupportTarget;
   private final HandsRenderPipeline.BlurPyramid bloomPyramid;
   private final HandsRenderPipeline.BlurPyramid itemBloomPyramid;
   private final HandsRenderPipeline.BlurPyramid mirrorPyramid;
   private TextureTarget trailTargetA;
   private TextureTarget trailTargetB;
   private GpuBuffer handsDataBuffer;
   private GpuBuffer glowDataBuffer;
   private GpuBuffer outlineDataBuffer;
   private GpuBuffer trailDisplaceDataBuffer;
   private GpuBuffer trailFlameDataBuffer;
   private GpuBuffer trailEnergyDataBuffer;
   private GpuBuffer trailRibbonDataBuffer;
   private long lastTrailTimeNanos;
   private double trailAge;
   private int trailFrame;
   private float trailSize;
   private float trailIntensity;
   private boolean hasTrailHistory;
   private float swingPulse;
   private boolean wasSwinging;
   private float lastCameraYaw;
   private float lastCameraPitch;
   private boolean hasCameraHistory;
   private int trailMode;
   private boolean usesItemBloom;
   private final HandsRenderPipeline.GlowPassState glowPassState;
   private final HandsRenderPipeline.GlowPassState outlinePassState;
   private static final String PIPELINE_NAME_BASE = "base";
   private static final String COMPOSITE_VERTEX_SHADER = "hands_composite";
   private static final String COMPOSITE_FRAGMENT_SHADER = "hands_composite";
   private static final String COMPOSITE_UBO_HANDS_DATA = "HandsData";
   private static final String COMPOSITE_SAMPLER_HAND = "HandSampler";
   private static final String COMPOSITE_SAMPLER_HAND_DEPTH = "HandDepthSampler";
   private static final String COMPOSITE_SAMPLER_HAND_MASK = "HandMaskSampler";
   private static final String COMPOSITE_SAMPLER_HAND_SUPPORT = "HandSupportSampler";
   private static final String COMPOSITE_SAMPLER_BLURRED_SCENE = "BlurredSceneSampler";
   private static final String COMPOSITE_SAMPLER_BLOOM = "BloomSampler";
   private static final String DEFINE_HANDS_STYLE = "HANDS_STYLE";
   private static final String PIPELINE_SUFFIX_MASK = "_mask";
   private static final String PIPELINE_SUFFIX_ITEM = "_item";
   private static final String PIPELINE_SUFFIX_SCENE = "_scene";
   private static final String PYRAMID_VERTEX_SHADER = "hands_fullscreen";
   private static final String PYRAMID_SAMPLER0 = "Sampler0";
   private static final String DEFINE_HANDS_MASK = "HANDS_MASK";
   private static final String PYRAMID_UBO_HANDS_BLUR = "HandsBlur";
   private static final String NOTHING_COMPOSITE_PIPELINE_NAME = "templar/hands_nothing_composite";
   private static final String NOTHING_COMPOSITE_VERTEX_SHADER = "hands_composite";
   private static final String NOTHING_COMPOSITE_FRAGMENT_SHADER = "hands_nothing_composite";
   private static final String NOTHING_COMPOSITE_UBO_HANDS_DATA = "HandsData";
   private static final String NOTHING_COMPOSITE_SAMPLER_HAND = "HandSampler";
   private static final String NOTHING_COMPOSITE_SAMPLER_HAND_MASK = "HandMaskSampler";
   private static final String NOTHING_COMPOSITE_SAMPLER_BLOOM = "BloomSampler";
   private static final String MASK_PIPELINE_NAME = "templar/hands_mask";
   private static final String MASK_VERTEX_SHADER = "hands_fullscreen";
   private static final String MASK_FRAGMENT_SHADER = "hands_mask";
   private static final String MASK_SAMPLER_HAND = "HandSampler";
   private static final String MASK_SAMPLER_HAND_DEPTH = "HandDepthSampler";
   private static final String DOWNSAMPLE_SHADER_SCENE = "hands_downsample";
   private static final String DOWNSAMPLE_SHADER_MASK = "hands_downsample";
   private static final String UPSAMPLE_SHADER_MASK = "hands_upsample";
   private static final String GAUSSIAN_SHADER_SCENE = "hands_gaussian";
   private static final String GAUSSIAN_SHADER_MASK = "hands_gaussian";
   private static final String SUPPORT_FRAGMENT_SHADER = "hands_support";
   private static final String DOWNSAMPLE_SHADER_ITEM = "hands_downsample";
   private static final String UPSAMPLE_SHADER_ITEM = "hands_upsample";
   private static final String GAUSSIAN_SHADER_ITEM = "hands_gaussian";
   private static final String ITEM_COLOR_PIPELINE_NAME = "templar/hands_item_color";
   private static final String ITEM_COLOR_VERTEX_SHADER = "hands_fullscreen";
   private static final String ITEM_COLOR_FRAGMENT_SHADER = "hands_item_color";
   private static final String ITEM_COLOR_SAMPLER_HAND = "HandSampler";
   private static final String ITEM_COLOR_SAMPLER_HAND_MASK = "HandMaskSampler";
   private static final String OUTER_GLOW_PIPELINE_NAME = "templar/hands_outer_glow";
   private static final String OUTER_GLOW_VERTEX_SHADER = "hands_fullscreen";
   private static final String OUTER_GLOW_FRAGMENT_SHADER = "hands_outer_glow";
   private static final String OUTER_GLOW_UBO_HANDS_GLOW = "HandsGlow";
   private static final String OUTER_GLOW_SAMPLER_BLOOM = "BloomSampler";
   private static final String OUTER_GLOW_SAMPLER_HAND_MASK = "HandMaskSampler";
   private static final String OUTLINE_PIPELINE_NAME = "templar/hands_outline";
   private static final String OUTLINE_VERTEX_SHADER = "hands_fullscreen";
   private static final String OUTLINE_FRAGMENT_SHADER = "hands_outline";
   private static final String OUTLINE_SAMPLER_HAND = "HandSampler";
   private static final String OUTLINE_UBO_HANDS_GLOW = "HandsGlow";
   private static final String OUTLINE_SAMPLER_BLOOM = "BloomSampler";
   private static final String OUTLINE_SAMPLER_HAND_MASK = "HandMaskSampler";
   private static final String GLOW_OUTLINE_PIPELINE_NAME = "templar/hands_glow_outline";
   private static final String GLOW_OUTLINE_VERTEX_SHADER = "hands_fullscreen";
   private static final String GLOW_OUTLINE_FRAGMENT_SHADER = "hands_glow_outline";
   private static final String GLOW_OUTLINE_SAMPLER_HAND = "HandSampler";
   private static final String GLOW_OUTLINE_UBO_HANDS_GLOW = "HandsGlow";
   private static final String GLOW_OUTLINE_SAMPLER_BLOOM = "BloomSampler";
   private static final String GLOW_OUTLINE_SAMPLER_HAND_MASK = "HandMaskSampler";
   private static final String TRAIL_DISPLACE_PIPELINE_NAME = "templar/hands_trail_displace";
   private static final String TRAIL_DISPLACE_VERTEX_SHADER = "hands_fullscreen";
   private static final String TRAIL_DISPLACE_FRAGMENT_SHADER = "hands_trail_displace";
   private static final String TRAIL_DISPLACE_UBO = "TrailDisplace";
   private static final String TRAIL_DISPLACE_SAMPLER_TRAIL = "TrailSampler";
   private static final String TRAIL_ENERGY_DISPLACE_PIPELINE_NAME = "templar/hands_trail_energy_displace";
   private static final String TRAIL_ENERGY_DISPLACE_VERTEX_SHADER = "hands_fullscreen";
   private static final String TRAIL_ENERGY_DISPLACE_FRAGMENT_SHADER = "hands_trail_energy_displace";
   private static final String TRAIL_ENERGY_DISPLACE_UBO = "TrailDisplace";
   private static final String TRAIL_ENERGY_DISPLACE_SAMPLER_TRAIL = "TrailSampler";
   private static final String TRAIL_FLAME_PIPELINE_NAME = "templar/hands_trail_flame";
   private static final String TRAIL_FLAME_VERTEX_SHADER = "hands_fullscreen";
   private static final String TRAIL_FLAME_FRAGMENT_SHADER = "hands_trail_flame";
   private static final String TRAIL_FLAME_UBO = "TrailFlame";
   private static final String TRAIL_FLAME_SAMPLER_BLOOM = "BloomSampler";
   private static final String TRAIL_ENERGY_PIPELINE_NAME = "templar/hands_trail_energy";
   private static final String TRAIL_ENERGY_VERTEX_SHADER = "hands_fullscreen";
   private static final String TRAIL_ENERGY_FRAGMENT_SHADER = "hands_trail_energy";
   private static final String TRAIL_ENERGY_UBO = "TrailEnergy";
   private static final String TRAIL_ENERGY_SAMPLER_BLOOM = "BloomSampler";
   private static final String TRAIL_RIBBON_DISPLACE_PIPELINE_NAME = "templar/hands_trail_ribbon_displace";
   private static final String TRAIL_RIBBON_DISPLACE_VERTEX_SHADER = "hands_fullscreen";
   private static final String TRAIL_RIBBON_DISPLACE_FRAGMENT_SHADER = "hands_trail_ribbon_displace";
   private static final String TRAIL_RIBBON_DISPLACE_UBO = "TrailDisplace";
   private static final String TRAIL_RIBBON_DISPLACE_SAMPLER_TRAIL = "TrailSampler";
   private static final String TRAIL_RIBBON_PIPELINE_NAME = "templar/hands_trail_ribbon";
   private static final String TRAIL_RIBBON_VERTEX_SHADER = "hands_fullscreen";
   private static final String TRAIL_RIBBON_FRAGMENT_SHADER = "hands_trail_ribbon";
   private static final String TRAIL_RIBBON_UBO = "TrailRibbon";
   private static final String TRAIL_RIBBON_SAMPLER_BLOOM = "BloomSampler";
   private static final String TRAIL_BLIT_PIPELINE_NAME = "templar/hands_trail_blit";
   private static final String TRAIL_BLIT_VERTEX_SHADER = "hands_fullscreen";
   private static final String TRAIL_BLIT_FRAGMENT_SHADER = "hands_trail_blit";
   private static final String TRAIL_BLIT_SAMPLER_TRAIL = "TrailSampler";
   private static final String PYRAMID_LABEL_BLOOM = "hands-bloom";
   private static final String PYRAMID_LABEL_ITEM_BLOOM = "hands-item-bloom";
   private static final String PYRAMID_LABEL_MIRROR = "hands-mirror";
   private static final float GLOW_STRENGTH_THRESHOLD = 0.001F;
   private static final float OUTER_GLOW_STRENGTH_THRESHOLD = 0.001F;
   private static final float OUTLINE_WIDTH_THRESHOLD = 0.001F;
   private static final float MIRROR_DISTORTION_THRESHOLD = 0.001F;
   private static final float MIRROR_BLUR_BASE = 0.6F;
   private static final float MIRROR_BLUR_SCALE = 3.8F;
   private static final float MIRROR_BLUR_FACTOR = 0.25F;
   private static final String TARGET_SUPPORT_LABEL = "hands-support";
   private static final float MAX_BLUR_RADIUS = 5.0F;
   private static final float SIGMA_BASE = 1.5F;
   private static final float SIGMA_SCALE = 2.5F;
   private static final float OUTLINE_BLOOM_SIGMA = 0.75F;
   private static final double FOV_HALF_FACTOR = 0.5;
   private static final String BUFFER_HANDS_DATA_LABEL = "handsData";
   private static final float SHADER_PATTERN_STRENGTH_THRESHOLD = 0.001F;
   private static final String COMPOSITE_BIND_HAND_SAMPLER = "HandSampler";
   private static final String COMPOSITE_BIND_HAND_MASK_SAMPLER = "HandMaskSampler";
   private static final String COMPOSITE_BIND_BLOOM_SAMPLER = "BloomSampler";
   private static final String COMPOSITE_BIND_HAND_SUPPORT_SAMPLER = "HandSupportSampler";
   private static final String COMPOSITE_BIND_HAND_DEPTH_SAMPLER = "HandDepthSampler";
   private static final String COMPOSITE_BIND_MASK_SAMPLER = "HandMaskSampler";
   private static final String COMPOSITE_BIND_BLURRED_SCENE_SAMPLER = "BlurredSceneSampler";
   private static final String COMPOSITE_BIND_HANDS_DATA_UBO = "HandsData";
   private static final String MASK_BIND_HAND_SAMPLER = "HandSampler";
   private static final String MASK_BIND_HAND_DEPTH_SAMPLER = "HandDepthSampler";
   private static final float PYRAMID_MIN_SIGMA = 0.75F;
   private static final String ITEM_COLOR_BIND_HAND_SAMPLER = "HandSampler";
   private static final String ITEM_COLOR_BIND_HAND_MASK_SAMPLER = "HandMaskSampler";
   private static final String PYRAMID_BIND_SAMPLER0 = "Sampler0";
   private static final String PYRAMID_BIND_HANDS_BLUR_UBO = "HandsBlur";
   private static final String BUFFER_OUTLINE_DATA_LABEL = "handsOutlineData";
   private static final String BUFFER_GLOW_DATA_LABEL = "handsGlowData";
   private static final String GLOW_BIND_BLOOM_SAMPLER = "BloomSampler";
   private static final String GLOW_BIND_HAND_MASK_SAMPLER = "HandMaskSampler";
   private static final String GLOW_BIND_HAND_SAMPLER = "HandSampler";
   private static final String GLOW_BIND_HANDS_GLOW_UBO = "HandsGlow";
   private static final float MAX_TRAIL_DELTA = 0.1F;
   private static final float NANOS_PER_SECOND = 1.0E9F;
   private static final float DEFAULT_TRAIL_DELTA = 0.016666668F;
   private static final long TRAIL_TIME_MODULO_NANOS = 100000000000L;
   private static final float TRAIL_PHASE_DIVISOR = 1.0E9F;
   private static final float TRAIL_OSCILLATION_FREQUENCY = (float) (Math.PI * 8.0 / 5.0);
   private static final float ENERGY_SPEED_FACTOR = 0.035F;
   private static final float ENERGY_WANDER_FACTOR = 0.018F;
   private static final float ANGLE_WRAP_MAX = 180.0F;
   private static final float DEGREES_FULL = 360.0F;
   private static final float ANGLE_WRAP_MIN = -180.0F;
   private static final float DEGREES_FULL_WRAP = 360.0F;
   private static final float CAMERA_PAN_LIMIT_NEG = -0.25F;
   private static final float CAMERA_PAN_LIMIT_POS = 0.25F;
   private static final float CAMERA_TILT_LIMIT_NEG = -0.25F;
   private static final float CAMERA_TILT_LIMIT_POS = 0.25F;
   private static final float RIBBON_SPEED_BASE = 0.045F;
   private static final float RIBBON_SPEED_MIN = 0.15F;
   private static final float ENERGY_SPEED_BASE = 0.048F;
   private static final float ENERGY_SPEED_MIN = 0.4F;
   private static final float SWING_PULSE_GAIN = 0.012F;
   private static final float SWING_PULSE_DECAY = 0.45F;
   private static final float ENERGY_WIDTH_FACTOR = 0.32F;
   private static final String BUFFER_TRAIL_DISPLACE_LABEL = "handsTrailDisplaceData";
   private static final String TRAIL_DISPLACE_BIND_TRAIL_SAMPLER = "TrailSampler";
   private static final String TRAIL_DISPLACE_BIND_UBO = "TrailDisplace";
   private static final String TRAIL_BLIT_BIND_TRAIL_SAMPLER = "TrailSampler";
   private static final String BUFFER_TRAIL_FLAME_LABEL = "handsTrailFlameData";
   private static final String TRAIL_FLAME_BIND_BLOOM_SAMPLER = "BloomSampler";
   private static final String TRAIL_FLAME_BIND_UBO = "TrailFlame";
   private static final String BUFFER_TRAIL_ENERGY_LABEL = "handsTrailEnergyData";
   private static final String TRAIL_ENERGY_BIND_BLOOM_SAMPLER = "BloomSampler";
   private static final String TRAIL_ENERGY_BIND_UBO = "TrailEnergy";
   private static final float RIBBON_MIN_OPACITY = 0.001F;
   private static final String BUFFER_TRAIL_RIBBON_LABEL = "handsTrailRibbonData";
   private static final String TRAIL_RIBBON_BIND_BLOOM_SAMPLER = "BloomSampler";
   private static final String TRAIL_RIBBON_BIND_UBO = "TrailRibbon";
   private static final float EATING_DEFAULT_TRAIL_SIZE = 0.15F;
   private static final float SWING_DEFAULT_TRAIL_SIZE = 0.15F;
   private static final float TRAIL_SMOOTHING_RATE = 16.0F;
   private static final String TARGET_TRAIL_A_LABEL = "hands-trail-a";
   private static final String TARGET_TRAIL_B_LABEL = "hands-trail-b";
   private static final String TARGET_MASK_LABEL = "hands-mask";
   private static final float COLOR_R_DIVISOR = 255.0F;
   private static final float COLOR_G_DIVISOR = 255.0F;
   private static final float COLOR_B_DIVISOR = 255.0F;
   private static final float COLOR_A_DIVISOR = 255.0F;
   private static final String PASS_TRAIL_RIBBON_LABEL = "handsTrailRibbon";
   private static final String PASS_TRAIL_ENERGY_LABEL = "handsTrailEnergy";
   private static final String PASS_TRAIL_FLAME_LABEL = "handsTrailFlame";
   private static final String PASS_TRAIL_BLIT_LABEL = "handsTrailBlit";
   private static final String PASS_TRAIL_DISPLACE_LABEL = "handsTrailDisplace";
   private static final String PASS_GLOW_OUTLINE_LABEL = "handsGlowOutline";
   private static final String PASS_OUTLINE_LABEL = "handsOutline";
   private static final String PASS_OUTER_GLOW_LABEL = "handsOuterGlow";
   private static final String PASS_BLUR_LABEL = "handsBlur";
   private static final String PASS_ITEM_COLOR_LABEL = "handsItemColor";
   private static final String PASS_MASK_LABEL = "handsMask";
   private static final String PASS_COMPOSITE_LABEL = "handsComposite";

   private void clearTrailTargets(CommandEncoder var1) {
      if (this.trailTargetA != null && this.trailTargetB != null) {
         var1.clearColorTexture(this.trailTargetA.getColorTexture(), new Vector4f(0.0F));
         var1.clearColorTexture(this.trailTargetB.getColorTexture(), new Vector4f(0.0F));
      }
   }

   private void ensureTrailTargets(int var1, int var2, CommandEncoder var3) {
      if (this.trailTargetA == null) {
         this.trailTargetA = new TextureTarget(TARGET_TRAIL_A_LABEL, var1, var2, false, GpuFormat.RGBA8_UNORM);
         this.trailTargetB = new TextureTarget(TARGET_TRAIL_B_LABEL, var1, var2, false, GpuFormat.RGBA8_UNORM);
         var3.clearColorTexture(this.trailTargetA.getColorTexture(), new Vector4f(0.0F));
         var3.clearColorTexture(this.trailTargetB.getColorTexture(), new Vector4f(0.0F));
      } else if (this.trailTargetA.width != var1 || this.trailTargetA.height != var2) {
         this.trailTargetA.resize(var1, var2);
         this.trailTargetB.resize(var1, var2);
         var3.clearColorTexture(this.trailTargetA.getColorTexture(), new Vector4f(0.0F));
         var3.clearColorTexture(this.trailTargetB.getColorTexture(), new Vector4f(0.0F));
      }
   }

   private void runFullscreenPass(RenderTarget var1, RenderTarget var2, RenderPipeline var3, GpuBuffer var4, CommandEncoder var5) {
      RenderPass var6 = var5.createRenderPass(() -> PASS_BLUR_LABEL, var2.getColorTextureView(), Optional.empty());

      try {
         var6.setPipeline(var3);
         var6.bindTexture(PYRAMID_BIND_SAMPLER0, var1.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
         if (var4 != null) {
            var6.setUniform(PYRAMID_BIND_HANDS_BLUR_UBO, var4);
         }

         var6.draw(3, 1, 0, 0);
      } catch (Throwable var10) {
         if (var6 != null) {
            try {
               var6.close();
            } catch (Throwable var9) {
               var10.addSuppressed(var9);
            }
         }

         throw var10;
      }

      if (var6 != null) {
         var6.close();
      }
   }

   private void drawTrailEnergy(CommandEncoder var1, RenderTarget var2, Hands var3, float var4, float var5) {
      MemoryStack var6 = MemoryStack.stackPush();

      try {
         Std140Builder var7 = Std140Builder.onStack(var6, 64)
            .putVec4(var3.getGlowBrightness(), var3.isAutoItemColor() ? 1.0F : 0.0F, 0.0F, var4)
            .putVec4(var5, var3.getEnergyBrightness(), var3.getEnergyPulse(), 0.0F);
         putColor(var7, var3.getGlowColor1());
         putColor(var7, var3.getGlowColor2OrMain());
         ByteBuffer var8 = var7.get();
         this.trailEnergyDataBuffer = this.ensureBuffer(this.trailEnergyDataBuffer, 64, BUFFER_TRAIL_ENERGY_LABEL);
         var1.writeToBuffer(this.trailEnergyDataBuffer.slice(), var8);
         RenderPass var9 = var1.createRenderPass(() -> PASS_TRAIL_ENERGY_LABEL, this.trailTargetB.getColorTextureView(), Optional.empty());

         try {
            var9.setPipeline(this.trailEnergyPipeline);
            var9.bindTexture(TRAIL_ENERGY_BIND_BLOOM_SAMPLER, var2.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            var9.setUniform(TRAIL_ENERGY_BIND_UBO, this.trailEnergyDataBuffer);
            var9.draw(3, 1, 0, 0);
         } catch (Throwable var14) {
            if (var9 != null) {
               try {
                  var9.close();
               } catch (Throwable var13) {
                  var14.addSuppressed(var13);
               }
            }

            throw var14;
         }

         if (var9 != null) {
            var9.close();
         }
      } catch (Throwable var15) {
         if (var6 != null) {
            try {
               var6.close();
            } catch (Throwable var12) {
               var15.addSuppressed(var12);
            }
         }

         throw var15;
      }

      if (var6 != null) {
         var6.close();
      }
   }

   private RenderTarget runBlurPyramid(
      RenderTarget var1, HandsRenderPipeline.BlurPyramid var2, int var3, float var4, boolean var5, RenderTarget var6, CommandEncoder var7
   ) {
      RenderTarget var8 = var1;

      for (int var9 = 0; var9 < var3; var9++) {
         int var10 = Math.max(2, (var8.width + 1) / 2);
         int var11 = Math.max(2, (var8.height + 1) / 2);
         if (var2.downsampleTargets.size() <= var9) {
            var2.downsampleTargets.add(null);
         }

         RenderTarget var12 = this.ensureRenderTarget(var2.downsampleTargets.get(var9), var2.name + var9, var10, var11, var2.format);
         var2.downsampleTargets.set(var9, var12);
         if (var6 != null && var9 == 0) {
            this.applyItemColor(var6, var12, var7);
         } else {
            this.runFullscreenPass(var8, var12, var2.isSingleChannel ? this.downsampleMaskPipeline : (var2 == this.itemBloomPyramid ? this.downsampleItemPipeline : this.downsampleScenePipeline), null, var7);
         }

         var8 = var12;
      }

      if (var2 != this.mirrorPyramid && var3 == 1 && var4 <= PYRAMID_MIN_SIGMA) {
         return var8;
      } else {
         var2.scratchTarget = this.ensureRenderTarget(var2.scratchTarget, var2.name + "", var8.width, var8.height, var2.format);
         this.ensureGaussianBuffers(var2, var8.width, var8.height, var4, var7);
         RenderPipeline var13 = var2.isSingleChannel ? this.gaussianMaskPipeline : (var2 == this.itemBloomPyramid ? this.gaussianItemPipeline : this.gaussianScenePipeline);
         this.runFullscreenPass(var8, var2.scratchTarget, var13, var2.horizontalBuffer, var7);
         this.runFullscreenPass(var2.scratchTarget, var8, var13, var2.verticalBuffer, var7);
         if (var5 && var3 > 1) {
            RenderTarget var14 = var2.downsampleTargets.getFirst();
            this.runFullscreenPass(var8, var14, var2 == this.itemBloomPyramid ? this.upsampleItemPipeline : this.upsampleMaskPipeline, null, var7);
            return var14;
         } else {
            return var8;
         }
      }
   }

   private static RenderPipeline buildFullscreenPipeline(String var0, GpuFormat var1, boolean var2) {
      boolean var3 = var1 == GpuFormat.R8_UNORM;
      PipelineBuilder var4 = PipelineBuilder.create()
         .withLabel(var0 + (var3 ? PIPELINE_SUFFIX_MASK : (var1 == GpuFormat.RGBA16_FLOAT ? PIPELINE_SUFFIX_ITEM : PIPELINE_SUFFIX_SCENE)))
         .withPixelFormat(var1)
         .withVertex(IdentifierFactory.createShaderId(PYRAMID_VERTEX_SHADER))
         .withFragment(IdentifierFactory.createShaderId(var0))
         .withDepthTest(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCulling(false)
         .withoutBlend()
         .withVertexLayout(PipelineBuilder.EMPTY_VERTEX_FORMAT, PrimitiveTopology.TRIANGLES)
         .withTextureSampler(PYRAMID_SAMPLER0);
      if (var3) {
         var4.withDefine(DEFINE_HANDS_MASK);
      }

      if (var2) {
         var4.withUniformBlock(PYRAMID_UBO_HANDS_BLUR, UniformType.UNIFORM_BUFFER);
      }

      return var4.buildPipeline();
   }

   public void dispose() {
      if (this.handMaskTarget != null) {
         this.handMaskTarget.destroyBuffers();
      }

      if (this.handSupportTarget != null) {
         this.handSupportTarget.destroyBuffers();
      }

      this.handMaskTarget = null;
      this.handSupportTarget = null;
      this.disposePyramid(this.bloomPyramid);
      this.disposePyramid(this.itemBloomPyramid);
      this.disposePyramid(this.mirrorPyramid);
      if (this.trailTargetA != null) {
         this.trailTargetA.destroyBuffers();
      }

      if (this.trailTargetB != null) {
         this.trailTargetB.destroyBuffers();
      }

      this.trailTargetA = null;
      this.trailTargetB = null;
      this.resetAnimationState();
      this.trailMode = -1;
      this.usesItemBloom = false;
      this.glowPassState.invalidate();
      this.outlinePassState.invalidate();
      this.closeBuffer(this.handsDataBuffer);
      this.closeBuffer(this.glowDataBuffer);
      this.closeBuffer(this.outlineDataBuffer);
      this.closeBuffer(this.trailDisplaceDataBuffer);
      this.closeBuffer(this.trailFlameDataBuffer);
      this.closeBuffer(this.trailEnergyDataBuffer);
      this.closeBuffer(this.trailRibbonDataBuffer);
      this.handsDataBuffer = null;
      this.glowDataBuffer = null;
      this.outlineDataBuffer = null;
      this.trailDisplaceDataBuffer = null;
      this.trailFlameDataBuffer = null;
      this.trailEnergyDataBuffer = null;
      this.trailRibbonDataBuffer = null;
   }

   private static Std140Builder putColor(Std140Builder var0, int var1) {
      return var0.putVec4((var1 >>> 16 & 0xFF) / COLOR_R_DIVISOR, (var1 >>> 8 & 0xFF) / COLOR_G_DIVISOR, (var1 & 0xFF) / COLOR_B_DIVISOR, (var1 >>> 24 & 0xFF) / COLOR_A_DIVISOR);
   }

   private RenderTarget blurScene(RenderTarget var1, HandsRenderPipeline.BlurPyramid var2, int var3, float var4, boolean var5, CommandEncoder var6) {
      return this.runBlurPyramid(var1, var2, var3, var4, var5, null, var6);
   }

   private static RenderPipeline buildBlurPipeline(String var0, boolean var1, boolean var2) {
      return buildFullscreenPipeline(var0, var1 ? GpuFormat.R8_UNORM : GpuFormat.RGBA8_UNORM, var2);
   }

   private void ensureMaskTarget(int var1, int var2) {
      if (this.handMaskTarget == null) {
         this.handMaskTarget = new HandsRenderPipeline.R8RenderTarget(TARGET_MASK_LABEL, var1, var2);
      } else if (this.handMaskTarget.width != var1 || this.handMaskTarget.height != var2) {
         this.handMaskTarget.resize(var1, var2);
         this.glowPassState.invalidate();
         this.outlinePassState.invalidate();
      }
   }

   private void updateTrailState(Hands var1, Minecraft var2, float var3) {
      float var4 = var1.getRibbonLength();
      float var5 = 1.0F;
      boolean var6 = false;
      if (var2.player != null && var2.player.isUsingItem()) {
         ItemUseAnimation var7 = var2.player.getUseItem().getUseAnimation();
         var6 = var7 == ItemUseAnimation.EAT || var7 == ItemUseAnimation.DRINK;
      }

      if (var6) {
         var4 = var1.isRibbonOnEat() ? var1.getEatLength() : EATING_DEFAULT_TRAIL_SIZE;
         var5 = var1.isRibbonOnEat() ? var1.getEatForce() : 0.0F;
      } else if (var2.player != null && var2.player.swinging) {
         var4 = var1.isRibbonOnHit() ? var1.getHitLength() : SWING_DEFAULT_TRAIL_SIZE;
         var5 = var1.isRibbonOnHit() ? var1.getHitForce() : 0.0F;
      }

      float var8 = this.hasTrailHistory ? (float)(-Math.expm1(-var3 * TRAIL_SMOOTHING_RATE)) : 1.0F;
      this.trailSize = this.trailSize + (var4 - this.trailSize) * var8;
      this.trailIntensity = this.trailIntensity + (var5 - this.trailIntensity) * var8;
      this.hasTrailHistory = true;
      this.trailAge = this.trailAge + var3 * var1.getWaveSpeed();
      this.trailFrame = this.trailFrame + 1 & 4095;
   }

   private void captureHandMask(RenderTarget var1, CommandEncoder var2) {
      RenderPass var3 = var2.createRenderPass(() -> PASS_MASK_LABEL, this.handMaskTarget.getColorTextureView(), Optional.empty());

      try {
         var3.setPipeline(this.maskPipeline);
         var3.bindTexture(MASK_BIND_HAND_SAMPLER, var1.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
         var3.bindTexture(MASK_BIND_HAND_DEPTH_SAMPLER, var1.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
         var3.draw(3, 1, 0, 0);
      } catch (Throwable var7) {
         if (var3 != null) {
            try {
               var3.close();
            } catch (Throwable var6) {
               var7.addSuppressed(var6);
            }
         }

         throw var7;
      }

      if (var3 != null) {
         var3.close();
      }
   }

   private RenderTarget ensureRenderTarget(RenderTarget var1, String var2, int var3, int var4, GpuFormat var5) {
      if (var1 == null) {
         return (RenderTarget)(var5 == GpuFormat.R8_UNORM
            ? new HandsRenderPipeline.R8RenderTarget(var2, var3, var4)
            : new TextureTarget(var2, var3, var4, false, var5));
      }

      if (var1.width != var3 || var1.height != var4) {
         var1.resize(var3, var4);
      }

      return var1;
   }

   private void drawTrailFlame(CommandEncoder var1, RenderTarget var2, Hands var3, float var4) {
      MemoryStack var5 = MemoryStack.stackPush();

      try {
         Std140Builder var6 = Std140Builder.onStack(var5, 48).putVec4(var3.getGlowBrightness(), var3.isAutoItemColor() ? 1.0F : 0.0F, 0.0F, var4);
         putColor(var6, var3.getGlowColor1());
         putColor(var6, var3.getGlowColor2OrMain());
         ByteBuffer var7 = var6.get();
         this.trailFlameDataBuffer = this.ensureBuffer(this.trailFlameDataBuffer, 48, BUFFER_TRAIL_FLAME_LABEL);
         var1.writeToBuffer(this.trailFlameDataBuffer.slice(), var7);
         RenderPass var8 = var1.createRenderPass(() -> PASS_TRAIL_FLAME_LABEL, this.trailTargetB.getColorTextureView(), Optional.empty());

         try {
            var8.setPipeline(this.trailFlamePipeline);
            var8.bindTexture(TRAIL_FLAME_BIND_BLOOM_SAMPLER, var2.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            var8.setUniform(TRAIL_FLAME_BIND_UBO, this.trailFlameDataBuffer);
            var8.draw(3, 1, 0, 0);
         } catch (Throwable var13) {
            if (var8 != null) {
               try {
                  var8.close();
               } catch (Throwable var12) {
                  var13.addSuppressed(var12);
               }
            }

            throw var13;
         }

         if (var8 != null) {
            var8.close();
         }
      } catch (Throwable var14) {
         if (var5 != null) {
            try {
               var5.close();
            } catch (Throwable var11) {
               var14.addSuppressed(var11);
            }
         }

         throw var14;
      }

      if (var5 != null) {
         var5.close();
      }
   }

   private void drawTrail(RenderTarget var1, RenderTarget var2, Hands var3, CommandEncoder var4) {
      this.ensureTrailTargets(var1.width, var1.height, var4);
      boolean var5 = var3.isEnergyTrail();
      boolean var6 = var3.isRibbonTrail();
      if (this.trailMode != var3.getTrailModeIndexOr2()) {
         this.clearTrailTargets(var4);
         this.trailMode = var3.getTrailModeIndexOr2();
         this.resetAnimationState();
      }

      long var7 = System.nanoTime();
      float var9 = this.lastTrailTimeNanos > 0L ? Math.min(MAX_TRAIL_DELTA, (float)(var7 - this.lastTrailTimeNanos) / NANOS_PER_SECOND) : DEFAULT_TRAIL_DELTA;
      this.lastTrailTimeNanos = var7;
      float var10 = var9;
      float var11 = (float)(var7 % TRAIL_TIME_MODULO_NANOS) / TRAIL_PHASE_DIVISOR;
      Minecraft var12 = Minecraft.getInstance();
      if (var6) {
         this.updateTrailState(var3, var12, var10);
         var11 = (float)this.trailAge;
      }

      float var13 = TRAIL_OSCILLATION_FREQUENCY;
      float var14 = var3.getEnergyMovement();
      float var15 = var6 ? var3.getRibbonRiseOr2() : (var5 ? ENERGY_SPEED_FACTOR * var14 : var3.getRise());
      float var16 = var6 ? 0.0F : (var5 ? ENERGY_WANDER_FACTOR * var14 : var3.getSway());
      float var17 = var6 ? var3.getRibbonBehindCameraForce() : (var5 ? var3.getTrailBehindCamera() : var3.getCameraTrailOffset());
      float var18 = var15 * var10;
      float var19 = ((float)Math.sin(var11 * var13) - (float)Math.sin((var11 - var10) * var13)) * var16;
      float var20 = 0.0F;
      float var21 = 0.0F;
      Camera var22 = var12.gameRenderer != null ? var12.gameRenderer.mainCamera() : null;
      if (var22 != null) {
         float var23 = var22.yRot();
         float var24 = var22.xRot();
         if (this.hasCameraHistory) {
            float var25 = var23 - this.lastCameraYaw;

            while (var25 > ANGLE_WRAP_MAX) {
               var25 -= DEGREES_FULL;
            }

            while (var25 < ANGLE_WRAP_MIN) {
               var25 += DEGREES_FULL_WRAP;
            }

            float var26 = var24 - this.lastCameraPitch;
            float var27 = Math.max(1.0F, ((Integer)var12.options.fov().get()).intValue());
            var20 = Math.clamp(-(var25 / var27) * var17, CAMERA_PAN_LIMIT_NEG, CAMERA_PAN_LIMIT_POS);
            var21 = Math.clamp(var26 / var27 * var17, CAMERA_TILT_LIMIT_NEG, CAMERA_TILT_LIMIT_POS);
         }

         this.lastCameraYaw = var23;
         this.lastCameraPitch = var24;
         this.hasCameraHistory = true;
      }

      boolean var39 = var12.player != null && var12.player.swinging;
      boolean var40 = var3.isNormalTrail() && var3.isBlowOnHitEnabled() && var39 && !this.wasSwinging;
      this.wasSwinging = var39;
      if (var40) {
         this.swingPulse = 1.0F;
      }

      float var41 = (var6 ? RIBBON_SPEED_BASE / Math.max(RIBBON_SPEED_MIN, this.trailSize) : (var5 ? ENERGY_SPEED_BASE / Math.max(ENERGY_SPEED_MIN, var3.getEnergyLength()) : var3.getFadeSpeed()))
         + this.swingPulse * var3.getBlowForce() * SWING_PULSE_GAIN;
      this.swingPulse = Math.max(0.0F, this.swingPulse - var10 / SWING_PULSE_DECAY);
      float var42 = var6 ? var3.getRibbonBend() : (var5 ? ENERGY_WIDTH_FACTOR * var14 : var3.getTurbulenceOr0());
      float var43 = !var6 && !var5 ? var3.getFlicker() : 0.0F;
      MemoryStack var28 = MemoryStack.stackPush();

      try {
         ByteBuffer var29 = Std140Builder.onStack(var28, 48)
            .putVec2(var19 + var20, var18 + var21)
            .putVec2(this.trailTargetA.width, this.trailTargetA.height)
            .putVec4(var41, var11, var10, var42)
            .putVec4(var6 ? var3.getWaveSpeed() : var43, var6 ? this.trailFrame : 0.0F, 0.0F, 0.0F)
            .get();
         this.trailDisplaceDataBuffer = this.ensureBuffer(this.trailDisplaceDataBuffer, 48, BUFFER_TRAIL_DISPLACE_LABEL);
         var4.writeToBuffer(this.trailDisplaceDataBuffer.slice(), var29);
         RenderPass var30 = var4.createRenderPass(() -> PASS_TRAIL_DISPLACE_LABEL, this.trailTargetB.getColorTextureView(), Optional.of(new Vector4f(0.0F)));

         try {
            var30.setPipeline(var6 ? this.trailRibbonDisplacePipeline : (var5 ? this.trailEnergyDisplacePipeline : this.trailDisplacePipeline));
            var30.bindTexture(TRAIL_DISPLACE_BIND_TRAIL_SAMPLER, this.trailTargetA.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            var30.setUniform(TRAIL_DISPLACE_BIND_UBO, this.trailDisplaceDataBuffer);
            var30.draw(3, 1, 0, 0);
         } catch (Throwable var37) {
            if (var30 != null) {
               try {
                  var30.close();
               } catch (Throwable var35) {
                  var37.addSuppressed(var35);
               }
            }

            throw var37;
         }

         if (var30 != null) {
            var30.close();
         }
      } catch (Throwable var38) {
         if (var28 != null) {
            try {
               var28.close();
            } catch (Throwable var34) {
               var38.addSuppressed(var34);
            }
         }

         throw var38;
      }

      if (var28 != null) {
         var28.close();
      }

      if (var6) {
         this.drawTrailRibbon(var4, var1, var3, var10, var11);
      } else if (var5) {
         this.drawTrailEnergy(var4, var1, var3, var10, var11);
      } else {
         this.drawTrailFlame(var4, var1, var3, var10);
      }

      RenderPass var44 = var4.createRenderPass(() -> PASS_TRAIL_BLIT_LABEL, var2.getColorTextureView(), Optional.empty());

      try {
         var44.setPipeline(this.trailBlitPipeline);
         var44.bindTexture(TRAIL_BLIT_BIND_TRAIL_SAMPLER, this.trailTargetB.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
         var44.draw(3, 1, 0, 0);
      } catch (Throwable var36) {
         if (var44 != null) {
            try {
               var44.close();
            } catch (Throwable var33) {
               var36.addSuppressed(var33);
            }
         }

         throw var36;
      }

      if (var44 != null) {
         var44.close();
      }

      TextureTarget var45 = this.trailTargetA;
      this.trailTargetA = this.trailTargetB;
      this.trailTargetB = var45;
   }

   private void disposePyramid(HandsRenderPipeline.BlurPyramid var1) {
      for (RenderTarget var3 : var1.downsampleTargets) {
         var3.destroyBuffers();
      }

      var1.downsampleTargets.clear();
      if (var1.scratchTarget != null) {
         var1.scratchTarget.destroyBuffers();
      }

      var1.scratchTarget = null;
      this.closeBuffer(var1.horizontalBuffer);
      this.closeBuffer(var1.verticalBuffer);
      var1.horizontalBuffer = null;
      var1.verticalBuffer = null;
      var1.stateSigma = Float.NaN;
   }

   private void resetAnimationState() {
      this.lastTrailTimeNanos = 0L;
      this.swingPulse = 0.0F;
      this.wasSwinging = false;
      this.hasCameraHistory = false;
      this.trailAge = 0.0;
      this.trailFrame = 0;
      this.hasTrailHistory = false;
   }

   private void closeBuffer(GpuBuffer var1) {
      if (var1 != null && !var1.isClosed()) {
         var1.close();
      }
   }

   public void render(RenderTarget var1, RenderTarget var2, Hands var3) {
      CommandEncoder var4 = RenderSystem.getDevice().createCommandEncoder();
      if (this.usesItemBloom != var3.isAutoItemColor()) {
         this.usesItemBloom = var3.isAutoItemColor();
         this.glowPassState.invalidate();
         this.outlinePassState.invalidate();
         this.clearTrailTargets(var4);
         this.disposePyramid(this.usesItemBloom ? this.bloomPyramid : this.itemBloomPyramid);
      }

      boolean var5 = var3.isMirrorMode();
      boolean var6 = var3.isTrailActive();
      boolean var7 = var3.isGlowEnabled() && var3.getGlowBrightness() > GLOW_STRENGTH_THRESHOLD;
      boolean var8 = var3.isGlowEnabled() && (var7 || var3.getInnerGlowStrength() > OUTER_GLOW_STRENGTH_THRESHOLD || var6);
      int var9 = var3.getOutlineColorOrMinus1();
      boolean var10 = var3.isOutlineEnabled() && var3.getOutlineThickness() > OUTLINE_WIDTH_THRESHOLD && var9 >>> 24 != 0;
      boolean var11 = var7 && var10 && var9 >>> 24 == 255;
      RenderTarget var12 = var1;
      if (var5 && var3.getBlendStrength() > MIRROR_DISTORTION_THRESHOLD) {
         var12 = this.blurScene(var2, this.mirrorPyramid, 2, (MIRROR_BLUR_BASE + var3.getBlurStrength() * MIRROR_BLUR_SCALE) * MIRROR_BLUR_FACTOR, false, var4);
      }

      this.ensureMaskTarget(var1.width, var1.height);
      this.captureHandMask(var1, var4);
      boolean var13 = var3.isNothingMode();
      if (!var13) {
         this.handSupportTarget = this.ensureSupportTarget(this.handSupportTarget, TARGET_SUPPORT_LABEL, Math.max(2, (var1.width + 1) / 2), Math.max(2, (var1.height + 1) / 2), true);
         this.runFullscreenPass(this.handMaskTarget, this.handSupportTarget, this.supportPipeline, null, var4);
      }

      if (!var6 && this.trailMode != -1) {
         this.clearTrailTargets(var4);
         this.trailMode = -1;
         this.resetAnimationState();
      }

      RenderTarget var14 = null;
      if (var8) {
         float var15 = Math.clamp(var3.getGlowBlur(), 1.0F, MAX_BLUR_RADIUS);
          int var16 = var15 <= 1.0F ? 1 : 2;
         float var17 = (SIGMA_BASE + (var15 - 1.0F) * SIGMA_SCALE) / (1 << var16);
         var14 = this.buildBloom(var1, var3, var16, var17, var6, var4);
         if (var6) {
            this.drawTrail(var14, var2, var3, var4);
         }

         if (var7 && !var11) {
            this.renderGlowPass(var14, this.handMaskTarget, var1, var2, var3, true, false, this.outerGlowPipeline, var4);
         }
      }

      if (var10) {
         if (var14 == null) {
            var14 = this.buildBloom(var1, var3, 1, OUTLINE_BLOOM_SIGMA, false, var4);
         }

         this.renderGlowPass(var14, this.handMaskTarget, var1, var2, var3, var11, true, var11 ? this.glowOutlinePipeline : this.outlinePipeline, var4);
      }

      MemoryStack var25 = MemoryStack.stackPush();

      try {
         float var27 = ((Integer)Minecraft.getInstance().options.fov().get()).intValue();
         float var30 = (float)Math.tan(Math.toRadians(var27) * FOV_HALF_FACTOR);
         float var18 = (float)var2.width / Math.max(1, var2.height);
         Std140Builder var19 = Std140Builder.onStack(var25, 240)
            .putVec4(var3.getModeIndex(), var3.getShaderStyleIndex(), var3.getTimeSecondsOr0(), var3.getShaderSpeed())
            .putVec4(var3.getShaderScale(), var3.getShaderGlow(), var3.getShaderOpacityOr1(), var3.getShaderShadowStrength())
            .putVec4(var3.isStarsEnabled() ? 1.0F : 0.0F, var3.isKeepShaderShadows() ? 1.0F : 0.0F, var3.isRainbowEnabled() ? 1.0F : 0.0F, var3.isKeepShadows() ? 1.0F : 0.0F)
            .putVec4(var3.getFillOpacity(), var3.getShadowStrengthOr0(), var3.getRainbowSpeed(), var3.getRainbowScale())
            .putVec4(var3.getBlendStrength(), var3.getMirrorDistortionOrBlur(), var8 ? 1.0F : 0.0F, var3.getGlowBlur())
            .putVec4(var3.getGlowBrightness(), var3.isAutoItemColor() ? 1.0F : 0.0F, 0.0F, var3.getInnerGlowStrength())
            .putVec4(var18, var30, var3.getShaderQualityLevel(), var3.getBlurStrength());
         putColor(var19, var3.getShaderColor1());
         putColor(var19, var3.getShaderColor2OrMain());
         putColor(var19, var3.getFillColor());
         putColor(var19, var3.getThemeMainColorInt());
         putColor(var19, var3.getGlowColor1());
         putColor(var19, var3.getGlowColor2OrMain());
         ByteBuffer var20 = var19.putVec2(var1.width, var1.height).get();
         this.handsDataBuffer = this.ensureBuffer(this.handsDataBuffer, 240, BUFFER_HANDS_DATA_LABEL);
         var4.writeToBuffer(this.handsDataBuffer.slice(), var20);
      } catch (Throwable var23) {
         if (var25 != null) {
            try {
               var25.close();
            } catch (Throwable var22) {
               var23.addSuppressed(var22);
            }
         }

         throw var23;
      }

      if (var25 != null) {
         var25.close();
      }

      RenderPipeline var26 = var13 ? this.nothingCompositePipeline : this.baseCompositePipeline;
      if (!var13 && var3.isShaderMode() && var3.getShaderOpacityOr1() > SHADER_PATTERN_STRENGTH_THRESHOLD) {
         int var28 = Math.clamp(var3.getShaderStyleIndex(), 0, this.compositeStylePipelines.length - 1);
         if (this.compositeStylePipelines[var28] == null) {
            this.compositeStylePipelines[var28] = buildCompositePipeline(var28);
         }

         var26 = this.compositeStylePipelines[var28];
      }

      RenderPass var29 = var4.createRenderPass(() -> PASS_COMPOSITE_LABEL, var2.getColorTextureView(), Optional.empty());

       try {
          var29.setPipeline(var26);
          RenderSystem.bindDefaultUniforms(var29);
         var29.bindTexture(COMPOSITE_BIND_HAND_SAMPLER, var1.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
         if (var13) {
            var29.bindTexture(COMPOSITE_BIND_HAND_MASK_SAMPLER, this.handMaskTarget.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
         }

         var29.bindTexture(
            COMPOSITE_BIND_BLOOM_SAMPLER, (var14 != null ? var14 : this.handMaskTarget).getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)
         );
         if (!var13) {
            var29.bindTexture(COMPOSITE_BIND_HAND_SUPPORT_SAMPLER, this.handSupportTarget.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            var29.bindTexture(COMPOSITE_BIND_HAND_DEPTH_SAMPLER, var1.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            var29.bindTexture(COMPOSITE_BIND_MASK_SAMPLER, this.handMaskTarget.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            var29.bindTexture(COMPOSITE_BIND_BLURRED_SCENE_SAMPLER, var12.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
         }

         var29.setUniform(COMPOSITE_BIND_HANDS_DATA_UBO, this.handsDataBuffer);
          var29.draw(3, 1, 0, 0);
      } catch (Throwable var24) {
         if (var29 != null) {
            try {
               var29.close();
            } catch (Throwable var21) {
               var24.addSuppressed(var21);
            }
         }

         throw var24;
      }

      if (var29 != null) {
         var29.close();
      }
   }

   private RenderTarget ensureSupportTarget(RenderTarget var1, String var2, int var3, int var4, boolean var5) {
      return this.ensureRenderTarget(var1, var2, var3, var4, var5 ? GpuFormat.R8_UNORM : GpuFormat.RGBA8_UNORM);
   }

   private static RenderPipeline buildCompositePipeline(int var0) {
      PipelineBuilder var1 = PipelineBuilder.create()
         .withLabel((var0 < 0 ? PIPELINE_NAME_BASE : var0) + "")
         .withVertex(IdentifierFactory.createShaderId(COMPOSITE_VERTEX_SHADER))
         .withFragment(IdentifierFactory.createShaderId(COMPOSITE_FRAGMENT_SHADER))
         .withDepthTest(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCulling(false)
         .withColorMask(true, true)
         .withBlend(BlendFunction.TRANSLUCENT)
         .withVertexLayout(PipelineBuilder.EMPTY_VERTEX_FORMAT, PrimitiveTopology.TRIANGLES)
         .withUniformBlock(COMPOSITE_UBO_HANDS_DATA, UniformType.UNIFORM_BUFFER)
         .withTextureSampler(COMPOSITE_SAMPLER_HAND)
         .withTextureSampler(COMPOSITE_SAMPLER_HAND_DEPTH)
         .withTextureSampler(COMPOSITE_SAMPLER_HAND_MASK)
         .withTextureSampler(COMPOSITE_SAMPLER_HAND_SUPPORT)
         .withTextureSampler(COMPOSITE_SAMPLER_BLURRED_SCENE)
         .withTextureSampler(COMPOSITE_SAMPLER_BLOOM);
      var1.withDefine(DEFINE_HANDS_STYLE, var0);
      return var1.buildPipeline();
   }

   private void ensureGaussianBuffers(HandsRenderPipeline.BlurPyramid var1, int var2, int var3, float var4, CommandEncoder var5) {
      boolean var6 = var1.horizontalBuffer != null && !var1.horizontalBuffer.isClosed() && var1.verticalBuffer != null && !var1.verticalBuffer.isClosed();
      if (!var6 || var1.stateWidth != var2 || var1.stateHeight != var3 || Float.compare(var1.stateSigma, var4) != 0) {
         var1.horizontalBuffer = this.ensureBuffer(var1.horizontalBuffer, 48, var1.name + "");
         var1.verticalBuffer = this.ensureBuffer(var1.verticalBuffer, 48, var1.name + "");
         float[] var7 = new float[7];
         float var8 = 1.0F;
         var7[0] = 1.0F;

         for (int var9 = 1; var9 < var7.length; var9++) {
            var7[var9] = (float)Math.exp(-(var9 * var9) / (2.0F * var4 * var4));
            var8 += var7[var9] * 2.0F;
         }

         float[] var16 = new float[3];
         float[] var10 = new float[3];

         for (int var11 = 0; var11 < var10.length; var11++) {
            int var12 = var11 * 2 + 1;
            float var13 = var7[var12] + var7[var12 + 1];
            var16[var11] = var12 + (var13 > 0.0F ? var7[var12 + 1] / var13 : 0.0F);
            var10[var11] = var13 / var8;
         }

         MemoryStack var17 = MemoryStack.stackPush();

         try {
            for (int var18 = 0; var18 < 2; var18++) {
               ByteBuffer var19 = Std140Builder.onStack(var17, 48)
                  .putVec4(var18 == 0 ? 1.0F / var2 : 0.0F, var18 == 1 ? 1.0F / var3 : 0.0F, 0.0F, 0.0F)
                  .putVec4(1.0F / var8, var10[0], var10[1], var10[2])
                  .putVec4(var16[0], var16[1], var16[2], 0.0F)
                  .get();
               var5.writeToBuffer((var18 == 0 ? var1.horizontalBuffer : var1.verticalBuffer).slice(), var19);
            }
         } catch (Throwable var15) {
            if (var17 != null) {
               try {
                  var17.close();
               } catch (Throwable var14) {
                  var15.addSuppressed(var14);
               }
            }

            throw var15;
         }

         if (var17 != null) {
            var17.close();
         }

         var1.stateWidth = var2;
         var1.stateHeight = var3;
         var1.stateSigma = var4;
      }
   }

   private void renderGlowPass(
      RenderTarget var1,
      RenderTarget var2,
      RenderTarget var3,
      RenderTarget var4,
      Hands var5,
      boolean var6,
      boolean var7,
      RenderPipeline var8,
      CommandEncoder var9
   ) {
      float var10 = var6 ? var5.getGlowBrightness() : 0.0F;
      int var11 = var5.getGlowColor1();
      int var12 = var5.getGlowColor2OrMain();
      int var13 = var5.getOutlineColorOrMinus1();
      float var14 = var7 ? var5.getOutlineThickness() : 0.0F;
      GpuBuffer var15 = var7 ? this.outlineDataBuffer : this.glowDataBuffer;
      GpuBuffer var16 = this.ensureBuffer(var15, 80, var7 ? BUFFER_OUTLINE_DATA_LABEL : BUFFER_GLOW_DATA_LABEL);
      HandsRenderPipeline.GlowPassState var17 = var7 ? this.outlinePassState : this.glowPassState;
      if (var16 != var15 || !var17.matches(var10, var11, var12, var13, var2.width, var2.height, var14, var7)) {
         MemoryStack var18 = MemoryStack.stackPush();

         try {
            Std140Builder var19 = Std140Builder.onStack(var18, 80).putVec4(var10, var5.isAutoItemColor() ? 1.0F : 0.0F, 0.0F, 0.0F);
            putColor(var19, var11);
            putColor(var19, var12);
            putColor(var19, var13);
            ByteBuffer var20 = var19.putVec4(var2.width, var2.height, var14, var7 ? 1.0F : 0.0F).get();
            var9.writeToBuffer(var16.slice(), var20);
         } catch (Throwable var23) {
            if (var18 != null) {
               try {
                  var18.close();
               } catch (Throwable var22) {
                  var23.addSuppressed(var22);
               }
            }

            throw var23;
         }

         if (var18 != null) {
            var18.close();
         }

         var17.recordState(var10, var11, var12, var13, var2.width, var2.height, var14, var7);
      }

      if (var7) {
         this.outlineDataBuffer = var16;
      } else {
         this.glowDataBuffer = var16;
      }

      RenderPass var25 = var9.createRenderPass(() -> var6 && var7 ? PASS_GLOW_OUTLINE_LABEL : (var7 ? PASS_OUTLINE_LABEL : PASS_OUTER_GLOW_LABEL), var4.getColorTextureView(), Optional.empty());

      try {
         var25.setPipeline(var8);
         var25.bindTexture(GLOW_BIND_BLOOM_SAMPLER, var1.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
         var25.bindTexture(GLOW_BIND_HAND_MASK_SAMPLER, var2.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
         if (var7) {
            var25.bindTexture(GLOW_BIND_HAND_SAMPLER, var3.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
         }

         var25.setUniform(GLOW_BIND_HANDS_GLOW_UBO, var16);
         var25.draw(3, 1, 0, 0);
      } catch (Throwable var24) {
         if (var25 != null) {
            try {
               var25.close();
            } catch (Throwable var21) {
               var24.addSuppressed(var21);
            }
         }

         throw var24;
      }

      if (var25 != null) {
         var25.close();
      }
   }

   private void applyItemColor(RenderTarget var1, RenderTarget var2, CommandEncoder var3) {
      RenderPass var4 = var3.createRenderPass(() -> PASS_ITEM_COLOR_LABEL, var2.getColorTextureView(), Optional.empty());

      try {
         var4.setPipeline(this.itemColorPipeline);
         var4.bindTexture(ITEM_COLOR_BIND_HAND_SAMPLER, var1.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
         var4.bindTexture(ITEM_COLOR_BIND_HAND_MASK_SAMPLER, this.handMaskTarget.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
         var4.draw(3, 1, 0, 0);
      } catch (Throwable var8) {
         if (var4 != null) {
            try {
               var4.close();
            } catch (Throwable var7) {
               var8.addSuppressed(var7);
            }
         }

         throw var8;
      }

      if (var4 != null) {
         var4.close();
      }
   }

   private HandsRenderPipeline() {
      this.nothingCompositePipeline = PipelineBuilder.create()
         .withLabel(NOTHING_COMPOSITE_PIPELINE_NAME)
         .withVertex(IdentifierFactory.createShaderId(NOTHING_COMPOSITE_VERTEX_SHADER))
         .withFragment(IdentifierFactory.createShaderId(NOTHING_COMPOSITE_FRAGMENT_SHADER))
         .withDepthTest(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCulling(false)
         .withColorMask(true, true)
         .withBlend(BlendFunction.TRANSLUCENT)
         .withVertexLayout(PipelineBuilder.EMPTY_VERTEX_FORMAT, PrimitiveTopology.TRIANGLES)
         .withUniformBlock(NOTHING_COMPOSITE_UBO_HANDS_DATA, UniformType.UNIFORM_BUFFER)
         .withTextureSampler(NOTHING_COMPOSITE_SAMPLER_HAND)
         .withTextureSampler(NOTHING_COMPOSITE_SAMPLER_HAND_MASK)
         .withTextureSampler(NOTHING_COMPOSITE_SAMPLER_BLOOM)
         .buildPipeline();
      this.maskPipeline = PipelineBuilder.create()
         .withLabel(MASK_PIPELINE_NAME)
         .withPixelFormat(GpuFormat.R8_UNORM)
         .withVertex(IdentifierFactory.createShaderId(MASK_VERTEX_SHADER))
         .withFragment(IdentifierFactory.createShaderId(MASK_FRAGMENT_SHADER))
         .withDepthTest(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCulling(false)
         .withoutBlend()
         .withVertexLayout(PipelineBuilder.EMPTY_VERTEX_FORMAT, PrimitiveTopology.TRIANGLES)
         .withTextureSampler(MASK_SAMPLER_HAND)
         .withTextureSampler(MASK_SAMPLER_HAND_DEPTH)
         .buildPipeline();
      this.downsampleScenePipeline = buildBlurPipeline(DOWNSAMPLE_SHADER_SCENE, false, false);
      this.downsampleMaskPipeline = buildBlurPipeline(DOWNSAMPLE_SHADER_MASK, true, false);
      this.upsampleMaskPipeline = buildBlurPipeline(UPSAMPLE_SHADER_MASK, true, false);
      this.gaussianScenePipeline = buildBlurPipeline(GAUSSIAN_SHADER_SCENE, false, true);
      this.gaussianMaskPipeline = buildBlurPipeline(GAUSSIAN_SHADER_MASK, true, true);
      this.supportPipeline = buildBlurPipeline(SUPPORT_FRAGMENT_SHADER, true, false);
      this.downsampleItemPipeline = buildFullscreenPipeline(DOWNSAMPLE_SHADER_ITEM, GpuFormat.RGBA16_FLOAT, false);
      this.upsampleItemPipeline = buildFullscreenPipeline(UPSAMPLE_SHADER_ITEM, GpuFormat.RGBA16_FLOAT, false);
      this.gaussianItemPipeline = buildFullscreenPipeline(GAUSSIAN_SHADER_ITEM, GpuFormat.RGBA16_FLOAT, true);
      this.itemColorPipeline = PipelineBuilder.create()
         .withLabel(ITEM_COLOR_PIPELINE_NAME)
         .withPixelFormat(GpuFormat.RGBA16_FLOAT)
         .withVertex(IdentifierFactory.createShaderId(ITEM_COLOR_VERTEX_SHADER))
         .withFragment(IdentifierFactory.createShaderId(ITEM_COLOR_FRAGMENT_SHADER))
         .withDepthTest(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCulling(false)
         .withoutBlend()
         .withVertexLayout(PipelineBuilder.EMPTY_VERTEX_FORMAT, PrimitiveTopology.TRIANGLES)
         .withTextureSampler(ITEM_COLOR_SAMPLER_HAND)
         .withTextureSampler(ITEM_COLOR_SAMPLER_HAND_MASK)
         .buildPipeline();
      this.outerGlowPipeline = PipelineBuilder.create()
         .withLabel(OUTER_GLOW_PIPELINE_NAME)
         .withVertex(IdentifierFactory.createShaderId(OUTER_GLOW_VERTEX_SHADER))
         .withFragment(IdentifierFactory.createShaderId(OUTER_GLOW_FRAGMENT_SHADER))
         .withDepthTest(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCulling(false)
         .withBlend(BlendFunction.LIGHTNING)
         .withVertexLayout(PipelineBuilder.EMPTY_VERTEX_FORMAT, PrimitiveTopology.TRIANGLES)
         .withUniformBlock(OUTER_GLOW_UBO_HANDS_GLOW, UniformType.UNIFORM_BUFFER)
         .withTextureSampler(OUTER_GLOW_SAMPLER_BLOOM)
         .withTextureSampler(OUTER_GLOW_SAMPLER_HAND_MASK)
         .buildPipeline();
      this.outlinePipeline = PipelineBuilder.create()
         .withLabel(OUTLINE_PIPELINE_NAME)
         .withVertex(IdentifierFactory.createShaderId(OUTLINE_VERTEX_SHADER))
         .withFragment(IdentifierFactory.createShaderId(OUTLINE_FRAGMENT_SHADER))
         .withTextureSampler(OUTLINE_SAMPLER_HAND)
         .withDepthTest(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCulling(false)
         .withBlend(BlendFunction.TRANSLUCENT)
         .withVertexLayout(PipelineBuilder.EMPTY_VERTEX_FORMAT, PrimitiveTopology.TRIANGLES)
         .withUniformBlock(OUTLINE_UBO_HANDS_GLOW, UniformType.UNIFORM_BUFFER)
         .withTextureSampler(OUTLINE_SAMPLER_BLOOM)
         .withTextureSampler(OUTLINE_SAMPLER_HAND_MASK)
         .buildPipeline();
      this.glowOutlinePipeline = PipelineBuilder.create()
         .withLabel(GLOW_OUTLINE_PIPELINE_NAME)
         .withVertex(IdentifierFactory.createShaderId(GLOW_OUTLINE_VERTEX_SHADER))
         .withFragment(IdentifierFactory.createShaderId(GLOW_OUTLINE_FRAGMENT_SHADER))
         .withTextureSampler(GLOW_OUTLINE_SAMPLER_HAND)
         .withDepthTest(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCulling(false)
         .withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
         .withVertexLayout(PipelineBuilder.EMPTY_VERTEX_FORMAT, PrimitiveTopology.TRIANGLES)
         .withUniformBlock(GLOW_OUTLINE_UBO_HANDS_GLOW, UniformType.UNIFORM_BUFFER)
         .withTextureSampler(GLOW_OUTLINE_SAMPLER_BLOOM)
         .withTextureSampler(GLOW_OUTLINE_SAMPLER_HAND_MASK)
         .buildPipeline();
      this.trailDisplacePipeline = PipelineBuilder.create()
         .withLabel(TRAIL_DISPLACE_PIPELINE_NAME)
         .withVertex(IdentifierFactory.createShaderId(TRAIL_DISPLACE_VERTEX_SHADER))
         .withFragment(IdentifierFactory.createShaderId(TRAIL_DISPLACE_FRAGMENT_SHADER))
         .withDepthTest(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCulling(false)
         .withoutBlend()
         .withVertexLayout(PipelineBuilder.EMPTY_VERTEX_FORMAT, PrimitiveTopology.TRIANGLES)
         .withUniformBlock(TRAIL_DISPLACE_UBO, UniformType.UNIFORM_BUFFER)
         .withTextureSampler(TRAIL_DISPLACE_SAMPLER_TRAIL)
         .buildPipeline();
      this.trailEnergyDisplacePipeline = PipelineBuilder.create()
         .withLabel(TRAIL_ENERGY_DISPLACE_PIPELINE_NAME)
         .withVertex(IdentifierFactory.createShaderId(TRAIL_ENERGY_DISPLACE_VERTEX_SHADER))
         .withFragment(IdentifierFactory.createShaderId(TRAIL_ENERGY_DISPLACE_FRAGMENT_SHADER))
         .withDepthTest(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCulling(false)
         .withoutBlend()
         .withVertexLayout(PipelineBuilder.EMPTY_VERTEX_FORMAT, PrimitiveTopology.TRIANGLES)
         .withUniformBlock(TRAIL_ENERGY_DISPLACE_UBO, UniformType.UNIFORM_BUFFER)
         .withTextureSampler(TRAIL_ENERGY_DISPLACE_SAMPLER_TRAIL)
         .buildPipeline();
      this.trailFlamePipeline = PipelineBuilder.create()
         .withLabel(TRAIL_FLAME_PIPELINE_NAME)
         .withVertex(IdentifierFactory.createShaderId(TRAIL_FLAME_VERTEX_SHADER))
         .withFragment(IdentifierFactory.createShaderId(TRAIL_FLAME_FRAGMENT_SHADER))
         .withDepthTest(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCulling(false)
         .withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
         .withVertexLayout(PipelineBuilder.EMPTY_VERTEX_FORMAT, PrimitiveTopology.TRIANGLES)
         .withUniformBlock(TRAIL_FLAME_UBO, UniformType.UNIFORM_BUFFER)
         .withTextureSampler(TRAIL_FLAME_SAMPLER_BLOOM)
         .buildPipeline();
      this.trailEnergyPipeline = PipelineBuilder.create()
         .withLabel(TRAIL_ENERGY_PIPELINE_NAME)
         .withVertex(IdentifierFactory.createShaderId(TRAIL_ENERGY_VERTEX_SHADER))
         .withFragment(IdentifierFactory.createShaderId(TRAIL_ENERGY_FRAGMENT_SHADER))
         .withDepthTest(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCulling(false)
         .withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
         .withVertexLayout(PipelineBuilder.EMPTY_VERTEX_FORMAT, PrimitiveTopology.TRIANGLES)
         .withUniformBlock(TRAIL_ENERGY_UBO, UniformType.UNIFORM_BUFFER)
         .withTextureSampler(TRAIL_ENERGY_SAMPLER_BLOOM)
         .buildPipeline();
      this.trailRibbonDisplacePipeline = PipelineBuilder.create()
         .withLabel(TRAIL_RIBBON_DISPLACE_PIPELINE_NAME)
         .withVertex(IdentifierFactory.createShaderId(TRAIL_RIBBON_DISPLACE_VERTEX_SHADER))
         .withFragment(IdentifierFactory.createShaderId(TRAIL_RIBBON_DISPLACE_FRAGMENT_SHADER))
         .withDepthTest(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCulling(false)
         .withoutBlend()
         .withVertexLayout(PipelineBuilder.EMPTY_VERTEX_FORMAT, PrimitiveTopology.TRIANGLES)
         .withUniformBlock(TRAIL_RIBBON_DISPLACE_UBO, UniformType.UNIFORM_BUFFER)
         .withTextureSampler(TRAIL_RIBBON_DISPLACE_SAMPLER_TRAIL)
         .buildPipeline();
      this.trailRibbonPipeline = PipelineBuilder.create()
         .withLabel(TRAIL_RIBBON_PIPELINE_NAME)
         .withVertex(IdentifierFactory.createShaderId(TRAIL_RIBBON_VERTEX_SHADER))
         .withFragment(IdentifierFactory.createShaderId(TRAIL_RIBBON_FRAGMENT_SHADER))
         .withDepthTest(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCulling(false)
         .withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
         .withVertexLayout(PipelineBuilder.EMPTY_VERTEX_FORMAT, PrimitiveTopology.TRIANGLES)
         .withUniformBlock(TRAIL_RIBBON_UBO, UniformType.UNIFORM_BUFFER)
         .withTextureSampler(TRAIL_RIBBON_SAMPLER_BLOOM)
         .buildPipeline();
      this.trailBlitPipeline = PipelineBuilder.create()
         .withLabel(TRAIL_BLIT_PIPELINE_NAME)
         .withVertex(IdentifierFactory.createShaderId(TRAIL_BLIT_VERTEX_SHADER))
         .withFragment(IdentifierFactory.createShaderId(TRAIL_BLIT_FRAGMENT_SHADER))
         .withDepthTest(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCulling(false)
         .withBlend(BlendFunction.ADDITIVE)
         .withVertexLayout(PipelineBuilder.EMPTY_VERTEX_FORMAT, PrimitiveTopology.TRIANGLES)
         .withTextureSampler(TRAIL_BLIT_SAMPLER_TRAIL)
         .buildPipeline();
      this.bloomPyramid = new HandsRenderPipeline.BlurPyramid(PYRAMID_LABEL_BLOOM, true);
      this.itemBloomPyramid = new HandsRenderPipeline.BlurPyramid(PYRAMID_LABEL_ITEM_BLOOM, GpuFormat.RGBA16_FLOAT);
      this.mirrorPyramid = new HandsRenderPipeline.BlurPyramid(PYRAMID_LABEL_MIRROR, false);
      this.trailMode = -1;
      this.glowPassState = new HandsRenderPipeline.GlowPassState();
      this.outlinePassState = new HandsRenderPipeline.GlowPassState();
   }

   private RenderTarget buildBloom(RenderTarget var1, Hands var2, int var3, float var4, boolean var5, CommandEncoder var6) {
      return this.runBlurPyramid(this.handMaskTarget, var2.isAutoItemColor() ? this.itemBloomPyramid : this.bloomPyramid, var3, var4, var5, var2.isAutoItemColor() ? var1 : null, var6);
   }

   private GpuBuffer ensureBuffer(GpuBuffer var1, int var2, String var3) {
      return var1 != null && !var1.isClosed() ? var1 : RenderSystem.getDevice().createBuffer(() -> var3, 136, var2);
   }

   private void drawTrailRibbon(CommandEncoder var1, RenderTarget var2, Hands var3, float var4, float var5) {
      float var6 = var3.getGlowBrightness() * var3.getRibbonBrightness() * this.trailIntensity;
      if (!(var6 <= RIBBON_MIN_OPACITY)) {
         MemoryStack var7 = MemoryStack.stackPush();

         try {
            Std140Builder var8 = Std140Builder.onStack(var7, 64)
               .putVec4(var6, var5, var4, var3.getRibbonWidth())
               .putVec4(var3.getRibbonBend(), (float)var2.width / Math.max(1, var2.height), var3.isAutoItemColor() ? 1.0F : 0.0F, 0.0F);
            putColor(var8, var3.getGlowColor1());
            putColor(var8, var3.getGlowColor2OrMain());
            this.trailRibbonDataBuffer = this.ensureBuffer(this.trailRibbonDataBuffer, 64, BUFFER_TRAIL_RIBBON_LABEL);
            var1.writeToBuffer(this.trailRibbonDataBuffer.slice(), var8.get());
            RenderPass var9 = var1.createRenderPass(() -> PASS_TRAIL_RIBBON_LABEL, this.trailTargetB.getColorTextureView(), Optional.empty());

            try {
               var9.setPipeline(this.trailRibbonPipeline);
               var9.bindTexture(TRAIL_RIBBON_BIND_BLOOM_SAMPLER, var2.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
               var9.setUniform(TRAIL_RIBBON_BIND_UBO, this.trailRibbonDataBuffer);
               var9.draw(3, 1, 0, 0);
            } catch (Throwable var14) {
               if (var9 != null) {
                  try {
                     var9.close();
                  } catch (Throwable var13) {
                     var14.addSuppressed(var13);
                  }
               }

               throw var14;
            }

            if (var9 != null) {
               var9.close();
            }
         } catch (Throwable var15) {
            if (var7 != null) {
               try {
                  var7.close();
               } catch (Throwable var12) {
                  var15.addSuppressed(var12);
               }
            }

            throw var15;
         }

         if (var7 != null) {
            var7.close();
         }
      }
   }

   private static final class R8RenderTarget extends RenderTarget {
      public R8RenderTarget(String var1, int var2, int var3) {
         super(var1, false, GpuFormat.R8_UNORM);
         this.resize(var2, var3);
      }

      public void createBuffers(int var1, int var2) {
         RenderSystem.assertOnRenderThread();
         GpuDevice var3 = RenderSystem.getDevice();
         int var4 = var3.getDeviceInfo().limits().maxTextureSize();
         if (var1 > 0 && var2 > 0 && var1 <= var4 && var2 <= var4) {
            this.width = var1;
            this.height = var2;
            this.colorTexture = var3.createTexture(() -> this.label + "", 13, GpuFormat.R8_UNORM, var1, var2, 1, 1);
            this.colorTextureView = var3.createTextureView(this.colorTexture);
         } else {
            throw new IllegalArgumentException("" + var1 + var2);
         }
      }
   }

   private static final class GlowPassState {
      public float cachedGlowStrength = Float.NaN;
      public int cachedGlowColor1;
      public int cachedGlowColor2;
      public int cachedFillColor;
      public int cachedMaskWidth = -1;
      public int cachedMaskHeight = -1;
      public float cachedOutlineWidth = Float.NaN;
      public boolean cachedIsOutline;

      public void recordState(float var1, int var2, int var3, int var4, int var5, int var6, float var7, boolean var8) {
         this.cachedGlowStrength = var1;
         this.cachedGlowColor1 = var2;
         this.cachedGlowColor2 = var3;
         this.cachedFillColor = var4;
         this.cachedMaskWidth = var5;
         this.cachedMaskHeight = var6;
         this.cachedOutlineWidth = var7;
         this.cachedIsOutline = var8;
      }

      public void invalidate() {
         this.cachedGlowStrength = Float.NaN;
         this.cachedMaskWidth = -1;
         this.cachedMaskHeight = -1;
         this.cachedOutlineWidth = Float.NaN;
      }

      public boolean matches(float var1, int var2, int var3, int var4, int var5, int var6, float var7, boolean var8) {
         return Float.compare(this.cachedGlowStrength, var1) == 0
            && this.cachedGlowColor1 == var2
            && this.cachedGlowColor2 == var3
            && this.cachedFillColor == var4
            && this.cachedMaskWidth == var5
            && this.cachedMaskHeight == var6
            && Float.compare(this.cachedOutlineWidth, var7) == 0
            && this.cachedIsOutline == var8;
      }

      public GlowPassState() {
      }
   }

   private static final class BlurPyramid {
      public final String name;
      public final boolean isSingleChannel;
      public final GpuFormat format;
      public final List<RenderTarget> downsampleTargets = new ArrayList<>(2);
      public RenderTarget scratchTarget;
      public GpuBuffer horizontalBuffer;
      public GpuBuffer verticalBuffer;
      public int stateWidth;
      public int stateHeight;
      public float stateSigma = Float.NaN;

      public BlurPyramid(String var1, boolean var2) {
         this(var1, var2 ? GpuFormat.R8_UNORM : GpuFormat.RGBA8_UNORM);
      }

      public BlurPyramid(String var1, GpuFormat var2) {
         this.name = var1;
         this.format = var2;
         this.isSingleChannel = var2 == GpuFormat.R8_UNORM;
      }
   }
}
