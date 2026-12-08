package tech.templar.render;
import tech.templar.util.render.BlizzardParams;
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
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.lwjgl.system.MemoryStack;

public final class BlizzardRenderer {
   public static final int MIST_SIZE = new Std140SizeCalculator()
      .putMat4f()
      .putMat4f()
      .putMat4f()
      .putVec4()
      .putVec4()
      .putVec4()
      .putVec4()
      .putVec4()
      .putVec4()
      .get();
   public static final RenderPipeline MIST = GpuBufferSet.pipeline("ambience_blizzard", "Blizzard", true, "DepthSampler");
   public static final GpuBufferSet MIST_BUFFERS = new GpuBufferSet();
   public static final Matrix4f INVERSE_PROJECTION = new Matrix4f();
   public static final Matrix4f INVERSE_VIEW = new Matrix4f();
   public static final Matrix4f INVERSE_SCENE_PROJECTION = new Matrix4f();
   public static final FogClock CLOCK = new FogClock();
   public static double driftX;
   public static double driftZ;
   public static float previousTime;
   public static boolean disabled;

   public static void apply(Matrix4fc view, Matrix4f projection, BlizzardParams p) {
      Minecraft mc = Minecraft.getInstance();
      if (!disabled) {
         if (mc.level != null && mc.player != null && !(p.intensity <= 0.0F) && mc.gameRenderer.mainCamera().getFluidInCamera() == FogType.NONE) {
            RenderTarget main = mc.gameRenderer.mainRenderTarget();
            if (main != null && main.getColorTextureView() != null && main.width > 0 && main.height > 0) {
               try {
                  float end = GpuBufferSet.clamp(p.distance, 4.0F, 128.0F);
                  float start = GpuBufferSet.clamp(p.start, 0.0F, end - 1.0F);
                  float fade = GpuBufferSet.clamp(p.fade, 0.25F, Math.min(24.0F, (end - start) * 0.5F));
                  GpuTextureView depth = UiFramebuffer.view();
                  if (depth == null) {
                     return;
                  }

                  float time = CLOCK.advance(System.nanoTime(), mc.isPaused() || mc.level.tickRateManager().isFrozen());
                  float dt = Math.clamp(time - previousTime, 0.0F, 0.1F);
                  previousTime = time;
                  float speed = p.gusts
                     ? Math.max(p.wind, 4.0F) + 3.5F + (float)Math.sin(time * 0.7F) * 2.2F + (float)Math.sin(time * 0.23F + 1.7F) * 3.0F
                     : p.wind;
                  float direction = p.adaptive ? (float)Math.sin(time * 0.035F) * 55.0F + (float)Math.sin(time * 0.017F + 1.7F) * 25.0F : p.direction;
                  float angle = (float)Math.toRadians(direction + (p.gusts ? Math.sin(time * 0.11F) * 14.0 : 0.0));
                  float wx = (float)Math.sin(angle) * speed;
                  float wz = (float)Math.cos(angle) * speed;
                  driftX += wx * dt;
                  driftZ += wz * dt;
                  CameraRenderState cameraState = mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
                  Matrix4f weatherProjection = cameraState.projectionMatrix;
                  Matrix4f weatherView = cameraState.viewRotationMatrix;
                  INVERSE_PROJECTION.set(weatherProjection).invert();
                  INVERSE_VIEW.set(weatherView).invert();
                  INVERSE_SCENE_PROJECTION.set(projection).invert();
                  Vec3 camera = mc.gameRenderer.mainCamera().position();
                  CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
                  GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
                  float r = WetProRenderer.red(p.color);
                  float g = WetProRenderer.green(p.color);
                  float b = WetProRenderer.blue(p.color);
                  if (p.mist > 0.0F) {
                     MIST_BUFFERS.ensure("Blizzard mist", MIST_SIZE);
                     MemoryStack stack = MemoryStack.stackPush();

                     try {
                        encoder.writeToBuffer(
                           MIST_BUFFERS.params.slice(),
                           Std140Builder.onStack(stack, MIST_SIZE)
                              .putMat4f(INVERSE_PROJECTION)
                              .putMat4f(INVERSE_VIEW)
                              .putMat4f(INVERSE_SCENE_PROJECTION)
                              .putVec4(wrap(camera.x, 4096.0), (float)camera.y, wrap(camera.z, 4096.0), time)
                              .putVec4(
                                 p.intensity * p.mist,
                                 Math.clamp(speed / 12.0F, 0.55F, 1.25F),
                                 end,
                                 RenderSystem.getDevice().getDeviceInfo().isZZeroToOne() ? 1.0F : 0.0F
                              )
                              .putVec4(wrap(driftX, 4096.0), wrap(driftZ, 4096.0), (float)Math.sin(angle), (float)Math.cos(angle))
                              .putVec4(r, g, b, 1.0F)
                              .putVec4(start, fade, 0.0F, 0.0F)
                              .putVec4(0.0F, 0.0F, p.adaptive ? 1.0F : 0.0F, speed)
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

                     RenderPass pass = encoder.createRenderPass(() -> "templar/blizzard_mist", main.getColorTextureView(), Optional.empty());

                     try {
                        pass.setPipeline(MIST);
                        pass.setUniform("Blizzard", MIST_BUFFERS.params);
                        pass.bindTexture("DepthSampler", depth, sampler);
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
                  } else {
                     MIST_BUFFERS.close();
                  }
               } catch (Exception failure) {
                  clear();
                  disabled = true;
                  System.err.println("[CustomWorld] Blizzard failed; toggle the module to retry.");
                  failure.printStackTrace();
               }
            }
         } else {
            clear();
         }
      }
   }

   public static float wrap(double value, double period) {
      return (float)(value - Math.floor(value / period) * period);
   }

   public static void clear() {
      MIST_BUFFERS.close();
      CLOCK.suspend();
   }

   public static void reset() {
      clear();
      CLOCK.reset();
      driftZ = 0.0;
      driftX = 0.0;
      previousTime = 0.0F;
      disabled = false;
   }
}
