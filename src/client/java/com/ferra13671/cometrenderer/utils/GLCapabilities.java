package com.ferra13671.cometrenderer.utils;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.glsl.shader.ShaderType;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.INTERNAL, since = "2.9")
public final class GLCapabilities {
   public static boolean supportsShader(ShaderType shaderType) {
      return shaderType.supportConsumer.get();
   }

   public static boolean supportsTesselationShader() {
      return true;
   }

   public static boolean supportsComputeShader() {
      return true;
   }

   public static boolean supportsVertexAttributeBindings() {
      return true;
   }

   public static boolean supportsDirectStateAccess() {
      return true;
   }

   public static boolean supportsBufferStorage() {
      return true;
   }

   public static boolean supportsVersion(GLVersion glVersion) {
      return true;
   }

   @Generated
   private GLCapabilities() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
