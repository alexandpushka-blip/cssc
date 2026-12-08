package tech.templar.util.render;
import tech.templar.util.cache.LastState;
import tech.templar.render.core.Color;
import tech.templar.render.core.VertexFormat;
import tech.templar.features.command.Command;
import tech.templar.render.BloomRenderer;
import tech.templar.render.FontGenerationUtil;
import tech.templar.render.HudDraws;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.buffer.allocator.Allocator;
import com.ferra13671.cometrenderer.glsl.GlProgram;
import com.ferra13671.cometrenderer.glsl.shader.GlShader;
import com.ferra13671.cometrenderer.glsl.shader.ShaderType;
import com.ferra13671.cometrenderer.glsl.uniform.GlUniform;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.Matrix4fGlUniform;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.OneTypeGlUniform;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.SamplerUniform;
import com.ferra13671.cometrenderer.scissor.ScissorRect;
import com.ferra13671.cometrenderer.scissor.ScissorStack;
import com.ferra13671.cometrenderer.utils.GLVersion;
import com.ferra13671.cometrenderer.utils.Mesa3DVersion;
import com.ferra13671.cometrenderer.utils.compile.CompileResult;
import com.ferra13671.cometrenderer.utils.compile.CompileStatus;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import com.ferra13671.cometrenderer.vertex.IndexBufferGenerator;
import com.ferra13671.cometrenderer.vertex.element.VertexElement;
import com.ferra13671.cometrenderer.vertex.mesh.IMesh;
import com.ferra13671.gltextureutils.GlTex;
import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.IndexType;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.mojang.blaze3d.vertex.MeshData.DrawState;
import com.mojang.blaze3d.vertex.VertexFormat.Builder;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class CrmRuntime {
   public static Resources resources;
   public static HudDraws hudDraws;
   public static final Map<Integer, EnumMap<ShaderType, String>> sources = new HashMap<>();
   public static final Map<Integer, Program> programs = new HashMap<>();
   public static final Map<Integer, Map<String, Object>> values = new HashMap<>();
   public static final Map<Integer, Map<String, Integer>> samplerUnits = new HashMap<>();
   public static final Map<Integer, int[]> framebuffers = new HashMap<>();
   public static final Map<Integer, Integer> filtering = new HashMap<>();
   public static final Map<Integer, Integer> boundSamplers = new HashMap<>();
   public static final Map<Integer, AddressMode[]> wrapping = new HashMap<>();
   public static final AddressMode[] DEFAULT_WRAPPING = new AddressMode[]{AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE};
   public static final IdentityHashMap<RenderTarget, Integer> targets = new IdentityHashMap<>();
   public static final Map<Integer, VertexFormat> vertexFormats = new HashMap<>();
   public static final Pattern VERTEX_ATTRIBUTES = Pattern.compile("(?:layout\\s*\\([^)]*\\)\\s*)?\\bin\\s+(\\w+)\\s+(\\w+)\\s*;");
   public static final java.lang.reflect.Field UNIFORM_VALUE;
   public static final java.lang.reflect.Field MATRIX_BUFFER;
   public static int framebuffer;
   public static boolean blend = true;
   public static BlendFunction blendFunction = BlendFunction.TRANSLUCENT;

   public static boolean active() {
      return Boolean.parseBoolean(System.getProperty("templar.nativeCrm", "true"));
   }

   public static Resources resources() {
      if (resources == null) {
         resources = new Resources(RenderSystem.getDevice(), CrmRuntime::flushHudDraws);
      }

      return resources;
   }

   public static HudDraws hudDraws() {
      if (hudDraws == null) {
         hudDraws = new HudDraws(RenderSystem.getDevice());
      }

      return hudDraws;
   }

   public static void beginHudDraws() {
      if (active() && FontGenerationUtil.ENABLED) {
         hudDraws().begin();
      }
   }

   public static void flushHudDraws() {
      if (hudDraws != null) {
         hudDraws.flush();
      }
   }

   public static void endHudDraws() {
      if (hudDraws != null && hudDraws.collecting()) {
         hudDraws.finish();
      }
   }

   public static int nextId() {
      return resources().newHandle();
   }

   public static int beginHudUploads() {
      return active() && FontGenerationUtil.ENABLED ? resources().beginTransientUploads() : -1;
   }

   public static void endHudUploads(int previousDepth) {
      if (previousDepth >= 0) {
         resources().restoreTransientUploads(previousDepth);
      }
   }

   public static void initialize(Registry registry) {
      if (registry.contains(CometTags.INITIALIZED)) {
         throw new IllegalStateException("CRM already initialized");
      }

      registry.setImmutable(CometTags.COMET_RENDERER_VERSION, "2.9.0.1-native");
      registry.setImmutable(CometTags.MAX_VERTEX_ELEMENTS, 16);
      registry.setImmutable(CometTags.MAX_VERTICES, 1048576);
      registry.setImmutable(CometTags.MAX_INDICES, 1048576);
      registry.setImmutable(CometTags.GL_VERSION, GLVersion.GL33);
      registry.setImmutable(CometTags.MESA_VERSION, Mesa3DVersion.NONE);
      registry.setImmutable(CometTags.GL_EXTENSIONS, new String[0]);
      registry.setImmutable(CometTags.GPU, RenderSystem.getDevice().getDeviceInfo().toString());
      registry.setImmutable(CometTags.VENDOR, "Minecraft native GPU");
      CometRenderer.getConfig().MAX_VERTICES.setValue(1048576);
      CometRenderer.getConfig().MAX_INDICES.setValue(1048576);
      registry.setImmutable(CometTags.INITIALIZED, true);
   }

   public static void attachShader(int program, GlShader shader) {
      sources.computeIfAbsent(program, ignored -> new EnumMap<>(ShaderType.class)).put(shader.getShaderType(), shader.getContent().concatLines());
   }

   public static CompileResult compile(GlProgram program) {
      try {
         nativeProgram(program)
            .pipeline(
               new LastState(inferredFormat(program), PrimitiveTopology.TRIANGLES, GpuFormat.RGBA8_UNORM, BlendFunction.TRANSLUCENT, false, false, false)
            );
         return new CompileResult(CompileStatus.SUCCESSFUL, "");
      } catch (RuntimeException failure) {
         return new CompileResult(CompileStatus.FAILURE, failure.toString());
      }
   }

   public static Program nativeProgram(GlProgram program) {
      return programs.computeIfAbsent(program.getId(), id -> {
         EnumMap<ShaderType, String> stages = Objects.requireNonNull(sources.get(id), "CRM shader stages");
         return new Program(RenderSystem.getDevice(), stages.get(ShaderType.Vertex), stages.get(ShaderType.Fragment));
      });
   }

   public static List<String[]> attributes(GlProgram program) {
      ArrayList<String[]> result = new ArrayList<>();
      Matcher matcher = VERTEX_ATTRIBUTES.matcher(sources.get(program.getId()).get(ShaderType.Vertex));

      while (matcher.find()) {
         result.add(new String[]{matcher.group(1), matcher.group(2)});
      }

      return result;
   }

   public static com.mojang.blaze3d.vertex.VertexFormat inferredFormat(GlProgram program) {
      Builder builder = com.mojang.blaze3d.vertex.VertexFormat.builder(0);
      List<String[]> attributes = attributes(program);
      if (attributes.isEmpty()) {
         return null;
      }

      for (String[] attribute : attributes) {
         int count = attribute[0].matches("[iu]?vec[234]") ? attribute[0].charAt(attribute[0].length() - 1) - '0' : 1;
         builder.addAttribute(attribute[1], format(5126, count));
      }

      return builder.build();
   }

   public static GpuFormat format(int type, int count) {
      String channels = switch (count) {
         case 1 -> "R";
         case 2 -> "RG";
         case 3 -> "RGB";
         case 4 -> "RGBA";
         default -> throw new IllegalArgumentException("Vertex count " + count);
      };

      String suffix = switch (type) {
         case 5120 -> "8_SINT";
         case 5121 -> "8_UINT";
         case 5122 -> "16_SINT";
         case 5123 -> "16_UINT";
         case 5124 -> "32_SINT";
         case 5125 -> "32_UINT";
         case 5126 -> "32_FLOAT";
         default -> throw new IllegalArgumentException("Vertex type " + type);
      };
      return GpuFormat.valueOf(channels + suffix);
   }

   public static com.mojang.blaze3d.vertex.VertexFormat meshFormat(GlProgram program, IMesh mesh) {
      com.ferra13671.cometrenderer.vertex.format.VertexFormat source = mesh.getVertexFormat();
      VertexFormat cache = vertexFormats.computeIfAbsent(program.getId(), ignored -> new VertexFormat(attributes(program)));
      com.mojang.blaze3d.vertex.VertexFormat cached = FontGenerationUtil.ENABLED ? cache.byIdentity.get(source) : null;
      if (cached != null) {
         return cached;
      }

      String key = "crm:" + Arrays.toString(source.getVertexElements());
      com.mojang.blaze3d.vertex.VertexFormat result = cache.byLayout
         .computeIfAbsent(
            key,
            ignored -> {
               List<String[]> attrs = cache.attributes;
               Builder builder = com.mojang.blaze3d.vertex.VertexFormat.builder(0);
               VertexElement[] elements = source.getVertexElements();

               for (int i = 0; i < elements.length; i++) {
                  VertexElement element = elements[i];
                  builder.addAttribute(
                     i < attrs.size() ? attrs.get(i)[1] : "Unused" + i, element.getSize(), format(element.getType().glId(), element.getTypeCount())
                  );
               }

               return builder.build();
            }
         );
      cache.remember(source, result);
      return result;
   }

   public static com.mojang.blaze3d.vertex.VertexFormat minecraftFormat(GlProgram program, com.mojang.blaze3d.vertex.VertexFormat source) {
      VertexFormat cache = vertexFormats.computeIfAbsent(program.getId(), ignored -> new VertexFormat(attributes(program)));
      com.mojang.blaze3d.vertex.VertexFormat cached = FontGenerationUtil.ENABLED ? cache.byIdentity.get(source) : null;
      if (cached != null) {
         return cached;
      }

      String key = "minecraft:" + source.getStepRate() + ":" + source.getVertexSize() + ":" + source.getElements();
      com.mojang.blaze3d.vertex.VertexFormat result = cache.byLayout.computeIfAbsent(key, ignored -> {
         List<String[]> attrs = cache.attributes;
         Builder builder = com.mojang.blaze3d.vertex.VertexFormat.builder(source.getStepRate());
         List<VertexFormatElement> elements = source.getElements();

         for (int i = 0; i < elements.size(); i++) {
            VertexFormatElement element = elements.get(i);
            int nextOffset = i + 1 < elements.size() ? elements.get(i + 1).offset() : source.getVertexSize();
            builder.addAttribute(i < attrs.size() ? attrs.get(i)[1] : element.name(), nextOffset - element.offset(), element.format());
         }

         return builder.build();
      });
      cache.remember(source, result);
      return result;
   }

   public static void uniformValue(GlUniform uniform, Object value) {
      values.computeIfAbsent(uniform.getProgram().getId(), ignored -> new HashMap<>()).put(uniform.getName(), value);
      if (uniform instanceof SamplerUniform sampler) {
         samplerUnits.computeIfAbsent(uniform.getProgram().getId(), ignored -> new HashMap<>()).put(uniform.getName(), sampler.getSamplerId());
      }
   }

   public static void bindUniforms(List<GlUniform> uniforms) {
      try {
         for (GlUniform uniform : uniforms) {
            if (uniform instanceof OneTypeGlUniform) {
               uniformValue(uniform, UNIFORM_VALUE.get(uniform));
            } else if (uniform instanceof Matrix4fGlUniform) {
               Map<String, Object> parameters = values.computeIfAbsent(uniform.getProgram().getId(), ignored -> new HashMap<>());
               Matrix4f matrix = (Matrix4f)parameters.computeIfAbsent(uniform.getName(), ignored -> new Matrix4f());
               matrix.set((FloatBuffer)MATRIX_BUFFER.get(uniform));
            }
         }
      } catch (IllegalAccessException failure) {
         throw new IllegalStateException(failure);
      }
   }

   public static int usage(GpuBuffer buffer) {
      return 8 | switch (buffer.getTarget()) {
         case ARRAY_BUFFER -> 32;
         case ELEMENT_ARRAY_BUFFER -> 64;
         case UNIFORM_BUFFER -> 128;
         default -> throw new IllegalArgumentException("CRM buffer target " + buffer.getTarget());
      };
   }

   public static void allocateBuffer(GpuBuffer buffer, ByteBuffer data) {
      resources().allocateBuffer(buffer.getId(), usage(buffer), data);
   }

   public static void allocateBuffer(GpuBuffer buffer, int size) {
      resources().allocateBuffer(buffer.getId(), usage(buffer), size);
   }

   public static void closeBuffer(GpuBuffer buffer) {
      resources().deleteBuffer(buffer.getId());
   }

   public static void closeProgram(GlProgram program) {
      Program nativeProgram = programs.remove(program.getId());
      if (nativeProgram != null) {
         nativeProgram.close();
      }

      sources.remove(program.getId());
      values.remove(program.getId());
      samplerUnits.remove(program.getId());
      vertexFormats.remove(program.getId());
   }

   public static void blending(boolean enabled) {
      blend = enabled;
   }

   public static void blend(int sourceColor, int destColor, int sourceAlpha, int destAlpha) {
      blend = true;
      blendFunction = new BlendFunction(blendFactor(sourceColor), blendFactor(destColor), blendFactor(sourceAlpha), blendFactor(destAlpha));
   }

   public static BlendFactor blendFactor(int gl) {
      return switch (gl) {
         case 0 -> BlendFactor.ZERO;
         case 1 -> BlendFactor.ONE;
         case 768 -> BlendFactor.SRC_COLOR;
         case 769 -> BlendFactor.ONE_MINUS_SRC_COLOR;
         case 770 -> BlendFactor.SRC_ALPHA;
         case 771 -> BlendFactor.ONE_MINUS_SRC_ALPHA;
         case 772 -> BlendFactor.DST_ALPHA;
         case 773 -> BlendFactor.ONE_MINUS_DST_ALPHA;
         case 774 -> BlendFactor.DST_COLOR;
         case 775 -> BlendFactor.ONE_MINUS_DST_COLOR;
         default -> throw new IllegalArgumentException("Blend factor " + gl);
      };
   }

   public static void samplerFiltering(int sampler, int mode) {
      filtering.put(sampler, mode);
   }

   public static void samplerWrapping(int handle, int axis, int glMode) {
      if (glMode != 10497 && glMode != 33071) {
         throw new IllegalArgumentException("CRM wrapping " + glMode);
      }

      wrapping.computeIfAbsent(handle, ignored -> new AddressMode[]{AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE})[axis] = glMode == 10497
         ? AddressMode.REPEAT
         : AddressMode.CLAMP_TO_EDGE;
   }

   public static void setSampler(int unit, int sampler) {
      boundSamplers.put(unit, sampler);
   }

   public static void bindFramebuffer(int handle) {
      if (framebuffer != handle) {
         flushHudDraws();
      }

      framebuffer = handle;
   }

   public static int target(RenderTarget target) {
      int id = targets.computeIfAbsent(target, ignored -> nextId());
      attachFramebuffer(id, resources().borrowTexture(target.getColorTextureView()), false);
      if (target.getDepthTextureView() != null) {
         attachFramebuffer(id, resources().borrowTexture(target.getDepthTextureView()), true);
      }

      return id;
   }

   public static void attachFramebuffer(int handle, int texture, boolean depth) {
      framebuffers.computeIfAbsent(handle, ignored -> new int[2])[depth ? 1 : 0] = texture;
   }

   public static GpuTextureView colorTarget() {
      return framebuffer == 0
         ? Minecraft.getInstance().gameRenderer.mainRenderTarget().getColorTextureView()
         : resources().texture(framebuffers.get(framebuffer)[0]);
   }

   public static void clearFramebuffer(int handle, java.awt.Color color, double depth, boolean clearColor, boolean clearDepth) {
      flushHudDraws();
      int[] attachments = framebuffers.get(handle);
      CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
      if (clearColor) {
         encoder.clearColorTexture(
            resources().texture(attachments[0]).texture(),
            new Vector4f(color.getRed() / 255.0F, color.getGreen() / 255.0F, color.getBlue() / 255.0F, color.getAlpha() / 255.0F)
         );
      }

      if (clearDepth && attachments[1] != 0) {
         encoder.clearDepthTexture(resources().texture(attachments[1]).texture(), depth);
      }
   }

   public static void closeFramebuffer(int handle) {
      framebuffers.remove(handle);
      if (framebuffer == handle) {
         framebuffer = 0;
      }
   }

   public static void releaseWorld() {
      if (active() && resources != null) {
         resources.pruneBorrowedTextures();
         targets.entrySet().removeIf(entry -> {
            if (entry.getKey().getColorTextureView() != null && !entry.getKey().getColorTextureView().isClosed()) {
               return false;
            }

            framebuffers.remove(entry.getValue());
            return true;
         });
      }
   }

   public static void shutdown() {
      endHudDraws();
      Allocator.releasePool();
      if (active() && resources != null) {
         BloomRenderer.shutdown();
         programs.values().forEach(Program::close);
         programs.clear();
         sources.clear();
         values.clear();
         samplerUnits.clear();
         framebuffers.clear();
         targets.clear();
         vertexFormats.clear();
         filtering.clear();
         wrapping.clear();
         boundSamplers.clear();
         resources.close();
      }
   }

   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public static void draw(GlProgram program, Object mesh, boolean close, ScissorStack scissors) {
      com.mojang.blaze3d.buffers.GpuBuffer temporary = null;
      com.mojang.blaze3d.buffers.GpuBuffer temporaryIndices = null;

      try {
         if (scissors.isEmpty() || ((ScissorRect)scissors.peek()).width() > 0 && ((ScissorRect)scissors.peek()).height() > 0) {
            com.mojang.blaze3d.buffers.GpuBuffer indices = null;
            IndexType indexType = IndexType.INT;
            GpuBufferSlice vertices;
            com.mojang.blaze3d.vertex.VertexFormat format;
            PrimitiveTopology topology;
            int count;
            if (mesh instanceof IMesh crm) {
               count = crm.getVertexCount();
               if (count == 0) {
                  return;
               }

               vertices = resources().vertexBufferSlice(crm.getVertexBuffer().getId());
               format = meshFormat(program, crm);

               topology = switch (crm.getDrawMode().glId()) {
                  case 1 -> PrimitiveTopology.LINES;
                  default -> throw new IllegalArgumentException("CRM topology " + crm.getDrawMode());
                  case 4 -> PrimitiveTopology.TRIANGLES;
                  case 5 -> PrimitiveTopology.TRIANGLE_STRIP;
               };
               IndexBufferGenerator generator = crm.getDrawMode().indexBufferGenerator();
               if (generator != null) {
                  count = crm.getIndexCount();
                  indices = resources().buffer(generator.getIndexBuffer(count).getId());
                  indexType = generator.getIndexType().glId == 5123 ? IndexType.SHORT : IndexType.INT;
               }
            } else {
               if (!(mesh instanceof MeshData minecraft)) {
                  throw new IllegalArgumentException("Unsupported CRM mesh " + mesh.getClass());
               }

               DrawState state = minecraft.drawState();
               count = state.indexCount();
               if (count == 0) {
                  return;
               }

               temporary = RenderSystem.getDevice().createBuffer(() -> "CRM Minecraft mesh", 32, minecraft.vertexBuffer());
               vertices = temporary.slice();
               topology = state.primitiveTopology();
               format = minecraftFormat(program, state.format());
               if (minecraft.indexBuffer() != null) {
                  temporaryIndices = RenderSystem.getDevice().createBuffer(() -> "CRM Minecraft indices", 64, minecraft.indexBuffer());
                  indices = temporaryIndices;
                  indexType = state.indexType();
               } else {
                  AutoStorageIndexBuffer generator = RenderSystem.getSequentialBuffer(topology);
                  indices = generator.getBuffer(count);
                  indexType = generator.type();
               }
            }

            Program nativeProgram = nativeProgram(program);
            Map<String, Object> uniforms = values.getOrDefault(program.getId(), Map.of());
            boolean deferred = FontGenerationUtil.ENABLED && hudDraws != null && hudDraws.collecting() && resources().transientUploads() && temporary == null;
            if (!deferred) {
               flushHudDraws();
               nativeProgram.upload(uniforms);
            }

            GpuTextureView target = colorTarget();
            RenderPipeline pipeline = nativeProgram.pipeline(format, topology, target.texture().getFormat(), blend ? blendFunction : null, false, false, false);
            Command pass = hudDraws().prepare(target, deferred);
            boolean submitted = false;
            boolean flag = false /* VF: Semaphore variable */;

            try {
               label583: {
                  flag = true;
                  pass.pipeline = pipeline;
                  pass.vertices = vertices;
                  pass.indices = indices;
                  pass.indexType = indexType;
                  pass.vertexCount = count;
                  if (deferred) {
                     GpuBufferSlice parameters = nativeProgram.uploadHud(uniforms, hudDraws.generation());
                     if (parameters != null) {
                        pass.setUniform("CrmParameters", parameters);
                     }
                  } else if (nativeProgram.parameters() != null) {
                     pass.setUniform("CrmParameters", nativeProgram.parameters());
                  }

                  for (String block : nativeProgram.layout().blocks()) {
                     Object value = uniforms.get(block);
                     if (value instanceof GpuBufferSlice slice) {
                        pass.setUniform(block, slice);
                     } else if (value instanceof com.mojang.blaze3d.buffers.GpuBuffer buffer) {
                        pass.setUniform(block, buffer);
                     } else {
                        if (!(value instanceof GpuBuffer buffer)) {
                           throw new IllegalStateException("Missing CRM uniform block " + block);
                        }

                        pass.setUniform(block, resources().buffer(buffer.getId()));
                     }
                  }

                  for (String sampler : nativeProgram.layout().samplers()) {
                     Object value = uniforms.get(sampler);
                     GpuTextureView texture;
                     if (value instanceof GpuTextureView view) {
                        texture = view;
                     } else if (value instanceof GlTex gl) {
                        texture = resources().texture(gl.getTexId());
                     } else {
                        if (!(value instanceof Integer handle)) {
                           throw new IllegalStateException("Missing CRM sampler " + sampler);
                        }

                        texture = resources().texture(handle);
                     }

                     int unit = samplerUnits.getOrDefault(program.getId(), Map.of()).getOrDefault(sampler, 0);
                     int textureHandle = value instanceof GlTex gl ? gl.getTexId() : (value instanceof Integer handle ? handle : 0);
                     int samplerHandle = boundSamplers.getOrDefault(unit, 0);
                     FilterMode mode = filtering.getOrDefault(samplerHandle, filtering.getOrDefault(textureHandle, 9729)) == 9728
                        ? FilterMode.NEAREST
                        : FilterMode.LINEAR;
                     AddressMode[] address = wrapping.getOrDefault(samplerHandle, wrapping.getOrDefault(textureHandle, DEFAULT_WRAPPING));
                     pass.bindTexture(sampler, texture, RenderSystem.getSamplerCache().getSampler(address[0], address[1], mode, mode, false));
                  }

                  if (!scissors.isEmpty()) {
                     ScissorRect rect = (ScissorRect)scissors.peek();
                     int x = Math.max(0, rect.x());
                     int y = Math.max(0, target.getHeight(0) - rect.y() - rect.height());
                     int right = Math.min(target.getWidth(0), rect.x() + rect.width());
                     int bottom = Math.min(target.getHeight(0), target.getHeight(0) - rect.y());
                     if (right <= x) {
                        flag = false;
                        break label583;
                     }

                     if (bottom <= y) {
                        flag = false;
                        break label583;
                     }

                     pass.enableScissor(x, target.getHeight(0) - bottom, right - x, bottom - y);
                  }

                  hudDraws.submit(pass, deferred);
                  submitted = true;
                  flag = false;
                  return;
               }
            } finally {
               if (flag) {
                  if (!submitted) {
                     pass.clear();
                  }
               }
            }

            pass.clear();
         }
      } finally {
         if (temporary != null) {
            temporary.close();
         }

         if (temporaryIndices != null) {
            temporaryIndices.close();
         }

         if (close && mesh instanceof IMesh crm) {
            crm.close();
         } else if (close && mesh instanceof MeshData minecraft) {
            minecraft.close();
         }
      }
   }

   static {
      try {
         UNIFORM_VALUE = OneTypeGlUniform.class.getDeclaredField("value");
         UNIFORM_VALUE.setAccessible(true);
         MATRIX_BUFFER = Matrix4fGlUniform.class.getDeclaredField("buffer");
         MATRIX_BUFFER.setAccessible(true);
      } catch (ReflectiveOperationException failure) {
         throw new ExceptionInInitializerError(failure);
      }
   }
}
