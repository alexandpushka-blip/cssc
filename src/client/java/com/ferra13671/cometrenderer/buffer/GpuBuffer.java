package com.ferra13671.cometrenderer.buffer;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.NativeHooks;
import com.ferra13671.cometrenderer.utils.Bindable;
import java.nio.ByteBuffer;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "1.7.1")
public class GpuBuffer implements Bindable, AutoCloseable {
   private final int id;
   private final BufferUsage usage;
   private final BufferTarget target;
   private boolean closed = false;

   public GpuBuffer(ByteBuffer data, BufferUsage usage, BufferTarget target, boolean meshBuffer) {
      this(usage, target);
      if (meshBuffer) {
         CometRenderer.getDevice().getMeshBufferManager().allocateMeshBuffer(this, data);
      } else {
         CometRenderer.getDevice().getDirectStateManager().bufferData(this, data);
      }
   }

   public GpuBuffer(int capacity, BufferUsage usage, BufferTarget target) {
      this(usage, target);
      CometRenderer.getDevice().getDirectStateManager().bufferData(this, capacity);
   }

   private GpuBuffer(BufferUsage usage, BufferTarget target) {
      this.id = CometRenderer.getDevice().getDirectStateManager().createBuffer();
      this.usage = usage;
      this.target = target;
   }

   @Override
   public void bind() {
   }

   @Override
   public void unbind() {
   }

   @Override
   public void close() {
      NativeHooks.closeBuffer(this);
      if (!this.closed) {
         NativeHooks.deleteBuffers(this.id);
      }

      this.closed = true;
   }

   @Generated
   public int getId() {
      return this.id;
   }

   @Generated
   public BufferUsage getUsage() {
      return this.usage;
   }

   @Generated
   public BufferTarget getTarget() {
      return this.target;
   }
}
