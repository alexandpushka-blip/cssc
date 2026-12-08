package tech.templar.render.ambience;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.framegraph.FramePass;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.resource.ResourceHandle;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FogType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.lwjgl.system.MemoryStack;
import tech.templar.features.module.visuals.Ambience;
import tech.templar.features.module.visuals.Ambience.Weather;

/** Client render state only. Never changes the level's weather, time, blocks, or light engine. */
public final class AmbienceAtmosphere {
    private static final long START_NANOS = System.nanoTime();
    private static final int SKY_UNIFORM_BYTES = 128; // mat4 + four vec4s, std140
    private static final Profile AUTUMN = new Profile(0xFFD8AD88, 0x647FAD, 0xFFF1CE, 0x25201C, 0.94F, 64.0F, 384.0F);
    private static final Profile SNOW = new Profile(0xFF7C8B9D, 0x3F5069, 0xC7DBED, 0x1A212D, 0.75F, 20.0F, 160.0F);
    private static final Profile OCEAN = new Profile(0xFF126F8D, 0x367F95, 0x8CD6E8, 0x29677A, 0.78F, 12.0F, 96.0F);
    private static final Vector3fc AUTUMN_SUN = new Vector3f(-0.64F, 0.24F, -0.73F).normalize();
    private static final Vector3fc SNOW_SUN = new Vector3f(-0.42F, 0.44F, -0.79F).normalize();
    private static final Vector3fc OCEAN_SUN = new Vector3f(-0.32F, 0.86F, -0.39F).normalize();
    private static GpuBuffer skyUniforms;

    private AmbienceAtmosphere() {
    }

    public static boolean active() {
        return Ambience.weather() != null || Ambience.customSkyActive();
    }

    /** Seasonal effects replace vanilla clouds and precipitation; a sky-only style does not. */
    public static boolean weatherEffectsActive() {
        return Ambience.weather() != null;
    }

    /** Replaces the vanilla sky pass, retaining the native clear -> sky -> terrain/transparency ordering. */
    public static void addSkyPass(FrameGraphBuilder graph, LevelTargetBundle targets, CameraRenderState camera) {
        Weather weather = Ambience.weather();
        int skyStyle = Ambience.skyStyle();
        if ((weather == null && !Ambience.customSkyActive()) || !camera.initialized || camera.entityRenderState.doesMobEffectBlockSky
            || (camera.fogType != FogType.NONE && camera.fogType != FogType.ATMOSPHERIC
                && !(weather == Weather.OCEAN && camera.fogType == FogType.WATER))) {
            return;
        }
        FramePass pass = graph.addPass("templar_ambience_sky");
        ResourceHandle<RenderTarget> target = pass.readsAndWrites(targets.main);
        targets.main = target;
        // Capture extracted render state and the mode for this frame, not a later module/world state.
        Matrix4f inverseViewProjection = new Matrix4f(camera.projectionMatrix)
            .mul(new Matrix4f(camera.viewRotationMatrix).setTranslation(0.0F, 0.0F, 0.0F)).invert();
        float fogR = camera.fogData.color.x;
        float fogG = camera.fogData.color.y;
        float fogB = camera.fogData.color.z;
        float cameraX = (float) (camera.pos.x - Math.floor(camera.pos.x / 1024.0) * 1024.0);
        float cameraZ = (float) (camera.pos.z - Math.floor(camera.pos.z / 1024.0) * 1024.0);
        pass.executes(() -> renderSky(target.get(), inverseViewProjection, weather, skyStyle, fogR, fogG, fogB, cameraX, cameraZ));
    }

