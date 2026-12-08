package com.ferra13671.cometrenderer.utils;

import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.INTERNAL, since = "2.5")
public final class MathUtils {
   public static int roundUpToMultiple(int value, int divisor) {
      return ceilDiv(value, divisor) * divisor;
   }

   public static int ceilDiv(int a, int b) {
      return -Math.floorDiv(-a, b);
   }

   @Generated
   private MathUtils() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
