package com.ferra13671.cometrenderer.utils.compile;

import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.INTERNAL)
public record CompileResult(CompileStatus status, String message) {
   public boolean isFailure() {
      return this.status.equals(CompileStatus.FAILURE);
   }
}
