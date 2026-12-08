package tech.templar.util.io;
import tech.templar.util.cache.Duplicate;
import tech.templar.util.render.Animation;
import tech.templar.util.render.Channel;
import tech.templar.util.render.NodeList;
import tech.templar.util.render.Primitive;
import tech.templar.util.system.Accessor;
import tech.templar.util.system.TimeAccessor;
import tech.templar.render.Clip;
import tech.templar.render.Image;
import tech.templar.render.MaterialList;
import tech.templar.render.Pose;
import tech.templar.render.Skin;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class AssetReader {
   public final List<NodeList> nodes;
   public final List<Skin> skins;
   public final List<Primitive> primitives;
   public final List<Clip> animations;
   public final List<MaterialList> materials;
   public final List<byte[]> images;
   public final JsonObject document;
   public final ByteBuffer binary;

   public static AssetReader read(InputStream stream) throws IOException {
      byte[] bytes = stream.readNBytes(268435457);
      if (bytes.length > 268435456) {
         throw new IOException("GLB exceeds the import memory budget");
      }

      try {
         ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
         require(buffer.remaining() >= 12 && buffer.getInt() == 1179937895, "Not a GLB file");
         require(buffer.getInt() == 2 && buffer.getInt() == bytes.length, "Invalid GLB header");
         JsonObject document = null;
         ByteBuffer binary = null;

         while (buffer.hasRemaining()) {
            require(buffer.remaining() >= 8, "Truncated GLB chunk");
            int size = buffer.getInt();
            int type = buffer.getInt();
            require(size >= 0 && size <= buffer.remaining() && size % 4 == 0, "Invalid GLB chunk size");
            ByteBuffer chunk = buffer.slice(buffer.position(), size).order(ByteOrder.LITTLE_ENDIAN);
            buffer.position(buffer.position() + size);
            if (type == 1313821514) {
               require(document == null, "Duplicate GLB JSON chunk");
               byte[] json = new byte[size];
               chunk.get(json);
               document = JsonParser.parseString(new String(json, StandardCharsets.UTF_8)).getAsJsonObject();
            } else if (type == 5130562) {
               require(binary == null, "Duplicate GLB binary chunk");
               binary = chunk;
            }
         }

         require(document != null && binary != null, "Missing GLB chunks");
         return new AssetReader(document, binary);
      } catch (RuntimeException exception) {
         throw new IOException("Invalid rigged GLB: " + exception.getMessage(), exception);
      }
   }

   public AssetReader(JsonObject document, ByteBuffer binary) {
      this.document = document;
      this.binary = binary;
      JsonArray nodeArray = array(document, "nodes");
      int[] parents = new int[nodeArray.size()];
      Arrays.fill(parents, -1);

      for (int i = 0; i < nodeArray.size(); i++) {
         for (JsonElement child : array(nodeArray.get(i).getAsJsonObject(), "children")) {
            int index = child.getAsInt();
            require(index >= 0 && index < parents.length && parents[index] == -1, "Invalid node parent");
            parents[index] = i;
         }
      }

      List<NodeList> nodeList = new ArrayList<>();

      for (int i = 0; i < nodeArray.size(); i++) {
         JsonObject node = nodeArray.get(i).getAsJsonObject();
         Matrix4f local;
         if (node.has("matrix")) {
            local = new Matrix4f().set(vector(node, "matrix", 16, null));
         } else {
            float[] t = vector(node, "translation", 3, new float[]{0.0F, 0.0F, 0.0F});
            float[] q = vector(node, "rotation", 4, new float[]{0.0F, 0.0F, 0.0F, 1.0F});
            float[] s = vector(node, "scale", 3, new float[]{1.0F, 1.0F, 1.0F});
            Quaternionf rotation = new Quaternionf(q[0], q[1], q[2], q[3]);
            require(rotation.lengthSquared() > 1.0E-12F, "Invalid node quaternion");
            local = new Matrix4f().translationRotateScale(new Vector3f(t[0], t[1], t[2]), rotation.normalize(), new Vector3f(s[0], s[1], s[2]));
         }

         nodeList.add(new NodeList(node.has("name") ? node.get("name").getAsString() : "node_" + i, parents[i], local));
      }

      this.nodes = List.copyOf(nodeList);
      this.newPose();
      List<Skin> skinList = new ArrayList<>();

      for (JsonElement element : array(document, "skins")) {
         JsonObject skin = element.getAsJsonObject();
         int[] joints = new int[skin.getAsJsonArray("joints").size()];

         for (int i = 0; i < joints.length; i++) {
            joints[i] = skin.getAsJsonArray("joints").get(i).getAsInt();
            require(joints[i] >= 0 && joints[i] < this.nodes.size(), "Invalid skin node");
         }

         float[] matrices = skin.has("inverseBindMatrices") ? this.floats(skin.get("inverseBindMatrices").getAsInt(), 16) : null;
         require(matrices == null || matrices.length == joints.length * 16, "Invalid inverse-bind count");
         Matrix4f[] inverseBind = new Matrix4f[joints.length];

         for (int i = 0; i < joints.length; i++) {
            inverseBind[i] = matrices == null ? new Matrix4f() : new Matrix4f().set(Arrays.copyOfRange(matrices, i * 16, i * 16 + 16));
         }

         skinList.add(new Skin(joints, inverseBind));
      }

      this.skins = List.copyOf(skinList);
      List<byte[]> imageList = new ArrayList<>();

      for (JsonElement element : array(document, "images")) {
         JsonObject image = element.getAsJsonObject();
         require(image.has("bufferView") && !image.has("uri"), "GLB images must be embedded buffer views");
         String mimeType = image.has("mimeType") ? image.get("mimeType").getAsString() : "";
         require(mimeType.equals("image/png") || mimeType.equals("image/jpeg"), "Only embedded PNG and JPEG textures are supported");
         JsonObject view = document.getAsJsonArray("bufferViews").get(image.get("bufferView").getAsInt()).getAsJsonObject();
         int offset = integer(view, "byteOffset", 0);
         int length = view.get("byteLength").getAsInt();
         require(
            integer(view, "buffer", 0) == 0 && offset >= 0 && length > 0 && (long)offset + length <= binary.limit(),
            "Image buffer view is outside the GLB binary chunk"
         );
         byte[] png = new byte[length];
         ByteBuffer imageData = binary.duplicate();
         imageData.position(offset).limit(offset + length);
         imageData.get(png);
         imageList.add(png);
      }

      this.images = List.copyOf(imageList);
      JsonArray textureArray = array(document, "textures");
      List<MaterialList> materialList = new ArrayList<>();

      for (JsonElement element : array(document, "materials")) {
         JsonObject material = element.getAsJsonObject();
         JsonObject pbr = material.has("pbrMetallicRoughness") ? material.getAsJsonObject("pbrMetallicRoughness") : new JsonObject();
         int image = -1;
         if (pbr.has("baseColorTexture")) {
            int texture = pbr.getAsJsonObject("baseColorTexture").get("index").getAsInt();
            require(texture >= 0 && texture < textureArray.size(), "Invalid base-color texture");
            JsonObject textureObject = textureArray.get(texture).getAsJsonObject();
            int source = textureObject.get("source").getAsInt();
            require(source >= 0 && source < this.images.size(), "Invalid base-color image");
            image = source;
         }

         float[] color = vector(pbr, "baseColorFactor", 4, new float[]{1.0F, 1.0F, 1.0F, 1.0F});

         for (float channel : color) {
            require(channel >= 0.0F && channel <= 1.0F, "Invalid base-color factor");
         }

         String alpha = material.has("alphaMode") ? material.get("alphaMode").getAsString() : "OPAQUE";
         require(alpha.equals("OPAQUE") || alpha.equals("MASK") || alpha.equals("BLEND"), "Invalid alpha mode");
         materialList.add(new MaterialList(image, color, alpha));
      }

      this.materials = List.copyOf(materialList);
      List<Primitive> primitiveList = new ArrayList<>();

      for (int nodeIndex = 0; nodeIndex < nodeArray.size(); nodeIndex++) {
         JsonObject node = nodeArray.get(nodeIndex).getAsJsonObject();
         if (node.has("mesh")) {
            int skin = integer(node, "skin", -1);
            require(skin >= -1 && skin < this.skins.size(), "Invalid mesh skin");
            JsonObject mesh = document.getAsJsonArray("meshes").get(node.get("mesh").getAsInt()).getAsJsonObject();

            for (JsonElement element : mesh.getAsJsonArray("primitives")) {
               JsonObject primitive = element.getAsJsonObject();
               JsonObject attributes = primitive.getAsJsonObject("attributes");
               require(integer(primitive, "mode", 4) == 4, "Non-triangle primitive needs a dedicated renderer");
               float[] positions = this.floats(attributes.get("POSITION").getAsInt(), 3);
               int count = positions.length / 3;
               int[] indices = primitive.has("indices") ? this.integers(primitive.get("indices").getAsInt(), 1) : new int[count];
               if (!primitive.has("indices")) {
                  int i = 0;

                  while (i < count) {
                     indices[i] = i++;
                  }
               }

               require(indices.length % 3 == 0, "Incomplete triangle");

               for (int index : indices) {
                  require(index >= 0 && index < count, "Invalid vertex index");
               }

               float[] normals = attributes.has("NORMAL") ? this.floats(attributes.get("NORMAL").getAsInt(), 3) : normals(positions, indices);
               float[] uv = attributes.has("TEXCOORD_0") ? this.floats(attributes.get("TEXCOORD_0").getAsInt(), 2) : new float[count * 2];
               require(normals.length == positions.length && uv.length == count * 2, "Mismatched vertex attributes");

               int sets;
               for (sets = 0; attributes.has("JOINTS_" + sets) || attributes.has("WEIGHTS_" + sets); sets++) {
                  require(attributes.has("JOINTS_" + sets) && attributes.has("WEIGHTS_" + sets), "Incomplete skin attributes");
               }

               for (String key : attributes.keySet()) {
                  if (key.startsWith("JOINTS_") || key.startsWith("WEIGHTS_")) {
                     require(Integer.parseInt(key.substring(key.indexOf(95) + 1)) < sets, "Non-contiguous influence sets");
                  }
               }

               require(skin == -1 || sets > 0, "Skinned mesh has no influences");
               int influences = sets * 4;
               int[] joints = new int[count * influences];
               float[] weights = new float[joints.length];

               for (int set = 0; set < sets; set++) {
                  int[] j = this.integers(attributes.get("JOINTS_" + set).getAsInt(), 4);
                  float[] w = this.floats(attributes.get("WEIGHTS_" + set).getAsInt(), 4);
                  require(j.length == count * 4 && w.length == j.length && skin >= 0, "Invalid influence count");

                  for (int v = 0; v < count; v++) {
                     System.arraycopy(j, v * 4, joints, v * influences + set * 4, 4);
                     System.arraycopy(w, v * 4, weights, v * influences + set * 4, 4);
                  }
               }

               for (int v = 0; v < count && influences > 0; v++) {
                  float total = 0.0F;

                  for (int influence = 0; influence < influences; influence++) {
                     int index = v * influences + influence;
                     require(joints[index] >= 0 && joints[index] < this.skins.get(skin).nodes().length && weights[index] >= 0.0F, "Invalid skin influence");
                     total += weights[index];
                  }

                  require(total > 1.0E-8F, "Unweighted skinned vertex");

                  for (int influence = 0; influence < influences; influence++) {
                     weights[v * influences + influence] = weights[v * influences + influence] / total;
                  }
               }

               int material = integer(primitive, "material", -1);
               require(material >= -1 && material < this.materials.size(), "Invalid mesh material");
               primitiveList.add(new Primitive(nodeIndex, skin, material, positions, normals, uv, indices, joints, weights, influences));
            }
         }
      }

      require(!primitiveList.isEmpty(), "Empty character asset");
      this.primitives = List.copyOf(primitiveList);
      List<Clip> clips = new ArrayList<>();
      int clipIndex = 0;

      for (JsonElement animationElement : array(document, "animations")) {
         JsonObject animation = animationElement.getAsJsonObject();
         JsonArray samplers = animation.getAsJsonArray("samplers");
         List<Channel> channels = new ArrayList<>();
         Set<Long> targets = new HashSet<>();
         float duration = 0.0F;

         for (JsonElement channelElement : animation.getAsJsonArray("channels")) {
            JsonObject channel = channelElement.getAsJsonObject();
            JsonObject target = channel.getAsJsonObject("target");
            if (target.has("node")) {
               int node = target.get("node").getAsInt();
               require(node >= 0 && node < this.nodes.size(), "Invalid animation target node");
               String path = target.get("path").getAsString();
               if (path.equals("translation") || path.equals("rotation") || path.equals("scale")) {
                  long targetKey = (long)node << 32 | path.hashCode();
                  require(targets.add(targetKey), "Duplicate animation target");
                  int samplerIndex = channel.get("sampler").getAsInt();
                  require(samplerIndex >= 0 && samplerIndex < samplers.size(), "Invalid animation sampler");
                  JsonObject sampler = samplers.get(samplerIndex).getAsJsonObject();
                  String interpolation = sampler.has("interpolation") ? sampler.get("interpolation").getAsString() : "LINEAR";
                  require(
                     interpolation.equals("LINEAR") || interpolation.equals("STEP") || interpolation.equals("CUBICSPLINE"),
                     "Unsupported animation interpolation"
                  );
                  TimeAccessor timeAccessor = this.accessor(sampler.get("input").getAsInt(), 1);
                  require(timeAccessor.componentType() == 5126 && !timeAccessor.normalized(), "Animation times must be float scalars");
                  float[] times = this.floats(sampler.get("input").getAsInt(), 1);

                  for (int i = 0; i < times.length; i++) {
                     require(times[i] >= 0.0F && (i == 0 || times[i] > times[i - 1]), "Animation times must strictly increase");
                  }

                  require(!interpolation.equals("CUBICSPLINE") || times.length >= 2, "Cubic spline needs two keys");
                  int width = path.equals("rotation") ? 4 : 3;
                  TimeAccessor outputAccessor = this.accessor(sampler.get("output").getAsInt(), width);
                  require(outputAccessor.componentType() == 5126 && !outputAccessor.normalized(), "Animation values must be float vectors");
                  float[] values = this.floats(sampler.get("output").getAsInt(), width);
                  int multiplier = interpolation.equals("CUBICSPLINE") ? 3 : 1;
                  require(values.length == times.length * width * multiplier, "Animation key count mismatch");
                  if (path.equals("rotation")) {
                     for (int i = 0; i < times.length; i++) {
                        int offset = i * width * multiplier + (interpolation.equals("CUBICSPLINE") ? width : 0);
                        float length = values[offset] * values[offset]
                           + values[offset + 1] * values[offset + 1]
                           + values[offset + 2] * values[offset + 2]
                           + values[offset + 3] * values[offset + 3];
                        require(length > 1.0E-12F, "Invalid animation quaternion");
                     }
                  }

                  Channel parsed = new Channel(node, path, interpolation, times, values);
                  duration = Math.max(duration, parsed.duration());
                  channels.add(parsed);
               }
            }
         }

         if (!channels.isEmpty()) {
            clips.add(new Clip(animation.has("name") ? animation.get("name").getAsString() : "animation_" + clipIndex, List.copyOf(channels), duration));
            clipIndex++;
         }
      }

      this.animations = List.copyOf(clips);
   }

   public Pose newPose() {
      int[] parents = this.nodes.stream().mapToInt(NodeList::parent).toArray();
      Matrix4f[] bind = this.nodes.stream().map(NodeList::bindLocal).toArray(Matrix4f[]::new);
      return new Pose(parents, bind);
   }

   public TimeAccessor accessor(int index, int expected) {
      JsonObject a = this.document.getAsJsonArray("accessors").get(index).getAsJsonObject();
      require(!a.has("sparse"), "Sparse accessor requires expansion during import");

      int width = switch (a.get("type").getAsString()) {
         case "SCALAR" -> 1;
         case "VEC2" -> 2;
         case "VEC3" -> 3;
         case "VEC4" -> 4;
         case "MAT4" -> 16;
         default -> throw new IllegalArgumentException("Unsupported accessor layout");
      };
      require(width == expected, "Unexpected accessor shape");
      int type = a.get("componentType").getAsInt();

      int size = switch (type) {
         case 5120, 5121 -> 1;
         case 5122, 5123 -> 2;
         default -> throw new IllegalArgumentException("Unsupported component type");
         case 5125, 5126 -> 4;
      };
      JsonObject view = this.document.getAsJsonArray("bufferViews").get(a.get("bufferView").getAsInt()).getAsJsonObject();
      require(integer(view, "buffer", 0) == 0, "External geometry buffers are not supported in GLB packages");
      int viewStart = integer(view, "byteOffset", 0);
      int viewLength = view.get("byteLength").getAsInt();
      int offset = integer(a, "byteOffset", 0);
      int count = a.get("count").getAsInt();
      int stride = integer(view, "byteStride", width * size);
      long end = offset + (long)(count - 1) * stride + width * size;
      require(
         count > 0
            && stride >= width * size
            && viewStart >= 0
            && offset >= 0
            && viewLength >= 0
            && (long)viewStart + viewLength <= this.binary.limit()
            && end <= viewLength,
         "Accessor is outside its buffer"
      );
      return new TimeAccessor(count, width, type, a.has("normalized") && a.get("normalized").getAsBoolean(), Math.addExact(viewStart, offset), stride);
   }

   public double value(TimeAccessor accessor, int vertex, int component) {
      int size = switch (accessor.componentType()) {
         case 5120, 5121 -> 1;
         case 5122, 5123 -> 2;
         default -> 4;
      };
      int offset = accessor.offset() + vertex * accessor.stride() + component * size;

      double result = switch (accessor.componentType()) {
         case 5120 -> this.binary.get(offset);
         case 5121 -> Byte.toUnsignedInt(this.binary.get(offset));
         case 5122 -> this.binary.getShort(offset);
         case 5123 -> Short.toUnsignedInt(this.binary.getShort(offset));
         default -> this.binary.getFloat(offset);
         case 5125 -> Integer.toUnsignedLong(this.binary.getInt(offset));
      };
      if (accessor.normalized()) {
         result = switch (accessor.componentType()) {
            case 5120 -> Math.max(-1.0, result / 127.0);
            case 5121 -> result / 255.0;
            case 5122 -> Math.max(-1.0, result / 32767.0);
            case 5123 -> result / 65535.0;
            default -> result;
         };
      }

      require(Double.isFinite(result), "Non-finite vertex attribute");
      return result;
   }

   public float[] floats(int index, int width) {
      TimeAccessor a = this.accessor(index, width);
      float[] values = new float[Math.multiplyExact(a.count(), width)];

      for (int v = 0; v < a.count(); v++) {
         for (int c = 0; c < width; c++) {
            values[v * width + c] = (float)this.value(a, v, c);
         }
      }

      return values;
   }

   public int[] integers(int index, int width) {
      TimeAccessor a = this.accessor(index, width);
      require(!a.normalized() && (a.componentType() == 5121 || a.componentType() == 5123 || a.componentType() == 5125), "Invalid integer accessor");
      int[] values = new int[Math.multiplyExact(a.count(), width)];

      for (int v = 0; v < a.count(); v++) {
         for (int c = 0; c < width; c++) {
            double value = this.value(a, v, c);
            require(value <= 2.147483647E9, "Vertex index exceeds addressable geometry");
            values[v * width + c] = (int)value;
         }
      }

      return values;
   }

   public static float[] normals(float[] positions, int[] indices) {
      float[] normals = new float[positions.length];

      for (int t = 0; t < indices.length; t += 3) {
         int a = indices[t] * 3;
         int b = indices[t + 1] * 3;
         int c = indices[t + 2] * 3;
         Vector3f normal = new Vector3f(positions[b] - positions[a], positions[b + 1] - positions[a + 1], positions[b + 2] - positions[a + 2])
            .cross(positions[c] - positions[a], positions[c + 1] - positions[a + 1], positions[c + 2] - positions[a + 2]);

         for (int i : new int[]{a, b, c}) {
            normals[i] += normal.x;
            normals[i + 1] = normals[i + 1] + normal.y;
            normals[i + 2] = normals[i + 2] + normal.z;
         }
      }

      for (int i = 0; i < normals.length; i += 3) {
         float length = (float)Math.sqrt(normals[i] * normals[i] + normals[i + 1] * normals[i + 1] + normals[i + 2] * normals[i + 2]);
         if (length > 1.0E-12F) {
            normals[i] /= length;
            normals[i + 1] = normals[i + 1] / length;
            normals[i + 2] = normals[i + 2] / length;
         }
      }

      return normals;
   }

   public static float[] vector(JsonObject object, String key, int size, float[] fallback) {
      if (!object.has(key)) {
         return fallback;
      }

      JsonArray array = object.getAsJsonArray(key);
      require(array.size() == size, "Invalid transform vector");
      float[] result = new float[size];

      for (int i = 0; i < size; i++) {
         result[i] = array.get(i).getAsFloat();
         require(Float.isFinite(result[i]), "Non-finite node transform");
      }

      return result;
   }

   public static int integer(JsonObject object, String key, int fallback) {
      return object.has(key) ? object.get(key).getAsInt() : fallback;
   }

   public static JsonArray array(JsonObject object, String key) {
      return object.has(key) ? object.getAsJsonArray(key) : new JsonArray();
   }

   public static void require(boolean condition, String message) {
      if (!condition) {
         throw new IllegalArgumentException(message);
      }
   }
}
