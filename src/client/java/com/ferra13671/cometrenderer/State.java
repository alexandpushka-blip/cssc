package com.ferra13671.cometrenderer;

import com.ferra13671.cometrenderer.utils.AlphaFunction;
import com.ferra13671.cometrenderer.utils.StencilOpAction;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;
import tech.templar.util.render.CrmRuntime;

@API(status = Status.MAINTAINED, since = "2.0")
public final class State {
   public static State.BooleanState BLEND = new State.BooleanState() {
      @Override
      public void enable() {
         CrmRuntime.blending(true);
      }

      @Override
      public void disable() {
         CrmRuntime.blending(false);
      }
   };
   public static State.BooleanState SCISSOR = new State.BooleanState() {
      @Override
      public void enable() {
      }

      @Override
      public void disable() {
      }
   };
   public static State.TextureState TEXTURE = new State.TextureState() {
      @Override
      public void activeTexture(int activeTexture) {
      }

      @Override
      public void bindTexture(int texture) {
      }
   };
   public static State.FramebufferState FRAMEBUFFER = (id, viewport, width, height) -> {
      CrmRuntime.bindFramebuffer(id);
   };
   public static State.StencilState STENCIL = new State.StencilState() {
      private boolean state = false;
      private boolean maskState = false;
      private AlphaFunction function = AlphaFunction.ALWAYS;
      private int ref = 0;
      private int mask = 1;
      private StencilOpAction stencilFailed = StencilOpAction.KEEP;
      private StencilOpAction stencilPassedDepthFailed = StencilOpAction.KEEP;
      private StencilOpAction allPassed = StencilOpAction.KEEP;

      @Override
      public void enable() {
         this.state = true;
      }

      @Override
      public void disable() {
         this.state = false;
      }

      @Override
      public void enableMask() {
         this.maskState = true;
      }

      @Override
      public void disableMask() {
         this.maskState = false;
      }

      @Override
      public void function(AlphaFunction function, int ref, int mask) {
         this.function = function;
         this.ref = ref;
         this.mask = mask;
      }

      @Override
      public void op(StencilOpAction stencilFailed, StencilOpAction stencilPassedDepthFailed, StencilOpAction allPassed) {
         this.stencilFailed = stencilFailed;
         this.stencilPassedDepthFailed = stencilPassedDepthFailed;
         this.allPassed = allPassed;
      }
   };
   public static State.ColorMaskState COLOR_MASK = new State.ColorMaskState() {
      private boolean redState = true;
      private boolean greenState = true;
      private boolean blueState = true;
      private boolean alphaState = true;

      @Override
      public void colorMask(boolean red, boolean green, boolean blue, boolean alpha) {
         this.redState = red;
         this.greenState = green;
         this.blueState = blue;
         this.alphaState = alpha;
      }
   };
   public static State.BooleanWithMaskState DEPTH_TEST = new State.BooleanWithMaskState() {
      private boolean state = false;
      private boolean maskState = true;

      @Override
      public void enable() {
         this.state = true;
      }

      @Override
      public void disable() {
         this.state = false;
      }

      @Override
      public void enableMask() {
         this.maskState = true;
      }

      @Override
      public void disableMask() {
         this.maskState = false;
      }
   };
   public static State.ProgramState PROGRAM = id -> {
   };

   @Generated
   private State() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   public interface BooleanState {
      void enable();

      void disable();
   }

   public interface BooleanWithMaskState extends State.BooleanState {
      void enableMask();

      void disableMask();
   }

   public interface ColorMaskState {
      void colorMask(boolean var1, boolean var2, boolean var3, boolean var4);
   }

   public interface FramebufferState {
      void bindFramebuffer(int var1, boolean var2, int var3, int var4);
   }

   public interface ProgramState {
      void bind(int var1);
   }

   public interface StencilState extends State.BooleanWithMaskState {
      void function(AlphaFunction var1, int var2, int var3);

      void op(StencilOpAction var1, StencilOpAction var2, StencilOpAction var3);
   }

   public interface TextureState {
      void activeTexture(int var1);

      void bindTexture(int var1);
   }
}
