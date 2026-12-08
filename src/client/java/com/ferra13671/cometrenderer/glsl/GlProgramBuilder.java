package com.ferra13671.cometrenderer.glsl;
import tech.templar.util.render.Fragment;

import com.ferra13671.cometrenderer.CometLoader;
import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.exceptions.impl.DoubleShaderAdditionException;
import com.ferra13671.cometrenderer.exceptions.impl.DoubleUniformAdditionException;
import com.ferra13671.cometrenderer.exceptions.impl.IllegalBuilderArgumentException;
import com.ferra13671.cometrenderer.exceptions.impl.UnsupportedShaderException;
import com.ferra13671.cometrenderer.glsl.compiler.CometCompiler;
import com.ferra13671.cometrenderer.glsl.compiler.CompilerExtension;
import com.ferra13671.cometrenderer.glsl.compiler.GlslFileEntry;
import com.ferra13671.cometrenderer.glsl.shader.GlShader;
import com.ferra13671.cometrenderer.glsl.shader.ShaderType;
import com.ferra13671.cometrenderer.glsl.uniform.GlUniform;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.utils.Builder;
import com.ferra13671.cometrenderer.utils.GLCapabilities;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import com.ferra13671.cometrenderer.utils.tag.Tag;
import java.util.HashMap;
import java.util.Map;
import lombok.NonNull;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "1.1")
public class GlProgramBuilder<T> extends Builder<GlProgram> {
   private final Registry registry = new Registry();
   private final CometLoader<T> loader;

   public GlProgramBuilder(CometLoader<T> loader, GlProgramSnippet... snippets) {
      super("program");
      this.registry.setImmutable(CometTags.SHADERS, new HashMap<>());
      this.registry.setImmutable(CometTags.COMPILED_SHADERS, new HashMap<>());
      this.registry.setImmutable(CometTags.UNIFORMS, new HashMap<>());

      for (GlProgramSnippet snippet : snippets) {
         snippet.applyTo(this);
      }

      this.loader = loader;
      this.registry.setImmutable(CometTags.SNIPPETS, snippets);

      for (CompilerExtension extension : CometCompiler.getExtensions()) {
         extension.onCreateGlslBuilder(this.registry);
      }
   }

   public GlProgramBuilder<T> name(String name) {
      if (name != null) {
         this.registry.set(CometTags.NAME, name);
      }

      return this;
   }

   @NonNull
   public GlProgramBuilder<T> shader(String name, T shaderPath, ShaderType type) {
      return this.shader(this.loader.createGlslFileEntry(name, shaderPath), type);
   }

   @NonNull
   public GlProgramBuilder<T> shader(GlslFileEntry shaderEntry, ShaderType type) {
      if (CometRenderer.getConfig().COMPARE_CURRENT_AND_SHADER_OPENGL_VERSIONS.getValue() && !GLCapabilities.supportsShader(type)) {
         CometRenderer.getExceptionManager().manageException(new UnsupportedShaderException(type));
      }

      Map<ShaderType, GlslFileEntry> shaders = this.registry.get(CometTags.SHADERS).orElseThrow();
      Map<ShaderType, GlShader> compiledShaders = this.registry.get(CometTags.COMPILED_SHADERS).orElseThrow();
      String containsShaderName = shaders.containsKey(type)
         ? shaders.get(type).getName()
         : (compiledShaders.containsKey(type) ? compiledShaders.get(type).getName() : null);
      if (containsShaderName != null) {
         CometRenderer.getExceptionManager().manageException(new DoubleShaderAdditionException(shaderEntry.getName(), type, containsShaderName));
      }

      shaders.put(type, shaderEntry);
      return this;
   }

   @API(status = Status.EXPERIMENTAL, since = "2.7")
   @NonNull
   public GlProgramBuilder<T> shader(GlShader shader) {
      Map<ShaderType, GlslFileEntry> shaders = this.registry.get(CometTags.SHADERS).orElseThrow();
      Map<ShaderType, GlShader> compiledShaders = this.registry.get(CometTags.COMPILED_SHADERS).orElseThrow();
      ShaderType shaderType = shader.getShaderType();
      String containsShaderName = shaders.containsKey(shaderType)
         ? shaders.get(shaderType).getName()
         : (compiledShaders.containsKey(shaderType) ? compiledShaders.get(shaderType).getName() : null);
      if (containsShaderName != null) {
         CometRenderer.getExceptionManager().manageException(new DoubleShaderAdditionException(shader.getName(), shaderType, containsShaderName));
      }

      compiledShaders.put(shader.getShaderType(), shader);
      return this;
   }

   public <S> GlProgramBuilder<T> tag(@NonNull Tag<S> tag, S value) {
      if (tag == null) {
         throw new NullPointerException("tag is marked non-null but is null");
      }

      this.registry.set(tag, value);
      return this;
   }

   public <S> S getFromTag(Tag<S> tag) {
      return this.registry.get(tag).orElseThrow();
   }

   @NonNull
   public <S extends GlUniform> GlProgramBuilder<T> uniform(String name, UniformType<S> uniformType) {
      Map<String, UniformType<?>> uniforms = this.registry.get(CometTags.UNIFORMS).orElseThrow();
      if (uniforms.containsKey(name)) {
         CometRenderer.getExceptionManager().manageException(new DoubleUniformAdditionException(name));
      }

      uniforms.put(name, uniformType);
      return this;
   }

   @NonNull
   public GlProgramBuilder<T> sampler(String name) {
      this.uniform(name, UniformType.SAMPLER);
      return this;
   }

   public GlProgram build() {
      this.assertNotNull(this.registry, CometTags.NAME);
      Map<ShaderType, GlslFileEntry> shaders = this.registry.get(CometTags.SHADERS).orElseThrow();
      Map<ShaderType, GlShader> compiledShaders = this.registry.get(CometTags.COMPILED_SHADERS).orElseThrow();
      if (!shaders.containsKey(ShaderType.Compute) && !compiledShaders.containsKey(ShaderType.Compute)) {
         if (!shaders.containsKey(ShaderType.Vertex) && !compiledShaders.containsKey(ShaderType.Vertex)) {
            CometRenderer.getExceptionManager()
               .manageException(
                  new IllegalBuilderArgumentException(
                     "program", String.format("Missing vertex shader in program '%s'.", this.registry.get(CometTags.NAME).orElseThrow())
                  )
               );
         }

         if (!shaders.containsKey(ShaderType.Fragment) && !compiledShaders.containsKey(ShaderType.Fragment)) {
            CometRenderer.getExceptionManager()
               .manageException(
                  new IllegalBuilderArgumentException(
                     "program", String.format("Missing fragment shader in program '%s'.", this.registry.get(CometTags.NAME).orElseThrow())
                  )
               );
         }
      }

      return CometCompiler.compileProgram(this.registry);
   }

   public GlProgramSnippet buildSnippet() {
      return new GlProgramSnippet(this.registry);
   }
}
