package tech.templar.render;
import tech.templar.render.core.VertexFormat;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.platform.PolygonMode;
import com.mojang.blaze3d.shaders.UniformType;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;

public final class PipelineBuilder {
   public static final com.mojang.blaze3d.vertex.VertexFormat EMPTY_VERTEX_FORMAT = com.mojang.blaze3d.vertex.VertexFormat.builder(0).build();
   public static final Snippet PROJECTION_SNIPPET = RenderPipeline.builder(new Snippet[0]).withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION).buildSnippet();
   public final Builder delegate;
   public final com.mojang.blaze3d.pipeline.BindGroupLayout.Builder layout = BindGroupLayout.builder();
   public final Set<String> boundResources = new HashSet<>();
   public boolean layoutDirty;
   public CompareOp depthCompare = CompareOp.GREATER_THAN_OR_EQUAL;
   public boolean depthWrite = true;
   public boolean depthDirty;
   public float depthBiasScale;
   public float depthBiasConstant;
   public Optional<BlendFunction> blend = Optional.empty();
   public int writeMask = 15;
   public boolean colorDirty;
   public GpuFormat colorFormat = GpuFormat.RGBA8_UNORM;

   public PipelineBuilder withColorFormat(GpuFormat gpuFormat) {
      this.colorFormat = gpuFormat;
      this.colorDirty = true;
      return this;
   }

   public PipelineBuilder withPolygonMode(PolygonMode polygonMode) {
      this.delegate.withPolygonMode(polygonMode);
      return this;
   }

   public PipelineBuilder(Snippet... snippets) {
      this.delegate = RenderPipeline.builder(snippets);

      for (Snippet snippet : snippets) {
         snippet.bindGroupLayouts().ifPresent(list -> list.forEach(bindGroupLayout -> {
            this.boundResources.addAll(bindGroupLayout.getSamplers());
            bindGroupLayout.getUniforms().forEach(uniformDescription -> this.boundResources.add(uniformDescription.name()));
         }));
         snippet.depthStencilState().ifPresent(depthStencilState -> {
            this.depthCompare = depthStencilState.depthTest();
            this.depthWrite = depthStencilState.writeDepth();
            this.depthBiasScale = depthStencilState.depthBiasScaleFactor();
            this.depthBiasConstant = depthStencilState.depthBiasConstant();
         });
         if (snippet.colorTargetStates() != null && snippet.activeColorTargetStateCount() > 0 && snippet.colorTargetStates()[0] != null) {
            this.colorFormat = snippet.colorTargetStates()[0].format();
            this.blend = snippet.colorTargetStates()[0].blendFunction();
            this.writeMask = snippet.colorTargetStates()[0].writeMask();
         }
      }
   }

   public static PipelineBuilder builder(Snippet... snippets) {
      return new PipelineBuilder(snippets);
   }

   public PipelineBuilder withDepthCompare(CompareOp compareOp) {
      this.depthCompare = compareOp;
      this.depthDirty = true;
      return this;
   }

   public PipelineBuilder withColorWrite(boolean flag2, boolean flag) {
      this.writeMask = (flag2 ? 7 : 0) | (flag ? 8 : 0);
      this.colorDirty = true;
      return this;
   }

   public PipelineBuilder withDepthBias(float floatValue2, float floatValue) {
      this.depthBiasScale = floatValue2;
      this.depthBiasConstant = floatValue;
      this.depthDirty = true;
      return this;
   }

   public RenderPipeline build() {
      this.applyState();
      return this.delegate.build();
   }

   public PipelineBuilder withShaderDefineFloat(String text, float floatValue) {
      this.delegate.withShaderDefine(text, floatValue);
      return this;
   }

   public void applyState() {
      if (this.layoutDirty) {
         this.delegate.withBindGroupLayout(this.layout.build());
         this.layoutDirty = false;
      }

      if (this.depthDirty) {
         this.delegate
            .withDepthStencilState(
               this.depthCompare == CompareOp.ALWAYS_PASS
                  ? Optional.empty()
                  : Optional.of(new DepthStencilState(this.depthCompare, this.depthWrite, this.depthBiasScale, this.depthBiasConstant))
            );
      }

      if (this.colorDirty) {
         this.delegate.withColorTargetState(new ColorTargetState(this.blend, this.colorFormat, this.writeMask));
      }
   }

   public PipelineBuilder withCull(boolean flag) {
      this.delegate.withCull(flag);
      return this;
   }

   public PipelineBuilder withLocationString(String text) {
      this.delegate.withLocation(text);
      return this;
   }

   public PipelineBuilder withoutBlend() {
      this.blend = Optional.empty();
      this.colorDirty = true;
      return this;
   }

   public Snippet buildSnippet() {
      this.applyState();
      return this.delegate.buildSnippet();
   }

   public PipelineBuilder withUniform(String text, UniformType uniformType) {
      if (this.boundResources.add(text)) {
         this.layout.withUniform(text, uniformType);
         this.layoutDirty = true;
      }

      return this;
   }

   public PipelineBuilder withFragmentShaderString(String text) {
      this.delegate.withFragmentShader(text);
      return this;
   }

   public PipelineBuilder withBlend(BlendFunction blendFunction) {
      this.blend = Optional.of(blendFunction);
      this.colorDirty = true;
      return this;
   }

   public PipelineBuilder withShaderDefineInt(String text, int value) {
      this.delegate.withShaderDefine(text, value);
      return this;
   }

   public PipelineBuilder withVertexShaderId(Identifier identifier) {
      this.delegate.withVertexShader(identifier);
      return this;
   }

   public PipelineBuilder withShaderDefine(String text) {
      this.delegate.withShaderDefine(text);
      return this;
   }

   public PipelineBuilder withDepthWrite(boolean flag) {
      this.depthWrite = flag;
      this.depthDirty = true;
      return this;
   }

   public PipelineBuilder withVertexShaderString(String text) {
      this.delegate.withVertexShader(text);
      return this;
   }

   public PipelineBuilder withVertexFormat(com.mojang.blaze3d.vertex.VertexFormat vertexFormat, PrimitiveTopology primitiveTopology) {
      if (vertexFormat.getVertexSize() != 0) {
         this.delegate.withVertexBinding(0, vertexFormat);
      }

      this.delegate.withPrimitiveTopology(primitiveTopology);
      return this;
   }

   public PipelineBuilder withFragmentShaderId(Identifier identifier) {
      this.delegate.withFragmentShader(identifier);
      return this;
   }

   public PipelineBuilder withSampler(String text) {
      if (this.boundResources.add(text)) {
         this.layout.withSampler(text);
         this.layoutDirty = true;
      }

      return this;
   }

   public PipelineBuilder withLocationId(Identifier identifier) {
      this.delegate.withLocation(identifier);
      return this;
   }
}
