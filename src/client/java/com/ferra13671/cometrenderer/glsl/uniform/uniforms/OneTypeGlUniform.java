package com.ferra13671.cometrenderer.glsl.uniform.uniforms;

import com.ferra13671.cometrenderer.glsl.GlProgram;
import com.ferra13671.cometrenderer.glsl.uniform.GlUniform;

public abstract class OneTypeGlUniform<T> extends GlUniform {
   protected T value = (T)null;

   public OneTypeGlUniform(String name, int location, GlProgram glProgram) {
      super(name, location, glProgram);
   }

   public void set(T value) {
      this.value = value;
      this.program.addUpdatedUniform(this);
   }
}
