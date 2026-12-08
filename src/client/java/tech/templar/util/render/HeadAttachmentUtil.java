package tech.templar.util.render;
import tech.templar.util.math.HeadPivotYUtil;
import tech.templar.util.system.Legacy;
import tech.templar.render.Model;
import tech.templar.render.ModelRenderTargets;

import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;

public final class HeadAttachmentUtil {
   public static final Map<String, Supplier<Model>> FACTORIES = new HashMap<>();
   public static final Map<String, Int2ObjectOpenHashMap<Model>> CACHE = new HashMap<>();
   public static int cacheSize;
   public static final Attachment VANILLA_HEAD = new Attachment(-0.477F, 1.0F, 1.0F, 1.0F);
   public static final Attachment RABBIT_HEAD = new Attachment(-0.7F, 0.8F, 0.8F, 0.8F);
   public static final Attachment FREDDY_HEAD = new Attachment(-0.78F, 1.3333334F, 1.5384616F, 1.3333334F);
   public static final Attachment TUNG_HEAD = new Attachment(-0.71F, 1.0F, 1.0F, 1.0F);
   public static final Attachment MELLSTROY_HEAD = new Attachment(-1.98F, 2.2222223F, 2.2222223F, 2.2222223F);
   public static final Attachment SPONGEBOB_HEAD = new Attachment(-0.92F, 1.0F, 1.0F, 1.0F);
   public static final Attachment CHEKUSHKA_HEAD = new Attachment(-0.96F, 1.0F, 1.0F, 1.0F);

   public static Attachment headAttachment(String modelName) {
      if (modelName == null) {
         return VANILLA_HEAD;
      }

      String text = modelName;
      byte data = -1;
      switch (text.hashCode()) {
         case -1886849247:
            if (text.equals("Меллстрой")) {
               data = 3;
               return MELLSTROY_HEAD;
            }
            break;
         case 267667251:
            if (text.equals("Тунг Тунг Сахур")) {
               data = 2;
               return TUNG_HEAD;
            }
            break;
         case 325271911:
            if (text.equals("Чекушка")) {
               data = 6;
            }
            break;
         case 640001157:
            if (text.equals("Меллстрой шок")) {
               data = 4;
               return MELLSTROY_HEAD;
            }
            break;
         case 1034056677:
            if (text.equals("Кролик")) {
               boolean flag = false;
               return RABBIT_HEAD;
            }
            break;
         case 1067643968:
            if (text.equals("Спанч Боб")) {
               data = 5;
               return SPONGEBOB_HEAD;
            }
            break;
         case 2112430176:
            if (text.equals("Freddy")) {
               boolean localFlag = true;
               return FREDDY_HEAD;
            }
      }

      switch (data) {
         case 0:
            return RABBIT_HEAD;
         case 1:
            return FREDDY_HEAD;
         case 2:
            return TUNG_HEAD;
         case 3:
         case 4:
            return MELLSTROY_HEAD;
         case 5:
            return SPONGEBOB_HEAD;
         case 6:
            return CHEKUSHKA_HEAD;
         default:
            return VANILLA_HEAD;
      }
   }

   public static boolean supports(String modelName) {
      return FACTORIES.containsKey(modelName);
   }

   public static boolean render(
      String modelName, PlayerModel vanilla, int entityId, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, int color, int outlineColor
   ) {
      return render(modelName, vanilla, entityId, pose, collector, light, overlay, color, outlineColor, Pass.SKIN);
   }

   public static boolean renderFilled(
      String modelName, PlayerModel vanilla, int entityId, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, int color, int outlineColor
   ) {
      return render(modelName, vanilla, entityId, pose, collector, light, overlay, color, outlineColor, Pass.FILL);
   }

   public static void renderGlow(String modelName, PlayerModel vanilla, int entityId, PoseStack pose, SubmitNodeCollector collector, int color) {
      render(modelName, vanilla, entityId, pose, collector, 15728880, OverlayTexture.NO_OVERLAY, color, 0, Pass.MASK);
   }

