package tech.templar.render;
import tech.templar.util.render.DownsampleScales;
import tech.templar.util.render.FogClock;
import tech.templar.util.render.GpuBufferSet;
import tech.templar.util.render.ProParams;
import tech.templar.util.render.Scene;
import tech.templar.util.render.UiFramebuffer;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.lwjgl.system.MemoryStack;
import tech.templar.features.module.visuals.CustomWorld;

public final class WetProRenderer {
   public static final int SIZE = new Std140SizeCalculator()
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
      .get();
   public static final RenderPipeline TRACE = GpuBufferSet.pipeline("wet_pro_trace", "WetProParams", false, "Scene", "DepthSampler");
   public static final RenderPipeline COMPOSITE = GpuBufferSet.pipeline("wet_pro_composite", "WetProParams", false, "Scene", "DepthSampler", "Reflection");
   public static final GpuBufferSet BUFFERS = new GpuBufferSet();
   public static final TextureTargetCache SCENE = new TextureTargetCache();
   public static final TextureTargetCache REFLECTION = new TextureTargetCache();
   public static final DownsampleScales QUALITY = new DownsampleScales();
   public static final Matrix4f VIEW = new Matrix4f();
   public static final Matrix4f INVERSE_VIEW = new Matrix4f();
   public static final Matrix4f INVERSE_PROJECTION = new Matrix4f();
   public static final FogClock CLOCK = new FogClock();
   public static float time;
   public static boolean disabled;

   public static void apply(Matrix4fc view, Matrix4f projection, ProParams p) {
      Minecraft mc = Minecraft.getInstance();
      RenderTarget main = mc.gameRenderer.mainRenderTarget();
      if (!disabled && mc.level != null && main != null && main.getColorTextureView() != null && main.width > 0 && main.height > 0) {
         if (p.wetness <= 0.0F) {
            clear();
         } else {
            try {
               GpuTextureView depth = UiFramebuffer.view();
               if (depth == null) {
                  return;
               }

               long now = System.nanoTime();
               time = CLOCK.advance(now, mc.isPaused());
               float scale = QUALITY.scale(p.resolution, mc.getFps(), p.targetFps, now);
               SCENE.ensure("Wet Pro scene", main.width, main.height, false);
               REFLECTION.ensure("Wet Pro reflections", Math.round(main.width * scale), Math.round(main.height * scale), true);
               BUFFERS.ensure("Wet Pro", SIZE);
               CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
               encoder.copyTextureToTexture(main.getColorTexture(), SCENE.texture, 0, 0, 0, 0, 0, main.width, main.height);
               upload(encoder, view, projection, mc.gameRenderer.mainCamera().position(), p);
               GpuSampler linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
               GpuSampler nearest = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
               RenderPass pass = encoder.createRenderPass(() -> "templar/wet_pro_trace", REFLECTION.view, Optional.empty());

               try {
                  pass.setPipeline(TRACE);
                  pass.setUniform("WetProParams", BUFFERS.params);
                  pass.bindTexture("Scene", SCENE.view, linear);
                  pass.bindTexture("DepthSampler", depth, nearest);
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

               pass = encoder.createRenderPass(() -> "templar/wet_pro_composite", main.getColorTextureView(), Optional.empty());

               try {
                  pass.setPipeline(COMPOSITE);
                  pass.setUniform("WetProParams", BUFFERS.params);
                  pass.bindTexture("Scene", SCENE.view, linear);
                  pass.bindTexture("DepthSampler", depth, nearest);
                  pass.bindTexture("Reflection", REFLECTION.view, nearest);
                  pass.draw(3, 1, 0, 0);
               } catch (Throwable throwable2) {
                  if (pass != null) {
                     try {
                        pass.close();
                     } catch (Throwable throwable3) {
                        throwable2.addSuppressed(throwable3);
                     }
                  }

                  throw throwable2;
               }

               if (pass != null) {
                  pass.close();
               }
            } catch (Exception failure) {
               disabled = true;
               clear();
               System.err.println("[CustomWorld] Wet Pro disabled until module toggle: " + failure);
            }
         }
      }
   }

   public static void upload(CommandEncoder encoder, Matrix4fc view, Matrix4f projection, Vec3 camera, ProParams p) {
      VIEW.set(view);
      INVERSE_VIEW.set(view).invert();
      INVERSE_PROJECTION.set(projection).invert();
      int sky = CustomWorld.reflectionSkyColor((Integer)Minecraft.getInstance().level.environmentAttributes().getValue(EnvironmentAttributes.SKY_COLOR, camera));
      MemoryStack stack = MemoryStack.stackPush();

      try {
         encoder.writeToBuffer(
            BUFFERS.params.slice(),
            Std140Builder.onStack(stack, SIZE)
               .putMat4f(VIEW)
               .putMat4f(projection)
               .putMat4f(INVERSE_PROJECTION)
               .putMat4f(INVERSE_VIEW)
               .putVec4(SCENE.width, SCENE.height, REFLECTION.width, REFLECTION.height)
               .putVec4((float)camera.x, (float)camera.y, (float)camera.z, time)
               .putVec4(
                  GpuBufferSet.clamp(p.wetness, 0.0F, 1.0F),
                  GpuBufferSet.clamp(p.reflection, 0.0F, 1.0F),
                  GpuBufferSet.clamp(p.distance, 8.0F, 192.0F),
                  GpuBufferSet.clamp(p.coverage, 0.0F, 1.0F)
               )
               .putVec4(
                  GpuBufferSet.clamp(p.size, 2.0F, 48.0F),
                  GpuBufferSet.clamp(p.softness, 0.0F, 1.0F),
                  GpuBufferSet.clamp(p.film, 0.0F, 1.0F),
                  GpuBufferSet.clamp(p.roughness, 0.0F, 1.0F)
               )
               .putVec4(
                  GpuBufferSet.clamp(p.ripple, 0.0F, 1.0F),
                  GpuBufferSet.clamp(p.rippleSpeed, 0.0F, 2.0F),
                  GpuBufferSet.clamp(p.wind, 0.0F, 1.0F),
                  Math.clamp(p.style, 0, 2)
               )
               .putVec4(red(p.tint), green(p.tint), blue(p.tint), GpuBufferSet.clamp(p.tintStrength, 0.0F, 0.5F))
               .putVec4(red(sky), green(sky), blue(sky), Math.clamp(p.steps, 8, 40))
               .get()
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
   }

   public static float red(int rgb) {
      return (rgb >> 16 & 0xFF) / 255.0F;
   }

   public static float green(int rgb) {
      return (rgb >> 8 & 0xFF) / 255.0F;
   }

   public static float blue(int rgb) {
      return (rgb & 0xFF) / 255.0F;
   }

   public static void clear() {
      SCENE.close();
      REFLECTION.close();
      CLOCK.suspend();
   }

   public static void reset() {
      clear();
      BUFFERS.close();
      QUALITY.reset();
      CLOCK.reset();
      disabled = false;
      time = 0.0F;
   }
}
