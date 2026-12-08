package tech.templar.render;
import tech.templar.ui.ThemeManager;
import tech.templar.util.render.FogClock;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class SkyRenderer {
   public static final int SKY_SETTINGS_SIZE = new Std140SizeCalculator().putFloat().putFloat().putInt().putVec4().putVec4().putVec4().putVec4().get();
   public static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   public static final Vector3f MODEL_OFFSET = new Vector3f();
   public static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
   public static final Matrix4f SKY_MODEL_VIEW = new Matrix4f();
   public static final int[] PALETTE = new int[3];
   public static final Identifier SHADER = Identifier.fromNamespaceAndPath("templar", "core/sky_shader");
   public static final RenderPipeline SKY_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/sky_shader"))
         .withVertexShader(SHADER)
         .withFragmentShader(SHADER)
         .withBindGroupLayout(
            BindGroupLayout.builder()
               .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
               .withUniform("Projection", UniformType.UNIFORM_BUFFER)
               .withUniform("SkySettings", UniformType.UNIFORM_BUFFER)
               .build()
         )
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static GpuBuffer dummyVertexBuffer;
   public static GpuBuffer skySettingsBuffer;
   public static GpuBuffer skyProjectionBuffer;
   public static final FogClock CLOCK = new FogClock();
   public static float animationTime;

   public static void render(int mode, float scale, float speed, boolean themeColors) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.gameRenderer.mainRenderTarget() != null) {
         GpuBuffer settingsBuffer = getSkySettingsBuffer();
         if (settingsBuffer != null) {
            if (skyProjectionBuffer == null || skyProjectionBuffer.isClosed()) {
               skyProjectionBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar sky projection", 136, 64L);
            }

            MemoryStack stack = MemoryStack.stackPush();

            try {
               RenderSystem.getDevice()
                  .createCommandEncoder()
                  .writeToBuffer(
                     skyProjectionBuffer.slice(),
                     Std140Builder.onStack(stack, 64).putMat4f(mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.projectionMatrix).get()
                  );
            } catch (Throwable throwable) {
               if (stack != null) {
                  try {
                     stack.close();
                  } catch (Throwable localThrowable) {
                     throwable.addSuppressed(localThrowable);
                  }
               }

               throw throwable;
            }

            if (stack != null) {
               stack.close();
            }

            animationTime = CLOCK.advance(System.nanoTime(), mc.isPaused());
            float time = animationTime * speed;
            uploadSettings(settingsBuffer, time, scale, mode, themeColors);
            GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
               .writeTransform(new Matrix4f(buildSkyModelViewMatrix()), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
            RenderTarget target = mc.gameRenderer.mainRenderTarget();
            RenderPass renderPass = RenderSystem.getDevice()
               .createCommandEncoder()
               .createRenderPass(
                  () -> "templar/sky_shader", target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty()
               );

            try {
               renderPass.setPipeline(SKY_PIPELINE);
               RenderSystem.bindDefaultUniforms(renderPass);
               renderPass.setUniform("Projection", skyProjectionBuffer);
               renderPass.setUniform("DynamicTransforms", transforms);
               renderPass.setUniform("SkySettings", settingsBuffer);
               renderPass.draw(6, 1, 0, 0);
            } catch (Throwable throwable2) {
               if (renderPass != null) {
                  try {
                     renderPass.close();
                  } catch (Throwable throwable3) {
                     throwable2.addSuppressed(throwable3);
                  }
               }

               throw throwable2;
            }

            if (renderPass != null) {
               renderPass.close();
            }
         }
      }
   }

   public static Matrix4f buildSkyModelViewMatrix() {
      SKY_MODEL_VIEW.set(Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState.cameraRenderState.viewRotationMatrix);
      SKY_MODEL_VIEW.m30(0.0F);
      SKY_MODEL_VIEW.m31(0.0F);
      SKY_MODEL_VIEW.m32(0.0F);
      return SKY_MODEL_VIEW;
   }

   public static void reset() {
      if (skySettingsBuffer != null) {
         skySettingsBuffer.close();
         skySettingsBuffer = null;
      }

      if (skyProjectionBuffer != null) {
         skyProjectionBuffer.close();
         skyProjectionBuffer = null;
      }

      if (dummyVertexBuffer != null) {
         dummyVertexBuffer.close();
         dummyVertexBuffer = null;
      }

      CLOCK.reset();
      animationTime = 0.0F;
   }

   public static int reflectionTint(int mode, float speed, boolean themeColors) {
      animationTime = CLOCK.advance(System.nanoTime(), Minecraft.getInstance().isPaused());
      int[] palette = themeColors ? buildThemePalette(mode, animationTime * speed) : buildPresetPalette(mode, animationTime * speed);
      return mix(palette[0], palette[1], 0.35F);
   }

   public static void uploadSettings(GpuBuffer settingsBuffer, float time, float scale, int mode, boolean themeColors) {
      int[] palette = themeColors ? buildThemePalette(mode, time) : buildPresetPalette(mode, time);
      int primary = palette[0];
      int secondary = palette[1];
      int accent = palette[2];
      int horizon = mix(primary, secondary, 0.35F);
      MemoryStack memoryStack = MemoryStack.stackPush();

      try {
         ByteBuffer data = Std140Builder.onStack(memoryStack, SKY_SETTINGS_SIZE)
            .putFloat(time)
            .putFloat(scale)
            .putInt(mode)
            .putVec4(red(primary), green(primary), blue(primary), 1.0F)
            .putVec4(red(secondary), green(secondary), blue(secondary), 1.0F)
            .putVec4(red(accent), green(accent), blue(accent), 1.0F)
            .putVec4(red(horizon), green(horizon), blue(horizon), 1.0F)
            .get();
         RenderSystem.getDevice().createCommandEncoder().writeToBuffer(settingsBuffer.slice(), data);
      } catch (Throwable throwable) {
         if (memoryStack != null) {
            try {
               memoryStack.close();
            } catch (Throwable localThrowable) {
               throwable.addSuppressed(localThrowable);
            }
         }

         throw throwable;
      }

      if (memoryStack != null) {
         memoryStack.close();
      }
   }

   public static int[] buildThemePalette(int mode, float time) {
      float pulse1 = pulse(time, 0.31F, 0.0F);
      float pulse2 = pulse(time, 0.24F, 1.3F);
      float pulse3 = pulse(time, 0.47F, 0.6F);
      int themePrimary = ThemeManager.primary();
      int themeSecondary = ThemeManager.secondary();
      int primary;
      int secondary;
      int accent;
      switch (mode) {
         case 5:
            int bloomTint = mix(lift(themePrimary, 0.1F), themeSecondary, 0.38F + pulse1 * 0.18F);
            primary = mix(shade(themePrimary, 0.26F), bloomTint, 0.5F + pulse2 * 0.12F);
            secondary = mix(shade(themeSecondary, 0.2F), themeSecondary, 0.38F + pulse1 * 0.12F);
            accent = lift(mix(themePrimary, themeSecondary, 0.32F + pulse3 * 0.18F), 0.44F + pulse3 * 0.08F);
            break;
         case 6:
            int veilTint = mix(lift(themeSecondary, 0.1F), rgb(213, 225, 241), 0.28F + pulse1 * 0.08F);
            primary = mix(shade(themeSecondary, 0.28F), veilTint, 0.44F + pulse2 * 0.12F);
            secondary = mix(shade(themePrimary, 0.18F), shade(themeSecondary, 0.36F), 0.58F + pulse1 * 0.1F);
            accent = lift(mix(themePrimary, themeSecondary, 0.6F + pulse3 * 0.1F), 0.42F + pulse3 * 0.08F);
            break;
         case 7:
            primary = mix(shade(themeSecondary, 0.24F), themeSecondary, 0.5F + pulse1 * 0.12F);
            secondary = mix(shade(themePrimary, 0.16F), shade(themeSecondary, 0.42F), 0.62F + pulse2 * 0.1F);
            accent = lift(mix(themePrimary, themeSecondary, 0.34F + pulse3 * 0.18F), 0.56F + pulse2 * 0.08F);
            break;
         case 8:
            int stormTint = mix(themePrimary, themeSecondary, 0.3F + pulse1 * 0.18F);
            primary = mix(shade(stormTint, 0.18F), themePrimary, 0.54F + pulse2 * 0.1F);
            secondary = mix(shade(themeSecondary, 0.12F), shade(stormTint, 0.34F), 0.66F + pulse1 * 0.08F);
            accent = lift(themePrimary, 0.38F + pulse3 * 0.1F);
            break;
         case 9:
            int shroudTint = mix(themePrimary, themeSecondary, 0.42F + pulse1 * 0.1F);
            primary = mix(shade(shroudTint, 0.16F), shade(themeSecondary, 0.06F), 0.62F + pulse2 * 0.08F);
            secondary = mix(shade(themeSecondary, 0.05F), shade(themePrimary, 0.2F), 0.44F + pulse1 * 0.1F);
            accent = lift(mix(themePrimary, shroudTint, 0.4F + pulse3 * 0.1F), 0.66F + pulse3 * 0.06F);
            break;
         case 10:
            int cosmicTint = mix(themePrimary, themeSecondary, 0.62F + pulse1 * 0.12F);
            primary = mix(shade(cosmicTint, 0.3F), themePrimary, 0.42F + pulse2 * 0.12F);
            secondary = mix(shade(themeSecondary, 0.42F), rgb(24, 12, 45), 0.42F + pulse1 * 0.1F);
            accent = lift(mix(themePrimary, rgb(255, 188, 229), 0.28F + pulse3 * 0.1F), 0.52F + pulse2 * 0.08F);
            break;
         case 11:
            int skyTint = mix(themePrimary, rgb(74, 180, 205), 0.36F + pulse1 * 0.12F);
            int violetTint = mix(themeSecondary, rgb(121, 78, 184), 0.34F + pulse2 * 0.1F);
            primary = mix(shade(skyTint, 0.22F), skyTint, 0.5F + pulse1 * 0.1F);
            secondary = mix(shade(violetTint, 0.44F), rgb(5, 9, 27), 0.42F + pulse2 * 0.08F);
            accent = lift(mix(skyTint, rgb(178, 241, 255), 0.5F + pulse3 * 0.12F), 0.22F + pulse3 * 0.06F);
            break;
         case 12:
            int pearlTint = mix(themeSecondary, rgb(190, 211, 240), 0.42F + pulse1 * 0.1F);
            int deepBlue = mix(themePrimary, rgb(18, 38, 70), 0.44F + pulse2 * 0.1F);
            primary = mix(shade(deepBlue, 0.18F), pearlTint, 0.32F + pulse1 * 0.08F);
            secondary = mix(shade(themeSecondary, 0.46F), rgb(3, 7, 20), 0.46F + pulse2 * 0.08F);
            accent = lift(mix(pearlTint, rgb(255, 247, 232), 0.4F + pulse3 * 0.12F), 0.28F + pulse3 * 0.06F);
            break;
         case 13:
            int aquaTint = mix(themePrimary, rgb(70, 220, 255), 0.46F + pulse1 * 0.1F);
            int deepOcean = mix(themeSecondary, rgb(5, 18, 38), 0.54F + pulse2 * 0.08F);
            primary = mix(shade(deepOcean, 0.12F), aquaTint, 0.38F + pulse1 * 0.1F);
            secondary = mix(shade(themeSecondary, 0.34F), rgb(3, 10, 24), 0.58F + pulse2 * 0.08F);
            accent = lift(mix(aquaTint, rgb(188, 250, 255), 0.42F + pulse3 * 0.12F), 0.18F + pulse3 * 0.06F);
            break;
         case 14:
            int cosmicViolet = mix(themePrimary, rgb(120, 76, 255), 0.42F + pulse1 * 0.12F);
            int sunsetCore = mix(themeSecondary, rgb(255, 128, 72), 0.28F + pulse2 * 0.12F);
            primary = mix(shade(cosmicViolet, 0.2F), cosmicViolet, 0.52F + pulse1 * 0.08F);
            secondary = mix(shade(themeSecondary, 0.42F), rgb(8, 6, 24), 0.52F + pulse2 * 0.08F);
            accent = lift(mix(cosmicViolet, sunsetCore, 0.5F + pulse3 * 0.12F), 0.2F + pulse3 * 0.06F);
            break;
         case 15:
         default:
            primary = mix(shade(themePrimary, 0.26F), mix(lift(themePrimary, 0.1F), themeSecondary, 0.38F + pulse1 * 0.18F), 0.5F + pulse2 * 0.12F);
            secondary = mix(shade(themeSecondary, 0.2F), themeSecondary, 0.38F + pulse1 * 0.12F);
            accent = lift(mix(themePrimary, themeSecondary, 0.32F + pulse3 * 0.18F), 0.44F + pulse3 * 0.08F);
            break;
         case 16:
            int blossom = mix(themePrimary, rgb(255, 130, 185), 0.34F + pulse1 * 0.1F);
            primary = mix(shade(blossom, 0.18F), blossom, 0.58F + pulse2 * 0.08F);
            secondary = mix(shade(themeSecondary, 0.46F), rgb(18, 8, 34), 0.44F + pulse1 * 0.08F);
            accent = lift(mix(blossom, themeSecondary, 0.28F + pulse3 * 0.1F), 0.48F + pulse3 * 0.06F);
            break;
         case 17:
            int galaxy = mix(themePrimary, themeSecondary, 0.56F + pulse1 * 0.1F);
            primary = mix(shade(galaxy, 0.24F), themePrimary, 0.48F + pulse2 * 0.1F);
            secondary = mix(shade(themeSecondary, 0.54F), rgb(4, 5, 20), 0.48F + pulse1 * 0.08F);
            accent = lift(mix(themePrimary, themeSecondary, 0.42F + pulse3 * 0.12F), 0.48F + pulse2 * 0.06F);
            break;
         case 18:
            int sunset = mix(themePrimary, rgb(255, 117, 67), 0.3F + pulse1 * 0.1F);
            primary = mix(sunset, themeSecondary, 0.22F + pulse2 * 0.08F);
            secondary = mix(shade(themeSecondary, 0.28F), rgb(40, 24, 72), 0.34F + pulse1 * 0.08F);
            accent = lift(mix(themePrimary, rgb(255, 194, 92), 0.34F + pulse3 * 0.1F), 0.36F + pulse3 * 0.06F);
            break;
         case 19:
            int dream = mix(lift(themePrimary, 0.12F), themeSecondary, 0.44F + pulse1 * 0.12F);
            primary = mix(shade(dream, 0.14F), dream, 0.58F + pulse2 * 0.08F);
            secondary = mix(shade(themeSecondary, 0.42F), shade(themePrimary, 0.3F), 0.46F + pulse1 * 0.08F);
            accent = lift(mix(themePrimary, themeSecondary, 0.6F + pulse3 * 0.1F), 0.56F + pulse3 * 0.06F);
            break;
         case 20:
            int energy = mix(themePrimary, themeSecondary, 0.28F + pulse1 * 0.12F);
            primary = mix(shade(energy, 0.22F), energy, 0.54F + pulse2 * 0.08F);
            secondary = mix(shade(themeSecondary, 0.62F), rgb(2, 12, 12), 0.5F + pulse1 * 0.08F);
            accent = lift(mix(themePrimary, themeSecondary, 0.18F + pulse3 * 0.1F), 0.46F + pulse3 * 0.06F);
            break;
         case 21:
            int cosmic = mix(themePrimary, themeSecondary, 0.52F + pulse1 * 0.12F);
            primary = mix(shade(cosmic, 0.26F), themePrimary, 0.46F + pulse2 * 0.1F);
            secondary = mix(shade(themeSecondary, 0.58F), rgb(4, 6, 18), 0.5F + pulse1 * 0.08F);
            accent = lift(mix(themePrimary, rgb(255, 224, 168), 0.42F + pulse3 * 0.12F), 0.42F + pulse2 * 0.06F);
            break;
         case 22:
            int coolSky = mix(themePrimary, rgb(96, 122, 196), 0.34F + pulse1 * 0.1F);
            primary = mix(shade(coolSky, 0.16F), coolSky, 0.52F + pulse2 * 0.08F);
            secondary = mix(shade(themeSecondary, 0.3F), rgb(34, 26, 78), 0.4F + pulse1 * 0.08F);
            accent = lift(mix(themePrimary, rgb(255, 150, 78), 0.44F + pulse3 * 0.1F), 0.3F + pulse3 * 0.06F);
            break;
         case 23:
            int ice = lift(themePrimary, 0.34F + pulse1 * 0.1F);
            primary = mix(lift(themePrimary, 0.18F), ice, 0.52F + pulse2 * 0.08F);
            secondary = mix(shade(themeSecondary, 0.1F), lift(themeSecondary, 0.2F), 0.5F + pulse1 * 0.08F);
            accent = lift(mix(themePrimary, rgb(226, 240, 255), 0.56F + pulse3 * 0.1F), 0.46F + pulse3 * 0.06F);
            break;
         case 24:
            int bleached = lift(themePrimary, 0.22F + pulse1 * 0.1F);
            primary = mix(bleached, themePrimary, 0.42F + pulse2 * 0.1F);
            secondary = mix(shade(themeSecondary, 0.1F), themePrimary, 0.44F + pulse1 * 0.08F);
            accent = lift(mix(themePrimary, rgb(255, 216, 150), 0.48F + pulse3 * 0.12F), 0.4F + pulse3 * 0.06F);
      }

      PALETTE[0] = opaque(primary);
      PALETTE[1] = opaque(secondary);
      PALETTE[2] = opaque(accent);
      return PALETTE;
   }

   public static int[] buildPresetPalette(int mode, float time) {
      float pulse1 = pulse(time, 0.29F, 0.0F);
      float pulse2 = pulse(time, 0.23F, 1.7F);
      float pulse3 = pulse(time, 0.41F, 0.5F);
      int primary;
      int secondary;
      int accent;
      switch (mode) {
         case 1:
            primary = mix(rgb(16, 42, 84), rgb(38, 92, 168), 0.5F + pulse1 * 0.12F);
            secondary = mix(rgb(3, 9, 24), rgb(12, 30, 62), 0.55F + pulse2 * 0.1F);
            accent = mix(rgb(96, 210, 255), rgb(210, 248, 255), 0.35F + pulse3 * 0.15F);
            break;
         case 2:
            primary = mix(rgb(38, 22, 76), rgb(88, 52, 150), 0.48F + pulse1 * 0.12F);
            secondary = mix(rgb(4, 3, 12), rgb(16, 10, 34), 0.5F + pulse2 * 0.1F);
            accent = mix(rgb(168, 128, 255), rgb(255, 214, 240), 0.36F + pulse3 * 0.14F);
            break;
         case 3:
            primary = mix(rgb(34, 52, 104), rgb(60, 86, 150), 0.48F + pulse1 * 0.1F);
            secondary = mix(rgb(5, 8, 20), rgb(12, 18, 38), 0.55F + pulse2 * 0.1F);
            accent = mix(rgb(190, 214, 255), rgb(240, 248, 255), 0.4F + pulse3 * 0.12F);
            break;
         case 4:
            primary = mix(rgb(214, 84, 18), rgb(255, 132, 36), 0.5F + pulse1 * 0.12F);
            secondary = mix(rgb(52, 10, 4), rgb(94, 22, 8), 0.52F + pulse2 * 0.1F);
            accent = mix(rgb(255, 196, 92), rgb(255, 236, 170), 0.4F + pulse3 * 0.16F);
            break;
         case 5:
            primary = mix(rgb(9, 17, 30), rgb(58, 178, 168), 0.52F + pulse2 * 0.12F);
            secondary = mix(rgb(17, 33, 50), rgb(114, 87, 152), 0.24F + pulse1 * 0.1F);
            accent = mix(rgb(255, 206, 189), rgb(255, 243, 228), 0.4F + pulse3 * 0.16F);
            break;
         case 6:
            primary = mix(rgb(18, 31, 52), rgb(84, 118, 166), 0.54F + pulse2 * 0.1F);
            secondary = mix(rgb(6, 10, 21), rgb(38, 55, 86), 0.58F + pulse1 * 0.1F);
            accent = mix(rgb(176, 202, 234), rgb(255, 243, 232), 0.42F + pulse3 * 0.14F);
            break;
         case 7:
            primary = mix(rgb(11, 20, 42), rgb(56, 96, 188), 0.56F + pulse1 * 0.1F);
            secondary = mix(rgb(4, 8, 20), rgb(17, 34, 72), 0.68F + pulse2 * 0.08F);
            accent = mix(rgb(255, 205, 118), rgb(255, 249, 237), 0.34F + pulse3 * 0.16F);
            break;
         case 8:
            primary = mix(rgb(31, 5, 11), rgb(153, 28, 46), 0.62F + pulse1 * 0.1F);
            secondary = mix(rgb(10, 2, 6), rgb(66, 9, 20), 0.6F + pulse2 * 0.1F);
            accent = mix(rgb(255, 133, 118), rgb(255, 214, 194), 0.32F + pulse3 * 0.14F);
            break;
         case 9:
            primary = mix(rgb(10, 15, 29), rgb(42, 63, 110), 0.52F + pulse1 * 0.1F);
            secondary = mix(rgb(4, 6, 15), rgb(18, 24, 42), 0.62F + pulse2 * 0.08F);
            accent = mix(rgb(205, 219, 255), rgb(255, 214, 153), 0.28F + pulse3 * 0.14F);
            break;
         case 10:
            primary = mix(rgb(43, 13, 71), rgb(132, 67, 154), 0.5F + pulse1 * 0.12F);
            secondary = mix(rgb(7, 4, 22), rgb(58, 20, 74), 0.46F + pulse2 * 0.1F);
            accent = mix(rgb(255, 174, 226), rgb(207, 228, 255), 0.36F + pulse3 * 0.18F);
            break;
         case 11:
            primary = mix(rgb(9, 25, 48), rgb(67, 180, 203), 0.56F + pulse1 * 0.1F);
            secondary = mix(rgb(4, 7, 22), rgb(48, 24, 82), 0.52F + pulse2 * 0.1F);
            accent = mix(rgb(146, 235, 255), rgb(194, 138, 255), 0.34F + pulse3 * 0.16F);
            break;
         case 12:
            primary = mix(rgb(12, 25, 48), rgb(90, 125, 172), 0.52F + pulse1 * 0.1F);
            secondary = mix(rgb(3, 7, 20), rgb(28, 47, 78), 0.5F + pulse2 * 0.1F);
            accent = mix(rgb(182, 209, 242), rgb(255, 248, 231), 0.36F + pulse3 * 0.14F);
            break;
         case 13:
            primary = mix(rgb(8, 28, 52), rgb(42, 176, 212), 0.54F + pulse1 * 0.1F);
            secondary = mix(rgb(2, 10, 24), rgb(18, 56, 92), 0.46F + pulse2 * 0.1F);
            accent = mix(rgb(110, 235, 255), rgb(220, 252, 255), 0.38F + pulse3 * 0.14F);
            break;
         case 14:
            primary = mix(rgb(24, 10, 58), rgb(116, 72, 188), 0.56F + pulse1 * 0.1F);
            secondary = mix(rgb(5, 4, 20), rgb(34, 18, 72), 0.52F + pulse2 * 0.1F);
            accent = mix(rgb(255, 144, 92), rgb(202, 170, 255), 0.42F + pulse3 * 0.16F);
            break;
         case 15:
         default:
            primary = mix(rgb(24, 46, 92), rgb(58, 96, 158), 0.48F + pulse1 * 0.1F);
            secondary = mix(rgb(4, 8, 22), rgb(14, 26, 52), 0.55F + pulse2 * 0.1F);
            accent = mix(rgb(64, 224, 160), rgb(150, 255, 208), 0.4F + pulse3 * 0.16F);
            break;
         case 16:
            primary = mix(rgb(110, 42, 92), rgb(225, 111, 164), 0.54F + pulse1 * 0.1F);
            secondary = mix(rgb(13, 8, 31), rgb(58, 30, 78), 0.5F + pulse2 * 0.1F);
            accent = mix(rgb(255, 184, 216), rgb(255, 244, 237), 0.4F + pulse3 * 0.14F);
            break;
         case 17:
            primary = mix(rgb(38, 22, 105), rgb(116, 76, 214), 0.52F + pulse1 * 0.1F);
            secondary = mix(rgb(3, 5, 20), rgb(20, 16, 64), 0.56F + pulse2 * 0.08F);
            accent = mix(rgb(112, 218, 255), rgb(239, 205, 255), 0.38F + pulse3 * 0.16F);
            break;
         case 18:
            primary = mix(rgb(214, 65, 66), rgb(255, 132, 74), 0.5F + pulse1 * 0.1F);
            secondary = mix(rgb(39, 25, 76), rgb(103, 49, 98), 0.48F + pulse2 * 0.1F);
            accent = mix(rgb(255, 183, 72), rgb(255, 239, 180), 0.38F + pulse3 * 0.14F);
            break;
         case 19:
            primary = mix(rgb(78, 70, 160), rgb(205, 132, 220), 0.52F + pulse1 * 0.1F);
            secondary = mix(rgb(10, 15, 48), rgb(47, 52, 112), 0.5F + pulse2 * 0.1F);
            accent = mix(rgb(137, 230, 255), rgb(255, 221, 246), 0.42F + pulse3 * 0.14F);
            break;
         case 20:
            primary = mix(rgb(4, 72, 54), rgb(28, 196, 127), 0.52F + pulse1 * 0.1F);
            secondary = mix(rgb(1, 9, 12), rgb(5, 35, 31), 0.54F + pulse2 * 0.08F);
            accent = mix(rgb(104, 255, 178), rgb(222, 255, 213), 0.38F + pulse3 * 0.16F);
            break;
         case 21:
            primary = mix(rgb(46, 60, 120), rgb(96, 116, 196), 0.5F + pulse1 * 0.1F);
            secondary = mix(rgb(3, 5, 16), rgb(12, 16, 40), 0.55F + pulse2 * 0.1F);
            accent = mix(rgb(255, 214, 150), rgb(255, 244, 214), 0.4F + pulse3 * 0.14F);
            break;
         case 22:
            primary = mix(rgb(70, 96, 168), rgb(126, 142, 206), 0.48F + pulse1 * 0.1F);
            secondary = mix(rgb(28, 30, 74), rgb(60, 46, 104), 0.5F + pulse2 * 0.1F);
            accent = mix(rgb(255, 138, 66), rgb(255, 196, 112), 0.42F + pulse3 * 0.14F);
            break;
         case 23:
            primary = mix(rgb(150, 186, 224), rgb(196, 220, 246), 0.5F + pulse1 * 0.1F);
            secondary = mix(rgb(64, 98, 140), rgb(110, 148, 190), 0.52F + pulse2 * 0.08F);
            accent = mix(rgb(206, 232, 255), rgb(245, 251, 255), 0.42F + pulse3 * 0.12F);
            break;
         case 24:
            primary = mix(rgb(96, 150, 214), rgb(150, 190, 236), 0.5F + pulse1 * 0.1F);
            secondary = mix(rgb(64, 120, 190), rgb(110, 160, 214), 0.5F + pulse2 * 0.08F);
            accent = mix(rgb(255, 206, 128), rgb(255, 238, 196), 0.42F + pulse3 * 0.14F);
      }

      PALETTE[0] = opaque(primary);
      PALETTE[1] = opaque(secondary);
      PALETTE[2] = opaque(accent);
      return PALETTE;
   }

   public static GpuBuffer getDummyVertexBuffer() {
      if (dummyVertexBuffer != null && !dummyVertexBuffer.isClosed()) {
         return dummyVertexBuffer;
      }

      ByteBuffer dummyData = MemoryUtil.memAlloc(4);
      dummyData.putInt(0).flip();

      try {
         dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar sky shader dummy vertex", 32, dummyData);
      } finally {
         MemoryUtil.memFree(dummyData);
      }

      return dummyVertexBuffer;
   }

   public static GpuBuffer getSkySettingsBuffer() {
      if (skySettingsBuffer == null || skySettingsBuffer.isClosed()) {
         skySettingsBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar sky shader settings", 136, SKY_SETTINGS_SIZE);
      }

      return skySettingsBuffer;
   }

   public static int opaque(int color) {
      return color & 16777215 | 0xFF000000;
   }

   public static int mix(int from, int to, float amount) {
      amount = Math.clamp(amount, 0.0F, 1.0F);
      int r = (int)((from >> 16 & 0xFF) + ((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * amount);
      int g = (int)((from >> 8 & 0xFF) + ((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * amount);
      int b = (int)((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * amount);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }

   public static int shade(int color, float factor) {
      return mix(color, -16777216, factor);
   }

   public static int lift(int color, float amount) {
      return mix(color, -1, amount);
   }

   public static int rgb(int red, int green, int blue) {
      return 0xFF000000 | red << 16 | green << 8 | blue;
   }

   public static float pulse(float time, float speed, float phase) {
      return (float)(Math.sin(time * speed + phase) * 0.5 + 0.5);
   }

   public static float red(int color) {
      return (color >> 16 & 0xFF) / 255.0F;
   }

   public static float green(int color) {
      return (color >> 8 & 0xFF) / 255.0F;
   }

   public static float blue(int color) {
      return (color & 0xFF) / 255.0F;
   }
}
