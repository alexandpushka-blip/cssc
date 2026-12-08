package tech.templar.ui;
import tech.templar.render.core.Color;
import tech.templar.render.core.Mesh;
import tech.templar.render.core.VertexFormat;
import tech.templar.render.DrawCall;
import tech.templar.render.RenderBootstrap;
import tech.templar.util.world.Style;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.glsl.GlProgram;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.FloatUniform;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.Vec2GlUniform;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.Vec4GlUniform;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import org.joml.Vector2f;
import org.joml.Vector4f;

public class CardDraw extends DrawCall {
   public static final Vector2f SCREEN = new Vector2f();
   public static final Vector4f RECT = new Vector4f();
   public static final Vector4f COLOR_A = new Vector4f();
   public static final Vector4f COLOR_B = new Vector4f();
   public float screenWidth;
   public float screenHeight;
   public float x;
   public float y;
   public float width;
   public float height;
   public float radius;
   public float time;
   public float seed;
   public float style;
   public Color colorA = Color.of(91, 126, 255, 255);
   public Color colorB = Color.of(16, 22, 40, 255);

   public CardDraw() {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(DrawMode.QUADS, com.ferra13671.cometrenderer.vertex.format.VertexFormat.POSITION));
   }

   public CardDraw card(
      float screenWidth,
      float screenHeight,
      float x,
      float y,
      float width,
      float height,
      float radius,
      float time,
      float seed,
      int style,
      Color primary,
      Color secondary
   ) {
      this.screenWidth = screenWidth;
      this.screenHeight = screenHeight;
      this.x = x;
      this.y = y;
      this.width = width;
      this.height = height;
      this.radius = radius;
      this.time = time;
      this.seed = seed;
      this.style = style;
      this.colorA = primary;
      this.colorB = secondary;
      this.meshBuilder.vertex(x, y, 0.0F);
      this.meshBuilder.vertex(x, y + height, 0.0F);
      this.meshBuilder.vertex(x + width, y + height, 0.0F);
      this.meshBuilder.vertex(x + width, y, 0.0F);
      return this;
   }

   @Override
   public void draw() {
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().THEME_CARD);
      GlProgram program = CometRenderer.getCurrentProgram();
      ((Vec2GlUniform)program.getUniform("Screen", UniformType.VEC2)).set(SCREEN.set(this.screenWidth, this.screenHeight));
      ((Vec4GlUniform)program.getUniform("Rect", UniformType.VEC4)).set(RECT.set(this.x, this.y, this.width, this.height));
      ((FloatUniform)program.getUniform("Radius", UniformType.FLOAT)).set(this.radius);
      ((FloatUniform)program.getUniform("Time", UniformType.FLOAT)).set(this.time);
      ((FloatUniform)program.getUniform("Seed", UniformType.FLOAT)).set(this.seed);
      ((FloatUniform)program.getUniform("Style", UniformType.FLOAT)).set(this.style);
      float[] a = this.colorA.getColor();
      float[] b = this.colorB.getColor();
      ((Vec4GlUniform)program.getUniform("ColorA", UniformType.VEC4)).set(COLOR_A.set(a[0], a[1], a[2], a[3]));
      ((Vec4GlUniform)program.getUniform("ColorB", UniformType.VEC4)).set(COLOR_B.set(b[0], b[1], b[2], b[3]));
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      CometRenderer.draw(this.mesh, false);
   }
}
