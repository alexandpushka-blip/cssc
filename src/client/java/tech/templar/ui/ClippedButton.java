package tech.templar.ui;

public final class ClippedButton {
   public float x;
   public float y;
   public float alpha;
   public float[] clip;
   public boolean primitiveClip;
   public float clipX;
   public float clipY;
   public float clipWidth;
   public float clipHeight;

   public boolean insideClip() {
      if (this.primitiveClip) {
         return this.x >= this.clipX && this.y >= this.clipY && this.x + 8.0F <= this.clipX + this.clipWidth && this.y + 8.0F <= this.clipY + this.clipHeight;
      } else {
         return this.clip == null
            ? true
            : this.x >= this.clip[0] && this.y >= this.clip[1] && this.x + 8.0F <= this.clip[0] + this.clip[2] && this.y + 8.0F <= this.clip[1] + this.clip[3];
      }
   }
}
