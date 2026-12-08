package tech.templar.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.resources.Identifier;

public class Model extends RigModel {
   public final Identifier texture;
   public final ModelPart root;
   public final ModelPart head;
   public final ModelPart body;
   public final ModelPart leftArm;
   public final ModelPart rightArm;
   public final ModelPart leftLeg;
   public final ModelPart rightLeg;
   public final ModelPart[] headChain;

   public Model(
      Identifier texture,
      ModelPart root,
      ModelPart head,
      ModelPart body,
      ModelPart leftArm,
      ModelPart rightArm,
      ModelPart leftLeg,
      ModelPart rightLeg,
      ModelPart[] headChain
   ) {
      super(texture, root, head, body, leftArm, rightArm, leftLeg, rightLeg, headChain);
      this.texture = texture;
      this.root = root;
      this.head = head;
      this.body = body;
      this.leftArm = leftArm;
      this.rightArm = rightArm;
      this.leftLeg = leftLeg;
      this.rightLeg = rightLeg;
      this.headChain = headChain;
   }

   public void transform(PoseStack pose) {
   }

   @Override
   public void copyAngles(PlayerModel vanilla) {
      this.copyHead(vanilla);
      this.copyBody(vanilla);
      this.copyLimbs(vanilla);
   }

   public void copyHead(PlayerModel v) {
      this.head.xRot = v.head.xRot;
      this.head.yRot = v.head.yRot;
      this.head.zRot = v.head.zRot;
   }

   public void copyBody(PlayerModel v) {
      this.body.xRot = v.body.xRot;
      this.body.yRot = v.body.yRot;
      this.body.zRot = v.body.zRot;
   }

   public void copyLimbs(PlayerModel v) {
      this.leftArm.xRot = v.leftArm.xRot;
      this.leftArm.yRot = v.leftArm.yRot;
      this.leftArm.zRot = v.leftArm.zRot;
      this.rightArm.xRot = v.rightArm.xRot;
      this.rightArm.yRot = v.rightArm.yRot;
      this.rightArm.zRot = v.rightArm.zRot;
      this.leftLeg.xRot = v.leftLeg.xRot;
      this.leftLeg.yRot = v.leftLeg.yRot;
      this.leftLeg.zRot = v.leftLeg.zRot;
      this.rightLeg.xRot = v.rightLeg.xRot;
      this.rightLeg.yRot = v.rightLeg.yRot;
      this.rightLeg.zRot = v.rightLeg.zRot;
   }

   public void clear(ModelPart part) {
      part.xRot = 0.0F;
      part.yRot = 0.0F;
      part.zRot = 0.0F;
   }
}
