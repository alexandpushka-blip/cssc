package tech.templar.util.render;
import tech.templar.util.world.PreviousStyle;
import tech.templar.util.world.Style;
import tech.templar.render.core.Color;
import tech.templar.render.core.Mesh;
import tech.templar.render.core.VertexFormat;
import tech.templar.render.DrawCall;
import tech.templar.render.RenderBootstrap;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.glsl.GlProgram;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.FloatUniform;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.IntUniform;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.Vec2GlUniform;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.Vec4GlUniform;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import org.joml.Vector2f;
import org.joml.Vector4f;

public class Background extends DrawCall {
   public static final Vector2f RESOLUTION = new Vector2f();
   public static final Vector4f COLOR_A = new Vector4f();
   public static final Vector4f COLOR_B = new Vector4f();
   public static final Vector4f THEME_BASE = new Vector4f();
   public static final Vector4f THEME_ACCENT = new Vector4f();
   public float resWidth;
   public float resHeight;
   public float time;
   public PreviousStyle previousStyle = PreviousStyle.LIQUID;
   public PreviousStyle style = PreviousStyle.LIQUID;
   public float transition = 1.0F;
   public float shade;
   public Color colorA = Color.of(16, 22, 40, 255);
   public Color colorB = Color.of(91, 126, 255, 255);
   public Color themeBase = Color.of(16, 22, 40, 255);
   public Color themeAccent = Color.of(91, 126, 255, 255);

   public Background() {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(DrawMode.QUADS, com.ferra13671.cometrenderer.vertex.format.VertexFormat.POSITION));
   }

   public Background(Runnable preDrawRunnable) {
      this();
      this.preDrawRunnable = preDrawRunnable;
   }

   public Background fullscreen(float width, float height, float time) {
      this.resWidth = width;
      this.resHeight = height;
      this.time = time;
      this.meshBuilder.vertex(0.0F, 0.0F, 0.0F);
      this.meshBuilder.vertex(0.0F, height, 0.0F);
      this.meshBuilder.vertex(width, height, 0.0F);
      this.meshBuilder.vertex(width, 0.0F, 0.0F);
      return this;
   }

   public Background colors(Color a, Color b) {
      this.colorA = a;
      this.colorB = b;
      return this;
   }

   public Background styles(PreviousStyle previous, PreviousStyle current, float transition) {
      this.previousStyle = previous;
      this.style = current;
      this.transition = Math.clamp(transition, 0.0F, 1.0F);
      return this;
   }

   public Background themeColors(Color base, Color accent) {
      this.themeBase = base;
      this.themeAccent = accent;
      return this;
   }

   public Background shade(float opacity) {
      this.shade = Math.clamp(opacity, 0.0F, 1.0F);
      return this;
   }

   @Override
   public void draw() {
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().MENU_BACKGROUND);
      GlProgram program = CometRenderer.getCurrentProgram();
      ((Vec2GlUniform)program.getUniform("Resolution", UniformType.VEC2)).set(RESOLUTION.set(this.resWidth, this.resHeight));
      ((FloatUniform)program.getUniform("Time", UniformType.FLOAT)).set(this.time);
      ((IntUniform)program.getUniform("PreviousStyle", UniformType.INT)).set(this.previousStyle.ordinal());
      ((IntUniform)program.getUniform("Style", UniformType.INT)).set(this.style.ordinal());
      ((FloatUniform)program.getUniform("Transition", UniformType.FLOAT)).set(this.transition);
      ((FloatUniform)program.getUniform("Shade", UniformType.FLOAT)).set(this.shade);
      float[] a = this.colorA.getColor();
      float[] b = this.colorB.getColor();
      ((Vec4GlUniform)program.getUniform("ColorA", UniformType.VEC4)).set(COLOR_A.set(a[0], a[1], a[2], a[3]));
      ((Vec4GlUniform)program.getUniform("ColorB", UniformType.VEC4)).set(COLOR_B.set(b[0], b[1], b[2], b[3]));
      float[] base = this.themeBase.getColor();
      float[] accent = this.themeAccent.getColor();
      ((Vec4GlUniform)program.getUniform("ThemeBase", UniformType.VEC4)).set(THEME_BASE.set(base[0], base[1], base[2], base[3]));
      ((Vec4GlUniform)program.getUniform("ThemeAccent", UniformType.VEC4)).set(THEME_ACCENT.set(accent[0], accent[1], accent[2], accent[3]));
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      CometRenderer.draw(this.mesh, false);
   }
}
