package tech.templar.ui;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.world.item.ItemStack;

public final class GuiScissor {
   public ItemStack stack;
   public float centerX;
   public float centerY;
   public float sizePx;
   public float alpha;
   public float[] clip;
   public boolean primitiveClip;
   public float clipX;
   public float clipY;
   public float clipWidth;
   public float clipHeight;
   public boolean world;

   public ScreenRectangle scissor(float guiScale) {
      if (!this.primitiveClip && this.clip == null) return null;
      float x = this.primitiveClip ? this.clipX : this.clip[0];
      float y = this.primitiveClip ? this.clipY : this.clip[1];
      float w = this.primitiveClip ? this.clipWidth : this.clip[2];
      float h = this.primitiveClip ? this.clipHeight : this.clip[3];
      int left = (int)Math.ceil(x / guiScale), top = (int)Math.ceil(y / guiScale);
      int right = (int)Math.floor((x + w) / guiScale), bottom = (int)Math.floor((y + h) / guiScale);
      return new ScreenRectangle(left, top, Math.max(0, right - left), Math.max(0, bottom - top));
   }

   public void clearReferences() {
      this.stack = null;
      this.clip = null;
   }
}
