package tech.templar.render;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.world.entity.LivingEntity;

public final class Icon {
   public LivingEntity entity;
   public float x0;
   public float y0;
   public float x1;
   public float y1;
   public float scalePx;
   public float yOffsetBlocks;
   public float lookX;
   public float lookY;
   public boolean explicitRotation;
   public float yawDegrees;
   public float pitchDegrees;
   public float alpha;
   public boolean underItems;
   public float[] clip;
   public boolean primitiveClip;
   public float clipX;
   public float clipY;
   public float clipWidth;
   public float clipHeight;
   public float bodyYawDegrees;
   public float headYawDegrees;
   public float entityPitchDegrees;
   public boolean world;

   public ScreenRectangle scissor(float guiScale, int gx0, int gy0, int gx1, int gy1) {
      if (this.primitiveClip) {
         return new ScreenRectangle(
            (int)(this.clipX / guiScale), (int)(this.clipY / guiScale), (int)Math.ceil(this.clipWidth / guiScale), (int)Math.ceil(this.clipHeight / guiScale)
         );
      } else {
         return this.clip == null
            ? new ScreenRectangle(gx0, gy0, gx1 - gx0, gy1 - gy0)
            : new ScreenRectangle(
               (int)(this.clip[0] / guiScale), (int)(this.clip[1] / guiScale), (int)Math.ceil(this.clip[2] / guiScale), (int)Math.ceil(this.clip[3] / guiScale)
            );
      }
   }

   public void clearReferences() {
      this.entity = null;
      this.clip = null;
   }
}