   public static boolean render(
      String modelName,
      PlayerModel vanilla,
      int entityId,
      PoseStack pose,
      SubmitNodeCollector collector,
      int light,
      int overlay,
      int color,
      int outlineColor,
      Pass pass
   ) {
      Model model = getModel(modelName, entityId);
      if (model == null) {
         return false;
      }

      model.copyAngles(vanilla);
      pose.pushPose();
      model.transform(pose);

      RenderType layer = switch (pass) {
         case SKIN -> RenderTypes.entityTranslucent(model.texture);
         case FILL -> ModelRenderTargets.surfaceType(model.texture);
         case MASK -> ModelRenderTargets.modelType(model.texture);
      };
      if ("Чекушка".equals(modelName)) {
         HeadPivotYUtil.submit(model, pose, collector, layer, light, overlay, color);
      } else {
         collector.submitModelPart(model.root, pose, layer, light, overlay, (TextureAtlasSprite)null, color, (CrumblingOverlay)null, outlineColor);
      }

      pose.popPose();
      return true;
   }

   public static boolean applyHeadBone(String modelName, int entityId, PoseStack pose) {
      Int2ObjectOpenHashMap<Model> models = CACHE.get(modelName);
      Model model = models == null ? null : (Model)models.get(entityId);
      if (model == null) {
         return false;
      }

      model.transform(pose);

      for (ModelPart part : model.headChain) {
         part.translateAndRotate(pose);
      }

      return true;
   }

   public static boolean applyHandBone(String modelName, int entityId, HumanoidArm side, PoseStack pose) {
      Int2ObjectOpenHashMap<Model> models = CACHE.get(modelName);
      Model model = models == null ? null : (Model)models.get(entityId);
      if (model == null) {
         return false;
      }

      model.transform(pose);
      model.root.translateAndRotate(pose);
      switch (modelName) {
         case "Кролик":
         case "Freddy":
            model.body.translateAndRotate(pose);
            break;
         case "Тунг Тунг Сахур":
            model.headChain[0].translateAndRotate(pose);
            model.body.translateAndRotate(pose);
      }

      float value;
      label83: {
         label82: {
            label81: {
               label80: {
                  label79: {
                     (side == HumanoidArm.RIGHT ? model.rightArm : model.leftArm).translateAndRotate(pose);
                     String text = modelName;
                     byte data = -1;
                     switch (text.hashCode()) {
                        case -1886849247:
                           if (text.equals("Меллстрой")) {
                              data = 3;
                              break label80;
                           }
                           break;
                        case 267667251:
                           if (text.equals("Тунг Тунг Сахур")) {
                              data = 2;
                              break label80;
                           }
                           break;
                        case 325271911:
                           if (text.equals("Чекушка")) {
                              data = 6;
                           }
                           break;
                        case 640001157:
                           if (text.equals("Меллстрой шок")) {
                              data = 4;
                              break label80;
                           }
                           break;
                        case 1034056677:
                           if (text.equals("Кролик")) {
                              boolean flag = false;
                              break label82;
                           }
                           break;
                        case 1067643968:
                           if (text.equals("Спанч Боб")) {
                              data = 5;
                              break label79;
                           }
                           break;
                        case 2112430176:
                           if (text.equals("Freddy")) {
                              boolean localFlag = true;
                              break label81;
                           }
                     }

                     switch (data) {
                        case 0:
                           break label82;
                        case 1:
                           break label81;
                        case 2:
                        case 3:
                        case 4:
                           break label80;
                        case 5:
                           break;
                        case 6:
                           value = -3.5F;
                           break label83;
                        default:
                           value = 0.0F;
                           break label83;
                     }
                  }

                  value = -3.0F;
                  break label83;
               }

               value = -2.0F;
               break label83;
            }

            value = 8.0F;
            break label83;
         }

         value = -4.0F;
      }

      float reachCorrection = value;
      pose.translate(0.0F, reachCorrection / 16.0F, 0.0F);
      if ("Freddy".equals(modelName)) {
         pose.scale(1.0F, 1.1538461F, 1.0F);
      }

      return true;
   }

   public static Legacy newGhostModel(String modelName) {
      Supplier<Model> factory = FACTORIES.get(modelName);
      return factory == null ? null : new Legacy(factory.get());
   }

   public static void clearCache() {
      for (Int2ObjectOpenHashMap<Model> models : CACHE.values()) {
         models.clear();
      }

      cacheSize = 0;
   }

