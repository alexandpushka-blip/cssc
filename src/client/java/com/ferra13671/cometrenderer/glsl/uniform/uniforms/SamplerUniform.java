package com.ferra13671.cometrenderer.glsl.uniform.uniforms;

import com.ferra13671.cometrenderer.NativeHooks;
import com.ferra13671.cometrenderer.State;
import com.ferra13671.cometrenderer.glsl.GlProgram;
import com.ferra13671.cometrenderer.glsl.uniform.GlUniform;
import com.ferra13671.gltextureutils.GlTex;
import java.util.function.BiConsumer;
import lombok.Generated;

public class SamplerUniform extends GlUniform {
   private final int samplerId;
   private Runnable uploadRunnable = null;

   public SamplerUniform(String name, int location, GlProgram glProgram) {
      super(name, location, glProgram);
      this.samplerId = glProgram.getSamplersAmount() + 1;
      glProgram.setSamplersAmount(this.samplerId);
   }

   public void set(GlTex texture) {
      if (!NativeHooks.uniform(this, texture)) {
         this.uploadRunnable = () -> {
            State.TEXTURE.activeTexture(33984 + this.samplerId);
            State.TEXTURE.bindTexture(texture.getTexId());
         };
         this.program.addUpdatedUniform(this);
      }
   }

   public void set(int textureId) {
      if (!NativeHooks.uniform(this, textureId)) {
         this.uploadRunnable = () -> {
            State.TEXTURE.activeTexture(33984 + this.samplerId);
            State.TEXTURE.bindTexture(textureId);
         };
         this.program.addUpdatedUniform(this);
      }
   }

   public <T> void set(BiConsumer<SamplerUniform, T> uploadConsumer, T texture) {
      if (!NativeHooks.uniform(this, texture)) {
         this.uploadRunnable = () -> uploadConsumer.accept(this, texture);
         this.program.addUpdatedUniform(this);
      }
   }

   @Override
   public void upload() {
   }

   @Generated
   public int getSamplerId() {
      return this.samplerId;
   }
}
