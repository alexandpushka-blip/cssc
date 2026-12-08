package tech.templar.util.text;
import tech.templar.render.Font;

import net.minecraft.client.gui.Font.GlyphVisitor;
import net.minecraft.client.gui.font.TextRenderable;

public final class MinecraftInk implements GlyphVisitor {
   public float left = Float.POSITIVE_INFINITY;
   public float top = Float.POSITIVE_INFINITY;
   public float right = Float.NEGATIVE_INFINITY;
   public float bottom = Float.NEGATIVE_INFINITY;

   public void acceptRenderable(TextRenderable glyph) {
      if (!(glyph.right() <= glyph.left()) && !(glyph.bottom() <= glyph.top())) {
         this.left = Math.min(this.left, glyph.left());
         this.top = Math.min(this.top, glyph.top());
         this.right = Math.max(this.right, glyph.right());
         this.bottom = Math.max(this.bottom, glyph.bottom());
      }
   }

   public boolean visible() {
      return Float.isFinite(this.left)
         && Float.isFinite(this.top)
         && Float.isFinite(this.right)
         && Float.isFinite(this.bottom)
         && this.width() > 0.0F
         && this.height() > 0.0F;
   }

   public float width() {
      return this.right - this.left;
   }

   public float height() {
      return this.bottom - this.top;
   }
}
