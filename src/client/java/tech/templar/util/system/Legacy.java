package tech.templar.util.system;
import tech.templar.util.math.HeadPivotYUtil;
import tech.templar.render.Model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.resources.Identifier;

public final class Legacy {
   public final Model model;

   public Legacy(Model model) {
      this.model = model;
   }

   public Identifier texture() {
      return this.model.texture;
   }

   public void poseAndRender(PlayerModel posedVanilla, PoseStack pose, VertexConsumer consumer, int color) {
      this.model.copyAngles(posedVanilla);
      pose.pushPose();
      this.model.transform(pose);
      if (this.model.texture.getPath().endsWith("chekushka_photo.png")) {
         HeadPivotYUtil.renderGhost(this.model, pose, consumer, color);
      } else {
         this.model.root.render(pose, consumer, 15728880, 0, color);
      }

      pose.popPose();
   }
}
