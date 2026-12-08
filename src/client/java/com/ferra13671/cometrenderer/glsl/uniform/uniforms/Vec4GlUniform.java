package com.ferra13671.cometrenderer.glsl.uniform.uniforms;

import com.ferra13671.cometrenderer.glsl.GlProgram;
import org.joml.Vector4f;

public class Vec4GlUniform extends OneTypeGlUniform<Vector4f> {
   public Vec4GlUniform(String name, int location, GlProgram glProgram) {
      super(name, location, glProgram);
   }

   @Override
   public void upload() {
   }
}
