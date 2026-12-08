package com.ferra13671.cometrenderer.utils.stencil;

import com.ferra13671.cometrenderer.utils.AlphaFunction;
import lombok.Generated;
import lombok.NonNull;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.EXPERIMENTAL, since = "2.9")
public record StencilFunction(@NonNull AlphaFunction function, int ref, int mask) {
   @Generated
   public StencilFunction {
      if (function == null) {
         throw new NullPointerException("function is marked non-null but is null");
      }
   }
}
