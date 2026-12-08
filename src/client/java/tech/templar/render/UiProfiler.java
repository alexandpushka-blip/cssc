package tech.templar.render;

import java.util.Locale;
import java.util.IdentityHashMap;
import java.util.Map;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Opt-in CPU/GPU measurements. Timer results are read only after becoming available. */
public final class UiProfiler {
    public enum Stage { GUI, LAYOUT, SIDEBAR, CARDS, FLUSH, BLUR, RECTS, TEXT, OTHER,
        NATIVE_RECTS, NATIVE_TEXT, NATIVE_TEXTURE, NATIVE_OTHER }
    private static final Logger LOG = LoggerFactory.getLogger("Templar/UiProfile");
    public static final boolean ENABLED = Boolean.getBoolean("templar.profileUi");
    private static final Sample NOOP = new Sample();
    private static final Sample[] PENDING = new Sample[512];
    private static final Map<RenderPipeline, Stage> PIPELINES = new IdentityHashMap<>();
    private static final long[] CPU = new long[Stage.values().length];
    private static final long[] GPU = new long[CPU.length];
    private static final int[] CALLS = new int[CPU.length];
    private static final int[] GPU_CALLS = new int[CPU.length];
    private static int cursor, frames, guiFrames, guiCalls, draws, visible, total;
    private static long windowStart;
    private static long totalGuiPasses, totalGuiFrames;
    private static boolean guiThisFrame;

    private UiProfiler() {}

    /** Deferred batches are only submitted at flush time; time their actual draws too. */
    public static Sample sampleNative(RenderPipeline pipeline) {
        if (!ENABLED) return NOOP;
        Stage stage = PIPELINES.computeIfAbsent(pipeline, value -> {
            String shader = value.getFragmentShader().getPath();
            String source = tech.templar.util.render.Program.shaderSource(value.getFragmentShader(),
                com.mojang.blaze3d.shaders.ShaderType.FRAGMENT);
            if (source == null) source = "";
            Stage result = source.contains("u_PxRange") ? Stage.NATIVE_TEXT
                : source.contains("sampler2D") ? Stage.NATIVE_TEXTURE
                : source.contains("roundedBoxSDF") || source.contains("vertexColor") ? Stage.NATIVE_RECTS : Stage.NATIVE_OTHER;
            LOG.info("Native pipeline {} -> {}", shader, result);
            return result;
        });
        return sample(stage);
    }

    public static Sample sample(Stage stage) {
        if (!ENABLED) return NOOP;
        for (int i = 0; i < PENDING.length; i++) {
            int index = cursor++ & (PENDING.length - 1);
            Sample sample = PENDING[index];
            if (sample == null) PENDING[index] = sample = new Sample();
            if (sample.pending || sample.started != 0L) continue;
            sample.stage = stage.ordinal();
            if (sample.startQuery == 0 && GL.getCapabilities().OpenGL33) {
                sample.startQuery = GL15.glGenQueries();
                sample.endQuery = GL15.glGenQueries();
            }
            if (sample.startQuery != 0) GL33.glQueryCounter(sample.startQuery, GL33.GL_TIMESTAMP);
            sample.started = System.nanoTime();
            if (stage == Stage.GUI) { guiThisFrame = true; guiCalls++; totalGuiPasses++; }
            return sample;
        }
        return NOOP;
    }

    public static void cards(int rendered, int available) {
        if (ENABLED) { visible += rendered; total += available; }
    }

    public static void draw() { if (ENABLED && guiThisFrame) draws++; }

    public static long guiPasses() { return totalGuiPasses; }
    public static long guiFrames() { return totalGuiFrames; }

    public static void beginFrame() {
        if (ENABLED) guiThisFrame = false;
    }

    public static void endFrame() {
        if (!ENABLED) return;
        long now = System.nanoTime();
        if (windowStart == 0L) windowStart = now;
        frames++;
        if (guiThisFrame) { guiFrames++; totalGuiFrames++; }
        for (Sample sample : PENDING) {
            if (sample != null && sample.pending
                && GL15.glGetQueryObjecti(sample.endQuery, GL15.GL_QUERY_RESULT_AVAILABLE) != 0) {
                GPU[sample.stage] += GL33.glGetQueryObjectui64(sample.endQuery, GL15.GL_QUERY_RESULT)
                    - GL33.glGetQueryObjectui64(sample.startQuery, GL15.GL_QUERY_RESULT);
                GPU_CALLS[sample.stage]++;
                sample.pending = false;
            }
        }
        if (now - windowStart < 5_000_000_000L) return;
        LOG.info(String.format(Locale.ROOT,
            "frames=%d guiFrames=%d guiCalls=%d fps=%.1f draws/gui=%.1f cards=%d/%d",
            frames, guiFrames, guiCalls, frames * 1e9 / (now - windowStart),
            draws / (double)Math.max(1, guiCalls), visible, total));
        for (Stage stage : Stage.values()) {
            int index = stage.ordinal();
            if (CALLS[index] != 0) LOG.info(String.format(Locale.ROOT,
                "%s calls=%d cpu=%.3fms gpu=%.3fms", stage, CALLS[index],
                CPU[index] / (1e6 * CALLS[index]), GPU[index] / (1e6 * Math.max(1, GPU_CALLS[index]))));
            CPU[index] = GPU[index] = 0L;
            CALLS[index] = GPU_CALLS[index] = 0;
        }
        frames = guiFrames = guiCalls = draws = visible = total = 0;
        windowStart = now;
    }

    public static final class Sample implements AutoCloseable {
        private int stage, startQuery, endQuery;
        private long started;
        private boolean pending;

        @Override public void close() {
            if (this == NOOP || started == 0L) return;
            CPU[stage] += System.nanoTime() - started;
            CALLS[stage]++;
            if (endQuery != 0) {
                GL33.glQueryCounter(endQuery, GL33.GL_TIMESTAMP);
                pending = true;
            }
            started = 0L;
        }
    }
}
