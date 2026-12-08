package com.ferra13671.cometrenderer.utils.compile;

import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.INTERNAL)
public enum CompileStatus {
   SUCCESSFUL(1),
   FAILURE(0);

   public final int id;

   public static CompileStatus fromStatusId(int id) {
      for (CompileStatus compileStatus : values()) {
         if (compileStatus.id == id) {
            return compileStatus;
         }
      }

      return null;
   }

   @Generated
   CompileStatus(final int id) {
      this.id = id;
   }
}
