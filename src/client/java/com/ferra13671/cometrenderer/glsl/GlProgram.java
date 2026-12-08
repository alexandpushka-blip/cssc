package com.ferra13671.cometrenderer.glsl;
import tech.templar.util.render.Sampler;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.NativeHooks;
import com.ferra13671.cometrenderer.State;
import com.ferra13671.cometrenderer.exceptions.impl.NoSuchUniformException;
import com.ferra13671.cometrenderer.glsl.uniform.GlUniform;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.BufferUniform;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.SamplerUniform;
import com.ferra13671.cometrenderer.utils.Bindable;
import com.ferra13671.cometrenderer.utils.Compilable;
import com.ferra13671.cometrenderer.utils.compile.CompileResult;
import com.ferra13671.cometrenderer.utils.compile.CompileStatus;
import java.io.Closeable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Consumer;
import lombok.Generated;
import lombok.NonNull;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;
import tech.templar.util.render.CrmRuntime;

@API(status = Status.MAINTAINED, since = "1.1")
public class GlProgram implements Bindable, Compilable, Closeable {
   private final String name;
   private final int id;
   private final HashSet<GlProgramSnippet> snippets;
   private final HashMap<String, GlUniform> uniformsByName = new HashMap<>();
   private final List<SamplerUniform> samplers = new ArrayList<>();
   @API(status = Status.INTERNAL)
   private int samplersAmount = 0;
   @API(status = Status.INTERNAL)
   private int buffersIndexAmount = 0;
   private final List<GlUniform> updatedUniforms = new ArrayList<>();
   private CompileResult compileResult;

   @API(status = Status.INTERNAL)
   public GlProgram(@NonNull String name, int id, @NonNull HashSet<GlProgramSnippet> snippets) {
      if (name == null) {
         throw new NullPointerException("name is marked non-null but is null");
      }

      if (snippets == null) {
         throw new NullPointerException("snippets is marked non-null but is null");
      }

      this.name = name;
      this.id = id;
      this.snippets = snippets;
   }

   public CompileResult compile(@NonNull Map<String, UniformType<?>> requiredUniforms) {
      if (requiredUniforms == null) {
         throw new NullPointerException("requiredUniforms is marked non-null but is null");
      }

      this.compileResult = CrmRuntime.compile(this);
      if (!this.compileResult.isFailure()) {
         int location = 0;
         for (Entry<String, UniformType<?>> uniformEntry : requiredUniforms.entrySet()) {
            GlUniform uniform = uniformEntry.getValue().uniformCreator().apply(uniformEntry.getKey(), location++, this);
            this.uniformsByName.put(uniformEntry.getKey(), uniform);
            if (uniform instanceof SamplerUniform sampler) {
               this.samplers.add(sampler);
            }
         }
      }

      return this.compileResult;
   }

   @Override
   public CompileResult getCompileResult() {
      return this.compileResult == null ? new CompileResult(CompileStatus.SUCCESSFUL, "") : this.compileResult;
   }

   @Override
   public void close() {
      NativeHooks.closeProgram(this);
      this.compileResult = null;
      this.uniformsByName.clear();
      this.samplers.clear();
   }

   @Override
   public void bind() {
      if (NativeHooks.on()) {
         NativeHooks.bindNative(this, this.updatedUniforms);
      } else {
         State.PROGRAM.bind(this.getId());
         if (!this.updatedUniforms.isEmpty()) {
            for (GlUniform glUniform : this.updatedUniforms) {
               glUniform.upload();
            }

            this.updatedUniforms.clear();
         }
      }
   }

   @Override
   public void unbind() {
   }

   @API(status = Status.INTERNAL)
   public void addUpdatedUniform(GlUniform uniform) {
      this.updatedUniforms.add(uniform);
   }

   @API(status = Status.STABLE, since = "1.6")
   public <T extends GlUniform> T getUniform(String name, UniformType<T> type) {
      T uniform = this.getUniformNullable(name, type);
      if (uniform == null) {
         CometRenderer.getExceptionManager().manageException(new NoSuchUniformException(name, this.name));
      }

      return uniform;
   }

   @API(status = Status.MAINTAINED, since = "1.8.3")
   public <T extends GlUniform> void consumeIfUniformPresent(String name, UniformType<T> type, Consumer<T> consumer) {
      T uniform = this.getUniformNullable(name, type);
      if (uniform != null) {
         consumer.accept(uniform);
      }
   }

   @API(status = Status.STABLE, since = "1.6")
   public <T extends GlUniform> T getUniformNullable(String name, UniformType<T> type) {
      return (T)this.uniformsByName.get(name);
   }

   @API(status = Status.MAINTAINED, since = "1.5")
   public SamplerUniform getSampler(int samplerId) {
      SamplerUniform sampler = this.getSamplerNullable(samplerId);
      if (sampler == null) {
         CometRenderer.getExceptionManager().manageException(new NoSuchUniformException("Sampler[" + samplerId + "]", this.name));
      }

      return sampler;
   }

   @API(status = Status.MAINTAINED, since = "1.8.3")
   public void consumerIfSamplerPresent(int samplerId, Consumer<SamplerUniform> consumer) {
      SamplerUniform sampler = this.getSamplerNullable(samplerId);
      if (sampler != null) {
         consumer.accept(sampler);
      }
   }

   @API(status = Status.MAINTAINED, since = "1.8.3")
   public SamplerUniform getSamplerNullable(int samplerId) {
      return this.samplers.get(samplerId);
   }

   @Generated
   public String getName() {
      return this.name;
   }

   @Generated
   public int getId() {
      return this.id;
   }

   @Generated
   public HashSet<GlProgramSnippet> getSnippets() {
      return this.snippets;
   }

   @Generated
   public int getSamplersAmount() {
      return this.samplersAmount;
   }

   @Generated
   public void setSamplersAmount(int samplersAmount) {
      this.samplersAmount = samplersAmount;
   }

   @Generated
   public int getBuffersIndexAmount() {
      return this.buffersIndexAmount;
   }

   @Generated
   public void setBuffersIndexAmount(int buffersIndexAmount) {
      this.buffersIndexAmount = buffersIndexAmount;
   }
}
