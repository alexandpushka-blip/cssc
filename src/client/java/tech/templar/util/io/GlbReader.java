package tech.templar.util.io;
import tech.templar.world.AssetPath;
import tech.templar.world.Path;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.channels.FileChannel.MapMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.Set;

public final class GlbReader {
   public static final long MAX_FILE_BYTES = 536870912L;
   public static final int GLB_MAGIC = 1179937895;
   public static final int JSON_CHUNK = 1313821514;
   public static final int BIN_CHUNK = 5130562;
   public static final Set<String> SUPPORTED_REQUIRED_EXTENSIONS = Set.of("KHR_mesh_quantization");

   public static Asset read(java.nio.file.Path path) throws IOException {
      long size = Files.size(path);
      if (size >= 12L && size <= 536870912L) {
         try (FileChannel channel = FileChannel.open(path, StandardOpenOption.READ)) {
            ByteBuffer mapped = channel.map(MapMode.READ_ONLY, 0L, size);
            return read(mapped, digest(mapped.duplicate()));
         }
      } else {
         throw new IOException("GLB must be between 12 bytes and 512 MiB");
      }
   }

   public static Asset read(byte[] bytes) throws IOException {
      if (bytes != null && bytes.length >= 12 && bytes.length <= 536870912L) {
         return read(ByteBuffer.wrap(bytes).asReadOnlyBuffer(), AssetPath.fromContent(bytes));
      } else {
         throw new IOException("GLB must be between 12 bytes and 512 MiB");
      }
   }