    private static void renderSky(RenderTarget target, Matrix4f inverseViewProjection, Weather weather, int skyStyle,
                                  float fogR, float fogG, float fogB, float cameraX, float cameraZ) {
        if (target.getColorTextureView() == null || target.getDepthTextureView() == null) {
            return;
        }
        if (skyUniforms == null || skyUniforms.isClosed()) {
            skyUniforms = RenderSystem.getDevice().createBuffer(() -> "Templar ambience sky uniforms",
                GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, SKY_UNIFORM_BYTES);
        }
        Profile profile = weather == null ? AUTUMN : profile(weather);
        Vector3fc sun = weather == null ? AUTUMN_SUN : switch (weather) {
            case AUTUMN -> AUTUMN_SUN;
            case SNOW -> SNOW_SUN;
            case OCEAN -> OCEAN_SUN;
        };
        float mode = weather == null ? 0.0F : switch (weather) {
            case AUTUMN -> 0.0F;
            case SNOW -> 1.0F;
            case OCEAN -> 5.0F;
        };
        if (weather != Weather.OCEAN && skyStyle != 0) mode = skyStyle + 1;
        float seconds = weather == Weather.OCEAN ? Ambience.oceanTime() : (float) ((System.nanoTime() - START_NANOS) * 1.0E-9);
        float speed = weather == Weather.OCEAN ? Ambience.waveSpeed() : Ambience.skySpeed();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer data = Std140Builder.onStack(stack, SKY_UNIFORM_BYTES)
                .putMat4f(inverseViewProjection)
                .putVec4(fogR, fogG, fogB, 1.0F)
                .putVec4(channel(profile.zenith, 16), channel(profile.zenith, 8), channel(profile.zenith, 0), Ambience.oceanDepth())
                .putVec4(sun.x(), sun.y(), sun.z(), mode)
                .putVec4(cameraX, speed, cameraZ, seconds)
                .get();
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(skyUniforms.slice(), data);
        }
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
            () -> "templar/ambience_sky", target.getColorTextureView(), Optional.empty(),
            target.getDepthTextureView(), OptionalDouble.empty())) {
            pass.setPipeline(SkyPipeline.PIPELINE);
            pass.setUniform("Atmosphere", skyUniforms);
            pass.draw(3, 1, 0, 0);
        }
    }

    /** Called only by AtmosphericFogEnvironment; fluid and mob-effect fog use different environments. */
    public static int fogColor() {
        Weather weather = Ambience.weather();
        if (weather == null) {
            return switch (Ambience.skyStyle()) {
                case 1 -> 0xFFD89E9E;
                case 2 -> 0xFF192D40;
                case 3 -> 0xFF211F3C;
                default -> 0;
            };
        }
        if (weather == Weather.OCEAN) return OCEAN.horizon;
        return switch (Ambience.skyStyle()) {
            case 1 -> 0xFFD89E9E;
            case 2 -> 0xFF192D40;
            case 3 -> 0xFF211F3C;
            default -> profile(weather).horizon;
        };
    }

    public static void applyFog(FogData fog, float renderDistance) {
        Weather weather = Ambience.weather();
        if (weather == null) {
            return;
        }
        Profile profile = profile(weather);
        float fogEnd = weather == Weather.OCEAN ? Ambience.oceanVisibility() * 1.5F
            : weather == Weather.SNOW ? renderDistance : profile.fogEnd;
        float end = Math.max(8.0F, Math.min(fogEnd, renderDistance * 0.94F));
        fog.environmentalStart = weather == Weather.OCEAN ? end * 0.45F
            : weather == Weather.SNOW ? end * 0.72F : Math.min(profile.fogStart, end * 0.35F);
        fog.environmentalEnd = end;
        fog.skyEnd = end;
        fog.cloudEnd = end;
        // FogRenderer supplies renderDistanceStart/End afterwards. Do not weaken the view-distance cap.
    }

    /** Changes only the sky/ambient inputs; block light, gamma, night vision and darkness remain vanilla. */
    public static void applyLightmap(LightmapRenderState state) {
        Weather weather = Ambience.weather();
        if (weather == null || !state.needsUpdate) {
            return;
        }
        Profile profile = profile(weather);
        state.skyFactor = profile.skyFactor;
        state.skyLightColor = rgb(profile.skyLight);
        state.ambientColor = rgb(profile.ambient);
    }

    /** Release the small device buffer on renderer shutdown; the next render lazily recreates it. */
    public static void close() {
        if (skyUniforms != null) {
            skyUniforms.close();
            skyUniforms = null;
        }
        OceanRenderer.close();
    }

    /**
     * Register wrappers once, even while disabled, since chunk builders and Sodium cache providers.
     * A second native register also tells Sodium not to substitute its biome-only optimized providers.
     */
    public static void installTintSources(BlockColors colors) {
        for (Block block : BuiltInRegistries.BLOCK) {
            BlockState state = block.defaultBlockState();
            // Client block colors initialize before a server has supplied/bound block tags.
            if (!(block instanceof LeavesBlock) && !isGrass(block)) {
                continue;
            }
            List<BlockTintSource> sources = colors.getTintSources(state);
            if (sources.isEmpty()) {
                if (block instanceof LeavesBlock) {
                    // Cherry/pale oak already have tintindex=0; our azalea models add the same layer.
                    // Neutral white preserves their original colored textures whenever autumn is off.
                    colors.register(List.of(new SeasonalTint(ignored -> -1)), block);
                }
                continue;
            }
            List<BlockTintSource> wrapped = sources.stream()
                .map(source -> source instanceof SeasonalTint ? source : new SeasonalTint(source))
                .toList();
            colors.register(wrapped, block);
        }
    }

    private static boolean isGrass(Block block) {
        return block == Blocks.GRASS_BLOCK || block == Blocks.SHORT_GRASS || block == Blocks.TALL_GRASS
            || block == Blocks.FERN || block == Blocks.LARGE_FERN || block == Blocks.POTTED_FERN
            || block == Blocks.BUSH;
    }

    /** Returns ARGB, including alpha: 26.2 BlockTintSource is no longer a legacy RGB provider. */
    public static int seasonalTint(BlockState state, BlockPos pos, int original) {
        Weather weather = Ambience.weather();
        if (weather == Weather.AUTUMN && state.getBlock() instanceof LeavesBlock) {
            // Two smooth, world-anchored noise bands give coherent tree-sized patches, not per-block confetti.
            double palette = patchNoise(pos.getX() * 0.085, pos.getZ() * 0.085, 0x632BE59BD9B4E019L);
            int color;
            if (palette < 0.34) {
                color = mixRgb(0xA82E20, 0xD34A24, (float) (palette / 0.34));
            } else if (palette < 0.77) {
                color = mixRgb(0xD34A24, 0xED822B, (float) ((palette - 0.34) / 0.43));
            } else {
                color = mixRgb(0xED822B, 0xE5BE42, (float) ((palette - 0.77) / 0.23));
            }
            float variation = (float) (0.92 + patchNoise(pos.getX() * 0.29, pos.getZ() * 0.29, 0x9E3779B97F4A7C15L) * 0.08);
            return 0xFF000000 | scaleRgb(color, variation);
        }
        if (weather == Weather.SNOW && state.getBlock() != Blocks.GRASS_BLOCK && isGrass(state.getBlock())) {
            // Frost vegetation, not the ground beneath the separate snow overlay: footprint holes expose native ground.
            float variation = (float) patchNoise(pos.getX() * 0.11, pos.getZ() * 0.11, 0xD1B54A32D192ED03L);
            return 0xFF000000 | mixRgb(0xCDDCE0, 0xF3F7F5, variation);
        }
        return original;
    }

    private static double patchNoise(double x, double z, long seed) {
        long ix = (long) Math.floor(x);
        long iz = (long) Math.floor(z);
        double fx = x - ix;
        double fz = z - iz;
        fx = fx * fx * (3.0 - 2.0 * fx);
        fz = fz * fz * (3.0 - 2.0 * fz);
        double a = hash(ix, iz, seed) * (1.0 - fx) + hash(ix + 1, iz, seed) * fx;
        double b = hash(ix, iz + 1, seed) * (1.0 - fx) + hash(ix + 1, iz + 1, seed) * fx;
        return a * (1.0 - fz) + b * fz;
    }

    private static double hash(long x, long z, long seed) {
        long value = x * 0x632BE59BD9B4E019L ^ z * 0x9E3779B97F4A7C15L ^ seed;
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return ((value ^ (value >>> 31)) >>> 11) * 0x1.0p-53;
    }

    private static int mixRgb(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 255) * (1.0F - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1.0F - t) + ((b >> 8) & 255) * t);
        int blue = Math.round((a & 255) * (1.0F - t) + (b & 255) * t);
        return r << 16 | g << 8 | blue;
    }

    private static int scaleRgb(int color, float scale) {
        return Math.round(((color >> 16) & 255) * scale) << 16
            | Math.round(((color >> 8) & 255) * scale) << 8 | Math.round((color & 255) * scale);
    }

    private static float channel(int color, int shift) {
        return ((color >> shift) & 255) / 255.0F;
    }

    private static Vector3fc rgb(int color) {
        return new Vector3f(channel(color, 16), channel(color, 8), channel(color, 0));
    }

    private static Profile profile(Weather weather) {
        return switch (weather) {
            case AUTUMN -> AUTUMN;
            case SNOW -> SNOW;
            case OCEAN -> OCEAN;
        };
    }

    private record Profile(int horizon, int zenith, int skyLight, int ambient, float skyFactor,
                           float fogStart, float fogEnd) {
    }

    private record SeasonalTint(BlockTintSource delegate) implements BlockTintSource {
        @Override
        public int color(BlockState state) {
            // Inventory/model defaults are not world foliage. Keep their original appearance.
            return delegate.color(state);
        }

        @Override
        public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
            int original = delegate.colorInWorld(state, level, pos);
            return shelteredGrass(state, level, pos) ? original : seasonalTint(state, pos, original);
        }

        @Override
        public int colorAsTerrainParticle(BlockState state, BlockAndTintGetter level, BlockPos pos) {
            int original = delegate.colorAsTerrainParticle(state, level, pos);
            return shelteredGrass(state, level, pos) ? original : seasonalTint(state, pos, original);
        }

        private static boolean shelteredGrass(BlockState state, BlockAndTintGetter level, BlockPos pos) {
            // Read the supplied vanilla/Sodium render snapshot, never the live world's chunk APIs.
            return Ambience.weather() == Weather.SNOW && state.getBlock() != Blocks.GRASS_BLOCK && isGrass(state.getBlock())
                && level.getBrightness(LightLayer.SKY, pos.above()) < 9;
        }

        @Override
        public Set<Property<?>> relevantProperties() {
            return delegate.relevantProperties();
        }
    }

    private static final class SkyPipeline {
        private static final Identifier SHADER = Identifier.fromNamespaceAndPath("templar", "core/ambience_atmosphere");
        private static final RenderPipeline PIPELINE = RenderPipelines.register(
            RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/ambience_atmosphere"))
                .withVertexShader(SHADER)
                .withFragmentShader(SHADER)
                .withBindGroupLayout(BindGroupLayout.builder().withUniform("Atmosphere", UniformType.UNIFORM_BUFFER).build())
                .withColorTargetState(ColorTargetState.DEFAULT)
                .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
                .withCull(false)
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .build());
    }

}
