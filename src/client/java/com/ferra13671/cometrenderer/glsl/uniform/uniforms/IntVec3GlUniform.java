package com.ferra13671.cometrenderer.glsl.uniform.uniforms;

import com.ferra13671.cometrenderer.glsl.GlProgram;
import org.joml.Vector3i;

public class IntVec3GlUniform extends OneTypeGlUniform<Vector3i> {
   public IntVec3GlUniform(String name, int location, GlProgram glProgram) {
      super(name, location, glProgram);
   }

   @Override
   public void upload() {
   }
}
