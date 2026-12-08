package com.ferra13671.cometrenderer.utils;

import lombok.Generated;

public enum StencilOpAction {
   KEEP(7680),
   REPLACE(7681),
   INCR(7682),
   INCR_WRAP(34055),
   DECR(7683),
   DECR_WRAP(34056);

   public final int glId;

   @Generated
   StencilOpAction(final int glId) {
      this.glId = glId;
   }
}
