package com.ferra13671.cometrenderer.buffer.framebuffer;

import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.STABLE, since = "2.0")
public interface Framebuffer {
   void resize(int var1, int var2);

   int getWidth();

   int getHeight();

   int getId();

   void bind(boolean var1);

   int getColorTextureId();

   int getDepthAndStencilTextureId();

   void clearColor();

   void clearDepth();

   void clearStencil();

   void clearAll();

   void delete();
}
