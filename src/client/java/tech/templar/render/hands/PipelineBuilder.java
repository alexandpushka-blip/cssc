package tech.templar.render.hands;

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
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;

public final class PipelineBuilder {
   public static final VertexFormat EMPTY_VERTEX_FORMAT = VertexFormat.builder(0).build();
   public static final Snippet PROJECTION_SNIPPET = RenderPipeline.builder(new Snippet[0]).withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION).buildSnippet();
   private final Builder pipelineBuilder;
   private final com.mojang.blaze3d.pipeline.BindGroupLayout.Builder bindGroupLayoutBuilder = BindGroupLayout.builder();
   private final Set<String> declaredNames = new HashSet<>();
   private boolean bindGroupPending;
   private CompareOp depthCompare = CompareOp.GREATER_THAN_OR_EQUAL;
   private boolean depthWrite = true;
   private boolean depthPending;
   private float biasScaleFactor;
   private float biasConstant;
   private Optional<BlendFunction> blend = Optional.empty();
   private int colorMask = 15;
   private boolean colorPending;
   private GpuFormat pixelFormat = GpuFormat.RGBA8_UNORM;

   public PipelineBuilder withPixelFormat(GpuFormat var1) {
      this.pixelFormat = var1;
      this.colorPending = true;
      return this;
   }

   public PipelineBuilder withPolygon(PolygonMode var1) {
      this.pipelineBuilder.withPolygonMode(var1);
      return this;
   }

   private PipelineBuilder(Snippet... var1) {
      this.pipelineBuilder = RenderPipeline.builder(var1);

      for (Snippet var5 : var1) {
         var5.bindGroupLayouts().ifPresent(var1x -> var1x.forEach(var1xx -> {
            this.declaredNames.addAll(var1xx.getSamplers());
            var1xx.getUniforms().forEach(var1xxx -> this.declaredNames.add(var1xxx.name()));
         }));
         var5.depthStencilState().ifPresent(var1x -> {
            this.depthCompare = var1x.depthTest();
            this.depthWrite = var1x.writeDepth();
            this.biasScaleFactor = var1x.depthBiasScaleFactor();
            this.biasConstant = var1x.depthBiasConstant();
         });
         if (var5.colorTargetStates() != null && var5.activeColorTargetStateCount() > 0 && var5.colorTargetStates()[0] != null) {
            this.pixelFormat = var5.colorTargetStates()[0].format();
            this.blend = var5.colorTargetStates()[0].blendFunction();
            this.colorMask = var5.colorTargetStates()[0].writeMask();
         }
      }
   }

   public static PipelineBuilder create(Snippet... var0) {
      return new PipelineBuilder(var0);
   }

   public PipelineBuilder withDepthTest(CompareOp var1) {
      this.depthCompare = var1;
      this.depthPending = true;
      return this;
   }

   public PipelineBuilder withColorMask(boolean var1, boolean var2) {
      this.colorMask = (var1 ? 7 : 0) | (var2 ? 8 : 0);
      this.colorPending = true;
      return this;
   }

   public PipelineBuilder withDepthBias(float var1, float var2) {
      this.biasScaleFactor = var1;
      this.biasConstant = var2;
      this.depthPending = true;
      return this;
   }

   public RenderPipeline buildPipeline() {
      this.applyPending();
      return this.pipelineBuilder.build();
   }

   public PipelineBuilder withDefine(String var1, float var2) {
      this.pipelineBuilder.withShaderDefine(var1, var2);
      return this;
   }

   private void applyPending() {
      if (this.bindGroupPending) {
         this.pipelineBuilder.withBindGroupLayout(this.bindGroupLayoutBuilder.build());
         this.bindGroupPending = false;
      }

      if (this.depthPending) {
         this.pipelineBuilder
            .withDepthStencilState(
               this.depthCompare == CompareOp.ALWAYS_PASS ? Optional.empty() : Optional.of(new DepthStencilState(this.depthCompare, this.depthWrite, this.biasScaleFactor, this.biasConstant))
            );
      }

      if (this.colorPending) {
         this.pipelineBuilder.withColorTargetState(new ColorTargetState(this.blend, this.pixelFormat, this.colorMask));
      }
   }

   public PipelineBuilder withCulling(boolean var1) {
      this.pipelineBuilder.withCull(var1);
      return this;
   }

   public PipelineBuilder withLabel(String var1) {
      this.pipelineBuilder.withLocation(var1);
      return this;
   }

   public PipelineBuilder withoutBlend() {
      this.blend = Optional.empty();
      this.colorPending = true;
      return this;
   }

   public Snippet asSnippet() {
      this.applyPending();
      return this.pipelineBuilder.buildSnippet();
   }

   public PipelineBuilder withUniformBlock(String var1, UniformType var2) {
      if (this.declaredNames.add(var1)) {
         this.bindGroupLayoutBuilder.withUniform(var1, var2);
         this.bindGroupPending = true;
      }

      return this;
   }

   public PipelineBuilder withFragment(String var1) {
      this.pipelineBuilder.withFragmentShader(var1);
      return this;
   }

   public PipelineBuilder withBlend(BlendFunction var1) {
      this.blend = Optional.of(var1);
      this.colorPending = true;
      return this;
   }

   public PipelineBuilder withDefine(String var1, int var2) {
      this.pipelineBuilder.withShaderDefine(var1, var2);
      return this;
   }

   public PipelineBuilder withVertex(Identifier var1) {
      this.pipelineBuilder.withVertexShader(var1);
      return this;
   }

   public PipelineBuilder withDefine(String var1) {
      this.pipelineBuilder.withShaderDefine(var1);
      return this;
   }

   public PipelineBuilder withDepthWrite(boolean var1) {
      this.depthWrite = var1;
      this.depthPending = true;
      return this;
   }

   public PipelineBuilder withVertex(String var1) {
      this.pipelineBuilder.withVertexShader(var1);
      return this;
   }

   public PipelineBuilder withVertexLayout(VertexFormat var1, PrimitiveTopology var2) {
      if (var1.getVertexSize() != 0) {
         this.pipelineBuilder.withVertexBinding(0, var1);
      }

      this.pipelineBuilder.withPrimitiveTopology(var2);
      return this;
   }

   public PipelineBuilder withFragment(Identifier var1) {
      this.pipelineBuilder.withFragmentShader(var1);
      return this;
   }

   public PipelineBuilder withTextureSampler(String var1) {
      if (this.declaredNames.add(var1)) {
         this.bindGroupLayoutBuilder.withSampler(var1);
         this.bindGroupPending = true;
      }

      return this;
   }

   public PipelineBuilder withLocationId(Identifier var1) {
      this.pipelineBuilder.withLocation(var1);
      return this;
   }
}
