package com.ferra13671.cometrenderer.exceptions.impl;

import com.ferra13671.cometrenderer.exceptions.CometException;

public class DoubleUniformAdditionException extends CometException {
   public DoubleUniformAdditionException(String uniformName) {
      super(String.format("An attempt was made to add a uniform named '%s' that already exists.", uniformName));
   }
}
