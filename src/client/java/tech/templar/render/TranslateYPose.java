package tech.templar.render;
import tech.templar.util.render.ByIndex;

import com.mojang.blaze3d.vertex.PoseStack;

public class TranslateYPose extends ByIndex implements PoseTransform {
   public float amount;

   public TranslateYPose(float amount) {
      this.amount = amount;
   }

   @Override
   public void applyPose(PoseStack matrices) {
      matrices.translate(0.0F, this.amount, 0.0F);
   }
}
