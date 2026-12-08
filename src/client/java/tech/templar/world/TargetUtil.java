package tech.templar.world;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import org.joml.Vector4f;
import tech.templar.Templar;

public final class TargetUtil {
   public static final RenderPipeline RESTORE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/hands_restore"))
         .withVertexShader(Identifier.fromNamespaceAndPath("templar", "core/shader_hands"))
         .withFragmentShader(Identifier.fromNamespaceAndPath("templar", "core/hands_restore"))
         .withBindGroupLayout(BindGroupLayout.builder().withSampler("HandsSampler").build())
         .withColorTargetState(
            new ColorTargetState(
               Optional.of(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA, BlendFactor.ZERO, BlendFactor.ONE)), GpuFormat.RGBA8_UNORM, 7
            )
         )
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static TextureTarget target;
   public static final RenderPipeline MERGE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/hands_capture_merge"))
         .withVertexShader(Identifier.fromNamespaceAndPath("templar", "core/shader_hands"))
         .withFragmentShader(Identifier.fromNamespaceAndPath("templar", "core/hands_restore"))
         .withShaderDefine("MERGE_CAPTURE")
         .withBindGroupLayout(BindGroupLayout.builder().withSampler("HandsSampler").withSampler("HandsDepthSampler").build())
         .withColorTargetState(
            new ColorTargetState(
               Optional.of(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA, BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA)),
               GpuFormat.RGBA8_UNORM,
               15
            )
         )
         .withDepthStencilState(Optional.of(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true)))
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static TextureTarget mainHandTarget;
   public static TextureTarget offHandTarget;
   public static InteractionHand captureHand;
   public static boolean separated;
   public static boolean separationFailed;
   public static boolean capturing;
   public static boolean valid;
   public static boolean errorLogged;

   public static TextureTarget target() {
      return captureHand == null ? target : handTarget(captureHand);
   }

   public static TextureTarget handTarget(InteractionHand hand) {
      return hand == InteractionHand.MAIN_HAND ? mainHandTarget : offHandTarget;
   }

   public static boolean hasSeparatedHands() {
      return separated;
   }

   public static boolean capturesHand(InteractionHand hand) {
      return !capturing || captureHand == null || captureHand == hand;
   }

   public static boolean isCapturing() {
      return capturing;
   }

   public static boolean beginCapture() {
      return beginCapture(null);
   }

   public static boolean beginCapture(InteractionHand hand) {
      valid = false;
      if (capturing) {
         return false;
      }

      separated = false;

      try {
         RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
         if (main != null && main.width > 0 && main.height > 0) {
            if (target == null) {
               target = new TextureTarget("templar_hands_capture", main.width, main.height, true, GpuFormat.RGBA8_UNORM);
            } else if (target.width != main.width || target.height != main.height) {
               target.resize(main.width, main.height);
            }

            if (hand != null) {
               TextureTarget layer = handTarget(hand);
               if (layer == null) {
                  layer = new TextureTarget("templar_hands_capture_" + hand.name(), main.width, main.height, true, GpuFormat.RGBA8_UNORM);
               } else if (layer.width != main.width || layer.height != main.height) {
                  layer.resize(main.width, main.height);
               }

               if (hand == InteractionHand.MAIN_HAND) {
                  mainHandTarget = layer;
               } else {
                  offHandTarget = layer;
               }
            }

            captureHand = hand;
            TextureTarget destination = target();
            RenderSystem.getDevice()
               .createCommandEncoder()
               .clearColorAndDepthTextures(destination.getColorTexture(), new Vector4f(0.0F), destination.getDepthTexture(), 0.0);
            capturing = true;
            return true;
         } else {
            return false;
         }
      } catch (RuntimeException | Error failure) {
         capturing = false;
         captureHand = null;
         if (hand != null) {
            separationFailed = true;
         }

         report(failure);
         return false;
      }
   }

   public static void endCapture() {
      valid = capturing;
      capturing = false;
      captureHand = null;
   }

   public static boolean mergeHandCaptures() {
      if (valid && mainHandTarget != null && offHandTarget != null) {
         try {
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            encoder.clearColorAndDepthTextures(target.getColorTexture(), new Vector4f(0.0F), target.getDepthTexture(), 0.0);

            for (InteractionHand hand : InteractionHand.values()) {
               TextureTarget source = handTarget(hand);
               RenderPass pass = encoder.createRenderPass(
                  () -> "templar/hands_capture_merge", target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty()
               );

               try {
                  pass.setPipeline(MERGE);
                  pass.bindTexture("HandsSampler", source.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                  pass.bindTexture("HandsDepthSampler", source.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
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
            }

            separated = true;
            return true;
         } catch (RuntimeException | Error failure) {
            valid = false;
            separated = false;
            separationFailed = true;
            report(failure);
            return false;
         }
      } else {
         return false;
      }
   }

   public static void restoreVanillaHands() {
      if (valid && target != null) {
         RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
         RenderPass pass = RenderSystem.getDevice()
            .createCommandEncoder()
            .createRenderPass(() -> "templar/hands_restore", main.getColorTextureView(), Optional.empty());

         try {
            pass.setPipeline(RESTORE);
            pass.bindTexture("HandsSampler", target.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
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
      }
   }

   public static void destroy() {
      capturing = false;
      valid = false;
      separated = false;
      captureHand = null;
      separationFailed = false;
      if (target != null) {
         target.destroyBuffers();
         target = null;
      }

      if (mainHandTarget != null) {
         mainHandTarget.destroyBuffers();
         mainHandTarget = null;
      }

      if (offHandTarget != null) {
         offHandTarget.destroyBuffers();
         offHandTarget = null;
      }

      errorLogged = false;
   }

   public static void report(Throwable failure) {
      if (!errorLogged) {
         errorLogged = true;
         System.err.println("[Templar] Hands render failed: " + failure);
         failure.printStackTrace();
      }
   }
}
