package com.ferra13671.cometrenderer.buffer.allocator;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.exceptions.impl.AllocatorOverflowException;
import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.MemoryUtil.MemoryAllocator;

public class Allocator implements IAllocator {
   private static final MemoryAllocator ALLOCATOR = MemoryUtil.getAllocator(false);
   private long pointer;
   private long offset;
   private final int size;

   public Allocator(int size) {
      this.pointer = ALLOCATOR.malloc(size);
      this.size = size;
   }

   @Override
   public long allocate(int size) {
      if (this.offset + size > this.size) {
         CometRenderer.getExceptionManager().manageException(new AllocatorOverflowException(size, this.size, this.size - this.offset));
      }

      long address = this.offset;
      this.offset += size;
      return Math.addExact(this.pointer, address);
   }

   @Override
   public boolean isEmpty() {
      return this.offset == 0L;
   }

   @Override
   public ByteBuffer getBuffer() {
      return MemoryUtil.memByteBuffer(this.pointer, (int)this.offset);
   }

   @Override
   public void close() {
      ALLOCATOR.free(this.pointer);
      this.pointer = 0L;
   }

   public static int beginPooling() {
      return 0;
   }

   public static void endPooling(int var0) {
   }

   public static void releasePool() {
   }
}
