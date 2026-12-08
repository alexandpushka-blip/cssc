package com.ferra13671.cometrenderer.plugins.bettercompiler;

import com.ferra13671.cometrenderer.CometLoader;
import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.exceptions.impl.DoubleUniformAdditionException;
import com.ferra13671.cometrenderer.glsl.GlProgramSnippet;
import com.ferra13671.cometrenderer.glsl.compiler.GlslContent;
import com.ferra13671.cometrenderer.glsl.compiler.GlslFileEntry;
import com.ferra13671.cometrenderer.glsl.uniform.GlUniform;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.plugins.bettercompiler.processors.ShaderLibraryProcessor;
import com.ferra13671.cometrenderer.utils.Builder;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import java.util.Collections;
import java.util.HashMap;
import lombok.NonNull;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "2.5")
public class GlShaderLibraryBuilder<T> extends Builder<GlslFileEntry> {
   private String name;
   private T libraryPath;
   private boolean singleIncludeOnly = false;
   private final HashMap<String, UniformType<?>> uniforms = new HashMap<>();
   private final CometLoader<T> loader;

   public GlShaderLibraryBuilder(CometLoader<T> loader, GlProgramSnippet... snippets) {
      super("shader library");

      for (GlProgramSnippet snippet : snippets) {
         snippet.registry().get(CometTags.UNIFORMS).orElseThrow().forEach(this::uniform);
      }

      this.loader = loader;
   }

   public GlShaderLibraryBuilder<T> name(String name) {
      this.name = name;
      return this;
   }

   @NonNull
   public GlShaderLibraryBuilder<T> library(T libraryPath) {
      this.libraryPath = libraryPath;
      return this;
   }

   public GlShaderLibraryBuilder<T> singleIncludeOnly() {
      this.singleIncludeOnly = true;
      return this;
   }

   @NonNull
   public <S extends GlUniform> GlShaderLibraryBuilder<T> uniform(String name, UniformType<S> uniformType) {
      if (this.uniforms.containsKey(name)) {
         CometRenderer.getExceptionManager().manageException(new DoubleUniformAdditionException(name));
      }

      this.uniforms.put(name, uniformType);
      return this;
   }

   @NonNull
   public GlShaderLibraryBuilder<T> sampler(String name) {
      this.uniform(name, UniformType.SAMPLER);
      return this;
   }

   public GlslFileEntry build() {
      this.assertNotNull(this.name, "name");
      this.assertNotNull(this.libraryPath, "library path");
      Registry registry = new Registry();
      registry.setImmutable(CometTags.UNIFORMS, Collections.unmodifiableMap(this.uniforms));
      registry.setImmutable(ShaderLibraryProcessor.SINGLE_INCLUDE_ONLY, this.singleIncludeOnly);
      return new GlslFileEntry(this.name, GlslContent.fromString(this.loader.getContent(this.libraryPath)), "SHADER_LIB", registry);
   }
}
