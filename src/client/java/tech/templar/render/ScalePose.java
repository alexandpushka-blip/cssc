package tech.templar.render;
import tech.templar.util.render.ByIndex;

import com.mojang.blaze3d.vertex.PoseStack;

public class ScalePose extends ByIndex implements PoseTransform {
   public float x;
   public float y;
   public float z;

   public ScalePose(float x, float y, float z) {
      this.x = x;
      this.y = y;
      this.z = z;
   }

   @Override
   public void applyPose(PoseStack matrices) {
      matrices.scale(this.x, this.y, this.z);
   }
}
