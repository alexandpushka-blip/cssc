package tech.templar.util.render;
import tech.templar.render.PoseTransform;

import com.mojang.blaze3d.vertex.PoseStack;

public class ByIndex implements PoseTransform {
   public static int id = 0;
   public int index = 0;
   public int endIndex = 0;
   public int order = id;

   public int getOrder() {
      return this.order;
   }

   public void setOrder(int order) {
      this.order = order;
   }

   @Override
   public void applyPose(PoseStack matrices) {
   }
}