   public static Asset read(ByteBuffer input, AssetPath id) throws IOException {
      ByteBuffer file = input.slice().order(ByteOrder.LITTLE_ENDIAN);
      require(file.remaining() >= 12 && file.getInt() == 1179937895, "Invalid GLB magic");
      require(file.getInt() == 2, "Only glTF 2.0 GLB is supported");
      require(file.getInt() == file.limit(), "GLB declared length does not match file length");
      JsonObject json = null;
      ByteBuffer binary = null;

      while (file.hasRemaining()) {
         require(file.remaining() >= 8, "Truncated GLB chunk header");
         int length = file.getInt();
         int type = file.getInt();
         require(length >= 0 && length <= file.remaining() && (length & 3) == 0, "Invalid GLB chunk length");
         ByteBuffer chunk = file.slice().order(ByteOrder.LITTLE_ENDIAN);
         chunk.limit(length);
         file.position(file.position() + length);
         if (type == 1313821514) {
            require(json == null, "GLB contains multiple JSON chunks");
            byte[] data = new byte[chunk.remaining()];
            chunk.get(data);
            int end = data.length;

            while (end > 0 && (data[end - 1] == 32 || data[end - 1] == 0)) {
               end--;
            }

            try {
               json = JsonParser.parseString(new String(data, 0, end, StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (RuntimeException failure) {
               throw new IOException("Invalid GLB JSON: " + failure.getMessage(), failure);
            }
         } else if (type == 5130562) {
            require(binary == null, "GLB contains multiple BIN chunks");
            binary = chunk.asReadOnlyBuffer().order(ByteOrder.LITTLE_ENDIAN);
         }
      }

      require(json != null, "GLB has no JSON chunk");
      require(binary != null, "GLB has no BIN chunk");
      validateVersion(json);
      validateRequiredExtensions(json);

      try {
         return new AssetParser(json, binary, id).parse();
      } catch (IOException failure) {
         throw failure;
      } catch (RuntimeException malformed) {
         throw new IOException("Invalid GLB data: " + malformed.getMessage(), malformed);
      }
   }

   public static void validateVersion(JsonObject json) throws IOException {
      JsonObject asset = object(json, "asset", true);
      String version = string(asset, "version", "");
      require(version.startsWith("2."), "Asset version must be glTF 2.0");
      String minimum = string(asset, "minVersion", "2.0");
      require(minimum.compareTo("2.0") <= 0, "Asset requires a newer glTF version: " + minimum);
   }

   public static void validateRequiredExtensions(JsonObject json) throws IOException {
      for (JsonElement extension : array(json, "extensionsRequired")) {
         String name = extension.getAsString();
         require(SUPPORTED_REQUIRED_EXTENSIONS.contains(name), "Unsupported required glTF extension: " + name);
      }
   }

   public static int components(String type) throws IOException {
      String text = type;
      byte data = -1;
      switch (text.hashCode()) {
         case -1854860308:
            if (text.equals("SCALAR")) {
               boolean flag = false;
               return 1;
            }
            break;
         case 2359028:
            if (text.equals("MAT4")) {
               data = 4;
            }
            break;
         case 2630462:
            if (text.equals("VEC2")) {
               boolean localFlag = true;
               return 2;
            }
            break;
         case 2630463:
            if (text.equals("VEC3")) {
               data = 2;
               return 3;
            }
            break;
         case 2630464:
            if (text.equals("VEC4")) {
               data = 3;
               return 4;
            }
      }

      switch (data) {
         case 0:
            return 1;
         case 1:
            return 2;
         case 2:
            return 3;
         case 3:
            return 4;
         case 4:
            return 16;
         default:
            throw new IOException("Unsupported accessor shape: " + type);
      }
   }

   public static int componentBytes(int component) {
      return switch (component) {
         case 5120, 5121 -> 1;
         case 5122, 5123 -> 2;
         default -> 0;
         case 5125, 5126 -> 4;
      };
   }

   public static int[] sequential(int count) {
      int[] result = new int[count];
      int i = 0;

      while (i < count) {
         result[i] = i++;
      }

      return result;
   }

   public static float[] expandRgb(float[] rgb, int count) {
      float[] rgba = new float[count * 4];

      for (int i = 0; i < count; i++) {
         System.arraycopy(rgb, i * 3, rgba, i * 4, 3);
         rgba[i * 4 + 3] = 1.0F;
      }

      return rgba;
   }

   public static void checkAttributeLength(float[] values, int vertices, int components, String label) throws IOException {
      require(values.length == vertices * components, label + " count does not match vertex count");
   }

   public static long integer(JsonObject object, String key, long fallback) throws IOException {
      if (!object.has(key)) {
         return fallback;
      }

      try {
         return object.get(key).getAsLong();
      } catch (RuntimeException failure) {
         throw new IOException("Invalid integer '" + key + "'", failure);
      }
   }

   public static String string(JsonObject object, String key, String fallback) {
      return object.has(key) ? object.get(key).getAsString() : fallback;
   }

   public static float number(JsonObject object, String key, float fallback) throws IOException {
      if (!object.has(key)) {
         return fallback;
      }

      float value = object.get(key).getAsFloat();
      require(Float.isFinite(value), "Non-finite material number '" + key + "'");
      return value;
   }

   public static boolean bool(JsonObject object, String key, boolean fallback) {
      return object.has(key) ? object.get(key).getAsBoolean() : fallback;
   }

   public static JsonObject object(JsonObject parent, String key, boolean required) throws IOException {
      if (!parent.has(key)) {
         require(!required, "Missing object '" + key + "'");
         return null;
      }

      try {
         return parent.getAsJsonObject(key);
      } catch (RuntimeException failure) {
         throw new IOException("Invalid object '" + key + "'", failure);
      }
   }

   public static JsonArray array(JsonObject parent, String key) throws IOException {
      if (!parent.has(key)) {
         return new JsonArray();
      }

      try {
         return parent.getAsJsonArray(key);
      } catch (RuntimeException failure) {
         throw new IOException("Invalid array '" + key + "'", failure);
      }
   }

   public static float[] floatArray(JsonElement element, int expected, String label) throws IOException {
      return floatArray(element, expected, label, null);
   }

   public static float[] floatArray(JsonElement element, int expected, String label, float[] fallback) throws IOException {
      if (element == null) {
         return fallback == null ? new float[expected] : (float[])fallback.clone();
      }

      JsonArray array;
      try {
         array = element.getAsJsonArray();
      } catch (RuntimeException failure) {
         throw new IOException("Invalid " + label, failure);
      }

      require(expected < 0 || array.size() == expected, "Invalid " + label + " width");
      float[] result = new float[array.size()];

      for (int i = 0; i < result.length; i++) {
         result[i] = array.get(i).getAsFloat();
         require(Float.isFinite(result[i]), label + " contains NaN or infinity");
      }

      return result;
   }

   public static ByteBuffer slice(ByteBuffer source, int offset, int length) throws IOException {
      require(offset >= 0 && length >= 0 && (long)offset + length <= source.limit(), "Binary range is out of bounds");
      ByteBuffer result = source.duplicate().order(ByteOrder.LITTLE_ENDIAN);
      result.position(offset).limit(offset + length);
      return result.slice().order(ByteOrder.LITTLE_ENDIAN).asReadOnlyBuffer();
   }

   public static AssetPath digest(ByteBuffer source) throws IOException {
      try {
         MessageDigest digest = MessageDigest.getInstance("SHA-256");
         digest.update(source);
         StringBuilder value = new StringBuilder(64);

         for (byte part : digest.digest()) {
            value.append(String.format(Locale.ROOT, "%02x", part & 255));
         }

         return new AssetPath(value.toString());
      } catch (NoSuchAlgorithmException impossible) {
         throw new IOException("SHA-256 unavailable", impossible);
      }
   }

   public static void require(boolean condition, String message) throws IOException {
      if (!condition) {
         throw new IOException(message);
      }
   }
}
