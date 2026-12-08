package com.ferra13671.cometrenderer.buffer.allocator;

import java.nio.ByteBuffer;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "2.1")
public interface IAllocator {
   long allocate(int var1);

   boolean isEmpty();

   ByteBuffer getBuffer();

   void close();
}
