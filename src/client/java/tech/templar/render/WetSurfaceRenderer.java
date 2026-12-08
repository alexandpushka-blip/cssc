package tech.templar.render;
import tech.templar.util.render.FogClock;
import tech.templar.util.render.RainWetParams;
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
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import tech.templar.features.module.visuals.CustomWorld;

public final class WetSurfaceRenderer {
   public static final Identifier SHADER = Identifier.fromNamespaceAndPath("templar", "core/wet_surface");
   public static final int PARAMS_SIZE = new Std140SizeCalculator()
      .putMat4f()
      .putMat4f()
      .putMat4f()
      .putMat4f()
      .putVec4()
      .putVec4()
      .putVec4()
      .putVec4()
      .putVec4()
      .get();
   public static final RenderPipeline PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/wet_surface"))
         .withVertexShader(SHADER)
         .withFragmentShader(SHADER)
         .withBindGroupLayout(
            BindGroupLayout.builder().withSampler("u_SceneTexture").withSampler("u_DepthTexture").withUniform("WetParams", UniformType.UNIFORM_BUFFER).build()
         )
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ZERO)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static GpuBuffer paramsBuffer;
   public static GpuBuffer dummyVertex;
   public static GpuTexture scene;
   public static GpuTextureView sceneView;
   public static int width = -1;
   public static int height = -1;
   public static boolean disabled;
   public static final FogClock CLOCK = new FogClock();
   public static final Matrix4f VIEW = new Matrix4f();
   public static final Matrix4f INVERSE_VIEW = new Matrix4f();
   public static final Matrix4f INVERSE_PROJECTION = new Matrix4f();

   public static void apply(Matrix4fc view, Matrix4f projection, RainWetParams p) {
      Minecraft mc = Minecraft.getInstance();
      RenderTarget main = mc.gameRenderer.mainRenderTarget();
      if (!disabled && mc.level != null && main != null && main.getColorTextureView() != null && main.width >= 1 && main.height >= 1) {
         if (p.wetness <= 0.0F) {
            clear();
         } else {
            try {
               GpuTextureView depth = UiFramebuffer.view();
               if (depth == null) {
                  return;
               }

               ensureScene(main.width, main.height);
               RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(main.getColorTexture(), scene, 0, 0, 0, 0, 0, width, height);
               upload(view, projection, mc.gameRenderer.mainCamera().position(), p);
               RenderPass pass = RenderSystem.getDevice()
                  .createCommandEncoder()
                  .createRenderPass(() -> "templar/wet_surface", main.getColorTextureView(), Optional.empty());

               try {
                  pass.setPipeline(PIPELINE);
                  pass.setUniform("WetParams", paramsBuffer);
                  pass.bindTexture("u_SceneTexture", sceneView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                  pass.bindTexture("u_DepthTexture", depth, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  pass.draw(6, 1, 0, 0);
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
            } catch (Exception failure) {
               disabled = true;
               clear();
               System.err.println("[Rain] Wet surface pass disabled until Rain is toggled: " + failure);
            }
         }
      }
   }

   public static void upload(Matrix4fc view, Matrix4f projection, Vec3 camera, RainWetParams p) {
      if (paramsBuffer == null || paramsBuffer.isClosed()) {
         paramsBuffer = RenderSystem.getDevice().createBuffer(() -> "Rain wet params", 136, PARAMS_SIZE);
      }

      Minecraft mc = Minecraft.getInstance();
      float time = CLOCK.advance(System.nanoTime(), mc.isPaused());
      int sky = CustomWorld.reflectionSkyColor((Integer)mc.level.environmentAttributes().getValue(EnvironmentAttributes.SKY_COLOR, camera));
      VIEW.set(view);
      INVERSE_VIEW.set(view).invert();
      INVERSE_PROJECTION.set(projection).invert();
      MemoryStack stack = MemoryStack.stackPush();

      try {
         ByteBuffer data = Std140Builder.onStack(stack, PARAMS_SIZE)
            .putMat4f(VIEW)
            .putMat4f(projection)
            .putMat4f(INVERSE_PROJECTION)
            .putMat4f(INVERSE_VIEW)
            .putVec4(width, height, time, clamp(p.wetness, 0.0F, 2.0F))
            .putVec4(
               clamp(p.puddleCoverage, 0.0F, 1.0F),
               clamp(p.reflectionStrength, 0.0F, 2.5F),
               clamp(p.maxDistance, 4.0F, 192.0F),
               clamp(p.rippleStrength, 0.0F, 2.0F)
            )
            .putVec4(clamp(p.rainAmount, 0.0F, 2.0F), Math.clamp(p.reflectionSteps, 4, 16), p.ripples ? 1.0F : 0.0F, 0.0F)
            .putVec4((float)camera.x, (float)camera.y, (float)camera.z, 0.0F)
            .putVec4(WetProRenderer.red(sky), WetProRenderer.green(sky), WetProRenderer.blue(sky), 0.0F)
            .get();
         RenderSystem.getDevice().createCommandEncoder().writeToBuffer(paramsBuffer.slice(), data);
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

   public static float clamp(float value, float min, float max) {
      return Float.isFinite(value) ? Math.clamp(value, min, max) : min;
   }

   public static void ensureScene(int w, int h) {
      if (scene == null || scene.isClosed() || width != w || height != h) {
         clear();
         scene = RenderSystem.getDevice().createTexture(() -> "Rain wet scene", 5, GpuFormat.RGBA8_UNORM, w, h, 1, 1);
         sceneView = RenderSystem.getDevice().createTextureView(scene);
         width = w;
         height = h;
      }
   }

   public static GpuBuffer dummyVertex() {
      if (dummyVertex != null && !dummyVertex.isClosed()) {
         return dummyVertex;
      }

      ByteBuffer data = MemoryUtil.memAlloc(4);

      try {
         data.putInt(0).flip();
         dummyVertex = RenderSystem.getDevice().createBuffer(() -> "Rain fullscreen vertex", 32, data);
      } finally {
         MemoryUtil.memFree(data);
      }

      return dummyVertex;
   }

   public static void clear() {
      if (sceneView != null) {
         sceneView.close();
         sceneView = null;
      }

      if (scene != null) {
         scene.close();
         scene = null;
      }

      height = -1;
      width = -1;
      CLOCK.suspend();
   }

   public static void reset() {
      clear();
      if (paramsBuffer != null) {
         paramsBuffer.close();
         paramsBuffer = null;
      }

      if (dummyVertex != null) {
         dummyVertex.close();
         dummyVertex = null;
      }

      disabled = false;
      CLOCK.reset();
   }
}
