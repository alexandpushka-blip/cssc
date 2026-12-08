package com.ferra13671.cometrenderer.glsl.compiler;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.NativeHooks;
import com.ferra13671.cometrenderer.exceptions.impl.compile.CompileProgramException;
import com.ferra13671.cometrenderer.exceptions.impl.compile.CompileShaderException;
import com.ferra13671.cometrenderer.glsl.GlProgram;
import com.ferra13671.cometrenderer.glsl.shader.GlShader;
import com.ferra13671.cometrenderer.glsl.shader.ShaderType;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.utils.compile.CompileResult;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import com.ferra13671.cometrenderer.utils.tag.Tag;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import lombok.Generated;
import lombok.NonNull;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;
import tech.templar.util.render.CrmRuntime;

@API(status = Status.EXPERIMENTAL, since = "1.3")
public final class CometCompiler {
   private static final HashMap<String, CompilerExtension> extensions = new HashMap<>();
   public static final String DEFAULT_GLSL_FILE_ENTRY = "DEFAULT";

   public static void addExtensions(@NonNull CompilerExtension... extensions) {
      if (extensions == null) {
         throw new NullPointerException("extensions is marked non-null but is null");
      }

      for (CompilerExtension extension : extensions) {
         if (CometCompiler.extensions.containsKey(extension.getName())) {
            CometRenderer.getLogger().warn(String.format("Found 2 compiler extensions named %s, overwriting prev compiler extension.", extension.getName()));
         }

         CometCompiler.extensions.put(extension.getName(), extension);
      }
   }

   public static Optional<CompilerExtension> getExtension(@NonNull String name) {
      if (name == null) {
         throw new NullPointerException("name is marked non-null but is null");
      } else {
         return Optional.ofNullable(extensions.get(name));
      }
   }

   public static Collection<CompilerExtension> getExtensions() {
      return extensions.values();
   }

   @API(status = Status.INTERNAL)
   public static GlProgram compileProgram(@NonNull Registry registry) {
      if (registry == null) {
         throw new NullPointerException("registry is marked non-null but is null");
      }

      String name = registry.get(CometTags.NAME).orElseThrow();
      int programId = CrmRuntime.nextId();
      Map<ShaderType, GlslFileEntry> shaders = registry.get(CometTags.SHADERS).orElseThrow();
      Map<ShaderType, GlShader> compiledShaders = registry.contains(CometTags.COMPILED_SHADERS) ? registry.get(CometTags.COMPILED_SHADERS).orElseThrow() : null;
      Map<String, UniformType<?>> uniforms = registry.get(CometTags.UNIFORMS).orElseThrow();
      if (compiledShaders != null) {
         compiledShaders.forEach((type, shader) -> {
            if (shader.getRegistry().contains(CometTags.UNIFORMS)) {
               uniforms.putAll(shader.getRegistry().get(CometTags.UNIFORMS).orElseThrow());
            }

            NativeHooks.attachShader(programId, shader);
         });
      }

      shaders.forEach((type, entry) -> {
         GlShader shader = compileShader(entry, type, registry);
         if (entry.getRegistry().contains(CometTags.UNIFORMS)) {
            uniforms.putAll(entry.getRegistry().get(CometTags.UNIFORMS).orElseThrow());
         }

         NativeHooks.attachShader(programId, shader);
      });
      GlProgram program = new GlProgram(name, programId, new HashSet<>(Arrays.asList(registry.get(CometTags.SNIPPETS).orElseThrow())));
      CompileResult compileResult = program.compile(uniforms);
      if (compileResult.isFailure()) {
         CometRenderer.getExceptionManager().manageException(new CompileProgramException(name, compileResult.message()));
      }

      return program;
   }

   @API(status = Status.INTERNAL)
   @NonNull
   public static GlShader compileShader(GlslFileEntry shaderEntry, ShaderType shaderType, Registry builderRegistry) {
      Registry shaderRegistry = new Registry();
      if (builderRegistry.contains(CometTags.TAGS_TO_COPY)) {
         for (Tag<?> tag : builderRegistry.get(CometTags.TAGS_TO_COPY).orElseThrow()) {
            if (builderRegistry.contains(tag)) {
               shaderRegistry.set(builderRegistry.getEntry(tag).orElseThrow());
            }
         }
      }

      GlslFileEntry processedShader = new GlslFileEntry(shaderEntry);
      processContent(processedShader.getRegistry(), builderRegistry);
      GlslContent content = processedShader.getRegistry().get(CometTags.CONTENT).orElseThrow();
      GlShader shader = new GlShader(processedShader.getName(), shaderType, shaderRegistry);
      shader.setContent(content);
      shader.compile();
      if (shader.getCompileResult().isFailure()) {
         CometRenderer.getExceptionManager().manageException(new CompileShaderException(processedShader.getName(), shader.getCompileResult().message()));
      }

      return shader;
   }

   @API(status = Status.INTERNAL)
   public static void processContent(@NonNull Registry shaderRegistry, @NonNull Registry builderRegistry) {
      if (shaderRegistry == null) {
         throw new NullPointerException("shaderRegistry is marked non-null but is null");
      }

      if (builderRegistry == null) {
         throw new NullPointerException("builderRegistry is marked non-null but is null");
      }

      removeComments(shaderRegistry);
      RegexCompilerProcessor.processContent(shaderRegistry, builderRegistry);

      for (CompilerExtension extension : getExtensions()) {
         extension.processCompile(shaderRegistry, builderRegistry);
      }
   }

   @API(status = Status.INTERNAL)
   protected static void removeComments(@NonNull Registry glslFileRegistry) {
      if (glslFileRegistry == null) {
         throw new NullPointerException("glslFileRegistry is marked non-null but is null");
      }

      GlslContent content = glslFileRegistry.get(CometTags.CONTENT).orElseThrow();
      content.set(Pattern.compile("//.*", 8).matcher(content.concatLines()).replaceAll(""));
      content.set(Pattern.compile("/\\*[\\s\\S]*\\*/", 8).matcher(content.concatLines()).replaceAll(""));
   }

   @Generated
   private CometCompiler() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
