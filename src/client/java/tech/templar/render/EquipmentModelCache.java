package tech.templar.render;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.EnumMap;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;

public final class EquipmentModelCache {
   public static final EnumMap<EquipmentSlot, Int2ObjectOpenHashMap<HumanoidModel<HumanoidRenderState>>> CACHE = new EnumMap<>(EquipmentSlot.class);

   public static HumanoidModel<HumanoidRenderState> get(int entityId, EquipmentSlot slot) {
      Int2ObjectOpenHashMap<HumanoidModel<HumanoidRenderState>> models = CACHE.computeIfAbsent(slot, ignored -> new Int2ObjectOpenHashMap());
      if (models.size() >= 128) {
         models.clear();
      }

      HumanoidModel<HumanoidRenderState> model = (HumanoidModel<HumanoidRenderState>)models.get(entityId);
      if (model == null) {
         model = create(slot);
         models.put(entityId, model);
      }

      return model;
   }

   public static HumanoidModel<HumanoidRenderState> create(final EquipmentSlot slot) {
      float inflation = slot == EquipmentSlot.LEGS ? 0.5F : 1.0F;
      return new HumanoidModel<HumanoidRenderState>(LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(inflation), 0.0F), 64, 32).bakeRoot()) {
         public void setupAnim(HumanoidRenderState state) {
            super.setupAnim(state);
            this.head.y = 6.5F;
            this.head.xScale = 1.18F;
            this.head.yScale = 1.6F;
            this.head.zScale = 0.7F;
            this.body.y = 8.5F;
            this.body.xScale = slot == EquipmentSlot.LEGS ? 1.2F : 1.25F;
            this.body.yScale = 0.85F;
            this.body.zScale = 1.1F;
            this.rightArm.x = -6.46F;
            this.leftArm.x = 6.46F;
            this.rightArm.y = this.leftArm.y = 10.13F;
            this.rightArm.xScale = this.leftArm.xScale = 0.6F;
            this.rightArm.yScale = this.leftArm.yScale = 0.7F;
            this.rightArm.zScale = this.leftArm.zScale = 0.55F;
            this.rightLeg.x = -2.85F;
            this.leftLeg.x = 2.85F;
            this.rightLeg.y = this.leftLeg.y = 18.8F;
            this.rightLeg.xScale = this.leftLeg.xScale = slot == EquipmentSlot.LEGS ? 0.8F : 0.72F;
            this.rightLeg.yScale = this.leftLeg.yScale = 0.45F;
            this.rightLeg.zScale = this.leftLeg.zScale = slot == EquipmentSlot.LEGS ? 0.8F : 0.72F;
            this.head.visible = slot == EquipmentSlot.HEAD;
            this.hat.visible = false;
            this.body.visible = slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS;
            this.rightArm.visible = this.leftArm.visible = slot == EquipmentSlot.CHEST;
            this.rightLeg.visible = this.leftLeg.visible = slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET;
         }
      };
   }
}
