package tech.templar.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import tech.templar.cosmetics.geo.GeoBone;
import tech.templar.cosmetics.geo.GeoCube;
import tech.templar.cosmetics.geo.GeoModel;
import tech.templar.cosmetics.geo.GeoModelParser;
import tech.templar.cosmetics.geo.GeoQuad;
import tech.templar.cosmetics.geo.GeoVertex;
import tech.templar.cosmetics.model.CosmeticModel;
import tech.templar.cosmetics.model.ModelPosition;

/** Measures the same transformed vertices as the cosmetic layer, without submitting geometry. */
public final class CosmeticPreviewBounds {
   private static final Map<Integer, AABB> COSMETICS = new HashMap<>();

   private CosmeticPreviewBounds() {
   }

   public static AABB screenBounds(AvatarRenderState state, PlayerModel player) {
      return screenBounds(state, player, false);
   }

   public static AABB screenBounds(AvatarRenderState state, PlayerModel player, boolean headOnly) {
       player.setupAnim(state);
       Bounds result = new Bounds();
       PoseStack standing = standingPose(state);
       // Collision boxes omit the arms and skin layers, and change when the real player crouches.
       if (headOnly) {
          player.head.getExtentsForGui(standing, point -> result.include(point.x(), point.y(), point.z()));
       } else {
          player.root().getExtentsForGui(standing, point -> result.include(point.x(), point.y(), point.z()));
       }
       for (int index : CosmeticCatalog.selectedIndices()) {
           if ("cape".equals(CosmeticCatalog.type(index))) {
              if (headOnly) continue;
             // The stationary cape fits behind the shoulders and ends above the feet.
             includeBox(result, standing.last().pose(), new AABB(-0.32, 0.0, 0.12, 0.32, 1.1, 0.45));
             continue;
          }
          CosmeticModel cosmetic = CosmeticCatalog.modelFor(index);
          if (cosmetic == null) continue;
          if (headOnly && cosmetic.getPosition() != ModelPosition.HEAD && cosmetic.getPosition() != ModelPosition.ABOVE_HEAD) continue;
         AABB accessory = COSMETICS.computeIfAbsent(index, ignored -> localBounds(cosmetic));
          PoseStack poses = standingPose(state);
          CosmeticRenderLayer.attach(poses, player, cosmetic);
          includeBox(result, poses.last().pose(), accessory);
       }
       AABB box = result.box();
       // Use a yaw-invariant horizontal envelope: rotating the avatar changes the
       // screen-space AABB, but not the model's radius around its vertical axis.
       double radius = Math.max(0.01, result.horizontalRadius());
       return new AABB(-radius, box.minY, -radius, radius, box.maxY, radius);
    }

    private static PoseStack standingPose(AvatarRenderState state) {
       PoseStack poses = new PoseStack();
       // GuiEntityRenderer's Z flip followed by the standing AvatarRenderer transform.
       poses.mulPose(Axis.ZP.rotationDegrees(180.0F));
       poses.scale(state.scale, state.scale, state.scale);
       poses.mulPose(Axis.YP.rotationDegrees(180.0F - state.bodyRot));
       poses.scale(-0.9375F, -0.9375F, 0.9375F);
       poses.translate(0.0F, -1.501F, 0.0F);
       return poses;
    }

    private static void includeBox(Bounds result, Matrix4f matrix, AABB box) {
       Vector3f point = new Vector3f();
       for (int corner = 0; corner < 8; corner++) {
          matrix.transformPosition(point.set(
              (float)((corner & 1) == 0 ? box.minX : box.maxX),
              (float)((corner & 2) == 0 ? box.minY : box.maxY),
              (float)((corner & 4) == 0 ? box.minZ : box.maxZ)));
          result.include(point.x, point.y, point.z);
       }
    }

   static AABB localBounds(CosmeticModel cosmetic) {
      GeoModel model = GeoModelParser.parse(cosmetic.getRawModelJson());
      if (model == null) {
         return new AABB(-1.0, -1.0, -1.0, 1.0, 1.0, 1.0);
      }
      CosmeticAnimation animation = new CosmeticAnimation(model, cosmetic.getAnimationJson());
      Bounds bounds = new Bounds();
      PoseStack poses = new PoseStack();
      for (CosmeticAnimation.Sample sample : animation.previewSamples()) {
         animation.apply(sample);
         for (GeoBone bone : model.topLevelBones) {
            measure(bone, poses, bounds);
         }
      }
      return bounds.box().inflate(0.08);
   }

   static AABB modelBounds(GeoModel model, PoseStack poses) {
      Bounds bounds = new Bounds();
      for (GeoBone bone : model.topLevelBones) measure(bone, poses, bounds);
      return bounds.box();
   }

   private static void measure(GeoBone bone, PoseStack poses, Bounds bounds) {
      if (bone.isHidden) return;
      poses.pushPose();
      CosmeticRenderLayer.transformBone(bone, poses);
      Vector3f point = new Vector3f();
      for (GeoCube cube : bone.childCubes) {
         poses.pushPose();
         CosmeticRenderLayer.transformCube(cube, poses);
         for (GeoQuad quad : cube.quads) {
            if (quad == null) continue;
            for (GeoVertex vertex : quad.vertices) {
               poses.last().pose().transformPosition(point.set(vertex.position.x, vertex.position.y, vertex.position.z));
               bounds.include(point.x, point.y, point.z);
            }
         }
         poses.popPose();
      }
      for (GeoBone child : bone.childBones) measure(child, poses, bounds);
      poses.popPose();
   }

   private static final class Bounds {
      private final Vector3f min = new Vector3f(Float.POSITIVE_INFINITY);
      private final Vector3f max = new Vector3f(Float.NEGATIVE_INFINITY);
      private double horizontalRadius;

      void include(float x, float y, float z) {
         min.set(Math.min(min.x, x), Math.min(min.y, y), Math.min(min.z, z));
         max.set(Math.max(max.x, x), Math.max(max.y, y), Math.max(max.z, z));
         horizontalRadius = Math.max(horizontalRadius, Math.hypot(x, z));
      }

      double horizontalRadius() {
         return horizontalRadius;
      }

      AABB box() {
         return Float.isFinite(min.x) ? new AABB(min.x, min.y, min.z, max.x, max.y, max.z)
            : new AABB(-0.5, -0.5, -0.5, 0.5, 0.5, 0.5);
      }
   }
}
