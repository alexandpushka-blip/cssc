package tech.templar.ui;

import com.ferra13671.cometrenderer.CometRenderer;
import java.util.ArrayDeque;
import java.util.Deque;
import tech.templar.render.UiTextBatch;

/** Top-left window pixels; every nested clip intersects its parent before conversion. */
public final class ClickGuiClip {
   public record Bounds(float x, float y, float w, float h) {
      public boolean contains(double px, double py) {
         return px >= x && py >= y && px < x + w && py < y + h;
      }

      Bounds intersect(Bounds other) {
         float left = Math.max(x, other.x), top = Math.max(y, other.y);
         return new Bounds(left, top, Math.max(0, Math.min(x + w, other.x + other.w) - left),
            Math.max(0, Math.min(y + h, other.y + other.h) - top));
      }
   }

   private final ClickGui gui;
   private final Deque<Bounds> stack = new ArrayDeque<>();

   public ClickGuiClip(ClickGui gui) { this.gui = gui; }

   public Bounds current() { return stack.peek(); }

   public void push(float x, float y, float w, float h) {
      UiTextBatch.flushFrame();
      Bounds bounds = new Bounds(x, y, Math.max(0, w), Math.max(0, h));
      if (!stack.isEmpty()) bounds = bounds.intersect(stack.peek());
      stack.push(bounds);
      // Round inward, so a fractional pixel never leaks beyond the viewport.
      int left = (int)Math.ceil(bounds.x), top = (int)Math.ceil(bounds.y);
      int right = (int)Math.floor(bounds.x + bounds.w), bottom = (int)Math.floor(bounds.y + bounds.h);
      CometRenderer.getScissorStack().push(gui.guiScissor(left, top, Math.max(0, right - left), Math.max(0, bottom - top)));
      UiTextBatch.beginBatchFrame(1.0F);
   }

   public void pop() {
      UiTextBatch.flushFrame();
      CometRenderer.getScissorStack().pop();
      stack.pop();
      UiTextBatch.beginBatchFrame(1.0F);
   }

   public boolean contains(double x, double y) { return stack.isEmpty() || stack.peek().contains(x, y); }

   public void reset() {
      while (!stack.isEmpty()) {
         CometRenderer.getScissorStack().pop();
         stack.pop();
      }
   }
}
