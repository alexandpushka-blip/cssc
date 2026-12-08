package tech.templar.render;
import tech.templar.util.math.PyramidPlan;
import tech.templar.util.math.Region;
import tech.templar.util.render.CrmRuntime;
import tech.templar.world.DimensionUtil;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import org.lwjgl.system.MemoryStack;

public final class BloomRenderer {
   public static final GpuTexture[] textures = new GpuTexture[3];
   public static final GpuTextureView[] views = new GpuTextureView[3];
   public static RenderPipeline down;
   public static RenderPipeline up;
   public static GpuBuffer settings;
   public static int width;
   public static int height;

   public static int render(GpuTextureView source, List<PyramidPlan> plan, int w, int h) {
      CrmRuntime.flushHudDraws();
      init();
      ensure(w, h);
      CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
      GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);

      for (PyramidPlan step : plan) {
         if (!step.regions().isEmpty()) {
            GpuTextureView input = step.sourceLevel() < 0 ? source : views[step.sourceLevel()];
            RenderPass pass = encoder.createRenderPass(() -> "Templar HUD blur", views[step.targetLevel()], Optional.empty());

            try {
               pass.setPipeline(step.down() ? down : up);
               pass.disableScissor();
               pass.setUniform("BlurInfo", settings);
               pass.bindTexture("InSampler", input, sampler);

               for (Region rect : step.regions()) {
                  pass.enableScissor(rect.x0(), step.height() - rect.y1(), rect.x1() - rect.x0(), rect.y1() - rect.y0());
                  pass.draw(3, 1, 0, 0);
               }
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
      }

      return CrmRuntime.resources().borrowTexture(views[0]);
   }

   public static void init() {
      if (settings == null) {
         down = pipeline("hud_blur_down");
         up = pipeline("hud_blur_up");
         MemoryStack stack = MemoryStack.stackPush();

         try {
            settings = RenderSystem.getDevice()
               .createBuffer(() -> "Templar HUD blur settings", 128, Std140Builder.onStack(stack, 16).putVec4(3.2F, 0.0F, 0.0F, 0.0F).get());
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
   }

   public static RenderPipeline pipeline(String name) {
      RenderPipeline result = RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/" + name))
         .withVertexShader(Identifier.withDefaultNamespace("core/screenquad"))
         .withFragmentShader(Identifier.fromNamespaceAndPath("templar", "core/" + name))
         .withBindGroupLayout(BindGroupLayout.builder().withSampler("InSampler").withUniform("BlurInfo", UniformType.UNIFORM_BUFFER).build())
         .withColorTargetState(new ColorTargetState(Optional.empty(), GpuFormat.RGBA8_UNORM, 15))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build();
      if (!RenderSystem.getDevice().precompilePipeline(result).isValid()) {
         throw new IllegalStateException("Cannot compile " + name);
      } else {
         return result;
      }
   }

   public static void ensure(int w, int h) {
      if (width != w || height != h || views[0] == null) {
         closeTextures();

         try {
            for (int i = 0; i < textures.length; i++) {
               textures[i] = RenderSystem.getDevice()
                  .createTexture(
                     () -> "Templar HUD blur pyramid", 12, GpuFormat.RGBA8_UNORM, DimensionUtil.dimension(w, i), DimensionUtil.dimension(h, i), 1, 1
                  );
               views[i] = RenderSystem.getDevice().createTextureView(textures[i]);
            }

            width = w;
            height = h;
         } catch (RuntimeException | Error failure) {
            closeTextures();
            throw failure;
         }
      }
   }

   public static void closeTextures() {
      for (int i = 0; i < textures.length; i++) {
         if (views[i] != null) {
            views[i].close();
            views[i] = null;
         }

         if (textures[i] != null) {
            textures[i].close();
            textures[i] = null;
         }
      }

      height = 0;
      width = 0;
   }

   public static void shutdown() {
      closeTextures();
      if (settings != null) {
         settings.close();
         settings = null;
      }

      up = null;
      down = null;
   }
}
