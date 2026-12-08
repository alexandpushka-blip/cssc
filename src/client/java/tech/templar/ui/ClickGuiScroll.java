package tech.templar.ui;

import tech.templar.render.UiTextBatch;
import tech.templar.render.core.Color;
import tech.templar.util.render.AccentUtil;
import tech.templar.util.render.Animation;
import tech.templar.util.render.UiAnimation;

/** Shared edge fades and scrollbar interaction for all ClickGui viewports. Offsets are positive. */
public final class ClickGuiScroll {
   private final boolean horizontal;
   private final Animation leading = UiAnimation.create(150L);
   private final Animation trailing = UiAnimation.create(150L);
   private final Animation visibility = UiAnimation.create(180L);
   private final Animation hover = UiAnimation.create(150L);
   private float x, y, w, h, scale, offset, range, thumbSize, thumbPosition, dragOffset;
   private boolean dragging;

   public ClickGuiScroll() { this(false); }
   public ClickGuiScroll(boolean horizontal) { this.horizontal = horizontal; }

   public void update(float x, float y, float w, float h, float offset, float range, float scale, double mx, double my) {
      this.x = x; this.y = y; this.w = w; this.h = h; this.scale = scale;
      this.range = Math.max(0, range); this.offset = Math.clamp(offset, 0, this.range);
      float length = horizontal ? w : h;
      thumbSize = Math.min(length, Math.max(24 * scale, length * length / Math.max(1, length + this.range)));
      thumbPosition = this.range <= 0 ? 0 : this.offset / this.range * (length - thumbSize);
      float fade = 14 * scale;
      UiAnimation.animate(leading, Math.clamp(this.offset / Math.max(1, fade), 0, 1));
      UiAnimation.animate(trailing, Math.clamp((this.range - this.offset) / Math.max(1, fade), 0, 1));
      UiAnimation.animate(visibility, this.range > 0.5F);
      UiAnimation.animate(hover, dragging || inTrack(mx, my));
      if (this.range <= 0) dragging = false;
   }

   public void fades() {
      float length = horizontal ? w : h;
      float fade = Math.min(14 * scale, length * 0.2F);
      Color clear = AccentUtil.bg(0);
      Color start = AccentUtil.bg(255 * leading.getValue());
      Color end = AccentUtil.bg(255 * trailing.getValue());
      if (horizontal) {
         UiTextBatch.gradientH(x, y, fade, h, 0, start, clear);
         UiTextBatch.gradientH(x + w - fade, y, fade, h, 0, clear, end);
      } else {
         // Keep the scrollbar gutter clear of the content mask.
         UiTextBatch.gradientV(x, y, Math.max(0, w - 8 * scale), fade, 0, start, clear);
         UiTextBatch.gradientV(x, y + h - fade, Math.max(0, w - 8 * scale), fade, 0, clear, end);
      }
   }

   public void bar() {
      float shown = (float)visibility.getValue();
      if (shown < 0.001F || horizontal) return;
      float hv = (float)hover.getValue(), width = (1.5F + hv) * scale;
      float centerX = x + w - 3 * scale;
      UiTextBatch.rect(centerX - width / 2, y, width, h, width / 2, AccentUtil.scrollTrack(75 * shown));
      UiTextBatch.rect(centerX - width / 2, y + thumbPosition, width, thumbSize, width / 2,
         Color.interpolateColors(AccentUtil.scrollThumb(85 * shown), AccentUtil.accent(235 * shown), hv));
   }

   public boolean inTrack(double mx, double my) {
      return range > 0.5F && !horizontal && mx >= x + w - 10 * scale && mx <= x + w + 3 * scale && my >= y && my <= y + h;
   }

   public boolean press(double mx, double my) {
      if (!inTrack(mx, my)) return false;
      float local = (float)my - y;
      dragOffset = local >= thumbPosition && local <= thumbPosition + thumbSize ? local - thumbPosition : thumbSize / 2;
      dragging = true;
      return true;
   }

   public float drag(double mouseY) {
      float travel = h - thumbSize;
      return travel <= 0 ? 0 : Math.clamp(((float)mouseY - y - dragOffset) / travel, 0, 1) * range;
   }

   public void release() { dragging = false; }
   public boolean dragging() { return dragging; }

   /** Native item thumbnails use the same mask, because they are composited after Comet. */
   public float opacityAt(float position) {
      float origin = horizontal ? x : y, length = horizontal ? w : h;
      float fade = Math.max(1, Math.min(14 * scale, length * 0.2F));
      float top = Math.clamp((position - origin) / fade, 0, 1);
      float bottom = Math.clamp((origin + length - position) / fade, 0, 1);
      return (1 - (1 - top) * (float)leading.getValue()) * (1 - (1 - bottom) * (float)trailing.getValue());
   }
}
