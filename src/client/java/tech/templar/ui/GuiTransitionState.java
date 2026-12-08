package tech.templar.ui;
import tech.templar.util.render.TransitionFrameAccess;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.renderer.state.gui.GuiRenderState;

public final class GuiTransitionState {
   public final IdentityHashMap<Object, Float> opacities = new IdentityHashMap<>();
   public List<Consumer<GuiRenderState>> capture;
   public float opacity = 1.0F;

   public static GuiTransitionState of(GuiRenderState state) {
      return ((TransitionFrameAccess)state).templar$transitionFrame();
   }

   public void begin(float opacity, boolean capture) {
      this.opacity = opacity;
      this.capture = capture ? new ArrayList<>() : null;
   }

   public List<Consumer<GuiRenderState>> finishCapture() {
      List<Consumer<GuiRenderState>> result = this.capture;
      this.capture = null;
      return result == null ? List.of() : List.copyOf(result);
   }

   public void end() {
      this.capture = null;
      this.opacity = 1.0F;
   }

   public void record(Object state, Consumer<GuiRenderState> command) {
      this.tag(state);
      this.record(command);
   }

   public boolean capturing() {
      return this.capture != null;
   }

   public void record(Consumer<GuiRenderState> command) {
      if (this.capture != null) {
         this.capture.add(command);
      }
   }

   public void tag(Object state) {
      if (this.opacity < 0.999F) {
         this.opacities.put(state, this.opacity);
      } else {
         this.opacities.remove(state);
      }
   }

   public float opacity(Object state) {
      return this.opacities.getOrDefault(state, 1.0F);
   }

   public <T> Consumer<T> preparing(Consumer<T> consumer) {
      return state -> {
         float previous = this.opacity;
         this.opacity = this.opacity(state);

         try {
            consumer.accept(state);
         } finally {
            this.opacity = previous;
         }
      };
   }

   public void reset() {
      this.end();
      this.opacities.clear();
   }
}
