package tech.templar.render;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.resources.Identifier;

public class RigModel {
   public final Identifier texture;
   public final ModelPart root;
   public final ModelPart head;
   public final ModelPart body;
   public final ModelPart leftArm;
   public final ModelPart rightArm;
   public final ModelPart leftLeg;
   public final ModelPart rightLeg;
   public final ModelPart[] headChain;

   public RigModel(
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

   public void copyAngles(PlayerModel vanilla) {
   }

   public void copyAngles(PlayerModel vanilla, int entityId) {
      this.copyAngles(vanilla);
   }
}