   public static Model getModel(String modelName, int entityId) {
      Supplier<Model> factory = FACTORIES.get(modelName);
      if (factory == null) {
         return null;
      }

      if (cacheSize > 128) {
         for (Int2ObjectOpenHashMap<Model> models : CACHE.values()) {
            models.clear();
         }

         cacheSize = 0;
      }

      Int2ObjectOpenHashMap<Model> models = CACHE.get(modelName);
      Model model = (Model)models.get(entityId);
      if (model == null) {
         model = factory.get();
         if (model != null) {
            models.put(entityId, model);
            cacheSize++;
         }
      }

      return model;
   }

   public static Model createSpongeBob() {
      ModelPart root = createRoot(
         128,
         128,
         data -> {
            data.addOrReplaceChild("head", box(0, 0, -6.0F, -16.0F, -3.0F, 12.0F, 16.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
            data.addOrReplaceChild("body", box(40, 0, -4.0F, 0.0F, -2.5F, 8.0F, 7.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
            data.addOrReplaceChild("right_arm", box(0, 26, -1.0F, -1.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offset(-6.5F, -1.0F, 0.0F));
            data.addOrReplaceChild("left_arm", box(12, 26, -1.0F, -1.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offset(6.5F, -1.0F, 0.0F));
            data.addOrReplaceChild(
               "right_leg",
               CubeListBuilder.create()
                  .texOffs(24, 26)
                  .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 13.0F, 2.0F)
                  .texOffs(48, 26)
                  .addBox(-2.0F, 13.0F, -3.5F, 4.0F, 4.0F, 5.0F),
               PartPose.offset(-2.0F, 7.0F, 0.0F)
            );
            data.addOrReplaceChild(
               "left_leg",
               CubeListBuilder.create()
                  .texOffs(36, 26)
                  .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 13.0F, 2.0F)
                  .texOffs(70, 26)
                  .addBox(-2.0F, 13.0F, -3.5F, 4.0F, 4.0F, 5.0F),
               PartPose.offset(2.0F, 7.0F, 0.0F)
            );
         }
      );
      ModelPart head = root.getChild("head");
      ModelPart body = root.getChild("body");
      Identifier texture = Identifier.fromNamespaceAndPath("templar", "textures/custommodels/spongebob.png");
      return new Model(
         texture,
         root,
         head,
         body,
         root.getChild("left_arm"),
         root.getChild("right_arm"),
         root.getChild("left_leg"),
         root.getChild("right_leg"),
         new ModelPart[]{head}
      ) {
         @Override
         public void copyHead(PlayerModel v) {
            this.head.xRot = v.head.xRot * 0.5F;
            this.head.yRot = v.head.yRot * 0.5F;
            this.head.zRot = v.head.zRot * 0.5F;
         }
      };
   }

   public static Model createRabbit() {
      ModelPart root = createRoot(
         64,
         64,
         data -> {
            PartDefinition rabbitx = data.addOrReplaceChild("rabbit", box(28, 45, -5.0F, -13.0F, -5.0F, 10.0F, 11.0F, 8.0F), PartPose.offset(0.0F, 24.0F, 0.0F));
            rabbitx.addOrReplaceChild("right_leg", box(0, 32, -2.0F, 0.0F, -2.0F, 4.0F, 2.0F, 4.0F), PartPose.offset(-3.0F, -2.0F, -1.0F));
            rabbitx.addOrReplaceChild("left_leg", box(0, 32, -2.0F, 0.0F, -2.0F, 4.0F, 2.0F, 4.0F), PartPose.offset(3.0F, -2.0F, -1.0F));
            rabbitx.addOrReplaceChild(
               "left_arm", box(24, 16, 0.0F, 0.0F, -2.0F, 2.0F, 8.0F, 4.0F), PartPose.offsetAndRotation(5.0F, -13.0F, -1.0F, 0.0F, 0.0F, -0.0873F)
            );
            rabbitx.addOrReplaceChild(
               "right_arm", box(24, 16, -2.0F, 0.0F, -2.0F, 2.0F, 8.0F, 4.0F), PartPose.offsetAndRotation(-5.0F, -13.0F, -1.0F, 0.0F, 0.0F, 0.0873F)
            );
            PartDefinition head = rabbitx.addOrReplaceChild(
               "head",
               CubeListBuilder.create()
                  .texOffs(0, 0)
                  .addBox(-3.0F, 0.0F, -4.0F, 6.0F, 1.0F, 6.0F)
                  .texOffs(0, 45)
                  .addBox(-4.0F, -11.0F, -4.0F, 8.0F, 11.0F, 8.0F)
                  .texOffs(56, 0)
                  .addBox(-5.0F, -9.0F, -5.0F, 2.0F, 3.0F, 2.0F)
                  .texOffs(56, 0)
                  .addBox(3.0F, -9.0F, -5.0F, 2.0F, 3.0F, 2.0F)
                  .texOffs(46, 0)
                  .addBox(1.0F, -20.0F, 0.0F, 3.0F, 9.0F, 1.0F)
                  .texOffs(46, 0)
                  .addBox(-4.0F, -20.0F, 0.0F, 3.0F, 9.0F, 1.0F),
               PartPose.offset(0.0F, -14.0F, -1.0F)
            );
            head.addOrReplaceChild("nose", box(0, 7, -1.5F, -4.0F, -5.5F, 3.0F, 2.0F, 1.0F), PartPose.ZERO);
         }
      );
      ModelPart rabbit = root.getChild("rabbit");
      ModelPart rabbitHead = rabbit.getChild("head");
      Identifier texture = Identifier.fromNamespaceAndPath("templar", "textures/custommodels/rabbit.png");
      return new Model(
         texture,
         root,
         rabbitHead,
         rabbit,
         rabbit.getChild("left_arm"),
         rabbit.getChild("right_arm"),
         rabbit.getChild("left_leg"),
         rabbit.getChild("right_leg"),
         new ModelPart[]{rabbit, rabbitHead}
      ) {
         @Override
         public void transform(PoseStack pose) {
            pose.scale(1.25F, 1.25F, 1.25F);
            pose.translate(0.0F, -0.3F, 0.0F);
         }

         @Override
         public void copyAngles(PlayerModel vanilla) {
            this.copyHead(vanilla);
            this.clear(this.body);
            this.copyLimbs(vanilla);
            this.leftArm.zRot -= 0.0873F;
            this.rightArm.zRot += 0.0873F;
         }
      };
   }

   public static Model createFreddy() {
      ModelPart root = createRoot(
         100,
         80,
         data -> {
            PartDefinition bodyx = data.addOrReplaceChild("body", box(0, 0, -1.0F, -14.0F, -1.0F, 2.0F, 24.0F, 2.0F), PartPose.offset(0.0F, -9.0F, 0.0F));
            bodyx.addOrReplaceChild("torso", box(8, 0, -6.0F, -9.0F, -4.0F, 12.0F, 18.0F, 8.0F), PartPose.rotation((float) (Math.PI / 180.0), 0.0F, 0.0F));
            bodyx.addOrReplaceChild("crotch", box(56, 0, -5.5F, 0.0F, -3.5F, 11.0F, 3.0F, 7.0F), PartPose.offset(0.0F, 9.5F, 0.0F));
            PartDefinition head = bodyx.addOrReplaceChild("head", box(39, 22, -5.5F, -8.0F, -4.5F, 11.0F, 8.0F, 9.0F), PartPose.offset(0.0F, -13.0F, -0.5F));
            head.addOrReplaceChild(
               "jaw", box(49, 65, -5.0F, 0.0F, -4.5F, 10.0F, 3.0F, 9.0F), PartPose.offsetAndRotation(0.0F, 0.5F, 0.0F, 0.08726646F, 0.0F, 0.0F)
            );
            head.addOrReplaceChild("nose", box(17, 67, -4.0F, -2.0F, -3.0F, 8.0F, 4.0F, 3.0F), PartPose.offset(0.0F, -2.0F, -4.5F));
            PartDefinition rightEar = head.addOrReplaceChild(
               "right_ear",
               box(8, 0, -1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F),
               PartPose.offsetAndRotation(-4.5F, -5.5F, 0.0F, 0.05235988F, 0.0F, (float) (-Math.PI / 3))
            );
            rightEar.addOrReplaceChild("right_ear_pad", box(85, 0, -2.0F, -5.0F, -1.0F, 4.0F, 4.0F, 2.0F), PartPose.offset(0.0F, -1.0F, 0.0F));
            PartDefinition leftEar = head.addOrReplaceChild(
               "left_ear",
               box(40, 0, -1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F),
               PartPose.offsetAndRotation(4.5F, -5.5F, 0.0F, 0.05235988F, 0.0F, (float) (Math.PI / 3))
            );
            leftEar.addOrReplaceChild("left_ear_pad", box(40, 39, -2.0F, -5.0F, -1.0F, 4.0F, 4.0F, 2.0F), PartPose.offset(0.0F, -1.0F, 0.0F));
            PartDefinition hat = head.addOrReplaceChild(
               "hat", box(70, 24, -3.0F, -0.5F, -3.0F, 6.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -8.4F, 0.0F, (float) (-Math.PI / 180.0), 0.0F, 0.0F)
            );
            hat.addOrReplaceChild("hat_top", box(78, 61, -2.0F, -4.0F, -2.0F, 4.0F, 4.0F, 4.0F), PartPose.offset(0.0F, 0.1F, 0.0F));
            PartDefinition rightArm = bodyx.addOrReplaceChild(
               "right_arm",
               box(48, 0, -1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F),
               PartPose.offsetAndRotation(-6.5F, -8.0F, 0.0F, 0.0F, 0.0F, (float) (Math.PI / 12))
            );
            rightArm.addOrReplaceChild("right_arm_pad", box(70, 10, -2.5F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F), PartPose.offset(0.0F, 0.5F, 0.0F));
            PartDefinition rightForearm = rightArm.addOrReplaceChild(
               "right_forearm",
               box(90, 20, -1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F),
               PartPose.offsetAndRotation(0.0F, 9.6F, 0.0F, (float) (-Math.PI / 18), 0.0F, 0.0F)
            );
            rightForearm.addOrReplaceChild(
               "right_hand", box(20, 26, -2.0F, 0.0F, -2.5F, 4.0F, 4.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, -0.05235988F)
            );
            PartDefinition leftArm = bodyx.addOrReplaceChild(
               "left_arm",
               box(62, 10, -1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F),
               PartPose.offsetAndRotation(6.5F, -8.0F, 0.0F, 0.0F, 0.0F, (float) (-Math.PI / 12))
            );
            leftArm.addOrReplaceChild("left_arm_pad", box(38, 54, -2.5F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F), PartPose.offset(0.0F, 0.5F, 0.0F));
            PartDefinition leftForearm = leftArm.addOrReplaceChild(
               "left_forearm",
               box(90, 48, -1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F),
               PartPose.offsetAndRotation(0.0F, 9.6F, 0.0F, (float) (-Math.PI / 18), 0.0F, 0.0F)
            );
            leftForearm.addOrReplaceChild(
               "left_hand", box(58, 56, -1.0F, 0.0F, -2.5F, 4.0F, 4.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.05235988F)
            );
            PartDefinition rightLeg = bodyx.addOrReplaceChild(
               "right_leg", box(90, 8, -1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offset(-3.3F, 12.5F, 0.0F)
            );
            rightLeg.addOrReplaceChild("right_leg_pad", box(73, 33, -3.0F, 0.0F, -3.0F, 6.0F, 9.0F, 6.0F), PartPose.offset(0.0F, 0.5F, 0.0F));
            PartDefinition rightLowerLeg = rightLeg.addOrReplaceChild(
               "right_lower_leg", box(20, 35, -1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 9.6F, 0.0F, 0.034906585F, 0.0F, 0.0F)
            );
            rightLowerLeg.addOrReplaceChild("right_lower_leg_pad", box(0, 39, -2.5F, 0.0F, -3.0F, 5.0F, 7.0F, 6.0F), PartPose.offset(0.0F, 0.5F, 0.0F));
            rightLowerLeg.addOrReplaceChild(
               "right_foot", box(22, 39, -2.5F, 0.0F, -6.0F, 5.0F, 3.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, -0.034906585F, 0.0F, 0.0F)
            );
            PartDefinition leftLeg = bodyx.addOrReplaceChild("left_leg", box(54, 10, -1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offset(3.3F, 12.5F, 0.0F));
            leftLeg.addOrReplaceChild("left_leg_pad", box(48, 39, -3.0F, 0.0F, -3.0F, 6.0F, 9.0F, 6.0F), PartPose.offset(0.0F, 0.5F, 0.0F));
            PartDefinition leftLowerLeg = leftLeg.addOrReplaceChild(
               "left_lower_leg", box(72, 48, -1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 9.6F, 0.0F, 0.034906585F, 0.0F, 0.0F)
            );
            leftLowerLeg.addOrReplaceChild("left_lower_leg_pad", box(16, 50, -2.5F, 0.0F, -3.0F, 5.0F, 7.0F, 6.0F), PartPose.offset(0.0F, 0.5F, 0.0F));
            leftLowerLeg.addOrReplaceChild(
               "left_foot", box(72, 50, -2.5F, 0.0F, -6.0F, 5.0F, 3.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, -0.034906585F, 0.0F, 0.0F)
            );
         }
      );
      ModelPart body = root.getChild("body");
      ModelPart freddyHead = body.getChild("head");
      Identifier texture = Identifier.fromNamespaceAndPath("templar", "textures/custommodels/freddy.png");
      return new Model(
         texture,
         root,
         freddyHead,
         body,
         body.getChild("left_arm"),
         body.getChild("right_arm"),
         body.getChild("left_leg"),
         body.getChild("right_leg"),
         new ModelPart[]{body, freddyHead}
      ) {
         @Override
         public void transform(PoseStack pose) {
            pose.scale(0.75F, 0.65F, 0.75F);
            pose.translate(0.0F, 0.85F, 0.0F);
         }

         @Override
         public void copyAngles(PlayerModel vanilla) {
            this.copyHead(vanilla);
            this.clear(this.body);
            this.copyLimbs(vanilla);
         }
      };
   }

   public static Model createTung() {
      ModelPart root = createRoot(
         64,
         64,
         data -> {
            PartDefinition tungx = data.addOrReplaceChild("tung", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
            PartDefinition chestx = tungx.addOrReplaceChild("chest", CubeListBuilder.create(), PartPose.offset(0.0F, -11.0F, 1.0F));
            chestx.addOrReplaceChild("body", box(0, 18, -3.0F, -5.5F, -2.5F, 6.0F, 11.0F, 5.0F, 0.3F), PartPose.offset(0.0F, -5.5F, 0.0F));
            PartDefinition head = chestx.addOrReplaceChild(
               "head",
               CubeListBuilder.create()
                  .texOffs(0, 0)
                  .addBox(-3.5F, -11.17242F, -2.89262F, 7.0F, 12.0F, 6.0F, new CubeDeformation(0.15F))
                  .texOffs(35, 4)
                  .addBox(-3.45F, -7.67242F, -2.99262F, 2.0F, 2.0F, 0.9F, new CubeDeformation(0.5F))
                  .texOffs(35, 4)
                  .mirror()
                  .addBox(1.45F, -7.67242F, -2.99262F, 2.0F, 2.0F, 0.9F, new CubeDeformation(0.5F))
                  .mirror(false)
                  .texOffs(36, 29)
                  .addBox(-4.1F, -8.42242F, -3.69262F, 3.25F, 0.5F, 2.25F)
                  .texOffs(36, 29)
                  .addBox(0.85F, -8.42242F, -3.69262F, 3.25F, 0.5F, 2.25F),
               PartPose.offset(0.0F, -12.12758F, -0.10738F)
            );
            head.addOrReplaceChild(
               "nose",
               box(30, 24, -1.0F, -2.5F, -1.0F, 1.5F, 5.0F, 2.0F, 0.15F),
               PartPose.offsetAndRotation(0.25F, -5.67242F, -2.64262F, (float) (Math.PI / 9), 0.0F, 0.0F)
            );
            head.addOrReplaceChild("brow_left", box(30, 31, -1.5F, -0.5F, -1.0F, 3.0F, 1.0F, 2.0F), PartPose.offset(-2.25F, -9.27242F, -2.64262F));
            head.addOrReplaceChild("brow_right", box(30, 31, -1.5F, -0.5F, -1.0F, 3.0F, 1.0F, 2.0F), PartPose.offset(2.25F, -9.27242F, -2.64262F));
            head.addOrReplaceChild("eye_left", box(6, 34, -0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, 0.4F), PartPose.offset(-2.35F, -5.97242F, -2.69262F));
            head.addOrReplaceChild("eye_right", box(6, 34, -0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, 0.4F), PartPose.offset(2.35F, -5.97242F, -2.69262F));
            PartDefinition leftArm = chestx.addOrReplaceChild(
               "left_arm", box(26, 0, 0.25F, 5.15F, -1.0F, 2.0F, 5.0F, 2.0F, 0.1F), PartPose.offset(3.75F, -10.35F, 0.0F)
            );
            leftArm.addOrReplaceChild(
               "left_arm_top",
               box(22, 24, -1.0F, -3.0F, -1.0F, 2.0F, 6.0F, 2.0F),
               PartPose.offsetAndRotation(0.75F, 2.35F, 0.0F, 0.0F, 0.0F, (float) (Math.PI / 18))
            );
            PartDefinition rightArm = chestx.addOrReplaceChild(
               "right_arm", box(26, 0, -2.25F, 5.15F, -1.0F, 2.0F, 5.0F, 2.0F, 0.1F), PartPose.offset(-3.75F, -10.35F, 0.0F)
            );
            rightArm.addOrReplaceChild(
               "right_arm_top",
               box(22, 24, -1.0F, -3.0F, -1.0F, 2.0F, 6.0F, 2.0F),
               PartPose.offsetAndRotation(-0.75F, 2.35F, 0.0F, 0.0F, 0.0F, (float) (-Math.PI / 18))
            );
            rightArm.addOrReplaceChild(
               "bat",
               box(34, 6, 0.0F, -1.0F, -1.0F, 12.0F, 2.0F, 2.0F),
               PartPose.offsetAndRotation(-1.25F, 9.1F, 0.1F, (float) (-Math.PI / 2), 1.134464F, (float) (-Math.PI / 2))
            );
            tungx.addOrReplaceChild(
               "left_leg",
               CubeListBuilder.create()
                  .texOffs(26, 7)
                  .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.15F))
                  .texOffs(22, 32)
                  .addBox(-1.0F, 3.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.3F))
                  .texOffs(26, 0)
                  .addBox(-1.0F, 4.0F, -1.0F, 2.0F, 5.0F, 2.0F)
                  .texOffs(22, 18)
                  .addBox(-1.5F, 9.0F, -3.0F, 3.0F, 2.0F, 4.0F),
               PartPose.offset(2.0F, -11.0F, 1.0F)
            );
            tungx.addOrReplaceChild(
               "right_leg",
               CubeListBuilder.create()
                  .texOffs(26, 7)
                  .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.15F))
                  .texOffs(22, 32)
                  .addBox(-1.0F, 3.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.3F))
                  .texOffs(26, 0)
                  .addBox(-1.0F, 4.0F, -1.0F, 2.0F, 5.0F, 2.0F)
                  .texOffs(22, 18)
                  .addBox(-1.5F, 9.0F, -3.0F, 3.0F, 2.0F, 4.0F),
               PartPose.offset(-2.0F, -11.0F, 1.0F)
            );
         }
      );
      ModelPart tung = root.getChild("tung");
      ModelPart chest = tung.getChild("chest");
      ModelPart tungHead = chest.getChild("head");
      Identifier texture = Identifier.fromNamespaceAndPath("templar", "textures/custommodels/tung.png");
      return new Model(
         texture,
         root,
         tungHead,
         chest,
         chest.getChild("left_arm"),
         chest.getChild("right_arm"),
         tung.getChild("left_leg"),
         tung.getChild("right_leg"),
         new ModelPart[]{tung, chest, tungHead}
      );
   }

   public static Model createMellstroy(String textureName) {
      ModelPart root = createRoot(128, 128, data -> {
         data.addOrReplaceChild("head", box(0, 0, -16.0F, -32.0F, -16.0F, 32.0F, 32.0F, 32.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
         data.addOrReplaceChild("body", box(0, 64, -4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
         data.addOrReplaceChild("right_arm", box(0, 84, -3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(-6.5F, 2.0F, 0.0F));
         data.addOrReplaceChild("left_arm", box(20, 84, -1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(6.5F, 2.0F, 0.0F));
         data.addOrReplaceChild("right_leg", box(40, 84, -2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(-2.2F, 12.0F, 0.0F));
         data.addOrReplaceChild("left_leg", box(60, 84, -2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(2.2F, 12.0F, 0.0F));
      });
      ModelPart head = root.getChild("head");
      ModelPart body = root.getChild("body");
      head.xScale = 0.45F;
      head.yScale = 0.45F;
      head.zScale = 0.45F;
      body.xScale = 1.4F;
      body.yScale = 1.06F;
      body.zScale = 1.9F;
      Identifier texture = Identifier.fromNamespaceAndPath("templar", "textures/custommodels/" + textureName);
      return new Model(
         texture,
         root,
         head,
         body,
         root.getChild("left_arm"),
         root.getChild("right_arm"),
         root.getChild("left_leg"),
         root.getChild("right_leg"),
         new ModelPart[]{head}
      );
   }

   public static Model createChekushka() {
      ModelPart root = createRoot(16, 16, data -> {
         data.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0.0F, HeadPivotYUtil.headPivotY(), 0.0F));
         data.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
         data.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(HeadPivotYUtil.armPivotX(true), HeadPivotYUtil.armPivotY(), 0.0F));
         data.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(HeadPivotYUtil.armPivotX(false), HeadPivotYUtil.armPivotY(), 0.0F));
         data.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(HeadPivotYUtil.legPivotX(true), HeadPivotYUtil.legPivotY(), 0.0F));
         data.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(HeadPivotYUtil.legPivotX(false), HeadPivotYUtil.legPivotY(), 0.0F));
      });
      ModelPart head = root.getChild("head");
      ModelPart body = root.getChild("body");
      Identifier texture = Identifier.fromNamespaceAndPath("templar", "textures/custommodels/chekushka_photo.png");
      return new Model(
         texture,
         root,
         head,
         body,
         root.getChild("left_arm"),
         root.getChild("right_arm"),
         root.getChild("left_leg"),
         root.getChild("right_leg"),
         new ModelPart[]{head}
      ) {
         @Override
         public void copyHead(PlayerModel vanilla) {
            this.head.xRot = vanilla.head.xRot * 0.35F;
            this.head.yRot = vanilla.head.yRot * 0.45F;
            this.head.zRot = vanilla.head.zRot * 0.25F;
         }

         @Override
         public void copyAngles(PlayerModel vanilla) {
            this.copyHead(vanilla);
            this.clear(this.body);
            this.copyLimbs(vanilla);
         }
      };
   }

   public static ModelPart createRoot(int texW, int texH, Consumer<PartDefinition> builder) {
      MeshDefinition mesh = new MeshDefinition();
      builder.accept(mesh.getRoot());
      return LayerDefinition.create(mesh, texW, texH).bakeRoot();
   }

   public static CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d) {
      return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d);
   }

   public static CubeListBuilder box(int u, int v, float x, float y, float z, float w, float h, float d, float dilation) {
      return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d, new CubeDeformation(dilation));
   }

   static {
      FACTORIES.put("Кролик", HeadAttachmentUtil::createRabbit);
      FACTORIES.put("Freddy", HeadAttachmentUtil::createFreddy);
      FACTORIES.put("Тунг Тунг Сахур", HeadAttachmentUtil::createTung);
      FACTORIES.put("Меллстрой", () -> createMellstroy("mellstroy.png"));
      FACTORIES.put("Меллстрой шок", () -> createMellstroy("mellstroy_shock.png"));
      FACTORIES.put("Спанч Боб", HeadAttachmentUtil::createSpongeBob);
      FACTORIES.put("Чекушка", HeadAttachmentUtil::createChekushka);
      CACHE.put("Кролик", new Int2ObjectOpenHashMap());
      CACHE.put("Freddy", new Int2ObjectOpenHashMap());
      CACHE.put("Тунг Тунг Сахур", new Int2ObjectOpenHashMap());
      CACHE.put("Меллстрой", new Int2ObjectOpenHashMap());
      CACHE.put("Меллстрой шок", new Int2ObjectOpenHashMap());
      CACHE.put("Спанч Боб", new Int2ObjectOpenHashMap());
      CACHE.put("Чекушка", new Int2ObjectOpenHashMap());
   }
}
