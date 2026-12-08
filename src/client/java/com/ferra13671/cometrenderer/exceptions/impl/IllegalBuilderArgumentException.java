package com.ferra13671.cometrenderer.exceptions.impl;

import com.ferra13671.cometrenderer.exceptions.CometException;
import lombok.Generated;

public class IllegalBuilderArgumentException extends CometException {
   private final String builder;

   public IllegalBuilderArgumentException(String builder, String message) {
      super(message);
      this.builder = builder;
   }

   @Generated
   public String getBuilder() {
      return this.builder;
   }
}
