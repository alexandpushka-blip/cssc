package com.ferra13671.gltextureutils;

import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.INTERNAL, since = "1.7")
public class Pair<A, B> {
   private A left;
   private B right;

   @Generated
   public A getLeft() {
      return this.left;
   }

   @Generated
   public B getRight() {
      return this.right;
   }

   @Generated
   public void setLeft(A left) {
      this.left = left;
   }

   @Generated
   public void setRight(B right) {
      this.right = right;
   }

   @Generated
   public Pair(A left, B right) {
      this.left = left;
      this.right = right;
   }
}
