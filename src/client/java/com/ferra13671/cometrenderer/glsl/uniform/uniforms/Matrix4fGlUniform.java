package com.ferra13671.cometrenderer.glsl.uniform.uniforms;

import com.ferra13671.cometrenderer.glsl.GlProgram;
import com.ferra13671.cometrenderer.glsl.uniform.GlUniform;
import java.nio.FloatBuffer;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;

public class Matrix4fGlUniform extends GlUniform {
   private final FloatBuffer buffer = MemoryUtil.memAllocFloat(16);

   public Matrix4fGlUniform(String name, int location, GlProgram glProgram) {
      super(name, location, glProgram);
   }

   public void set(Matrix4f matrix4f) {
      matrix4f.get(this.buffer);
      this.program.addUpdatedUniform(this);
   }

   @Override
   public void upload() {
   }
}
