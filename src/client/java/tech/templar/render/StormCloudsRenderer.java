package tech.templar.render;
import tech.templar.util.render.CloudParams;
import tech.templar.util.render.DownsampleScales;
import tech.templar.util.render.FogClock;
import tech.templar.util.render.GpuBufferSet;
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
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

public final class StormCloudsRenderer {
   public static final int SIZE = new Std140SizeCalculator()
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
   public static final RenderPipeline VOLUME = GpuBufferSet.pipeline("storm_clouds", "CloudParams", false, "DepthSampler");
   public static final RenderPipeline COMPOSITE = GpuBufferSet.pipeline("storm_clouds_composite", "CloudParams", true, "DepthSampler", "Clouds");
   public static final GpuBufferSet BUFFERS = new GpuBufferSet();
   public static final TextureTargetCache CLOUDS = new TextureTargetCache();
   public static final DownsampleScales QUALITY = new DownsampleScales();
   public static final Matrix4f INVERSE_VIEW = new Matrix4f();
   public static final Matrix4f INVERSE_PROJECTION = new Matrix4f();
   public static final Matrix4f INVERSE_SCENE_PROJECTION = new Matrix4f();
   public static final FogClock CLOCK = new FogClock();
   public static float time;
   public static boolean disabled;

   public static void apply(Matrix4fc view, Matrix4f projection, CloudParams p) {
      Minecraft mc = Minecraft.getInstance();
      RenderTarget main = mc.gameRenderer.mainRenderTarget();
      if (!disabled && mc.level != null && main != null && main.getColorTextureView() != null && main.width >= 1 && main.height >= 1) {
         if (!(p.coverage <= 0.0F) && !(p.density <= 0.0F)) {
            try {
               GpuTextureView depth = UiFramebuffer.view();
               if (depth == null) {
                  return;
               }

               long now = System.nanoTime();
               time = CLOCK.advance(now, mc.isPaused());
               float scale = QUALITY.scale(p.resolution, mc.getFps(), p.targetFps, now);
               CLOUDS.ensure("CustomWorld cloud volume", Math.round(main.width * scale), Math.round(main.height * scale), true);
               BUFFERS.ensure("CustomWorld clouds", SIZE);
               CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
               CameraRenderState cameraState = mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
               INVERSE_VIEW.set(cameraState.viewRotationMatrix).invert();
               INVERSE_PROJECTION.set(cameraState.projectionMatrix).invert();
               INVERSE_SCENE_PROJECTION.set(projection).invert();
               Vec3 camera = mc.gameRenderer.mainCamera().position();
               float sun = (Float)mc.level.environmentAttributes().getValue(EnvironmentAttributes.SUN_ANGLE, camera) * (float) (Math.PI / 180.0);
               MemoryStack stack = MemoryStack.stackPush();

               try {
                  encoder.writeToBuffer(
                     BUFFERS.params.slice(),
                     Std140Builder.onStack(stack, SIZE)
                        .putMat4f(INVERSE_PROJECTION)
                        .putMat4f(INVERSE_VIEW)
                        .putMat4f(INVERSE_SCENE_PROJECTION)
                        .putVec4(main.width, main.height, CLOUDS.width, CLOUDS.height)
                        .putVec4((float)camera.x, (float)camera.y, (float)camera.z, time)
                        .putVec4(
                           GpuBufferSet.clamp(p.height, -32.0F, 512.0F),
                           GpuBufferSet.clamp(p.thickness, 8.0F, 128.0F),
                           GpuBufferSet.clamp(p.scale, 0.3F, 3.0F),
                           GpuBufferSet.clamp(p.distance, 256.0F, 4096.0F)
                        )
                        .putVec4(
                           GpuBufferSet.clamp(p.coverage, 0.0F, 1.0F),
                           GpuBufferSet.clamp(p.density, 0.0F, 1.5F),
                           GpuBufferSet.clamp(p.speed, 0.0F, 30.0F),
                           GpuBufferSet.clamp(p.direction, 0.0F, 360.0F) * (float) (Math.PI / 180.0)
                        )
                        .putVec4(WetProRenderer.red(p.light), WetProRenderer.green(p.light), WetProRenderer.blue(p.light), GpuBufferSet.clamp(p.lighting, 0.0F, 2.0F))
                        .putVec4(WetProRenderer.red(p.shadow), WetProRenderer.green(p.shadow), WetProRenderer.blue(p.shadow), GpuBufferSet.clamp(p.silver, 0.0F, 2.0F))
                        .putVec4(-((float)Math.sin(sun)), (float)Math.cos(sun), 0.25F, Math.clamp(p.steps, 12, 56))
                        .putVec4(Math.clamp(p.style, 0, 3), 0.0F, 0.0F, 0.0F)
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

               GpuSampler nearest = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
               RenderPass pass = encoder.createRenderPass(() -> "templar/storm_clouds", CLOUDS.view, Optional.of(new Vector4f(0.0F)));

               try {
                  pass.setPipeline(VOLUME);
                  pass.setUniform("CloudParams", BUFFERS.params);
                  pass.bindTexture("DepthSampler", depth, nearest);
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

               pass = encoder.createRenderPass(() -> "templar/storm_clouds_composite", main.getColorTextureView(), Optional.empty());

               try {
                  pass.setPipeline(COMPOSITE);
                  pass.setUniform("CloudParams", BUFFERS.params);
                  pass.bindTexture("DepthSampler", depth, nearest);
                  pass.bindTexture("Clouds", CLOUDS.view, nearest);
                  pass.draw(3, 1, 0, 0);
               } catch (Throwable throwable4) {
                  if (pass != null) {
                     try {
                        pass.close();
                     } catch (Throwable throwable5) {
                        throwable4.addSuppressed(throwable5);
                     }
                  }

                  throw throwable4;
               }

               if (pass != null) {
                  pass.close();
               }
            } catch (Exception failure) {
               disabled = true;
               clear();
               System.err.println("[CustomWorld] Cloud volume disabled until module toggle: " + failure);
            }
         } else {
            clear();
         }
      }
   }

   public static void clear() {
      CLOUDS.close();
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
