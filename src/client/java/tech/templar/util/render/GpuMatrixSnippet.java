package tech.templar.util.render;
import tech.templar.util.world.Style;
import tech.templar.render.core.Color;
import tech.templar.render.BufferUniformBinder;

import com.ferra13671.cometrenderer.CometLoaders;
import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.State.BooleanState;
import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.ferra13671.cometrenderer.glsl.GlProgramSnippet;
import com.ferra13671.cometrenderer.glsl.compiler.GlslFileEntry;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.plugins.bettercompiler.GlShaderLibraryBuilder;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.network.chat.TextColor;
import org.joml.Vector2f;

public class GpuMatrixSnippet extends MatrixSnippet {
   public final ProjectionMatrixBuffer uiMatrix;
   public final Projection projection = new Projection();

   public GpuMatrixSnippet() {
      com.ferra13671.cometrenderer.State.BLEND = new BooleanState() {
         public void enable() {
            CrmRuntime.blending(true);
         }

         public void disable() {
            CrmRuntime.blending(false);
         }
      };
      com.ferra13671.cometrenderer.State.FRAMEBUFFER = (id, viewport, width, height) -> CrmRuntime.bindFramebuffer(id);
      com.ferra13671.cometrenderer.State.PROGRAM = id -> {};
      this.uiMatrix = new ProjectionMatrixBuffer("ui-matrix-native");
   }

   @Override
   public GlProgramSnippet loadMatrixSnippet() {
      return CometLoaders.IN_JAR
         .createProgramBuilder(new GlProgramSnippet[0])
         .uniform("Projection", UniformType.BUFFER)
         .uniform("modelViewMat", UniformType.MATRIX4)
         .buildSnippet();
   }

   @Override
   public GlslFileEntry getMatricesShaderLib() {
      return new GlShaderLibraryBuilder(CometLoaders.STRING, new GlProgramSnippet[]{this.getMatrixSnippet()})
         .name("matrices")
         .library("layout(std140) uniform Projection {\n    mat4 projMat;\n};\nuniform mat4 modelViewMat;\n")
         .build();
   }

   @Override
   public void setupUIMatrix(int scale) {
      RenderSystem.backupProjectionMatrix();
      this.projection
         .setupOrtho(
            -1000.0F,
            1000.0F,
            (float)Minecraft.getInstance().getWindow().getWidth() / scale,
            (float)Minecraft.getInstance().getWindow().getHeight() / scale,
            true
         );
      RenderSystem.setProjectionMatrix(this.uiMatrix.getBuffer(this.projection), ProjectionType.ORTHOGRAPHIC);
   }

   @Override
   public void restoreUIMatrix() {
      RenderSystem.restoreProjectionMatrix();
   }

   @Override
   public Vector2f getScaledMousePos(int scale) {
      return new Vector2f((float)Minecraft.getInstance().mouseHandler.xpos(), (float)Minecraft.getInstance().mouseHandler.ypos()).mul(1.0F / scale);
   }

   @Override
   public void applyMatrixUniform() {
      CometRenderer.getCurrentProgram().consumeIfUniformPresent("Projection", UniformType.BUFFER, projectionUniform -> {
         GpuBufferSlice slice = RenderSystem.getProjectionMatrixBuffer();
         projectionUniform.set(BufferUniformBinder.GPU_BUFFER_SLICE, slice);
      });
      CometRenderer.getCurrentProgram()
         .consumeIfUniformPresent("modelViewMat", UniformType.MATRIX4, modelViewUniform -> modelViewUniform.set(RenderSystem.getModelViewStack()));
   }

   @Override
   public Framebuffer createMainFramebuffer() {
      return new FramebufferProxy(Minecraft.getInstance().gameRenderer.mainRenderTarget(), new java.awt.Color(0, 0, 0, 0), 0.0, 0);
   }

   @Override
   public Color getColorFromMinecraftCode(char code) {
      ChatFormatting formatting = ChatFormatting.getByCode(code);
      if (formatting == null) {
         return null;
      }

      if (formatting == ChatFormatting.RESET) {
         return Color.ofRGBA(-1);
      }

      TextColor color = net.minecraft.network.chat.Style.EMPTY.applyLegacyFormat(formatting).getColor();
      return color == null ? null : Color.ofRGB(color.getValue());
   }
}
