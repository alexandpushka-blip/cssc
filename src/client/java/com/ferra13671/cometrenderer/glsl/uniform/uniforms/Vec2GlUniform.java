package com.ferra13671.cometrenderer.glsl.uniform.uniforms;

import com.ferra13671.cometrenderer.glsl.GlProgram;
import org.joml.Vector2f;

public class Vec2GlUniform extends OneTypeGlUniform<Vector2f> {
   public Vec2GlUniform(String name, int location, GlProgram glProgram) {
      super(name, location, glProgram);
   }

   @Override
   public void upload() {
   }
}
