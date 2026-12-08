package com.ferra13671.cometrenderer.buffer.framebuffer;

import java.awt.Color;
import lombok.Generated;

public class FramebufferInfo {
   public final String name;
   public boolean useDepth;
   public boolean useStencil;
   public final int width;
   public final int height;
   public Color clearColor;
   public double clearDepth;
   public int clearStencil;

   @Generated
   private static boolean $default$useDepth() {
      return true;
   }

   @Generated
   private static boolean $default$useStencil() {
      return true;
   }

   @Generated
   private static Color $default$clearColor() {
      return new Color(255, 255, 255, 0);
   }

   @Generated
   private static double $default$clearDepth() {
      return 1.0;
   }

   @Generated
   private static int $default$clearStencil() {
      return 0;
   }

   @Generated
   public static FramebufferInfo.FramebufferInfoBuilder builder() {
      return new FramebufferInfo.FramebufferInfoBuilder();
   }

   @Generated
   public String getName() {
      return this.name;
   }

   @Generated
   public boolean isUseDepth() {
      return this.useDepth;
   }

   @Generated
   public boolean isUseStencil() {
      return this.useStencil;
   }

   @Generated
   public int getWidth() {
      return this.width;
   }

   @Generated
   public int getHeight() {
      return this.height;
   }

   @Generated
   public Color getClearColor() {
      return this.clearColor;
   }

   @Generated
   public double getClearDepth() {
      return this.clearDepth;
   }

   @Generated
   public int getClearStencil() {
      return this.clearStencil;
   }

   @Generated
   public FramebufferInfo(String name, boolean useDepth, boolean useStencil, int width, int height, Color clearColor, double clearDepth, int clearStencil) {
      this.name = name;
      this.useDepth = useDepth;
      this.useStencil = useStencil;
      this.width = width;
      this.height = height;
      this.clearColor = clearColor;
      this.clearDepth = clearDepth;
      this.clearStencil = clearStencil;
   }

   @Generated
   public static class FramebufferInfoBuilder {
      @Generated
      private String name;
      @Generated
      private boolean useDepth$set;
      @Generated
      private boolean useDepth$value;
      @Generated
      private boolean useStencil$set;
      @Generated
      private boolean useStencil$value;
      @Generated
      private int width;
      @Generated
      private int height;
      @Generated
      private boolean clearColor$set;
      @Generated
      private Color clearColor$value;
      @Generated
      private boolean clearDepth$set;
      @Generated
      private double clearDepth$value;
      @Generated
      private boolean clearStencil$set;
      @Generated
      private int clearStencil$value;

      @Generated
      FramebufferInfoBuilder() {
      }

      @Generated
      public FramebufferInfo.FramebufferInfoBuilder name(String name) {
         this.name = name;
         return this;
      }

      @Generated
      public FramebufferInfo.FramebufferInfoBuilder useDepth(boolean useDepth) {
         this.useDepth$value = useDepth;
         this.useDepth$set = true;
         return this;
      }

      @Generated
      public FramebufferInfo.FramebufferInfoBuilder useStencil(boolean useStencil) {
         this.useStencil$value = useStencil;
         this.useStencil$set = true;
         return this;
      }

      @Generated
      public FramebufferInfo.FramebufferInfoBuilder width(int width) {
         this.width = width;
         return this;
      }

      @Generated
      public FramebufferInfo.FramebufferInfoBuilder height(int height) {
         this.height = height;
         return this;
      }

      @Generated
      public FramebufferInfo.FramebufferInfoBuilder clearColor(Color clearColor) {
         this.clearColor$value = clearColor;
         this.clearColor$set = true;
         return this;
      }

      @Generated
      public FramebufferInfo.FramebufferInfoBuilder clearDepth(double clearDepth) {
         this.clearDepth$value = clearDepth;
         this.clearDepth$set = true;
         return this;
      }

      @Generated
      public FramebufferInfo.FramebufferInfoBuilder clearStencil(int clearStencil) {
         this.clearStencil$value = clearStencil;
         this.clearStencil$set = true;
         return this;
      }

      @Generated
      public FramebufferInfo build() {
         boolean useDepth$value = this.useDepth$value;
         if (!this.useDepth$set) {
            useDepth$value = FramebufferInfo.$default$useDepth();
         }

         boolean useStencil$value = this.useStencil$value;
         if (!this.useStencil$set) {
            useStencil$value = FramebufferInfo.$default$useStencil();
         }

         Color clearColor$value = this.clearColor$value;
         if (!this.clearColor$set) {
            clearColor$value = FramebufferInfo.$default$clearColor();
         }

         double clearDepth$value = this.clearDepth$value;
         if (!this.clearDepth$set) {
            clearDepth$value = FramebufferInfo.$default$clearDepth();
         }

         int clearStencil$value = this.clearStencil$value;
         if (!this.clearStencil$set) {
            clearStencil$value = FramebufferInfo.$default$clearStencil();
         }

         return new FramebufferInfo(
            this.name, useDepth$value, useStencil$value, this.width, this.height, clearColor$value, clearDepth$value, clearStencil$value
         );
      }

      @Generated
      @Override
      public String toString() {
         return "FramebufferInfo.FramebufferInfoBuilder(name="
            + this.name
            + ", useDepth$value="
            + this.useDepth$value
            + ", useStencil$value="
            + this.useStencil$value
            + ", width="
            + this.width
            + ", height="
            + this.height
            + ", clearColor$value="
            + this.clearColor$value
            + ", clearDepth$value="
            + this.clearDepth$value
            + ", clearStencil$value="
            + this.clearStencil$value
            + ")";
      }
   }
}
