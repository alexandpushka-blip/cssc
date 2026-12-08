package tech.templar.util.render;

import com.ferra13671.gltextureutils.controller.GLController;
import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryUtil;

public final class GlStateController implements GLController {
   public int boundTexture;
   public int alignment = 4;
   public int rowLength;
   public int skipRows;
   public int skipPixels;

   public void run(Runnable runnable) {
      RenderSystem.assertOnRenderThread();
      runnable.run();
   }

   public int genTexId() {
      return CrmRuntime.nextId();
   }

   public void deleteTexture(int id) {
      CrmRuntime.resources().deleteTexture(id);
   }

   public void bindTexture(int id) {
      this.boundTexture = id;
   }

   public void texParameter(int target, int pname, int param) {
      if (pname == 10240 || pname == 10241) {
         CrmRuntime.samplerFiltering(this.boundTexture, param);
      } else if (pname == 10242 || pname == 10243) {
         CrmRuntime.samplerWrapping(this.boundTexture, pname == 10242 ? 0 : 1, param);
      }
   }

   public void texParameter(int target, int pname, float param) {
      this.texParameter(target, pname, (int)param);
   }

   public void texImage2D(int target, int level, int internalFormat, int width, int height, int border, int format, int type, ByteBuffer pixels) {
      if (level == 0 && border == 0) {
         CrmRuntime.resources()
            .allocateTexture(this.boundTexture, format != 6402 && format != 34041 ? GpuFormat.RGBA8_UNORM : GpuFormat.D32_FLOAT, width, height);
         if (pixels != null) {
            this.upload(0, 0, width, height, format, type, pixels);
         }
      } else {
         throw new IllegalArgumentException("CRM textures use a single mip and no border");
      }
   }

   public void texSubImage2D(int target, int level, int x, int y, int width, int height, int format, int type, long pixels) {
      if (level != 0) {
         throw new IllegalArgumentException("CRM mip " + level);
      }

      int components = format == 6407 ? 3 : 4;
      int stride = ((this.rowLength == 0 ? width : this.rowLength) * components + this.alignment - 1) / this.alignment * this.alignment;
      int length = Math.addExact(Math.multiplyExact(this.skipRows + height - 1, stride), Math.multiplyExact(this.skipPixels + width, components));
      this.upload(x, y, width, height, format, type, MemoryUtil.memByteBuffer(pixels, length));
   }

   public void upload(int x, int y, int width, int height, int format, int type, ByteBuffer source) {
      if ((format == 6407 || format == 6408) && type == 5121) {
         int components = format == 6407 ? 3 : 4;
         int stride = ((this.rowLength == 0 ? width : this.rowLength) * components + this.alignment - 1) / this.alignment * this.alignment;
         if (components == 4 && stride == width * 4 && this.skipRows == 0 && this.skipPixels == 0) {
            CrmRuntime.resources().uploadTexture(this.boundTexture, x, y, width, height, source);
         } else {
            ByteBuffer rgba = MemoryUtil.memAlloc(Math.multiplyExact(Math.multiplyExact(width, height), 4));

            try {
               for (int row = 0; row < height; row++) {
                  for (int column = 0; column < width; column++) {
                     int start = source.position() + (row + this.skipRows) * stride + (column + this.skipPixels) * components;
                     rgba.put(source.get(start)).put(source.get(start + 1)).put(source.get(start + 2));
                     rgba.put(components == 4 ? source.get(start + 3) : -1);
                  }
               }

               rgba.flip();
               CrmRuntime.resources().uploadTexture(this.boundTexture, x, y, width, height, rgba);
            } finally {
               MemoryUtil.memFree(rgba);
            }
         }
      } else {
         throw new IllegalArgumentException("CRM image upload format " + format + "/" + type);
      }
   }

   public void copyTexSubImage2D(int target, int level, int destX, int destY, int x, int y, int width, int height) {
      RenderSystem.getDevice()
         .createCommandEncoder()
         .copyTextureToTexture(
            CrmRuntime.colorTarget().texture(), CrmRuntime.resources().texture(this.boundTexture).texture(), level, destX, destY, x, y, width, height
         );
   }

   public static void copy(int source, int destination, int sourceX, int sourceY, int destinationX, int destinationY, int width, int height) {
      RenderSystem.getDevice()
         .createCommandEncoder()
         .copyTextureToTexture(
            CrmRuntime.resources().texture(source).texture(),
            CrmRuntime.resources().texture(destination).texture(),
            0,
            destinationX,
            destinationY,
            sourceX,
            sourceY,
            width,
            height
         );
   }

   public void getTexImage(int target, int level, int format, int type, ByteBuffer pixels) {
      throw new UnsupportedOperationException("Synchronous texture readback is unavailable; CRM image copies use GPU-to-GPU copies");
   }

   public void pixelStore(int pname, int param) {
      switch (pname) {
         case 3314:
            this.rowLength = param;
            break;
         case 3315:
            this.skipRows = param;
            break;
         case 3316:
            this.skipPixels = param;
            break;
         case 3317:
            if (param != 1 && param != 2 && param != 4 && param != 8) {
               throw new IllegalArgumentException("Pixel alignment");
            }

            this.alignment = param;
            break;
         default:
            throw new IllegalArgumentException("CRM pixel store " + pname);
      }
   }
}
