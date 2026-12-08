package tech.templar.util.render;
import tech.templar.util.cache.LastState;
import tech.templar.render.core.VertexFormat;
import tech.templar.render.FontGenerationUtil;
import tech.templar.world.Path;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.CompiledRenderPipeline;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.BindGroupLayout.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.ShaderType;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.GpuDevice;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.resources.Identifier;
import org.lwjgl.system.MemoryUtil;

public final class Program implements AutoCloseable {
   public static final AtomicInteger IDS = new AtomicInteger();
   public static final Map<Identifier, Layout> SOURCES = new ConcurrentHashMap<>();
   public final GpuDevice device;
   public final Layout layout;
   public final Identifier shaderId;
   public final Map<LastState, RenderPipeline> variants = new HashMap<>();
   public LastState lastState;
   public RenderPipeline lastPipeline;
   public final ByteBuffer staging;
   public final ByteBuffer lastParameters;
   public final GpuBuffer parameters;
   public boolean parametersUploaded;
   public ByteBuffer lastHudParameters;
   public GpuBufferSlice hudParameters;
   public long hudGeneration = -1L;
   public boolean closed;

   public Program(GpuDevice device, String vertex, String fragment) {
      this.device = Objects.requireNonNull(device);
      this.layout = new Layout(vertex, fragment);
      this.shaderId = Identifier.fromNamespaceAndPath("templar", "crm_native/program_" + IDS.incrementAndGet());
      if (this.layout.byteSize() == 0) {
         this.staging = null;
         this.lastParameters = null;
         this.parameters = null;
      } else {
         this.lastParameters = FontGenerationUtil.ENABLED ? ByteBuffer.allocate(this.layout.byteSize()) : null;
         this.staging = MemoryUtil.memAlloc(this.layout.byteSize());

         try {
            this.parameters = device.createBuffer(() -> this.shaderId + " parameters", 136, this.layout.byteSize());
         } catch (RuntimeException | Error failure) {
            MemoryUtil.memFree(this.staging);
            throw failure;
         }
      }

      SOURCES.put(this.shaderId, this.layout);
   }

   public static String shaderSource(Identifier id, ShaderType type) {
      Layout source = SOURCES.get(id);
      return source == null ? null : (type == ShaderType.VERTEX ? source.vertexSource() : source.fragmentSource());
   }

   public RenderPipeline pipeline(LastState state) {
      return this.pipeline(state.format(), state.topology(), state.colorFormat(), state.blend(), state.depthTest(), state.depthWrite(), state.cull());
   }

