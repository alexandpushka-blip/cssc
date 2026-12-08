package tech.templar.render;
import tech.templar.util.render.Scene;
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
import com.mojang.blaze3d.textures.GpuSampler;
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

public final class WetWorldRenderer {
   public static final Identifier SHADER = Identifier.fromNamespaceAndPath("templar", "core/wet_world");
   public static final int PARAMS_SIZE = new Std140SizeCalculator().putVec4().putVec4().putVec4().putVec4().putVec4().putMat4f().putMat4f().get();
   public static final RenderPipeline PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/wet_world"))
         .withVertexShader(SHADER)
         .withFragmentShader(SHADER)
         .withBindGroupLayout(
            BindGroupLayout.builder().withSampler("Scene").withSampler("DepthSampler").withUniform("ReflectParams", UniformType.UNIFORM_BUFFER).build()
         )
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ZERO)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static GpuBuffer paramsBuffer;
   public static GpuBuffer dummyVertexBuffer;
   public static GpuTexture sceneCopy;
   public static GpuTextureView sceneView;
   public static int width = -1;
   public static int height = -1;
   public static boolean disabled;
   public static boolean used;

   public static void apply(Matrix4fc modelView, Matrix4f projection, float reflectivity, float wetness, String quality) {
      if (!disabled) {
         Minecraft mc = Minecraft.getInstance();
         RenderTarget main = mc.gameRenderer.mainRenderTarget();
         if (mc.level != null && main != null && main.getColorTextureView() != null) {
            if (main.width > 0 && main.height > 0) {
               if (wetness <= 0.0F) {
                  clear();
               } else {
                  try {
                     GpuTextureView depth = UiFramebuffer.view();
                     if (depth == null) {
                        return;
                     }

                     ensureSceneCopy(main.width, main.height);
                     used = true;
                     RenderSystem.getDevice()
                        .createCommandEncoder()
                        .copyTextureToTexture(main.getColorTexture(), sceneCopy, 0, 0, 0, 0, 0, main.width, main.height);
                     Matrix4f viewProj = new Matrix4f(projection).mul(modelView);
                     Matrix4f invViewProj = new Matrix4f(viewProj).invert();
                     Vec3 camera = mc.gameRenderer.mainCamera().position();
                     int sky = CustomWorld.reflectionSkyColor((Integer)mc.level.environmentAttributes().getValue(EnvironmentAttributes.SKY_COLOR, camera));
                     float sunAngle = (Float)mc.level.environmentAttributes().getValue(EnvironmentAttributes.SUN_ANGLE, camera) * (float) (Math.PI / 180.0);

                     float steps = switch (quality) {
                        case "Низкое" -> 14.0F;
                        case "Высокое" -> 40.0F;
                        default -> 24.0F;
                     };
                     upload(camera, sky, sunAngle, reflectivity, wetness, steps, invViewProj, viewProj);
                     GpuSampler linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
                     GpuSampler nearest = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
                     RenderPass pass = RenderSystem.getDevice()
                        .createCommandEncoder()
                        .createRenderPass(() -> "templar/wet_world", main.getColorTextureView(), Optional.empty());

                     try {
                        pass.setPipeline(PIPELINE);
                        pass.setUniform("ReflectParams", paramsBuffer);
                        pass.bindTexture("Scene", sceneView, linear);
                        pass.bindTexture("DepthSampler", depth, nearest);
                        pass.draw(6, 1, 0, 0);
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
                  } catch (Throwable throwable) {
                     disabled = true;
                     throwable.printStackTrace();
                     clear();
                  }
               }
            }
         }
      }
   }

   public static void upload(Vec3 camera, int sky, float sunAngle, float reflectivity, float wetness, float steps, Matrix4f invViewProj, Matrix4f viewProj) {
      if (paramsBuffer == null || paramsBuffer.isClosed()) {
         paramsBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar wet world params", 136, PARAMS_SIZE);
      }

      float sr = (sky >> 16 & 0xFF) / 255.0F;
      float sg = (sky >> 8 & 0xFF) / 255.0F;
      float sb = (sky & 0xFF) / 255.0F;
      MemoryStack stack = MemoryStack.stackPush();

      try {
         ByteBuffer data = Std140Builder.onStack(stack, PARAMS_SIZE)
            .putVec4((float)camera.x, (float)camera.y, (float)camera.z, (float)(System.currentTimeMillis() % 3600000L) / 1000.0F)
            .putVec4(sr, sg, sb, reflectivity)
            .putVec4(-((float)Math.sin(sunAngle)), (float)Math.cos(sunAngle), 0.0F, wetness)
            .putVec4(0.0F, 0.45F, steps, 0.98F)
            .putVec4(24.0F, 1.0F, 1.0F, 0.0F)
            .putMat4f(invViewProj)
            .putMat4f(viewProj)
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

   public static void ensureSceneCopy(int w, int h) {
      if (sceneCopy == null || sceneCopy.isClosed() || width != w || height != h) {
         closeSceneCopy();
         sceneCopy = RenderSystem.getDevice().createTexture(() -> "Templar wet world scene", 5, GpuFormat.RGBA8_UNORM, w, h, 1, 1);
         sceneView = RenderSystem.getDevice().createTextureView(sceneCopy);
         width = w;
         height = h;
      }
   }

   public static GpuBuffer dummyVertexBuffer() {
      if (dummyVertexBuffer != null && !dummyVertexBuffer.isClosed()) {
         return dummyVertexBuffer;
      }

      ByteBuffer data = MemoryUtil.memAlloc(4);
      data.putInt(0).flip();

      try {
         dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar wet world dummy vertex", 32, data);
      } finally {
         MemoryUtil.memFree(data);
      }

      return dummyVertexBuffer;
   }

   public static void clearIfIdle() {
      if (!used) {
         clear();
      }

      used = false;
   }

   public static void clear() {
      closeSceneCopy();
   }

   public static void reset() {
      clear();
      if (paramsBuffer != null) {
         paramsBuffer.close();
         paramsBuffer = null;
      }

      if (dummyVertexBuffer != null) {
         dummyVertexBuffer.close();
         dummyVertexBuffer = null;
      }

      used = false;
      disabled = false;
   }

   public static void closeSceneCopy() {
      if (sceneView != null) {
         sceneView.close();
         sceneView = null;
      }

      if (sceneCopy != null) {
         sceneCopy.close();
         sceneCopy = null;
      }

      height = -1;
      width = -1;
   }
}
