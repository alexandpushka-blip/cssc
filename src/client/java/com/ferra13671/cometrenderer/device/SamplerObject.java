package com.ferra13671.cometrenderer.device;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.NativeHooks;
import com.ferra13671.gltextureutils.TextureFiltering;
import com.ferra13671.gltextureutils.TextureWrapping;
import lombok.Generated;

public class SamplerObject {
   private final int id = CometRenderer.getDevice().getDirectStateManager().createSampler();

   public void setFiltering(TextureFiltering filtering) {
      NativeHooks.samplerFiltering(this, filtering);
   }

   public void setWrapping(TextureWrapping wrapping) {
      NativeHooks.samplerWrapping(this, wrapping);
   }

   @Generated
   public int getId() {
      return this.id;
   }
}
