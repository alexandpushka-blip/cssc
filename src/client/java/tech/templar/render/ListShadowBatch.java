package tech.templar.render;
import tech.templar.render.core.Color;
import tech.templar.render.core.Mesh;
import tech.templar.ui.Rows;
import tech.templar.util.math.Shape;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.glsl.GlProgram;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.FloatArrayUniform;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.IntUniform;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.Vec4GlUniform;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.element.VertexElementType;
import org.joml.Vector4f;

public final class ListShadowBatch extends DrawCall {
   public static final int MAX_ROWS = 128;
   public static final float SOFTNESS = 18.0F;
   public static final float CAST_OFFSET = 1.0F;
   public final float[] rows = new float[512];
   public final Vector4f shape;
   public final Vector4f color;
   public final Vector4f colorHigh;
   public final Vector4f waveParameters;
   public final int rowCount;

   public ListShadowBatch(float x, float y, float width, float height, boolean leftSide, float[] rowData, int rowCount, Wave wave, int alpha) {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(DrawMode.QUADS, CrmVertexFormats.LIST_SHADOW));
      if (rowCount >= 1 && rowCount <= 128 && rowData.length >= rowCount * 4) {
         System.arraycopy(rowData, 0, this.rows, 0, rowCount * 4);
         this.rowCount = rowCount;
         this.shape = new Vector4f(width, height, leftSide ? 1.0F : 0.0F, 18.0F);
         this.color = wave.low(alpha).toVector4f();
         this.colorHigh = wave.high(alpha).toVector4f();
         this.waveParameters = new Vector4f(wave.phase(), wave.wavelength(), 0.33F, 1.0F);
         float margin = 20.0F;
         this.vertex(x, y + 1.0F, -margin, -margin);
         this.vertex(x, y + 1.0F, -margin, height + margin);
         this.vertex(x, y + 1.0F, width + margin, height + margin);
         this.vertex(x, y + 1.0F, width + margin, -margin);
      } else {
         this.close();
         throw new IllegalArgumentException("Invalid list shadow row count: " + rowCount);
      }
   }

   public void vertex(float x, float y, float localX, float localY) {
      this.meshBuilder.vertex(x + localX, y + localY, 0.0F).element("Local", VertexElementType.FLOAT, localX, localY);
   }

   @Override
   public void draw() {
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().LIST_SHADOW);
      GlProgram program = CometRenderer.getCurrentProgram();
      ((FloatArrayUniform)program.getUniform("Rows", UniformType.FLOAT_ARRAY)).set(this.rows);
      ((IntUniform)program.getUniform("RowCount", UniformType.INT)).set(this.rowCount);
      ((Vec4GlUniform)program.getUniform("Shape", UniformType.VEC4)).set(this.shape);
      ((Vec4GlUniform)program.getUniform("Color", UniformType.VEC4)).set(this.color);
      ((Vec4GlUniform)program.getUniform("ColorHigh", UniformType.VEC4)).set(this.colorHigh);
      ((Vec4GlUniform)program.getUniform("Wave", UniformType.VEC4)).set(this.waveParameters);
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      CometRenderer.draw(this.mesh, false);
   }
}
