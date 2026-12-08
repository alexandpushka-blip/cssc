package tech.templar.render;
import tech.templar.util.render.Pass;
import tech.templar.util.render.UiFramebuffer;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class FogAtmosphereRenderer {
   public static final Identifier OPTIMIZED = shader("fog_atmosphere");
   public static final Identifier COMPOSITE = shader("fog_atmosphere_composite");
   public static final Identifier LIGHT = shader("fog_atmosphere_light");
   public static final Identifier POWERFUL = shader("fog_atmosphere_powerful");
   public static final Identifier FOG_ONLY = shader("fog_atmosphere_powerful_fog_only");
   public static final int OPTIMIZED_SIZE = new Std140SizeCalculator()
      .putMat4f()
      .putMat4f()
      .putMat4f()
      .putMat4f()
      .putVec4()
      .putVec4()
      .putVec4()
      .putVec4()
      .putVec4()
      .putVec4()
      .putVec4()
      .putVec4()
      .get();
   public static final int POWERFUL_SIZE = new Std140SizeCalculator()
      .putMat4f()
      .putMat4f()
      .putMat4f()
      .putMat4f()
      .putVec4()
      .putVec4()
      .putVec4()
      .putVec4()
      .putVec4()
      .putVec4()
      .putVec4()
      .putVec4()
      .putVec4()
      .putVec4()
      .putVec4()
      .putVec4()
      .get();
   public static final RenderPipeline OPTIMIZED_PIPELINE = pipeline(
      "fog_atmosphere", OPTIMIZED, new BlendFunction(BlendFactor.ONE, BlendFactor.ZERO), "FogAtmosphere", "DepthSampler"
   );
   public static final RenderPipeline COMPOSITE_PIPELINE = pipeline(
      "fog_atmosphere_composite", COMPOSITE, BlendFunction.TRANSLUCENT, "FogAtmosphere", "FogSampler"
   );
   public static final RenderPipeline LIGHT_PIPELINE = pipeline("fog_atmosphere_light", LIGHT, BlendFunction.ADDITIVE, "FogAtmosphere", "FogSampler");
   public static final RenderPipeline POWERFUL_PIPELINE = powerfulPipeline("fog_atmosphere_powerful", POWERFUL);
   public static final RenderPipeline FOG_ONLY_PIPELINE = powerfulPipeline("fog_atmosphere_fog_only", FOG_ONLY);
   public static final Matrix4f CLEAN_INVERSE_PROJECTION = new Matrix4f();
   public static final Matrix4f CLEAN_INVERSE_VIEW = new Matrix4f();
   public static GpuBuffer vertices;
   public static GpuBuffer optimizedBuffer;
   public static GpuBuffer powerfulBuffer;
   public static GpuTexture atmosphereTexture;
   public static GpuTexture sceneTexture;
   public static GpuTextureView atmosphereView;
   public static GpuTextureView sceneView;
   public static int width = -1;
   public static int height = -1;
   public static boolean disabled;
   public static final float[] SUN_UV = new float[2];
   public static final float[] PALETTE = new float[18];
   public static final float[] TWILIGHT = new float[]{
      0.135F, 0.125F, 0.3F, 0.89F, 0.46F, 0.55F, 0.38F, 0.35F, 0.56F, 0.8F, 0.52F, 0.62F, 0.47F, 0.44F, 0.64F, 0.92F, 0.56F, 0.72F
   };
   public static final Matrix4f SUN_PROJECTION = new Matrix4f();
   public static final Matrix4f SUN_VIEW = new Matrix4f();
   public static final Vector4f SUN_POSITION = new Vector4f();

   public static void updateCleanCamera() {
      CameraRenderState camera = Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
      CLEAN_INVERSE_PROJECTION.set(camera.projectionMatrix).invert();
      CLEAN_INVERSE_VIEW.set(camera.viewRotationMatrix).invert().m30((float)camera.pos.x).m31((float)camera.pos.y).m32((float)camera.pos.z);
   }

   public static Identifier shader(String path) {
      return Identifier.fromNamespaceAndPath("templar", "core/" + path);
   }

   public static RenderPipeline pipeline(String name, Identifier shader, BlendFunction blend, String uniform, String sampler) {
      return RenderPipelines.register(
         RenderPipeline.builder(new Snippet[0])
            .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/" + name))
            .withVertexShader(OPTIMIZED)
            .withFragmentShader(shader)
            .withBindGroupLayout(BindGroupLayout.builder().withSampler(sampler).withUniform(uniform, UniformType.UNIFORM_BUFFER).build())
            .withColorTargetState(new ColorTargetState(blend))
            .withDepthStencilState(Optional.empty())
            .withCull(false)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .build()
      );
   }

   public static RenderPipeline powerfulPipeline(String name, Identifier shader) {
      return RenderPipelines.register(
         RenderPipeline.builder(new Snippet[0])
            .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/" + name))
            .withVertexShader(OPTIMIZED)
            .withFragmentShader(shader)
            .withBindGroupLayout(
               BindGroupLayout.builder()
                  .withSampler("SceneSampler")
                  .withSampler("DepthSampler")
                  .withUniform("PowerfulAtmosphere", UniformType.UNIFORM_BUFFER)
                  .build()
            )
            .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ZERO)))
            .withDepthStencilState(Optional.empty())
            .withCull(false)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .build()
      );
   }

   public static void clear() {
      close(atmosphereView);
      atmosphereView = null;
      close(atmosphereTexture);
      atmosphereTexture = null;
      close(sceneView);
      sceneView = null;
      close(sceneTexture);
      sceneTexture = null;
      close(optimizedBuffer);
      optimizedBuffer = null;
      close(powerfulBuffer);
      powerfulBuffer = null;
      close(vertices);
      vertices = null;
      height = -1;
      width = -1;
   }

   public static boolean failed() {
      return disabled;
   }

   public static void reset() {
      clear();
      disabled = false;
   }

   public static void close(AutoCloseable resource) {
      if (resource != null) {
         try {
            resource.close();
         } catch (Exception exception) {
         }
      }
   }

   public static void renderOptimized(
      Matrix4f inverseProjection,
      Matrix4f inverseView,
      float cameraX,
      float cameraY,
      float cameraZ,
      float groundY,
      float sunX,
      float sunY,
      float lightPower,
      float rayPower,
      boolean rayShadows,
      float style,
      float day,
      float moonMist,
      float density,
      float fogHeight,
      float softness,
      float time,
      float renderDistance,
      int coldColor,
      int warmColor
   ) {
      if (!disabled) {
         try {
            Minecraft mc = Minecraft.getInstance();
            RenderTarget main = mc.gameRenderer.mainRenderTarget();
            if (!valid(main)) {
               return;
            }

            ensureTextures(main.width, main.height, true, false);
            GpuTextureView depth = UiFramebuffer.view();
            if (depth == null) {
               return;
            }

            uploadOptimized(
               inverseProjection,
               inverseView,
               cameraX,
               cameraY,
               cameraZ,
               groundY,
               sunX,
               sunY,
               lightPower,
               rayPower,
               rayShadows,
               style,
               day,
               moonMist,
               density,
               fogHeight,
               softness,
               time,
               renderDistance,
               main.width,
               main.height,
               coldColor,
               warmColor
            );
            GpuSampler nearest = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
            RenderPass pass = RenderSystem.getDevice()
               .createCommandEncoder()
               .createRenderPass(() -> "templar/fog_atmosphere", atmosphereView, Optional.empty());

            try {
               pass.setPipeline(OPTIMIZED_PIPELINE);
               pass.setUniform("FogAtmosphere", optimizedBuffer);
               pass.bindTexture("DepthSampler", depth, nearest);
               pass.draw(3, 1, 0, 0);
            } catch (Throwable localThrowable) {
               if (pass != null) {
                  try {
                     pass.close();
                  } catch (Throwable throwable2) {
                     localThrowable.addSuppressed(throwable2);
                  }
               }

               throw localThrowable;
            }

            if (pass != null) {
               pass.close();
            }

            GpuSampler linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
            composite(main, atmosphereView, COMPOSITE_PIPELINE, linear);
            if (rayPower > 0.001F) {
               composite(main, atmosphereView, LIGHT_PIPELINE, linear);
            }
         } catch (Throwable throwable) {
            fail(throwable);
         }
      }
   }

   public static void renderPowerful(
      Matrix4f inverseProjection,
      Matrix4f inverseView,
      float cameraX,
      float cameraY,
      float cameraZ,
      float sunX,
      float sunY,
      float density,
      float groundY,
      float fogTop,
      float renderDistance,
      float time,
      float rayPower,
      float blurAmount,
      int palette,
      int paletteColor,
      boolean fogOnly
   ) {
      if (!disabled) {
         try {
            Minecraft mc = Minecraft.getInstance();
            RenderTarget main = mc.gameRenderer.mainRenderTarget();
            if (!valid(main)) {
               return;
            }

            ensureTextures(main.width, main.height, false, true);
            GpuTextureView depth = UiFramebuffer.view();
            if (depth == null) {
               return;
            }

            RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(main.getColorTexture(), sceneTexture, 0, 0, 0, 0, 0, main.width, main.height);
            uploadPowerful(
               inverseProjection,
               inverseView,
               cameraX,
               cameraY,
               cameraZ,
               sunX,
               sunY,
               density,
               groundY,
               fogTop,
               renderDistance,
               time,
               rayPower,
               blurAmount,
               main.width,
               main.height,
               palette,
               paletteColor
            );
            GpuSampler nearest = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
            GpuSampler linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
            RenderPass pass = RenderSystem.getDevice()
               .createCommandEncoder()
               .createRenderPass(() -> "templar/fog_atmosphere_powerful", main.getColorTextureView(), Optional.empty());

            try {
               pass.setPipeline(fogOnly ? FOG_ONLY_PIPELINE : POWERFUL_PIPELINE);
               pass.setUniform("PowerfulAtmosphere", powerfulBuffer);
               pass.bindTexture("SceneSampler", sceneView, linear);
               pass.bindTexture("DepthSampler", depth, nearest);
               pass.draw(3, 1, 0, 0);
            } catch (Throwable throwable3) {
               if (pass != null) {
                  try {
                     pass.close();
                  } catch (Throwable throwable4) {
                     throwable3.addSuppressed(throwable4);
                  }
               }

               throw throwable3;
            }

            if (pass != null) {
               pass.close();
            }
         } catch (Throwable throwable) {
            fail(throwable);
         }
      }
   }

   public static boolean valid(RenderTarget target) {
      return target != null && target.width > 0 && target.height > 0 && target.getColorTexture() != null && target.getColorTextureView() != null;
   }

   public static void composite(RenderTarget target, GpuTextureView atmosphere, RenderPipeline pipeline, GpuSampler sampler) {
      RenderPass pass = RenderSystem.getDevice()
         .createCommandEncoder()
         .createRenderPass(() -> "templar/fog_atmosphere_composite", target.getColorTextureView(), Optional.empty());

      try {
         pass.setPipeline(pipeline);
         pass.setUniform("FogAtmosphere", optimizedBuffer);
         pass.bindTexture("FogSampler", atmosphere, sampler);
         pass.draw(3, 1, 0, 0);
      } catch (Throwable throwable) {
         if (pass != null) {
            try {
               pass.close();
            } catch (Throwable localThrowable) {
               throwable.addSuppressed(localThrowable);
            }
         }

         throw throwable;
      }

      if (pass != null) {
         pass.close();
      }
   }

   public static void uploadOptimized(
      Matrix4f inverseProjection,
      Matrix4f inverseView,
      float cameraX,
      float cameraY,
      float cameraZ,
      float groundY,
      float sunX,
      float sunY,
      float lightPower,
      float rayPower,
      boolean shadows,
      float style,
      float day,
      float moonMist,
      float density,
      float fogHeight,
      float softness,
      float time,
      float renderDistance,
      int width,
      int height,
      int cold,
      int warm
   ) {
      if (optimizedBuffer == null || optimizedBuffer.isClosed()) {
         optimizedBuffer = buffer("fog atmosphere", OPTIMIZED_SIZE);
      }

      updateCleanCamera();
      float screenVisibility = sunScreen(inverseProjection, inverseView, sunX, sunY, SUN_UV);
      MemoryStack stack = MemoryStack.stackPush();

      try {
         ByteBuffer data = Std140Builder.onStack(stack, OPTIMIZED_SIZE)
            .putMat4f(inverseProjection)
            .putMat4f(inverseView)
            .putMat4f(CLEAN_INVERSE_PROJECTION)
            .putMat4f(CLEAN_INVERSE_VIEW)
            .putVec4(wrap(cameraX), cameraY, wrap(cameraZ), groundY)
            .putVec4(sunX, sunY, 0.0F, lightPower)
            .putVec4(SUN_UV[0], SUN_UV[1], screenVisibility * lightPower, shadows ? 1.0F : 0.0F)
            .putVec4(RenderSystem.getDevice().getDeviceInfo().isZZeroToOne() ? 1.0F : 0.0F, moonMist, style, day)
            .putVec4(density, fogHeight, softness, rayPower)
            .putVec4(width, height, time, renderDistance)
            .putVec4(rgb(cold, 0), rgb(cold, 1), rgb(cold, 2), 1.0F)
            .putVec4(rgb(warm, 0), rgb(warm, 1), rgb(warm, 2), 1.0F)
            .get();
         RenderSystem.getDevice().createCommandEncoder().writeToBuffer(optimizedBuffer.slice(), data);
      } catch (Throwable throwable5) {
         if (stack != null) {
            try {
               stack.close();
            } catch (Throwable throwable6) {
               throwable5.addSuppressed(throwable6);
            }
         }

         throw throwable5;
      }

      if (stack != null) {
         stack.close();
      }
   }

   public static void uploadPowerful(
      Matrix4f inverseProjection,
      Matrix4f inverseView,
      float cameraX,
      float cameraY,
      float cameraZ,
      float sunX,
      float sunY,
      float density,
      float groundY,
      float fogTop,
      float renderDistance,
      float time,
      float rays,
      float blur,
      int width,
      int height,
      int palette,
      int paletteColor
   ) {
      if (powerfulBuffer == null || powerfulBuffer.isClosed()) {
         powerfulBuffer = buffer("powerful atmosphere", POWERFUL_SIZE);
      }

      updateCleanCamera();
      float sunVisibility = sunScreen(inverseProjection, inverseView, sunX, sunY, SUN_UV);
      palette(palette, paletteColor);
      MemoryStack stack = MemoryStack.stackPush();

      try {
         ByteBuffer data = Std140Builder.onStack(stack, POWERFUL_SIZE)
            .putMat4f(inverseProjection)
            .putMat4f(inverseView)
            .putMat4f(CLEAN_INVERSE_PROJECTION)
            .putMat4f(CLEAN_INVERSE_VIEW)
            .putVec4(cameraX, cameraY, cameraZ, 0.0F)
            .putVec4(sunX, sunY, 0.0F, 0.0F)
            .putVec4(SUN_UV[0], SUN_UV[1], sunVisibility, 0.0F)
            .putVec4(density, groundY, fogTop, renderDistance)
            .putVec4(width, height, time, blur)
            .putVec4(rays, RenderSystem.getDevice().getDeviceInfo().isZZeroToOne() ? 1.0F : 0.0F, 0.0F, 0.0F)
            .putVec4(PALETTE[0], PALETTE[1], PALETTE[2], 1.0F)
            .putVec4(PALETTE[3], PALETTE[4], PALETTE[5], 1.0F)
            .putVec4(PALETTE[6], PALETTE[7], PALETTE[8], 1.0F)
            .putVec4(PALETTE[9], PALETTE[10], PALETTE[11], 1.0F)
            .putVec4(PALETTE[12], PALETTE[13], PALETTE[14], 1.0F)
            .putVec4(PALETTE[15], PALETTE[16], PALETTE[17], 1.0F)
            .get();
         RenderSystem.getDevice().createCommandEncoder().writeToBuffer(powerfulBuffer.slice(), data);
      } catch (Throwable throwable7) {
         if (stack != null) {
            try {
               stack.close();
            } catch (Throwable throwable8) {
               throwable7.addSuppressed(throwable8);
            }
         }

         throw throwable7;
      }

      if (stack != null) {
         stack.close();
      }
   }

   public static GpuBuffer buffer(String name, int size) {
      return RenderSystem.getDevice().createBuffer(() -> "Templar " + name, 136, size);
   }

   public static float sunScreen(Matrix4f inverseProjection, Matrix4f inverseView, float sunX, float sunY, float[] out) {
      SUN_PROJECTION.set(inverseProjection).invert();
      SUN_VIEW.set(inverseView).invert();
      Vector4f sun = SUN_VIEW.transform(SUN_POSITION.set(sunX, sunY, 0.0F, 0.0F));
      float facing = Mth.clamp(-sun.z * 4.0F, 0.0F, 1.0F);
      SUN_PROJECTION.transform(sun);
      if (Float.isFinite(sun.w) && !(sun.w <= 1.0E-4F)) {
         out[0] = Mth.clamp(sun.x / sun.w * 0.5F + 0.5F, -1.0F, 2.0F);
         out[1] = Mth.clamp(sun.y / sun.w * 0.5F + 0.5F, -1.0F, 2.0F);
         return facing;
      } else {
         out[0] = out[1] = 0.5F;
         return 0.0F;
      }
   }

   public static float wrap(float value) {
      return value - (float)Math.floor(value / 8192.0F) * 8192.0F;
   }

   public static float rgb(int color, int channel) {
      return (color >> 16 - channel * 8 & 0xFF) / 255.0F;
   }

   public static void palette(int mode, int color) {
      if (mode == 1) {
         System.arraycopy(TWILIGHT, 0, PALETTE, 0, 18);
      } else {
         float r = rgb(color, 0);
         float g = rgb(color, 1);
         float b = rgb(color, 2);
         if (mode == 2) {
            mixPalette(0, 0.085F, 0.1F, 0.2F, r, g, b, 0.3F);
            mixPalette(3, r, g, b, 1.0F, 0.93F, 0.82F, 0.35F);
            mixPalette(6, 0.52F, 0.58F, 0.74F, r, g, b, 0.28F);
            mixPalette(9, r, g, b, 0.97F, 0.93F, 0.88F, 0.45F);
            mixPalette(12, 0.58F, 0.63F, 0.76F, r, g, b, 0.35F);
            mixPalette(15, r, g, b, 1.0F, 0.96F, 0.88F, 0.3F);
         } else {
            mixPalette(0, 0.16F, 0.19F, 0.38F, r, g, b, 0.14F);
            putPalette(3, Math.min(r * 1.12F, 1.0F), g * 0.88F, b * 0.62F);
            putPalette(6, 0.56F, 0.62F, 0.8F);
            mixPalette(9, r, g, b, 0.95F, 0.55F, 0.63F, 0.42F);
            putPalette(12, 0.6F, 0.67F, 0.82F);
            putPalette(15, Math.min(r * 1.08F, 1.0F), g * 0.94F, b * 0.72F);
         }
      }
   }

   public static void putPalette(int index, float r, float g, float b) {
      PALETTE[index] = r;
      PALETTE[index + 1] = g;
      PALETTE[index + 2] = b;
   }

   public static void mixPalette(int index, float ar, float ag, float ab, float br, float bg, float bb, float t) {
      double r1 = linear(ar);
      double g1 = linear(ag);
      double b1 = linear(ab);
      double r2 = linear(br);
      double g2 = linear(bg);
      double b2 = linear(bb);
      double l = Mth.lerp(t, Math.cbrt(0.41222146 * r1 + 0.53633255 * g1 + 0.051446 * b1), Math.cbrt(0.41222146 * r2 + 0.53633255 * g2 + 0.051446 * b2));
      double m = Mth.lerp(t, Math.cbrt(0.2119035 * r1 + 0.6806995 * g1 + 0.10739696 * b1), Math.cbrt(0.2119035 * r2 + 0.6806995 * g2 + 0.10739696 * b2));
      double s = Mth.lerp(t, Math.cbrt(0.08830246 * r1 + 0.28171885 * g1 + 0.6299787 * b1), Math.cbrt(0.08830246 * r2 + 0.28171885 * g2 + 0.6299787 * b2));
      l = l * l * l;
      m = m * m * m;
      s = s * s * s;
      putPalette(
         index,
         srgb(4.0767417 * l - 3.3077116 * m + 0.23096994 * s),
         srgb(-1.268438 * l + 2.6097574 * m - 0.34131938 * s),
         srgb(-0.0041960864 * l - 0.7034186 * m + 1.7076147 * s)
      );
   }

   public static double linear(float v) {
      return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
   }

   public static float srgb(double v) {
      v = Math.clamp(v, 0.0, 1.0);
      return (float)(v <= 0.0031308 ? v * 12.92 : 1.055 * Math.pow(v, 0.4166666666666667) - 0.055);
   }

   public static void ensureTextures(int w, int h, boolean optimized, boolean scene) {
      if (width != w || height != h || optimized && atmosphereView == null || scene && sceneView == null) {
         close(atmosphereView);
         atmosphereView = null;
         close(atmosphereTexture);
         atmosphereTexture = null;
         close(sceneView);
         sceneView = null;
         close(sceneTexture);
         sceneTexture = null;
         width = w;
         height = h;
         GpuDevice device = RenderSystem.getDevice();
         if (optimized) {
            int tw = Math.max(1, (w + 1) / 2);
            int th = Math.max(1, (h + 1) / 2);
            atmosphereTexture = device.createTexture(() -> "Templar atmosphere buffer", 12, GpuFormat.RGBA8_UNORM, tw, th, 1, 1);
            atmosphereView = device.createTextureView(atmosphereTexture);
         }

         if (scene) {
            sceneTexture = device.createTexture(() -> "Templar atmosphere scene copy", 5, GpuFormat.RGBA8_UNORM, w, h, 1, 1);
            sceneView = device.createTextureView(sceneTexture);
         }
      }
   }

   public static GpuBuffer vertices() {
      if (vertices != null && !vertices.isClosed()) {
         return vertices;
      }

      ByteBuffer data = MemoryUtil.memAlloc(4);
      data.putInt(0).flip();

      try {
         vertices = RenderSystem.getDevice().createBuffer(() -> "Templar atmosphere fullscreen vertex", 32, data);
      } finally {
         MemoryUtil.memFree(data);
      }

      return vertices;
   }

   public static void fail(Throwable throwable) {
      clear();
      disabled = true;
      System.err.println("[FogAtmosphere] Pass failed; vanilla fog restored. Toggle the module to retry.");
      throwable.printStackTrace();
   }
}
