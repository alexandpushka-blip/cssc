package com.ferra13671.cometrenderer.glsl.uniform.uniforms;

import com.ferra13671.cometrenderer.glsl.GlProgram;

public class FloatArrayUniform extends OneTypeGlUniform<float[]> {
   public FloatArrayUniform(String name, int location, GlProgram glProgram) {
      super(name, location, glProgram);
   }

   @Override
   public void upload() {
   }
}
