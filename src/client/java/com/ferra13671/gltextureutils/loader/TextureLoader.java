package com.ferra13671.gltextureutils.loader;

import com.ferra13671.gltextureutils.ColorMode;
import com.ferra13671.gltextureutils.Utils;
import com.ferra13671.gltextureutils.builder.GLTextureBuilder;
import com.ferra13671.gltextureutils.builder.GLTextureInfo;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.concurrent.atomic.AtomicReference;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryUtil;

@API(status = Status.MAINTAINED, since = "1.6")
public interface TextureLoader<T> {
   TextureLoader<InputStream> INPUT_STREAM = (path, colorMode) -> {
      ByteBuffer buffer = Utils.readStream(path);
      buffer.rewind();
      AtomicReference<GLTextureInfo> glTextureInfo = new AtomicReference<>(null);
      Utils.tryGenerate(buffer, path, memoryStack -> {
         IntBuffer xBuffer = memoryStack.mallocInt(1);
         IntBuffer yBuffer = memoryStack.mallocInt(1);
         IntBuffer channelsBuffer = memoryStack.mallocInt(1);
         ByteBuffer byteBuffer = STBImage.stbi_load_from_memory(buffer, xBuffer, yBuffer, channelsBuffer, colorMode == ColorMode.RGBA ? 4 : 3);
         if (byteBuffer != null) {
            glTextureInfo.set(new GLTextureInfo(byteBuffer, xBuffer.get(0), yBuffer.get(0), true));
         }
      });
      return glTextureInfo.get();
   };
   TextureLoader<FileEntry> FILE_ENTRY = (path, colorMode) -> INPUT_STREAM.load(path.pathMode().streamCreateFunction.apply(path.path()), colorMode);
   TextureLoader<URL> URL = (path, colorMode) -> INPUT_STREAM.load(path.openStream(), colorMode);
   TextureLoader<BufferedImage> BUFFERED_IMAGE = (path, colorMode) -> {
      int[] pixels = new int[path.getWidth() * path.getHeight()];
      path.getRGB(0, 0, path.getWidth(), path.getHeight(), pixels, 0, path.getWidth());
      ByteBuffer byteBuffer = MemoryUtil.memAlloc(path.getWidth() * path.getHeight() * 4);

      for (int y = 0; y < path.getHeight(); y++) {
         for (int x = 0; x < path.getWidth(); x++) {
            int pixel = pixels[y * path.getWidth() + x];
            byteBuffer.put(Utils.getRed(pixel));
            byteBuffer.put(Utils.getGreen(pixel));
            byteBuffer.put(Utils.getBlue(pixel));
            byteBuffer.put(Utils.getAlpha(pixel));
         }
      }

      byteBuffer.flip();
      return new GLTextureInfo(byteBuffer, path.getWidth(), path.getHeight(), false);
   };

   GLTextureInfo load(T var1, ColorMode var2) throws Exception;

   default GLTextureBuilder<T> createTextureBuilder() {
      return new GLTextureBuilder<>(this);
   }
}
