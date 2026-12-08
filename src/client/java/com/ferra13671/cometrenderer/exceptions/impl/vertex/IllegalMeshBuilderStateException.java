package com.ferra13671.cometrenderer.exceptions.impl.vertex;

import com.ferra13671.cometrenderer.exceptions.CometException;
import lombok.Generated;

public class IllegalMeshBuilderStateException extends CometException {
   private final String details;
   private final String[] reasons;
   private final String[] solutions;

   public IllegalMeshBuilderStateException(String details, String[] reasons, String[] solutions) {
      super(details);
      this.details = details;
      this.reasons = reasons;
      this.solutions = solutions;
   }

   @Generated
   public String getDetails() {
      return this.details;
   }

   @Generated
   public String[] getReasons() {
      return this.reasons;
   }

   @Generated
   public String[] getSolutions() {
      return this.solutions;
   }
}
