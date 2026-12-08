package tech.templar.util.render;
import tech.templar.render.core.Mesh;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.ferra13671.cometrenderer.glsl.GlProgram;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.FloatArrayUniform;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.IntUniform;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.Vec2GlUniform;
import com.ferra13671.cometrenderer.scissor.ScissorRect;
import java.util.List;
import lombok.Generated;
import org.joml.Vector2f;

public class Passe {
   public final Vector2f offset;
   public final int radius;
   public final float[] weights;

   public Passe(Vector2f offset, int radius) {
      this.offset = offset;
      this.radius = radius;
      this.weights = calculateGaussianWeights(radius, radius);
   }

   public void draw(Framebuffer input, Framebuffer output, com.ferra13671.cometrenderer.vertex.mesh.Mesh mesh) {
      this.draw(input, output, mesh, List.of());
   }

   public void draw(Framebuffer input, Framebuffer output, com.ferra13671.cometrenderer.vertex.mesh.Mesh mesh, List<ScissorRect> regions) {
      GlProgram program = CometRenderer.getCurrentProgram();
      ((Vec2GlUniform)program.getUniform("offsets", UniformType.VEC2)).set(this.offset);
      ((IntUniform)program.getUniform("radius", UniformType.INT)).set(this.radius);
      ((FloatArrayUniform)program.getUniform("weights", UniformType.FLOAT_ARRAY)).set(this.weights);
      program.getSampler(0).set(input.getColorTextureId());
      output.bind(false);
      if (regions.isEmpty()) {
         CometRenderer.draw(mesh, false);
      } else {
         for (ScissorRect region : regions) {
            CometRenderer.getScissorStack().push(region);

            try {
               CometRenderer.draw(mesh, false);
            } finally {
               CometRenderer.getScissorStack().pop();
            }
         }
      }
   }

   public static float[] calculateGaussianWeights(int radius, float sigma) {
      int size = radius + 1;
      float[] w = new float[size];
      float sum = 0.0F;

      for (int i = 0; i < size; i++) {
         w[i] = (float)Math.exp(-(i * i) / (2.0F * sigma * sigma));
         sum += i == 0 ? w[i] : w[i] * 2.0F;
      }

      for (int i = 0; i < size; i++) {
         w[i] /= sum;
      }

      return w;
   }

   @Generated
   public Vector2f getOffset() {
      return this.offset;
   }

   @Generated
   public int getRadius() {
      return this.radius;
   }
}
