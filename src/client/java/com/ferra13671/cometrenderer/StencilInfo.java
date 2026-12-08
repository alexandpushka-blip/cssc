package com.ferra13671.cometrenderer;

import com.ferra13671.cometrenderer.utils.AlphaFunction;
import com.ferra13671.cometrenderer.utils.ColorMask;
import com.ferra13671.cometrenderer.utils.StencilOpAction;
import com.ferra13671.cometrenderer.utils.stencil.StencilFunction;
import com.ferra13671.cometrenderer.utils.stencil.StencilOp;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.EXPERIMENTAL, since = "2.9")
public record StencilInfo(Boolean stencilMask, Boolean depthMask, ColorMask colorMask, StencilFunction func, StencilOp op) {
   public static final StencilInfo WRITE = builder()
      .stencilMask(true)
      .depthMask(false)
      .colorMask(new ColorMask(false, false, false, false))
      .func(new StencilFunction(AlphaFunction.ALWAYS, 1, 255))
      .op(new StencilOp(StencilOpAction.KEEP, StencilOpAction.KEEP, StencilOpAction.REPLACE))
      .build();
   public static final StencilInfo READ = builder()
      .stencilMask(false)
      .depthMask(true)
      .colorMask(new ColorMask(true, true, true, true))
      .func(new StencilFunction(AlphaFunction.EQUAL, 1, 255))
      .op(new StencilOp(StencilOpAction.KEEP, StencilOpAction.KEEP, StencilOpAction.KEEP))
      .build();
   public static final StencilInfo INVERTED_READ = builder()
      .stencilMask(false)
      .depthMask(true)
      .colorMask(new ColorMask(true, true, true, true))
      .func(new StencilFunction(AlphaFunction.EQUAL, 0, 255))
      .op(new StencilOp(StencilOpAction.KEEP, StencilOpAction.KEEP, StencilOpAction.KEEP))
      .build();

   @Generated
   public static StencilInfo.StencilInfoBuilder builder() {
      return new StencilInfo.StencilInfoBuilder();
   }

   @Generated
   public static class StencilInfoBuilder {
      @Generated
      private Boolean stencilMask;
      @Generated
      private Boolean depthMask;
      @Generated
      private ColorMask colorMask;
      @Generated
      private StencilFunction func;
      @Generated
      private StencilOp op;

      @Generated
      StencilInfoBuilder() {
      }

      @Generated
      public StencilInfo.StencilInfoBuilder stencilMask(Boolean stencilMask) {
         this.stencilMask = stencilMask;
         return this;
      }

      @Generated
      public StencilInfo.StencilInfoBuilder depthMask(Boolean depthMask) {
         this.depthMask = depthMask;
         return this;
      }

      @Generated
      public StencilInfo.StencilInfoBuilder colorMask(ColorMask colorMask) {
         this.colorMask = colorMask;
         return this;
      }

      @Generated
      public StencilInfo.StencilInfoBuilder func(StencilFunction func) {
         this.func = func;
         return this;
      }

      @Generated
      public StencilInfo.StencilInfoBuilder op(StencilOp op) {
         this.op = op;
         return this;
      }

      @Generated
      public StencilInfo build() {
         return new StencilInfo(this.stencilMask, this.depthMask, this.colorMask, this.func, this.op);
      }

      @Generated
      @Override
      public String toString() {
         return "StencilInfo.StencilInfoBuilder(stencilMask="
            + this.stencilMask
            + ", depthMask="
            + this.depthMask
            + ", colorMask="
            + this.colorMask
            + ", func="
            + this.func
            + ", op="
            + this.op
            + ")";
      }
   }
}
