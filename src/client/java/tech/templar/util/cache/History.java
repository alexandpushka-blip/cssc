package tech.templar.util.cache;
import tech.templar.util.math.Anchors;
import tech.templar.util.ui.Armor;
import tech.templar.render.ArmorHistoryRenderer;
import tech.templar.render.CustomModel;
import tech.templar.render.GhostModelBatch;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayDeque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class History {
   public static final double TELEPORT_SQ = 64.0;
   public static final PoseStack POSE = new PoseStack();
   public static final PoseStack ANCHOR_POSE = new PoseStack();
   public static PlayerModel wide;
   public static PlayerModel slim;
   public final long time;
   public final double x;
   public final double y;
   public final double z;
   public final float yaw;
   public final float pitch;
   public final float scale;
   public final float deathTime;
   public final float age;
   public final float flightScale;
   public final float flyingYRot;
   public final float swimAmount;
   public final boolean flying;
   public final boolean autoSpin;
   public final boolean applyFlyingYaw;
   public final boolean inWater;
   public final boolean visuallySwimming;
   public final boolean slimArms;
   public final Identifier skin;
   public final String customModel;
   public final PartPose[] parts;
   public final boolean[] visible;
   public final List<Armor> armor;

   public History(
      long time,
      double x,
      double y,
      double z,
      float yaw,
      float pitch,
      float scale,
      float deathTime,
      float age,
      float flightScale,
      float flyingYRot,
      float swimAmount,
      boolean flying,
      boolean autoSpin,
      boolean applyFlyingYaw,
      boolean inWater,
      boolean visuallySwimming,
      boolean slimArms,
      Identifier skin,
      String customModel,
      PartPose[] parts,
      boolean[] visible,
      List<Armor> armor
   ) {
      this.time = time;
      this.x = x;
      this.y = y;
      this.z = z;
      this.yaw = yaw;
      this.pitch = pitch;
      this.scale = scale;
      this.deathTime = deathTime;
      this.age = age;
      this.flightScale = flightScale;
      this.flyingYRot = flyingYRot;
      this.swimAmount = swimAmount;
      this.flying = flying;
      this.autoSpin = autoSpin;
      this.applyFlyingYaw = applyFlyingYaw;
      this.inWater = inWater;
      this.visuallySwimming = visuallySwimming;
      this.slimArms = slimArms;
      this.skin = skin;
      this.customModel = customModel;
      this.parts = parts;
      this.visible = visible;
      this.armor = armor;
   }

   public static History capture(AbstractClientPlayer player, float partial, long time, boolean captureArmor) {
      if (Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(player, partial) instanceof AvatarRenderState state && state.skin != null) {
         boolean slimArms = state.skin.model() == PlayerModelType.SLIM;
         PlayerModel model = model(slimArms);
         model.setupAnim(state);
         ModelPart[] modelParts = parts(model);
         PartPose[] poses = new PartPose[modelParts.length];
         boolean[] visible = new boolean[modelParts.length];

         for (int i = 0; i < modelParts.length; i++) {
            poses[i] = modelParts[i].storePose();
            visible[i] = modelParts[i].visible;
         }

         String custom = null;
         List<Armor> armor = captureArmor ? ArmorHistoryRenderer.capture(state) : List.of();
         return new History(
            time,
            Mth.lerp(partial, player.xOld, player.getX()),
            Mth.lerp(partial, player.yOld, player.getY()),
            Mth.lerp(partial, player.zOld, player.getZ()),
            state.bodyRot,
            state.xRot,
            state.scale,
            state.deathTime,
            state.ageInTicks,
            state.fallFlyingScale(),
            state.flyingYRot,
            state.swimAmount,
            state.isFallFlying,
            state.isAutoSpinAttack,
            state.shouldApplyFlyingYRot,
            state.isInWater,
            state.isVisuallySwimming,
            slimArms,
            state.skin.body().texturePath(),
            custom,
            poses,
            visible,
            armor
         );
      } else {
         return null;
      }
   }

   public static History at(ArrayDeque<History> history, long target) {
      History previous = null;

      for (History next : history) {
         if (next.time > target) {
            if (previous == null) {
               return null;
            }

            if (previous.distanceSq(next) > 64.0) {
               return previous;
            }

            return interpolate(previous, next, (float)(target - previous.time) / (float)Math.max(1L, next.time - previous.time));
         }

         previous = next;
      }

      return previous;
   }

   public static Vec3 positionAt(ArrayDeque<History> history, long target) {
      History previous = null;

      for (History next : history) {
         if (next.time > target) {
            if (previous == null) {
               return null;
            }

            if (previous.distanceSq(next) > 64.0) {
               return new Vec3(previous.x, previous.y, previous.z);
            }

            float t = (float)(target - previous.time) / (float)Math.max(1L, next.time - previous.time);
            return new Vec3(Mth.lerp(t, previous.x, next.x), Mth.lerp(t, previous.y, next.y), Mth.lerp(t, previous.z, next.z));
         }

         previous = next;
      }

      return previous == null ? null : new Vec3(previous.x, previous.y, previous.z);
   }

   public static History interpolate(History a, History b, float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      if (a.slimArms == b.slimArms && a.skin.equals(b.skin)) {
         History discrete = t < 0.5F ? a : b;
         PartPose[] poses = new PartPose[a.parts.length];

         for (int i = 0; i < poses.length; i++) {
            PartPose p = a.parts[i];
            PartPose q = b.parts[i];
            poses[i] = new PartPose(
               Mth.lerp(t, p.x(), q.x()),
               Mth.lerp(t, p.y(), q.y()),
               Mth.lerp(t, p.z(), q.z()),
               Mth.rotLerpRad(t, p.xRot(), q.xRot()),
               Mth.rotLerpRad(t, p.yRot(), q.yRot()),
               Mth.rotLerpRad(t, p.zRot(), q.zRot()),
               Mth.lerp(t, p.xScale(), q.xScale()),
               Mth.lerp(t, p.yScale(), q.yScale()),
               Mth.lerp(t, p.zScale(), q.zScale())
            );
         }

         return new History(
            a.time + (long)((float)(b.time - a.time) * t),
            Mth.lerp(t, a.x, b.x),
            Mth.lerp(t, a.y, b.y),
            Mth.lerp(t, a.z, b.z),
            Mth.rotLerp(t, a.yaw, b.yaw),
            Mth.rotLerp(t, a.pitch, b.pitch),
            Mth.lerp(t, a.scale, b.scale),
            Mth.lerp(t, a.deathTime, b.deathTime),
            Mth.lerp(t, a.age, b.age),
            Mth.lerp(t, a.flightScale, b.flightScale),
            Mth.rotLerpRad(t, a.flyingYRot, b.flyingYRot),
            Mth.lerp(t, a.swimAmount, b.swimAmount),
            discrete.flying,
            discrete.autoSpin,
            discrete.applyFlyingYaw,
            discrete.inWater,
            discrete.visuallySwimming,
            discrete.slimArms,
            discrete.skin,
            discrete.customModel,
            poses,
            discrete.visible,
            discrete.armor
         );
      } else {
         return t < 0.5F ? a : b;
      }
   }

   public double distanceSq(History other) {
      double dx = this.x - other.x;
      double dy = this.y - other.y;
      double dz = this.z - other.z;
      return dx * dx + dy * dy + dz * dz;
   }

   public void emit(double dx, double dy, double dz, int tint, float expansion, CustomModel custom) {
      PlayerModel model = model(this.slimArms);
      ModelPart[] modelParts = parts(model);

      for (int i = 0; i < modelParts.length; i++) {
         modelParts[i].loadPose(this.parts[i]);
         modelParts[i].visible = this.visible[i];
      }

      POSE.pushPose();
      this.applyTransform(POSE, dx, dy, dz, expansion);
      if (custom != null) {
         custom.poseAndRender(model, POSE, GhostModelBatch.CONSUMER, tint);
      } else {
         for (int i = 0; i < 6; i++) {
            if (modelParts[i].visible) {
               modelParts[i].render(POSE, GhostModelBatch.CONSUMER, 15728880, 0, tint);
            }
         }
      }

      POSE.popPose();
   }

   public void applyTransform(PoseStack pose, double dx, double dy, double dz, float expansion) {
      pose.translate(dx, dy, dz);
      pose.scale(this.scale, this.scale, this.scale);
      pose.mulPose(Axis.YP.rotationDegrees(180.0F - this.yaw));
      if (this.deathTime > 0.0F) {
         float fall = Mth.clamp(Mth.sqrt((this.deathTime - 1.0F) / 20.0F * 1.6F), 0.0F, 1.0F);
         pose.mulPose(Axis.ZP.rotationDegrees(fall * 90.0F));
      } else if (this.autoSpin) {
         pose.mulPose(Axis.XP.rotationDegrees(-90.0F - this.pitch));
         pose.mulPose(Axis.YP.rotationDegrees(this.age * -75.0F));
      } else if (this.flying) {
         pose.mulPose(Axis.XP.rotationDegrees(this.flightScale * (-90.0F - this.pitch)));
         if (this.applyFlyingYaw) {
            pose.mulPose(Axis.YP.rotation(this.flyingYRot));
         }
      } else if (this.swimAmount > 0.0F) {
         pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(this.swimAmount, 0.0F, this.inWater ? -90.0F - this.pitch : -90.0F)));
         if (this.visuallySwimming) {
            pose.translate(0.0F, -1.0F, 0.3F);
         }
      }

      pose.scale(-expansion, -expansion, expansion);
      pose.scale(0.9375F, 0.9375F, 0.9375F);
      pose.translate(0.0F, -1.501F, 0.0F);
   }

   public Anchors anchors() {
      PlayerModel model = model(this.slimArms);
      ModelPart[] modelParts = parts(model);

      for (int i = 0; i < 6; i++) {
         modelParts[i].loadPose(this.parts[i]);
      }

      ANCHOR_POSE.setIdentity();
      ANCHOR_POSE.pushPose();
      this.applyTransform(ANCHOR_POSE, this.x, this.y, this.z, 1.0F);
      Vec3 head = anchor(model.head, 0.0F, -0.52F, 0.0F);
      Vec3 chest = anchor(model.body, 0.0F, 0.36F, 0.0F);
      Vec3 rightHand = anchor(model.rightArm, 0.0F, 0.64F, 0.0F);
      Vec3 leftHand = anchor(model.leftArm, 0.0F, 0.64F, 0.0F);
      ANCHOR_POSE.popPose();
      return new Anchors(head, chest, rightHand, leftHand);
   }

   public static Vec3 anchor(ModelPart part, float localX, float localY, float localZ) {
      ANCHOR_POSE.pushPose();
      part.translateAndRotate(ANCHOR_POSE);
      Vector3f point = ANCHOR_POSE.last().pose().transformPosition(localX, localY, localZ, new Vector3f());
      ANCHOR_POSE.popPose();
      return new Vec3(point.x, point.y, point.z);
   }

   public static PlayerModel model(boolean slimArms) {
      if (slimArms) {
         if (slim == null) {
            slim = new PlayerModel(LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, true), 64, 64).bakeRoot(), true);
         }

         return slim;
      } else {
         if (wide == null) {
            wide = new PlayerModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
         }

         return wide;
      }
   }

   public static ModelPart[] parts(PlayerModel model) {
      return new ModelPart[]{
         model.head,
         model.body,
         model.rightArm,
         model.leftArm,
         model.rightLeg,
         model.leftLeg,
         model.hat,
         model.jacket,
         model.rightSleeve,
         model.leftSleeve,
         model.rightPants,
         model.leftPants
      };
   }
}
