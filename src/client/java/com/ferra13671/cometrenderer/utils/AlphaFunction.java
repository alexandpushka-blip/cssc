package com.ferra13671.cometrenderer.utils;

import lombok.Generated;

public enum AlphaFunction {
   NEVER(512),
   LESS(513),
   EQUAL(514),
   LEQUAL(515),
   GREATER(516),
   NOTEQUAL(517),
   GEQUAL(518),
   ALWAYS(519);

   public final int glId;

   @Generated
   AlphaFunction(final int glId) {
      this.glId = glId;
   }
}
