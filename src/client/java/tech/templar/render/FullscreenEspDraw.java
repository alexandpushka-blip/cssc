package tech.templar.render;
import tech.templar.render.core.Mesh;
import tech.templar.render.core.VertexFormat;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.glsl.GlProgram;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.FloatUniform;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.Vec2GlUniform;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.Vec4GlUniform;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import org.joml.Vector2f;
import org.joml.Vector4f;

public class FullscreenEspDraw extends DrawCall {
   public static final Vector4f ESP_COLOR = new Vector4f();
   public static final Vector2f TEXEL_SIZE = new Vector2f();
   public float width;
   public float height;
   public int maskGlId;
   public int mode;
   public float glowWidth;
   public float fillOpacity;
   public float time;
   public int color;

   public FullscreenEspDraw() {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(DrawMode.QUADS, com.ferra13671.cometrenderer.vertex.format.VertexFormat.POSITION));
   }

   public FullscreenEspDraw fullscreen(float width, float height, int maskGlId, int mode, float glowWidth, float fillOpacity, float time, int color) {
      this.width = width;
      this.height = height;
      this.maskGlId = maskGlId;
      this.mode = mode;
      this.glowWidth = glowWidth;
      this.fillOpacity = fillOpacity;
      this.time = time;
      this.color = color;
      this.meshBuilder.vertex(0.0F, 0.0F, 0.0F);
      this.meshBuilder.vertex(0.0F, height, 0.0F);
      this.meshBuilder.vertex(width, height, 0.0F);
      this.meshBuilder.vertex(width, 0.0F, 0.0F);
      return this;
   }

   @Override
   public void draw() {
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().SHADER_ESP);
      GlProgram program = CometRenderer.getCurrentProgram();
      program.getSampler(0).set(this.maskGlId);
      ((Vec4GlUniform)program.getUniform("EspColor", UniformType.VEC4))
         .set(
            ESP_COLOR.set(
               (this.color >> 16 & 0xFF) / 255.0F, (this.color >> 8 & 0xFF) / 255.0F, (this.color & 0xFF) / 255.0F, (this.color >>> 24 & 0xFF) / 255.0F
            )
         );
      ((Vec2GlUniform)program.getUniform("texelSize", UniformType.VEC2)).set(TEXEL_SIZE.set(1.0F / this.width, 1.0F / this.height));
      ((FloatUniform)program.getUniform("glowWidth", UniformType.FLOAT)).set(this.glowWidth);
      ((FloatUniform)program.getUniform("mode", UniformType.FLOAT)).set((float)this.mode);
      ((FloatUniform)program.getUniform("fillOpacity", UniformType.FLOAT)).set(this.fillOpacity);
      ((FloatUniform)program.getUniform("time", UniformType.FLOAT)).set(this.time);
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      CometRenderer.draw(this.mesh, false);
   }
}
