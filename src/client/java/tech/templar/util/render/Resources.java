package tech.templar.util.render;
import tech.templar.render.TextureRelease;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;

public final class Resources implements AutoCloseable {
   public final GpuDevice device;
   public final Runnable beforeMutation;
   public final Map<Integer, TextureRelease> textures = new HashMap<>();
   public final IdentityHashMap<GpuTextureView, Integer> borrowed = new IdentityHashMap<>();
   public final Map<Integer, GpuBuffer> buffers = new HashMap<>();
   public final Map<Integer, GpuBufferSlice> transientVertices = new HashMap<>();
   public int transientUploadDepth;
   public int nextHandle = 1;
   public boolean closed;

   public Resources(GpuDevice device) {
      this(device, () -> {});
   }

   public Resources(GpuDevice device, Runnable beforeMutation) {
      this.device = Objects.requireNonNull(device);
      this.beforeMutation = Objects.requireNonNull(beforeMutation);
   }

   public int newHandle() {
      if (this.closed) {
         throw new IllegalStateException("CRM native resources are closed");
      } else if (this.nextHandle == Integer.MAX_VALUE) {
         throw new IllegalStateException("CRM handle space exhausted");
      } else {
         return this.nextHandle++;
      }
   }

   public int borrowTexture(GpuTextureView view) {
      Objects.requireNonNull(view);
      this.pruneBorrowedTextures();
      Integer existing = this.borrowed.get(view);
      if (existing != null) {
         return existing;
      }

      int handle = this.newHandle();
      this.textures.put(handle, new TextureRelease(view, false));
      this.borrowed.put(view, handle);
      return handle;
   }

   public void allocateTexture(int handle, GpuFormat format, int width, int height) {
      if (this.closed) {
         throw new IllegalStateException("CRM native resources are closed");
      }

      if (handle > 0 && handle < this.nextHandle) {
         if (this.textures.containsKey(handle)) {
            this.beforeMutation.run();
         }

         GpuTexture texture = this.device.createTexture("CRM texture " + handle, 15, format, width, height, 1, 1);

         GpuTextureView view;
         try {
            view = this.device.createTextureView(texture);
         } catch (RuntimeException | Error failure) {
            texture.close();
            throw failure;
         }

         TextureRelease previous = this.textures.put(handle, new TextureRelease(view, true));
         if (previous != null) {
            this.borrowed.remove(previous.view());
            previous.release();
         }
      } else {
         throw new IllegalArgumentException("Unknown CRM handle " + handle);
      }
   }

   public GpuTextureView texture(int handle) {
      TextureRelease texture = this.textures.get(handle);
      if (texture != null && !texture.view().isClosed() && !texture.view().texture().isClosed()) {
         return texture.view();
      } else {
         throw new IllegalStateException("Missing or closed CRM texture " + handle);
      }
   }

   public void deleteTexture(int handle) {
      if (this.textures.containsKey(handle)) {
         this.beforeMutation.run();
      }

      TextureRelease texture = this.textures.remove(handle);
      if (texture != null) {
         this.borrowed.remove(texture.view());
         texture.release();
      }
   }

   public void uploadTexture(int handle, int x, int y, int width, int height, ByteBuffer pixels) {
      this.beforeMutation.run();
      this.device.createCommandEncoder().writeToTexture(this.texture(handle).texture(), pixels, 0, 0, x, y, width, height);
   }

   public void allocateBuffer(int handle, int usage, ByteBuffer data) {
      if (this.transientUploadDepth <= 0 || (usage & -9) != 32 || !data.hasRemaining()) {
         this.replaceBuffer(handle, this.device.createBuffer(() -> "CRM buffer " + handle, usage, data));
      } else if (!this.closed && handle > 0 && handle < this.nextHandle) {
         GpuBufferSlice slice = this.device.createCommandEncoder().transientMemory().uploadGpu(data.duplicate(), 4L, usage);
         if (this.buffers.containsKey(handle)) {
            this.beforeMutation.run();
         }

         GpuBuffer previous = this.buffers.remove(handle);
         if (previous != null) {
            previous.close();
         }

         this.transientVertices.put(handle, slice);
      } else {
         throw new IllegalStateException("Invalid CRM buffer handle " + handle);
      }
   }

   public int beginTransientUploads() {
      if (this.closed) {
         throw new IllegalStateException("CRM native resources are closed");
      } else {
         return this.transientUploadDepth++;
      }
   }

   public boolean transientUploads() {
      return this.transientUploadDepth > 0;
   }

   public void restoreTransientUploads(int depth) {
      this.transientUploadDepth = depth;
   }

   public GpuBufferSlice vertexBufferSlice(int handle) {
      GpuBufferSlice slice = this.transientVertices.get(handle);
      return slice != null ? slice : this.buffer(handle).slice();
   }

   public void allocateBuffer(int handle, int usage, long size) {
      this.replaceBuffer(handle, this.device.createBuffer(() -> "CRM buffer " + handle, usage, size));
   }

   public void replaceBuffer(int handle, GpuBuffer replacement) {
      if (!this.closed && handle > 0 && handle < this.nextHandle) {
         try {
            if (this.buffers.containsKey(handle)) {
               this.beforeMutation.run();
            }
         } catch (RuntimeException | Error failure) {
            replacement.close();
            throw failure;
         }

         GpuBuffer previous = this.buffers.put(handle, replacement);
         this.transientVertices.remove(handle);
         if (previous != null) {
            previous.close();
         }
      } else {
         replacement.close();
         throw new IllegalStateException("Invalid CRM buffer handle " + handle);
      }
   }

   public GpuBuffer buffer(int handle) {
      GpuBuffer buffer = this.buffers.get(handle);
      if (buffer != null && !buffer.isClosed()) {
         return buffer;
      } else {
         throw new IllegalStateException("Missing CRM buffer " + handle);
      }
   }

   public void deleteBuffer(int handle) {
      if (this.buffers.containsKey(handle)) {
         this.beforeMutation.run();
      }

      this.transientVertices.remove(handle);
      GpuBuffer buffer = this.buffers.remove(handle);
      if (buffer != null) {
         buffer.close();
      }
   }

   public void pruneBorrowedTextures() {
      this.borrowed.entrySet().removeIf(entry -> {
         if (!entry.getKey().isClosed() && !entry.getKey().texture().isClosed()) {
            return false;
         }

         this.textures.remove(entry.getValue());
         return true;
      });
   }

   public int textureCount() {
      return this.textures.size();
   }

   public int bufferCount() {
      return this.buffers.size() + this.transientVertices.size();
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         this.buffers.values().forEach(GpuBuffer::close);
         this.buffers.clear();
         this.transientVertices.clear();
         this.transientUploadDepth = 0;
         this.textures.values().forEach(TextureRelease::release);
         this.textures.clear();
         this.borrowed.clear();
      }
   }
}
