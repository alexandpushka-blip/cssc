package com.ferra13671.cometrenderer.glsl.uniform.uniforms;

import com.ferra13671.cometrenderer.glsl.GlProgram;
import org.joml.Vector2i;

public class IntVec2GlUniform extends OneTypeGlUniform<Vector2i> {
   public IntVec2GlUniform(String name, int location, GlProgram glProgram) {
      super(name, location, glProgram);
   }

   @Override
   public void upload() {
   }
}
