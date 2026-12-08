package tech.templar.render;
import tech.templar.render.core.Color;
import tech.templar.util.render.CrmRuntime;
import tech.templar.util.render.GlStateController;
import tech.templar.util.render.GpuMatrixSnippet;
import tech.templar.util.render.MatrixSnippet;
import tech.templar.util.render.Programs;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.ferra13671.cometrenderer.glsl.compiler.GlslFileEntry;
import com.ferra13671.cometrenderer.plugins.bettercompiler.BetterCompilerPlugin;
import com.ferra13671.cometrenderer.scissor.ScissorRect;
import com.ferra13671.cometrenderer.utils.GLVersion;
import com.ferra13671.cometrenderer.utils.Mesa3DVersion;
import com.ferra13671.gltextureutils.GLTextureSystem;
import java.util.Arrays;
import lombok.Generated;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RenderBootstrap {
   public static final Logger logger = LoggerFactory.getLogger("CometRenderer");
   public static MatrixSnippet controller;
   public static Programs programs;
   public static Framebuffer mainFramebuffer;

   public static void initRender() {
      CometRenderer.setLogger(new com.ferra13671.cometrenderer.utils.Logger() {
         public void log(String message) {
            RenderBootstrap.logger.info(message);
         }

         public void warn(String message) {
            RenderBootstrap.logger.warn(message);
         }

         public void error(String message) {
            RenderBootstrap.logger.error(message);
         }
      });
      if (CrmRuntime.active()) {
         GLTextureSystem.setGlController(new GlStateController());
      }

      CometRenderer.init();
      CometRenderer.getLogger()
         .log(String.format("Initialized CometRenderer %s", CometRenderer.getRegistry().get(CometTags.COMET_RENDERER_VERSION).orElseThrow()));
      if (CrmRuntime.active()) {
         CometRenderer.getLogger().log("CRM uses Minecraft native GPU pipelines");
      } else {
         CometRenderer.getLogger()
            .log(String.format("OpenGL version: %s", ((GLVersion)CometRenderer.getRegistry().get(CometTags.GL_VERSION).orElseThrow()).glVersion));
         Mesa3DVersion mesa3DVersion = (Mesa3DVersion)CometRenderer.getRegistry().get(CometTags.MESA_VERSION).orElseThrow();
         CometRenderer.getLogger().log(String.format("Mesa3D version: %s", mesa3DVersion == Mesa3DVersion.NONE ? "not supported" : mesa3DVersion.version()));
         CometRenderer.getLogger().log(String.format("GPU: %s", CometRenderer.getRegistry().get(CometTags.GPU).orElseThrow()));
         CometRenderer.getLogger()
            .log(String.format("OpenGL extensions: %s", Arrays.toString((Object[])CometRenderer.getRegistry().get(CometTags.GL_EXTENSIONS).orElseThrow())));
      }

      BetterCompilerPlugin.init();
      controller = new GpuMatrixSnippet();
      BetterCompilerPlugin.registerShaderLibraries(
         new GlslFileEntry[]{controller.getMatricesShaderLib(), CrmShaderLibraries.SHADER_COLOR, CrmShaderLibraries.ROUNDED, CrmShaderLibraries.ROUNDED_BASE}
      );
      programs = new Programs();
   }

   public static void applyMatrixUniform() {
      controller.applyMatrixUniform();
   }

   public static Framebuffer getMainFramebuffer() {
      if (mainFramebuffer == null) {
         mainFramebuffer = controller.createMainFramebuffer();
      }

      return mainFramebuffer;
   }

   public static void clearSamplers() {
      for (int i = 0; i < 12; i++) {
         CometRenderer.setSampler(i, null);
      }
   }

   public static ScissorRect fixScissorRect(ScissorRect scissorRect, int scale) {
      return new ScissorRect(
         scissorRect.x() * scale,
         getMainFramebuffer().getHeight() - (scissorRect.y() + scissorRect.height()) * scale,
         scissorRect.width() * scale,
         scissorRect.height() * scale
      );
   }

   public static Color getColorFromMinecraftCode(char code) {
      return controller.getColorFromMinecraftCode(code);
   }

   @Generated
   public RenderBootstrap() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   @Generated
   public static Programs getPrograms() {
      return programs;
   }
}
