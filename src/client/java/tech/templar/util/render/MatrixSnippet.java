package tech.templar.util.render;
import tech.templar.render.core.Color;
import tech.templar.render.RenderBootstrap;

import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.ferra13671.cometrenderer.glsl.GlProgramSnippet;
import com.ferra13671.cometrenderer.glsl.compiler.GlslFileEntry;
import lombok.Generated;
import org.joml.Vector2f;

public abstract class MatrixSnippet {
   public final GlProgramSnippet matrixSnippet = this.loadMatrixSnippet();

   public abstract GlProgramSnippet loadMatrixSnippet();

   public abstract GlslFileEntry getMatricesShaderLib();

   public abstract void setupUIMatrix(int value);

   public abstract void restoreUIMatrix();

   public abstract Vector2f getScaledMousePos(int localValue);

   public abstract void applyMatrixUniform();

   public abstract Framebuffer createMainFramebuffer();

   public abstract Color getColorFromMinecraftCode(char ch);

   public static void initMod() {
      RenderBootstrap.initRender();
   }

   @Generated
   public GlProgramSnippet getMatrixSnippet() {
      return this.matrixSnippet;
   }
}
