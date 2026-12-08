package tech.templar.render;
import tech.templar.util.io.Imported;
import tech.templar.util.system.Legacy;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.resources.Identifier;

public final class CustomModel {
   public final RigTextureLoader model;
   public final Imported imported;
   public final Legacy legacy;

   public CustomModel(RigTextureLoader model) {
      this.model = model;
      this.imported = null;
      this.legacy = null;
   }

   public CustomModel(Imported model) {
      this.model = null;
      this.imported = model;
      this.legacy = null;
   }

   public CustomModel(Legacy model) {
      this.model = null;
      this.imported = null;
      this.legacy = model;
   }

   public Identifier texture() {
      return this.model != null ? this.model.texture : (this.imported != null ? this.imported.texture : this.legacy.texture());
   }

   public void poseAndRender(PlayerModel vanilla, PoseStack pose, VertexConsumer consumer, int color) {
      if (this.legacy != null) {
         this.legacy.poseAndRender(vanilla, pose, consumer, color);
      } else if (this.imported != null) {
         this.imported.copyAngles(vanilla);
         this.imported.renderGhost(pose, consumer, color);
      } else {
         this.model.copyAngles(vanilla);
         this.model.renderGhost(pose, consumer, color);
      }
   }
}
