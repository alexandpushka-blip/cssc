package tech.templar.render;
import tech.templar.util.io.AssetReader;
import tech.templar.util.math.ArmGeometry;
import tech.templar.util.math.KneeFlexionUtil;
import tech.templar.util.render.Animator;
import tech.templar.util.render.NodeList;
import tech.templar.util.render.Primitive;
import tech.templar.util.render.Retargeter;
import tech.templar.world.Path;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class RigTextureLoader extends RigModel {
   public static final int MAX_TEXTURES = 64;
   public static final LinkedHashMap<String, Identifier> TEXTURES = new LinkedHashMap<>(80, 0.75F, true);
   public static final Identifier WHITE = Identifier.fromNamespaceAndPath("templar", "textures/custommodels/rigged_white.png");
   public final String key;
   public final AssetReader rig;
   public final Pose pose;
   public final Animator animator;
   public final Retargeter retargeter;
   public final float sourceHeight;
   public final int headJoint;
   public final int leftArmJoint;
   public final int rightArmJoint;
   public final int leftLegJoint;
   public final int rightLegJoint;
   public final int leftCalfJoint;
   public final int rightCalfJoint;
   public final int leftFootJoint;
   public final int rightFootJoint;
   public final int[] headJoints;
   public final int[] torsoJoints;
   public final int[] pelvisJoints;
   public long lastUpdateNanos;

   public static AssetReader loadRig(java.nio.file.Path file) {
      try (InputStream input = Files.newInputStream(file)) {
         return AssetReader.read(input);
      } catch (IOException exception) {
         throw new IllegalStateException("Cannot load character GLB " + file.getFileName(), exception);
      }
   }

   public static RigTextureLoader create(String key, AssetReader rig) {
      return new RigTextureLoader(key, rig);
   }

   public RigTextureLoader(String key, AssetReader rig) {
      super(WHITE, emptyPart(), emptyPart(), emptyPart(), emptyPart(), emptyPart(), emptyPart(), emptyPart(), new ModelPart[0]);
      this.key = key;
      this.rig = rig;
      this.pose = rig.newPose();
      this.animator = new Animator(rig, this.pose);
      this.sourceHeight = this.measureHeight();
      this.headJoint = this.findJoint("head");
      this.leftArmJoint = this.findJoint("leftArm");
      this.rightArmJoint = this.findJoint("rightArm");
      this.leftLegJoint = this.findJoint("leftLeg");
      this.rightLegJoint = this.findJoint("rightLeg");
      this.leftCalfJoint = this.findJoint("leftCalf");
      this.rightCalfJoint = this.findJoint("rightCalf");
      this.leftFootJoint = this.findJoint("leftFoot");
      this.rightFootJoint = this.findJoint("rightFoot");
      this.headJoints = this.jointsFor("head");
      this.torsoJoints = this.jointsFor("torso");
      this.pelvisJoints = this.jointsFor("pelvis");
      this.retargeter = new Retargeter(
         this.pose,
         rig.nodes.stream().mapToInt(NodeList::parent).toArray(),
         new int[][]{
            {this.leftArmJoint, this.findJoint("leftForearm"), this.findJoint("leftHand")},
            {this.rightArmJoint, this.findJoint("rightForearm"), this.findJoint("rightHand")}
         }
      );
   }

   public static ModelPart emptyPart() {
      return new ModelPart(List.of(), Map.of());
   }

   @Override
   public void copyAngles(PlayerModel vanilla, int entityId) {
      long now = System.nanoTime();
      float delta = this.lastUpdateNanos == 0L ? 0.05F : (float)(now - this.lastUpdateNanos) / 1.0E9F;
      this.lastUpdateNanos = now;
      Player player = Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(entityId) instanceof Player found ? found : null;
      if (player == null) {
         this.animator.update(delta, 0.0F, false, true, false);
      } else {
         float speed = (float)player.getDeltaMovement().horizontalDistance();
         if (player.isSprinting()) {
            speed = Math.max(speed, 0.14F);
         }

         this.animator.update(delta, speed, player.isCrouching(), player.onGround(), player.getAttackAnim(0.0F) > 0.01F);
      }

      if (this.animator.needsVanillaPose()) {
         this.retargeter.reset();
         this.retargetVanillaPose(vanilla);
      }
   }

   @Override
   public void copyAngles(PlayerModel vanilla) {
      long now = System.nanoTime();
      float delta = this.lastUpdateNanos == 0L ? 0.05F : (float)(now - this.lastUpdateNanos) / 1.0E9F;
      this.lastUpdateNanos = now;
      float swing = Math.max(Math.abs(vanilla.leftLeg.xRot), Math.abs(vanilla.rightLeg.xRot));
      this.animator.update(delta, swing > 0.05F ? 0.22F : 0.0F, vanilla.body.y > 0.5F, true, false);
      if (this.animator.needsVanillaPose()) {
         this.retargeter.reset();
         this.retargetVanillaPose(vanilla);
      }
   }

   public int findJoint(String semantic) {
      return this.rig.skins.stream().mapToInt(skin -> this.findJoint(semantic, skin)).filter(node -> node >= 0).findFirst().orElse(-1);
   }

   public int[] jointsFor(String semantic) {
      return this.rig.skins.stream().mapToInt(skin -> this.findJoint(semantic, skin)).filter(node -> node >= 0).distinct().toArray();
   }

   public int findJoint(String semantic, Skin skin) {
      int best = -1;
      int bestScore = 0;

      for (int node : skin.nodes()) {
         int value;
         label178: {
            String name;
            label177: {
               label176: {
                  label175: {
                     label174: {
                        label173: {
                           label172: {
                              label171: {
                                 label170: {
                                    label169: {
                                       label199: {
                                          label165: {
                                             label184: {
                                                label163: {
                                                   label162: {
                                                      name = normalize(this.rig.nodes.get(node).name());
                                                      String text = semantic;
                                                      byte data = -1;
                                                      switch (text.hashCode()) {
                                                         case -1852467687:
                                                            if (text.equals("leftForearm")) {
                                                               data = 7;
                                                               break label173;
                                                            }
                                                            break;
                                                         case -1569635692:
                                                            if (text.equals("rightCalf")) {
                                                               data = 12;
                                                               break label199;
                                                            }
                                                            break;
                                                         case -1569532758:
                                                            if (text.equals("rightFoot")) {
                                                               data = 14;
                                                            }
                                                            break;
                                                         case -1569486677:
                                                            if (text.equals("rightHand")) {
                                                               data = 10;
                                                               break label170;
                                                            }
                                                            break;
                                                         case -1436108128:
                                                            if (text.equals("rightArm")) {
                                                               data = 4;
                                                               break label176;
                                                            }
                                                            break;
                                                         case -1436097966:
                                                            if (text.equals("rightLeg")) {
                                                               data = 6;
                                                               break label174;
                                                            }
                                                            break;
                                                         case -991892567:
                                                            if (text.equals("pelvis")) {
                                                               data = 2;
                                                               break label184;
                                                            }
                                                            break;
                                                         case 3198432:
                                                            if (text.equals("head")) {
                                                               boolean flag = false;
                                                               break label162;
                                                            }
                                                            break;
                                                         case 55414997:
                                                            if (text.equals("leftArm")) {
                                                               data = 3;
                                                               break label177;
                                                            }
                                                            break;
                                                         case 55425159:
                                                            if (text.equals("leftLeg")) {
                                                               data = 5;
                                                               break label175;
                                                            }
                                                            break;
                                                         case 110548467:
                                                            if (text.equals("torso")) {
                                                               boolean localFlag = true;
                                                               break label163;
                                                            }
                                                            break;
                                                         case 1360978532:
                                                            if (text.equals("rightForearm")) {
                                                               data = 8;
                                                               break label172;
                                                            }
                                                            break;
                                                         case 1717908223:
                                                            if (text.equals("leftCalf")) {
                                                               data = 11;
                                                               break label169;
                                                            }
                                                            break;
                                                         case 1718011157:
                                                            if (text.equals("leftFoot")) {
                                                               data = 13;
                                                               break label165;
                                                            }
                                                            break;
                                                         case 1718057238:
                                                            if (text.equals("leftHand")) {
                                                               data = 9;
                                                               break label171;
                                                            }
                                                      }

                                                      switch (data) {
                                                         case 0:
                                                            break;
                                                         case 1:
                                                            break label163;
                                                         case 2:
                                                            break label184;
                                                         case 3:
                                                            break label177;
                                                         case 4:
                                                            break label176;
                                                         case 5:
                                                            break label175;
                                                         case 6:
                                                            break label174;
                                                         case 7:
                                                            break label173;
                                                         case 8:
                                                            break label172;
                                                         case 9:
                                                            break label171;
                                                         case 10:
                                                            break label170;
                                                         case 11:
                                                            break label169;
                                                         case 12:
                                                            break label199;
                                                         case 13:
                                                            break label165;
                                                         case 14:
                                                            value = segmentScore(name, false, "foot", "ankle");
                                                            break label178;
                                                         default:
                                                            value = 0;
                                                            break label178;
                                                      }
                                                   }

                                                   value = name.equals("head") ? 5 : (name.contains("head") && !name.contains("attach") ? 3 : 0);
                                                   break label178;
                                                }

                                                if (!name.equals("spine01") && !name.equals("spine1")) {
                                                   value = name.contains("spine") && !name.contains("twist")
                                                      ? 4
                                                      : (
                                                         !name.contains("chest") && !name.equals("body") && !name.equals("torso")
                                                            ? (!name.equals("pelvis") && !name.equals("hips") ? 0 : 2)
                                                            : 3
                                                      );
                                                   break label178;
                                                }

                                                value = 5;
                                                break label178;
                                             }

                                             value = name.equals("pelvis") ? 5 : (name.equals("hips") ? 4 : (name.equals("root") ? 1 : 0));
                                             break label178;
                                          }

                                          value = segmentScore(name, true, "foot", "ankle");
                                          break label178;
                                       }

                                       value = segmentScore(name, false, "calf", "lowerleg", "shin");
                                       break label178;
                                    }

                                    value = segmentScore(name, true, "calf", "lowerleg", "shin");
                                    break label178;
                                 }

                                 value = segmentScore(name, false, "hand", "wrist");
                                 break label178;
                              }

                              value = segmentScore(name, true, "hand", "wrist");
                              break label178;
                           }

                           value = segmentScore(name, false, "lowerarm", "forearm");
                           break label178;
                        }

                        value = segmentScore(name, true, "lowerarm", "forearm");
                        break label178;
                     }

                     value = limbScore(name, false, "leg");
                     break label178;
                  }

                  value = limbScore(name, true, "leg");
                  break label178;
               }

               value = limbScore(name, false, "arm");
               break label178;
            }

            value = limbScore(name, true, "arm");
         }

         int score = value;
         if (score > bestScore) {
            best = node;
            bestScore = score;
         }
      }

      return best;
   }

   public static int segmentScore(String name, boolean left, String... segments) {
      return Retargeter.segmentScore(name, left, segments);
   }

   public static int limbScore(String name, boolean left, String limb) {
      return limb.equals("arm") ? segmentScore(name, left, "upperarm", "arm") : segmentScore(name, left, "thigh", "upperleg", "leg");
   }

   public static String normalize(String name) {
      return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
   }

   public void retargetVanillaPose(PlayerModel vanilla) {
      for (int joint : this.torsoJoints) {
         this.retarget(joint, vanilla.body);
      }

      for (int joint : this.headJoints) {
         this.retarget(joint, vanilla.head);
      }

      this.retarget(this.leftArmJoint, vanilla.leftArm);
      this.retarget(this.rightArmJoint, vanilla.rightArm);
      this.retarget(this.leftLegJoint, vanilla.leftLeg);
      this.retarget(this.rightLegJoint, vanilla.rightLeg);
      float leftKnee = KneeFlexionUtil.kneeFlexion(vanilla.leftLeg.xRot);
      float rightKnee = KneeFlexionUtil.kneeFlexion(vanilla.rightLeg.xRot);
      this.retargeter.rotate(this.leftCalfJoint, leftKnee, 0.0F, 0.0F);
      this.retargeter.rotate(this.rightCalfJoint, rightKnee, 0.0F, 0.0F);
      this.retargeter.rotate(this.leftFootJoint, -leftKnee, 0.0F, 0.0F);
      this.retargeter.rotate(this.rightFootJoint, -rightKnee, 0.0F, 0.0F);
      float crouchOffset = vanilla.body.y - vanilla.body.getInitialPose().y();
      if (crouchOffset != 0.0F) {
         for (int joint : this.pelvisJoints) {
            this.retargeter.translate(joint, new Vector3f(0.0F, -crouchOffset * this.sourceHeight / 32.0F, 0.0F));
         }
      }
   }

   public void retarget(int joint, ModelPart part) {
      this.retargeter.rotate(joint, part.xRot, part.yRot, part.zRot);
   }

   public boolean applyHeadAttachment(PoseStack stack) {
      int head = this.headJoint;
      if (head < 0) {
         return false;
      }

      stack.mulPose(Retargeter.modelToMinecraft(1.0F));
      stack.mulPose(this.retargeter.attachment(head));
      stack.mulPose(Retargeter.modelAxes());
      return true;
   }

   public boolean applyHandAttachment(HumanoidArm side, PoseStack stack) {
      int node = this.findJoint(side == HumanoidArm.RIGHT ? "rightHand" : "leftHand");
      if (node < 0) {
         return false;
      }

      float scale = 1.0F;
      stack.mulPose(Retargeter.modelToMinecraft(scale));
      stack.mulPose(this.retargeter.attachment(node));
      stack.mulPose(Retargeter.modelAxes());
      stack.scale(1.0F / scale, 1.0F / scale, 1.0F / scale);
      stack.translate(0.0F, -0.625F, 0.0F);
      return true;
   }

   public boolean applyCapeAttachment(PoseStack stack) {
      int attachment = this.findCapeAttachment();
      if (attachment < 0) {
         return false;
      }

      stack.mulPose(Retargeter.modelToMinecraft(1.0F));
      stack.mulPose(this.retargeter.attachment(attachment));
      stack.mulPose(Retargeter.modelAxes());
      return true;
   }

   public float measureHeight() {
      float min = Float.POSITIVE_INFINITY;
      float max = Float.NEGATIVE_INFINITY;

      for (Skin skin : this.rig.skins) {
         for (int node : skin.nodes()) {
            float y = this.pose.position(node).y;
            min = Math.min(min, y);
            max = Math.max(max, y);
         }
      }

      float height = max - min;
      return Float.isFinite(height) && height > 1.0E-5F ? height : 2.0F;
   }

   public int findCapeAttachment() {
      for (int node = 0; node < this.rig.nodes.size(); node++) {
         String name = normalize(this.rig.nodes.get(node).name());
         if (name.equals("attachcape") || name.equals("attachcloak") || name.equals("capeattachment") || name.equals("cloakattachment")) {
            return node;
         }
      }

      return -1;
   }

   public boolean renderFirstPersonArm(PlayerModel vanilla, HumanoidArm side, PoseStack stack, SubmitNodeCollector collector, int light) {
      int upperArm = this.armJoint(side);
      if (upperArm < 0) {
         return false;
      }

      ModelPart arm = side == HumanoidArm.RIGHT ? vanilla.rightArm : vanilla.leftArm;
      PartPose originalPose = arm.storePose();

      try {
         return this.renderFirstPersonArmGeometry(side, stack, collector, light, arm, upperArm);
      } finally {
         arm.loadPose(originalPose);
      }
   }

   public boolean renderFirstPersonArmGeometry(HumanoidArm side, PoseStack stack, SubmitNodeCollector collector, int light, ModelPart arm, int upperArm) {
      arm.resetPose();
      arm.zRot = side == HumanoidArm.RIGHT ? 0.1F : -0.1F;
      arm.visible = true;
      List<ArmGeometry> geometry = new ArrayList<>();
      Matrix4f toArm = Retargeter.modelAxes().mul(this.retargeter.attachment(upperArm).invert());
      Matrix3f normalTransform = new Matrix3f(toArm).invert().transpose();

      for (Primitive primitive : this.rig.primitives) {
         if (primitive.skin() >= 0) {
            Skin skin = this.rig.skins.get(primitive.skin());
            int[] indices = this.armIndices(primitive, skin, upperArm);
            if (indices.length != 0) {
               float[] posed = this.pose
                  .skin(
                     skin.nodes(),
                     skin.inverseBind(),
                     primitive.positions(),
                     primitive.normals(),
                     primitive.joints(),
                     primitive.weights(),
                     primitive.influences()
                  );

               for (int vertex = 0; vertex < primitive.positions().length / 3; vertex++) {
                  int p = vertex * 6;
                  Vector3f position = toArm.transformPosition(posed[p], posed[p + 1], posed[p + 2], new Vector3f());
                  Vector3f normal = normalTransform.transform(posed[p + 3], posed[p + 4], posed[p + 5], new Vector3f()).normalize();
                  posed[p] = position.x;
                  posed[p + 1] = position.y;
                  posed[p + 2] = position.z;
                  posed[p + 3] = normal.x;
                  posed[p + 4] = normal.y;
                  posed[p + 5] = normal.z;
               }

               geometry.add(new ArmGeometry(primitive, posed, indices));
            }
         }
      }

      if (geometry.isEmpty()) {
         return false;
      }

      stack.pushPose();

      try {
         arm.translateAndRotate(stack);
         float scale = 1.0F;
         stack.scale(scale, scale, scale);

         for (ArmGeometry armGeometry : geometry) {
            Primitive primitive = armGeometry.primitive();
            MaterialList material = primitive.material() < 0
               ? new MaterialList(-1, new float[]{1.0F, 1.0F, 1.0F, 1.0F}, "OPAQUE")
               : this.rig.materials.get(primitive.material());
            Identifier texture = this.texture(material.image());
            RenderType layer = material.alphaMode().equals("BLEND") ? RenderTypes.entityTranslucent(texture) : RenderTypes.entityCutout(texture, false);
            int tint = multiplyColor(-1, material.baseColor());
            collector.submitCustomGeometry(
               stack,
               layer,
               (matrix, consumer) -> emit(primitive, armGeometry.vertices(), armGeometry.indices(), matrix, consumer, light, OverlayTexture.NO_OVERLAY, tint)
            );
         }
      } finally {
         stack.popPose();
      }

      return true;
   }

   public int armJoint(HumanoidArm side) {
      return side == HumanoidArm.RIGHT ? this.rightArmJoint : this.leftArmJoint;
   }

   public int[] armIndices(Primitive primitive, Skin skin, int upperArm) {
      int[] source = primitive.indices();
      int[] result = new int[source.length];
      int count = 0;

      for (int triangle = 0; triangle < source.length; triangle += 3) {
         float total = this.armWeight(primitive, skin, upperArm, source[triangle])
            + this.armWeight(primitive, skin, upperArm, source[triangle + 1])
            + this.armWeight(primitive, skin, upperArm, source[triangle + 2]);
         if (total >= 1.5F) {
            for (int corner = 0; corner < 3; corner++) {
               result[count++] = source[triangle + corner];
            }
         }
      }

      return Arrays.copyOf(result, count);
   }

   public float armWeight(Primitive primitive, Skin skin, int upperArm, int vertex) {
      float total = 0.0F;
      int base = vertex * primitive.influences();

      for (int i = 0; i < primitive.influences(); i++) {
         int joint = primitive.joints()[base + i];
         int node = skin.nodes()[joint];
         if (this.descendsFrom(node, upperArm)) {
            total += primitive.weights()[base + i];
         }
      }

      return total;
   }

   public boolean descendsFrom(int node, int ancestor) {
      int current = node;

      while (current >= 0) {
         if (current == ancestor) {
            return true;
         }

         current = this.rig.nodes.get(current).parent();
      }

      return false;
   }

   public void submit(PoseStack stack, SubmitNodeCollector collector, int light, int overlay, int color, int outlineColor, int pass) {
      stack.pushPose();

      try {
         stack.mulPose(Retargeter.modelToMinecraft(1.0F));

         for (Primitive primitive : this.rig.primitives) {
            float[] vertices = this.skin(primitive);
            MaterialList material = primitive.material() < 0
               ? new MaterialList(-1, new float[]{1.0F, 1.0F, 1.0F, 1.0F}, "OPAQUE")
               : this.rig.materials.get(primitive.material());
            Identifier texture = this.texture(material.image());
            RenderType layer = pass == 1
               ? ModelRenderTargets.surfaceType(texture)
               : (
                  pass == 2
                     ? ModelRenderTargets.modelType(texture)
                     : (material.alphaMode().equals("BLEND") ? RenderTypes.entityTranslucent(texture) : RenderTypes.entityCutout(texture, false))
               );
            int tinted = multiplyColor(color, material.baseColor());
            collector.submitCustomGeometry(
               stack, layer, (matrix, consumer) -> emit(primitive, vertices, primitive.indices(), matrix, consumer, light, overlay, tinted)
            );
            if (outlineColor != 0) {
               collector.submitCustomGeometry(
                  stack,
                  RenderTypes.outline(texture),
                  (matrix, consumer) -> emit(primitive, vertices, primitive.indices(), matrix, consumer, light, overlay, outlineColor | 0xFF000000)
               );
            }
         }
      } finally {
         stack.popPose();
      }
   }

   public void renderGhost(PoseStack stack, VertexConsumer consumer, int color) {
      stack.pushPose();

      try {
         stack.mulPose(Retargeter.modelToMinecraft(1.0F));

         for (Primitive primitive : this.rig.primitives) {
            float[] vertices = this.skin(primitive);
            emit(primitive, vertices, primitive.indices(), stack.last(), consumer, 15728880, OverlayTexture.NO_OVERLAY, color);
         }
      } finally {
         stack.popPose();
      }
   }

   public float[] skin(Primitive primitive) {
      if (primitive.skin() >= 0) {
         Skin skin = this.rig.skins.get(primitive.skin());
         return this.pose
            .skin(skin.nodes(), skin.inverseBind(), primitive.positions(), primitive.normals(), primitive.joints(), primitive.weights(), primitive.influences());
      }

      Matrix4f transform = this.pose.global(primitive.node());
      Matrix3f normalTransform = new Matrix3f(transform).invert().transpose();
      float[] result = new float[primitive.positions().length * 2];
      Vector3f position = new Vector3f();
      Vector3f normal = new Vector3f();
      Vector3f out = new Vector3f();

      for (int i = 0; i < primitive.positions().length / 3; i++) {
         position.set(primitive.positions()[i * 3], primitive.positions()[i * 3 + 1], primitive.positions()[i * 3 + 2]);
         transform.transformPosition(position, out);
         result[i * 6] = out.x;
         result[i * 6 + 1] = out.y;
         result[i * 6 + 2] = out.z;
         normal.set(primitive.normals()[i * 3], primitive.normals()[i * 3 + 1], primitive.normals()[i * 3 + 2]);
         normalTransform.transform(normal, out).normalize();
         result[i * 6 + 3] = out.x;
         result[i * 6 + 4] = out.y;
         result[i * 6 + 5] = out.z;
      }

      return result;
   }

   public Identifier texture(int image) {
      if (image < 0) {
         return whiteTexture();
      }

      String textureKey = this.key + "_" + image;
      synchronized (TEXTURES) {
         Identifier cached = TEXTURES.get(textureKey);
         if (cached != null) {
            return cached;
         }

         Identifier id = Identifier.fromNamespaceAndPath(
            "templar", "custommodels/" + safePath(this.key) + "_" + Integer.toUnsignedString(this.key.hashCode(), 36) + "/image_" + image
         );

         try (ByteArrayInputStream input = new ByteArrayInputStream(this.rig.images.get(image))) {
            NativeImage decoded = NativeImage.read(input);
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "custom model " + this.key + " image " + image, decoded));
            TEXTURES.put(textureKey, id);
            trimTextures();
            return id;
         } catch (IOException exception) {
            throw new IllegalStateException("Cannot decode GLB texture " + this.key + "#" + image, exception);
         }
      }
   }

   public static Identifier whiteTexture() {
      synchronized (TEXTURES) {
         if (!TEXTURES.containsKey("__white")) {
            NativeImage white = new NativeImage(1, 1, false);
            white.setPixel(0, 0, -1);
            Minecraft.getInstance().getTextureManager().register(WHITE, new DynamicTexture(() -> "custom model fallback white", white));
            TEXTURES.put("__white", WHITE);
         }
      }

      return WHITE;
   }

   public static void trimTextures() {
      TextureManager manager = Minecraft.getInstance().getTextureManager();

      while (TEXTURES.size() > 65) {
         String key = TEXTURES.keySet().iterator().next();
         Identifier id = TEXTURES.remove(key);
         if (!key.equals("__white")) {
            manager.release(id);
         }
      }
   }

   public static void clearTextures() {
      synchronized (TEXTURES) {
         TextureManager manager = Minecraft.getInstance().getTextureManager();
         TEXTURES.values().stream().distinct().forEach(manager::release);
         TEXTURES.clear();
      }
   }

   public static String safePath(String value) {
      return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
   }

   public static int multiplyColor(int color, float[] factor) {
      int a = Math.round((color >>> 24 & 0xFF) * factor[3]);
      int r = Math.round((color >>> 16 & 0xFF) * factor[0]);
      int g = Math.round((color >>> 8 & 0xFF) * factor[1]);
      int b = Math.round((color & 0xFF) * factor[2]);
      return a << 24 | r << 16 | g << 8 | b;
   }

   public static void emit(
      Primitive primitive,
      float[] vertices,
      int[] indices,
      com.mojang.blaze3d.vertex.PoseStack.Pose matrix,
      VertexConsumer consumer,
      int light,
      int overlay,
      int color
   ) {
      for (int triangle = 0; triangle < indices.length; triangle += 3) {
         for (int corner = 0; corner < 4; corner++) {
            int vertex = indices[triangle + Math.min(corner, 2)];
            int p = vertex * 6;
            int uv = vertex * 2;
            consumer.addVertex(matrix, vertices[p], vertices[p + 1], vertices[p + 2])
               .setColor(color)
               .setUv(primitive.uv()[uv], primitive.uv()[uv + 1])
               .setOverlay(overlay)
               .setLight(light)
               .setNormal(matrix, vertices[p + 3], vertices[p + 4], vertices[p + 5]);
         }
      }
   }
}
