package tech.templar.cosmetics;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import tech.templar.cosmetics.geo.GeoBone;
import tech.templar.cosmetics.geo.GeoModel;
import tech.templar.cosmetics.geo.GeoModelParser;

/** Uses Minecraft's native GUI render targets instead of enlarging the cropped 58x42 item PNGs. */
public final class CosmeticThumbnailRenderer extends PictureInPictureRenderer<CosmeticThumbnailState> {
    private final Map<Integer, Thumbnail> thumbnails = new HashMap<>();

    @Override
    public Class<CosmeticThumbnailState> getRenderStateClass() { return CosmeticThumbnailState.class; }

    @Override
    public void prepare(CosmeticThumbnailState state, GuiRenderState gui, FeatureRenderDispatcher features, int guiScale) {
        // Each item owns its render target; sharing one would make every card show the last item.
        thumbnails.computeIfAbsent(state.index(), Thumbnail::new).prepare(state, gui, features, guiScale);
    }

    @Override
    protected void renderToTexture(CosmeticThumbnailState state, PoseStack poses, SubmitNodeCollector collector) { }

    @Override
    protected String getTextureLabel() { return "templar cosmetics"; }

    @Override
    public void close() {
        thumbnails.values().forEach(Thumbnail::close);
        thumbnails.clear();
        super.close();
    }

    private static final class Thumbnail extends PictureInPictureRenderer<CosmeticThumbnailState> {
        private static final String CAPE_MODEL = """
            {"minecraft:geometry":[{"description":{"texture_width":64,"texture_height":32},
            "bones":[{"name":"cape","cubes":[{"origin":[-5,0,0],"size":[10,16,1],"uv":[0,0]}]}]}]}
            """;
        private final int index;
        private final GeoModel model;
        private final Quaternionf rotation;
        private final AABB bounds;
        private Identifier renderedTexture;

        private Thumbnail(int index) {
            this.index = index;
            boolean cape = "cape".equals(CosmeticCatalog.type(index));
            this.model = GeoModelParser.parse(cape ? CAPE_MODEL : CosmeticCatalog.modelFor(index).getRawModelJson());
            if (this.model == null) throw new IllegalStateException("Invalid thumbnail model: " + index);
            // Face the front of hats/pets and the outer face of back-mounted accessories.
            boolean back = cape || "wings".equals(CosmeticCatalog.type(index)) || "bodywear".equals(CosmeticCatalog.type(index));
            this.rotation = new Quaternionf().rotationX((float)Math.toRadians(18.0))
                .rotateY((float)Math.toRadians(back ? 155.0 : -25.0));
            PoseStack measurement = new PoseStack();
            measurement.mulPose(this.rotation);
            this.bounds = CosmeticPreviewBounds.modelBounds(this.model, measurement);
        }

        @Override
        public Class<CosmeticThumbnailState> getRenderStateClass() { return CosmeticThumbnailState.class; }

        @Override
        protected boolean textureIsReadyToBlit(CosmeticThumbnailState state) {
            return CosmeticCatalog.texture(this.index).equals(this.renderedTexture);
        }

        @Override
        protected float getTranslateY(int height, int guiScale) { return height * 0.5F; }

        @Override
        protected String getTextureLabel() { return "templar cosmetic " + this.index; }

        @Override
        protected void renderToTexture(CosmeticThumbnailState state, PoseStack poses, SubmitNodeCollector collector) {
            Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
            float fit = (float)(0.90 * Math.min((state.x1() - state.x0()) / Math.max(0.01, this.bounds.getXsize()),
                (state.y1() - state.y0()) / Math.max(0.01, this.bounds.getYsize())));
            poses.scale(fit, -fit, fit);
            poses.translate(-(this.bounds.minX + this.bounds.maxX) * 0.5,
                -(this.bounds.minY + this.bounds.maxY) * 0.5, -(this.bounds.minZ + this.bounds.maxZ) * 0.5);
            poses.mulPose(this.rotation);
            this.renderedTexture = CosmeticCatalog.texture(this.index);
            collector.submitCustomGeometry(poses, RenderTypes.entityCutout(this.renderedTexture), (pose, vertices) -> {
                PoseStack local = new PoseStack();
                local.last().set(pose);
                for (GeoBone bone : this.model.topLevelBones) CosmeticRenderLayer.renderBone(bone, local, vertices, 15728880);
            });
        }
    }
}
