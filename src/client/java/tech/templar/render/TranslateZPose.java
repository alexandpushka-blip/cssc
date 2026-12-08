package tech.templar.render;
import tech.templar.util.render.ByIndex;

import com.mojang.blaze3d.vertex.PoseStack;

public class TranslateZPose extends ByIndex implements PoseTransform {
   public float amount;

   public TranslateZPose(float amount) {
      this.amount = amount;
   }

   @Override
   public void applyPose(PoseStack matrices) {
      matrices.translate(0.0F, 0.0F, this.amount);
   }
}
