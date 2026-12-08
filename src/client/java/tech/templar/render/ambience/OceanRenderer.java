package tech.templar.render.ambience;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import tech.templar.features.module.visuals.Ambience;
import tech.templar.render.OnRenderUtil;
import tech.templar.util.render.UiFramebuffer;

/** Reconstructs visible surfaces from reverse depth. Does not touch world data or the HUD. */
public final class OceanRenderer {
    private static final int UNIFORM_BYTES = 112; // mat4 + three vec4s
    private static final Matrix4f INVERSE_VIEW_PROJECTION = new Matrix4f();
    private static GpuBuffer uniforms;
    private static GpuTexture scene;
    private static GpuTextureView sceneView;

    private OceanRenderer() {
    }

    public static void render() {
        Minecraft mc = Minecraft.getInstance();
        if (Ambience.weather() != Ambience.Weather.OCEAN || mc.level == null
            || OnRenderUtil.projectionMatrix == null || OnRenderUtil.modelViewMatrix == null) {
            return;
        }
        var camera = mc.gameRenderer.mainCamera();
        FogType medium = camera.getFluidInCamera();
        if (medium == FogType.LAVA || medium == FogType.POWDER_SNOW
            || (camera.entity() instanceof LivingEntity entity
                && (entity.hasEffect(MobEffects.BLINDNESS) || entity.hasEffect(MobEffects.DARKNESS)))) {
            return;
        }
        RenderTarget target = mc.gameRenderer.mainRenderTarget();
        if (target == null || target.getColorTextureView() == null || target.width <= 0 || target.height <= 0) {
            return;
        }
        GpuTextureView depth = UiFramebuffer.view();
        if (depth == null) return;
        ensureResources(target);
        INVERSE_VIEW_PROJECTION.set(OnRenderUtil.projectionMatrix).mul(OnRenderUtil.modelViewMatrix).invert();
        Vec3 position = camera.position();
        float exposure = mc.level.getBrightness(LightLayer.SKY, BlockPos.containing(position)) / 15.0F;
        float wrapX = (float) (position.x - Math.floor(position.x / 1024.0) * 1024.0);
        float wrapZ = (float) (position.z - Math.floor(position.z / 1024.0) * 1024.0);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer data = Std140Builder.onStack(stack, UNIFORM_BYTES)
                .putMat4f(INVERSE_VIEW_PROJECTION)
                .putVec4(wrapX, Ambience.oceanDepth(), wrapZ, Ambience.oceanTime() * Ambience.waveSpeed())
                .putVec4(1.0F / target.width, 1.0F / target.height, Ambience.oceanVisibility(), exposure * exposure)
                .putVec4(Ambience.causticStrength(), (float) position.y, 0.0F, 0.0F)
                .get();
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(uniforms.slice(), data);
        }
        // Never sample an attachment being written. Scene color and terrain depth have separate copies.
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(
            target.getColorTexture(), scene, 0, 0, 0, 0, 0, target.width, target.height);
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
            () -> "templar/ambience_ocean", target.getColorTextureView(), Optional.empty())) {
            pass.setPipeline(Pipeline.VALUE);
            pass.setUniform("OceanOverlay", uniforms);
            pass.bindTexture("SceneSampler", sceneView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.bindTexture("DepthSampler", depth, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.draw(3, 1, 0, 0);
        }
    }

    private static void ensureResources(RenderTarget target) {
        if (uniforms == null || uniforms.isClosed()) {
            uniforms = RenderSystem.getDevice().createBuffer(() -> "Templar ocean uniforms",
                GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, UNIFORM_BYTES);
        }
        if (scene == null || scene.isClosed() || scene.getWidth(0) != target.width || scene.getHeight(0) != target.height
            || scene.getFormat() != target.getColorTexture().getFormat()) {
            closeScene();
            scene = RenderSystem.getDevice().createTexture(() -> "Templar ocean scene", 5,
                target.getColorTexture().getFormat(), target.width, target.height, 1, 1);
            sceneView = RenderSystem.getDevice().createTextureView(scene);
        }
    }

    private static void closeScene() {
        if (sceneView != null) {
            sceneView.close();
            sceneView = null;
        }
        if (scene != null) {
            scene.close();
            scene = null;
        }
    }

    public static void close() {
        closeScene();
        if (uniforms != null) {
            uniforms.close();
            uniforms = null;
        }
    }

    private static final class Pipeline {
        private static final Identifier SHADER = Identifier.fromNamespaceAndPath("templar", "core/ambience_ocean_overlay");
        private static final RenderPipeline VALUE = RenderPipelines.register(RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/ambience_ocean_overlay"))
            .withVertexShader(SHADER)
            .withFragmentShader(SHADER)
            .withBindGroupLayout(BindGroupLayout.builder().withSampler("SceneSampler").withSampler("DepthSampler")
                .withUniform("OceanOverlay", UniformType.UNIFORM_BUFFER).build())
            .withColorTargetState(ColorTargetState.DEFAULT)
            .withDepthStencilState(Optional.empty())
            .withCull(false)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .build());
    }
}
