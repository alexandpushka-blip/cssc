package com.ferra13671.cometrenderer.utils.stencil;

import com.ferra13671.cometrenderer.utils.StencilOpAction;
import lombok.Generated;
import lombok.NonNull;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.EXPERIMENTAL, since = "2.9")
public record StencilOp(@NonNull StencilOpAction stencilFailed, @NonNull StencilOpAction stencilPassedDepthFailed, @NonNull StencilOpAction allPassed) {
   @Generated
   public StencilOp {
      if (stencilFailed == null) {
         throw new NullPointerException("stencilFailed is marked non-null but is null");
      }

      if (stencilPassedDepthFailed == null) {
         throw new NullPointerException("stencilPassedDepthFailed is marked non-null but is null");
      }

      if (allPassed == null) {
         throw new NullPointerException("allPassed is marked non-null but is null");
      }
   }
}
