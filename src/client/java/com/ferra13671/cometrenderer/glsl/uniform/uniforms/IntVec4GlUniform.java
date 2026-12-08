package com.ferra13671.cometrenderer.glsl.uniform.uniforms;

import com.ferra13671.cometrenderer.glsl.GlProgram;
import org.joml.Vector4i;

public class IntVec4GlUniform extends OneTypeGlUniform<Vector4i> {
   public IntVec4GlUniform(String name, int location, GlProgram glProgram) {
      super(name, location, glProgram);
   }

   @Override
   public void upload() {
   }
}
