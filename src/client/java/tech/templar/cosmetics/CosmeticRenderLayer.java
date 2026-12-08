package tech.templar.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Vector3f;
import tech.templar.cosmetics.geo.GeoBone;
import tech.templar.cosmetics.geo.GeoCube;
import tech.templar.cosmetics.geo.GeoModel;
import tech.templar.cosmetics.geo.GeoModelParser;
import tech.templar.cosmetics.geo.GeoQuad;
import tech.templar.cosmetics.geo.GeoVertex;
import tech.templar.cosmetics.model.CosmeticModel;

import java.util.HashMap;
import java.util.Map;

/** Local player feature layer. Attachment matrices and animation time are captured before deferred submission. */
public final class CosmeticRenderLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private final Map<Integer, Baked> cache = new HashMap<>();

    public CosmeticRenderLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) { super(parent); }

    @Override
    public void submit(PoseStack poses, SubmitNodeCollector collector, int light, AvatarRenderState state, float yaw, float pitch) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || state.id != client.player.getId() || state.isSpectator || state.isInvisible) return;
        var player = client.player;
        CosmeticAnimation.Context context = new CosmeticAnimation.Context(state.walkAnimationSpeed > 0.01F,
            state.isCrouching, state.isFallFlying, state.isVisuallySwimming || state.swimAmount > 0.1F,
            state.isInWater, player.isUnderWater(), player.getAbilities().flying, false);
        for (int index : CosmeticCatalog.selectedIndices()) {
            CosmeticModel cosmetic = CosmeticCatalog.modelFor(index);
            if (cosmetic == null) continue;
            Baked baked = cache.computeIfAbsent(index, key -> bake(cosmetic));
            if (baked == null) continue;
            CosmeticAnimation.Sample sample = baked.animation.sample(context);
            poses.pushPose();
            attach(poses, getParentModel(), cosmetic);
            collector.submitCustomGeometry(poses, RenderTypes.entityCutout(CosmeticCatalog.texture(index)), (pose, vertices) -> {
                PoseStack local = new PoseStack();
                local.last().set(pose);
                baked.animation.apply(sample);
                if (!baked.animation.hasAnimations()) {
                    float time = System.nanoTime() / 1.0E9F + index * 0.37F;
                    local.translate(0.0F, (float)Math.sin(time * 1.6F) * 0.004F, 0.0F);
                    local.mulPose(Axis.YP.rotation((float)Math.sin(time * 0.9F) * 0.018F));
                }
                for (GeoBone bone : baked.model.topLevelBones) renderBone(bone, local, vertices, light);
            });
            poses.popPose();
        }
    }

    private static Baked bake(CosmeticModel cosmetic) {
        GeoModel model = GeoModelParser.parse(cosmetic.getRawModelJson());
        if (model == null) throw new IllegalStateException("Invalid cosmetic geometry: " + cosmetic.getName());
        return new Baked(model, new CosmeticAnimation(model, cosmetic.getAnimationJson()));
    }

    static void attach(PoseStack poses, PlayerModel player, CosmeticModel cosmetic) {
        ModelPart part = switch (cosmetic.getPosition()) {
            case HEAD -> player.head;
            case BODY -> player.body;
            case RIGHT_ARM -> player.rightArm;
            case LEFT_ARM -> player.leftArm;
            case RIGHT_LEG -> player.rightLeg;
            case LEFT_LEG -> player.leftLeg;
            default -> null;
        };
        float yOffset = switch (cosmetic.getPosition()) {
            case HEAD -> -0.035F;
            case ABOVE_HEAD -> 0.75F;
            case BODY -> -0.3F;
            case RIGHT_ARM, LEFT_ARM -> -0.25F;
            case RIGHT_LEG, LEFT_LEG -> -0.35F;
            default -> 0;
        };
        if (part != null) part.translateAndRotate(poses);
        poses.mulPose(Axis.ZP.rotationDegrees(180));
        poses.translate(cosmetic.getX(), cosmetic.getY() + yOffset, cosmetic.getZ());
        poses.mulPose(Axis.YP.rotationDegrees(cosmetic.getYaw()));
        poses.mulPose(Axis.XP.rotationDegrees(cosmetic.getPitch()));
        poses.mulPose(Axis.ZP.rotationDegrees(cosmetic.getRoll()));
        poses.scale(cosmetic.getScale(), cosmetic.getScale(), cosmetic.getScale());
    }

    static void renderBone(GeoBone bone, PoseStack poses, VertexConsumer vertices, int light) {
        if (bone.isHidden) return;
        poses.pushPose();
        transformBone(bone, poses);
        for (GeoCube cube : bone.childCubes) renderCube(cube, poses, vertices, light);
        for (GeoBone child : bone.childBones) renderBone(child, poses, vertices, light);
        poses.popPose();
    }

    static void transformBone(GeoBone bone, PoseStack poses) {
        poses.translate(-bone.getPositionX() / 16F, bone.getPositionY() / 16F, bone.getPositionZ() / 16F);
        poses.translate(bone.getPivotX() / 16F, bone.getPivotY() / 16F, bone.getPivotZ() / 16F);
        rotate(poses, bone.getRotationX(), bone.getRotationY(), bone.getRotationZ());
        poses.scale(bone.getScaleX(), bone.getScaleY(), bone.getScaleZ());
        poses.translate(-bone.getPivotX() / 16F, -bone.getPivotY() / 16F, -bone.getPivotZ() / 16F);
    }

    private static void renderCube(GeoCube cube, PoseStack poses, VertexConsumer vertices, int light) {
        poses.pushPose();
        transformCube(cube, poses);
        PoseStack.Pose pose = poses.last();
        Vector3f normal = new Vector3f();
        for (GeoQuad quad : cube.quads) {
            if (quad == null) continue;
            pose.transformNormal(quad.normal.x, quad.normal.y, quad.normal.z, normal);
            if ((cube.size.y == 0 || cube.size.z == 0) && normal.x < 0) normal.x = -normal.x;
            if ((cube.size.x == 0 || cube.size.z == 0) && normal.y < 0) normal.y = -normal.y;
            if ((cube.size.x == 0 || cube.size.y == 0) && normal.z < 0) normal.z = -normal.z;
            for (GeoVertex vertex : quad.vertices) {
                vertices.addVertex(pose.pose(), vertex.position.x, vertex.position.y, vertex.position.z)
                    .setColor(255, 255, 255, 255).setUv(vertex.textureU, vertex.textureV)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(normal.x, normal.y, normal.z);
            }
        }
        poses.popPose();
    }

    static void transformCube(GeoCube cube, PoseStack poses) {
        poses.translate(cube.pivot.x / 16F, cube.pivot.y / 16F, cube.pivot.z / 16F);
        rotate(poses, cube.rotation.x, cube.rotation.y, cube.rotation.z);
        poses.translate(-cube.pivot.x / 16F, -cube.pivot.y / 16F, -cube.pivot.z / 16F);
    }

    private static void rotate(PoseStack poses, float x, float y, float z) {
        if (z != 0) poses.mulPose(Axis.ZP.rotation(z));
        if (y != 0) poses.mulPose(Axis.YP.rotation(y));
        if (x != 0) poses.mulPose(Axis.XP.rotation(x));
    }

    private record Baked(GeoModel model, CosmeticAnimation animation) { }
}