   public RenderPipeline pipeline(
      com.mojang.blaze3d.vertex.VertexFormat format,
      PrimitiveTopology topology,
      GpuFormat colorFormat,
      BlendFunction blend,
      boolean depthTest,
      boolean depthWrite,
      boolean cull
   ) {
      this.checkOpen();
      LastState previous = this.lastState;
      if (FontGenerationUtil.ENABLED
         && previous != null
         && previous.format() == format
         && previous.topology() == topology
         && previous.colorFormat() == colorFormat
         && Objects.equals(previous.blend(), blend)
         && previous.depthTest() == depthTest
         && previous.depthWrite() == depthWrite
         && previous.cull() == cull) {
         return this.lastPipeline;
      }

      LastState state = new LastState(format, topology, colorFormat, blend, depthTest, depthWrite, cull);
      RenderPipeline result = this.variants
         .computeIfAbsent(
            state,
            key -> {
               Builder bindings = BindGroupLayout.builder();
               if (this.parameters != null) {
                  bindings.withUniform("CrmParameters", UniformType.UNIFORM_BUFFER);
               }

               this.layout.blocks().forEach(name -> bindings.withUniform(name, UniformType.UNIFORM_BUFFER));
               this.layout.samplers().forEach(bindings::withSampler);
               com.mojang.blaze3d.pipeline.RenderPipeline.Builder builder = RenderPipeline.builder(new Snippet[0])
                  .withLocation(Identifier.fromNamespaceAndPath("templar", this.shaderId.getPath() + "/variant_" + this.variants.size()))
                  .withVertexShader(this.shaderId)
                  .withFragmentShader(this.shaderId)
                  .withBindGroupLayout(bindings.build())
                  .withColorTargetState(new ColorTargetState(Optional.ofNullable(key.blend()), key.colorFormat(), 15))
                  .withDepthStencilState(
                     !key.depthTest() && !key.depthWrite()
                        ? Optional.empty()
                        : Optional.of(new DepthStencilState(key.depthTest() ? CompareOp.GREATER_THAN_OR_EQUAL : CompareOp.ALWAYS_PASS, key.depthWrite()))
                  )
                  .withCull(key.cull())
                  .withPrimitiveTopology(key.topology());
               if (key.format() != null) {
                  builder.withVertexBinding(0, key.format());
               }

               RenderPipeline pipeline = builder.build();
               CompiledRenderPipeline compiled = this.device.precompilePipeline(pipeline, (id, type) -> {
                  if (!id.equals(this.shaderId)) {
                     return null;
                  } else {
                     return type == ShaderType.VERTEX ? this.layout.vertexSource() : this.layout.fragmentSource();
                  }
               });
               if (!compiled.isValid()) {
                  try {
                     Files.writeString(
                        java.nio.file.Path.of("native-crm-failed-shader.glsl"),
                        "// VERTEX\n" + this.layout.vertexSource() + "\n// FRAGMENT\n" + this.layout.fragmentSource()
                     );
                  } catch (IOException ioException) {
                  }

                  throw new IllegalStateException("CRM native shader failed: " + this.shaderId);
               } else {
                  return pipeline;
               }
            }
         );
      this.lastState = state;
      this.lastPipeline = result;
      return result;
   }

   public void upload(Map<String, ?> values) {
      this.checkOpen();
      if (this.parameters != null) {
         this.staging.clear();
         this.layout.pack(this.staging, values);
         this.staging.flip();
         if (!FontGenerationUtil.ENABLED || !this.parametersUploaded || this.staging.mismatch(this.lastParameters) != -1) {
            this.device.createCommandEncoder().writeToBuffer(this.parameters.slice(), this.staging);
            if (this.lastParameters != null) {
               this.lastParameters.put(0, this.staging, 0, this.layout.byteSize());
            }

            this.parametersUploaded = true;
         }
      }
   }

   public GpuBuffer parameters() {
      this.checkOpen();
      return this.parameters;
   }

   public GpuBufferSlice uploadHud(Map<String, ?> values, long generation) {
      this.checkOpen();
      if (this.parameters == null) {
         return null;
      }

      this.staging.clear();
      this.layout.pack(this.staging, values);
      this.staging.flip();
      if (this.hudGeneration == generation && this.hudParameters != null && this.staging.mismatch(this.lastHudParameters) == -1) {
         return this.hudParameters;
      }

      GpuBufferSlice next = this.device
         .createCommandEncoder()
         .transientMemory()
         .uploadGpu(this.staging, this.device.getDeviceInfo().limits().minUniformOffsetAlignment(), 128);
      if (this.lastHudParameters == null) {
         this.lastHudParameters = ByteBuffer.allocate(this.layout.byteSize());
      }

      this.lastHudParameters.put(0, this.staging, 0, this.layout.byteSize());
      this.hudParameters = next;
      this.hudGeneration = generation;
      return next;
   }

   public Layout layout() {
      return this.layout;
   }

   public int variantCount() {
      return this.variants.size();
   }

   public void checkOpen() {
      if (this.closed) {
         throw new IllegalStateException("CRM native program is closed");
      }
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         SOURCES.remove(this.shaderId);

         try {
            if (this.parameters != null) {
               this.parameters.close();
            }
         } finally {
            if (this.staging != null) {
               MemoryUtil.memFree(this.staging);
            }
         }

         this.variants.clear();
         this.lastState = null;
         this.lastPipeline = null;
         this.hudParameters = null;
         this.lastHudParameters = null;
      }
   }
}
