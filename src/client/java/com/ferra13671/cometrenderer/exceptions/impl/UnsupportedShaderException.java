package com.ferra13671.cometrenderer.exceptions.impl;

import com.ferra13671.cometrenderer.exceptions.CometException;
import com.ferra13671.cometrenderer.glsl.shader.ShaderType;

public class UnsupportedShaderException extends CometException {
   public UnsupportedShaderException(ShaderType shaderType) {
      super(String.format("Your OpenGL context does not support shader type '%s'.", shaderType.name));
   }
}
