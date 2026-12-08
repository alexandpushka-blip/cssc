package com.ferra13671.gltextureutils.controller;

import java.nio.ByteBuffer;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "1.0")
public interface GLController {
   void run(Runnable var1);

   int genTexId();

   void deleteTexture(int var1);

   void bindTexture(int var1);

   void texParameter(int var1, int var2, int var3);

   void texParameter(int var1, int var2, float var3);

   void texImage2D(int var1, int var2, int var3, int var4, int var5, int var6, int var7, int var8, ByteBuffer var9);

   void texSubImage2D(int var1, int var2, int var3, int var4, int var5, int var6, int var7, int var8, long var9);

   void copyTexSubImage2D(int var1, int var2, int var3, int var4, int var5, int var6, int var7, int var8);

   void getTexImage(int var1, int var2, int var3, int var4, ByteBuffer var5);

   void pixelStore(int var1, int var2);
}
