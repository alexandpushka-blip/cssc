package tech.templar.features.command;

import com.mojang.blaze3d.IndexType;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.Arrays;

public final class Command {
   public RenderPipeline pipeline;
   public GpuBufferSlice vertices;
   public GpuBuffer indices;
   public IndexType indexType;
   public int vertexCount;
   public String[] uniformNames = new String[4];
   public String[] samplerNames = new String[4];
   public GpuBufferSlice[] uniforms = new GpuBufferSlice[4];
   public GpuTextureView[] textures = new GpuTextureView[4];
   public GpuSampler[] samplers = new GpuSampler[4];
   public int uniformCount;
   public int samplerCount;
   public boolean scissor;
   public int x;
   public int y;
   public int width;
   public int height;

   public void setUniform(String name, GpuBuffer buffer) {
      this.setUniform(name, buffer.slice());
   }

   public void setUniform(String name, GpuBufferSlice slice) {
      if (this.uniformCount == this.uniforms.length) {
         this.uniforms = Arrays.copyOf(this.uniforms, this.uniformCount * 2);
         this.uniformNames = Arrays.copyOf(this.uniformNames, this.uniformCount * 2);
      }

      this.uniformNames[this.uniformCount] = name;
      this.uniforms[this.uniformCount++] = slice;
   }

   public void bindTexture(String name, GpuTextureView texture, GpuSampler sampler) {
      if (this.samplerCount == this.samplers.length) {
         this.textures = Arrays.copyOf(this.textures, this.samplerCount * 2);
         this.samplers = Arrays.copyOf(this.samplers, this.samplerCount * 2);
         this.samplerNames = Arrays.copyOf(this.samplerNames, this.samplerCount * 2);
      }

      this.samplerNames[this.samplerCount] = name;
      this.textures[this.samplerCount] = texture;
      this.samplers[this.samplerCount++] = sampler;
   }

   public void enableScissor(int x, int y, int width, int height) {
      this.scissor = true;
      this.x = x;
      this.y = y;
      this.width = width;
      this.height = height;
   }

    public void render(RenderPass pass) {
       try (var profile = tech.templar.render.UiProfiler.sampleNative(this.pipeline)) {
          this.renderProfiled(pass);
       }
    }

    private void renderProfiled(RenderPass pass) {
      pass.setPipeline(this.pipeline);
      pass.setVertexBuffer(0, this.vertices);

      for (int i = 0; i < this.uniformCount; i++) {
         pass.setUniform(this.uniformNames[i], this.uniforms[i]);
      }

      for (int i = 0; i < this.samplerCount; i++) {
         pass.bindTexture(this.samplerNames[i], this.textures[i], this.samplers[i]);
      }

      if (this.scissor) {
         pass.enableScissor(this.x, this.y, this.width, this.height);
      } else {
         pass.disableScissor();
      }

      if (this.indices != null) {
         pass.setIndexBuffer(this.indices, this.indexType);
         pass.drawIndexed(this.vertexCount, 1, 0, 0, 0);
      } else {
         pass.draw(this.vertexCount, 1, 0, 0);
      }
   }

   public void clear() {
      this.pipeline = null;
      this.vertices = null;
      this.indices = null;
      this.indexType = null;
      Arrays.fill(this.uniforms, 0, this.uniformCount, null);
      Arrays.fill(this.uniformNames, 0, this.uniformCount, null);
      Arrays.fill(this.textures, 0, this.samplerCount, null);
      Arrays.fill(this.samplers, 0, this.samplerCount, null);
      Arrays.fill(this.samplerNames, 0, this.samplerCount, null);
      this.uniformCount = this.samplerCount = 0;
      this.scissor = false;
   }
}
