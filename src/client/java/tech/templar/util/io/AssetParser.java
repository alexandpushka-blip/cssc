package tech.templar.util.io;
import tech.templar.util.math.Interpolation;
import tech.templar.util.math.Joints;
import tech.templar.util.math.Weights;
import tech.templar.util.misc.Node;
import tech.templar.util.render.Animation;
import tech.templar.util.render.AnimationChannel;
import tech.templar.util.render.Primitive;
import tech.templar.util.render.Sampler;
import tech.templar.util.render.Scene;
import tech.templar.util.system.Accessor;
import tech.templar.util.world.Property;
import tech.templar.render.core.Mesh;
import tech.templar.render.core.Texture;
import tech.templar.render.AnimationClip;
import tech.templar.render.Image;
import tech.templar.render.Material;
import tech.templar.render.RiggedSkin;
import tech.templar.render.Skin;
import tech.templar.ui.View;
import tech.templar.world.AssetPath;
import tech.templar.world.MorphTarget;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;

public final class AssetParser {
   public final JsonObject root;
   public final ByteBuffer binary;
   public final AssetPath id;
   public final List<View> views = new ArrayList<>();
   public final List<Accessor> accessors = new ArrayList<>();
   public final int[] parents;
   public final List<Node> nodes;
   public final List<RiggedSkin> skins;
   public final List<Image> images;
   public final List<Texture> textures;
   public final List<Material> materials;
   public final List<MemoryBuffer> primitives = new ArrayList<>();
   public final List<AnimationClip> animations = new ArrayList<>();
   public boolean[] activeNodes;

   public AssetParser(JsonObject root, ByteBuffer binary, AssetPath id) throws IOException {
      this.root = root;
      this.binary = binary;
      this.id = id;
      this.validateBuffer();
      this.readViews();
      this.readAccessors();
      this.parents = this.readParents();
      this.nodes = this.readNodes();
      this.skins = this.readSkins();
      this.images = this.readImages();
      this.textures = this.readTextures();
      this.materials = this.readMaterials();
   }

   public Asset parse() throws IOException {
      this.activeNodes = this.activeSceneNodes();
      this.readPrimitives();
      this.readAnimations();
      GlbReader.require(!this.primitives.isEmpty(), "glTF scene contains no mesh primitives");
      return new Asset(this.id, this.nodes, this.primitives, this.skins, this.materials, this.textures, this.images, this.animations);
   }

   public void validateBuffer() throws IOException {
      JsonArray buffers = GlbReader.array(this.root, "buffers");
      GlbReader.require(buffers.size() == 1, "GLB must contain exactly one embedded buffer");
      JsonObject buffer = buffers.get(0).getAsJsonObject();
      GlbReader.require(!buffer.has("uri"), "External buffer URIs are not supported; use an embedded GLB");
      long declared = GlbReader.integer(buffer, "byteLength", -1L);
      GlbReader.require(
         declared >= 0L && declared <= this.binary.limit() && this.binary.limit() - declared <= 3L, "GLB BIN chunk length does not match buffer byteLength"
      );
   }

   public void readViews() throws IOException {
      for (JsonElement element : GlbReader.array(this.root, "bufferViews")) {
         JsonObject view = element.getAsJsonObject();
         GlbReader.require(GlbReader.integer(view, "buffer", 0L) == 0L, "Only the embedded GLB buffer is supported");
         long offset = GlbReader.integer(view, "byteOffset", 0L);
         long length = GlbReader.integer(view, "byteLength", -1L);
         long end = offset + length;
         GlbReader.require(offset >= 0L && length >= 0L && end >= offset && end <= this.binary.limit(), "Buffer view exceeds BIN chunk");
         int stride = (int)GlbReader.integer(view, "byteStride", 0L);
         GlbReader.require(stride == 0 || stride >= 4 && stride <= 252 && stride % 4 == 0, "Invalid bufferView byteStride");
         this.views.add(new View((int)offset, (int)length, stride));
      }
   }

   public void readAccessors() throws IOException {
      for (JsonElement element : GlbReader.array(this.root, "accessors")) {
         JsonObject accessor = element.getAsJsonObject();
         int view = (int)GlbReader.integer(accessor, "bufferView", -1L);
         int component = (int)GlbReader.integer(accessor, "componentType", -1L);
         int count = (int)GlbReader.integer(accessor, "count", -1L);
         String type = GlbReader.string(accessor, "type", "");
         int components = GlbReader.components(type);
         int bytes = GlbReader.componentBytes(component);
         GlbReader.require(count > 0 && (long)count * components <= 2147483647L, "Invalid accessor count");
         GlbReader.require(bytes > 0, "Unsupported accessor component type: " + component);
         boolean normalized = GlbReader.bool(accessor, "normalized", false);
         GlbReader.require(!normalized || component != 5126, "Float accessors cannot be normalized");
         int offset = (int)GlbReader.integer(accessor, "byteOffset", 0L);
         GlbReader.require(offset >= 0, "Negative accessor byteOffset");
         if (view >= 0) {
            GlbReader.require(view < this.views.size(), "Accessor references a missing bufferView");
         } else {
            GlbReader.require(accessor.has("sparse"), "Accessor without bufferView must be sparse");
         }

         Accessor parsed = new Accessor(view, component, count, components, offset, normalized);
         this.accessors.add(parsed);
         if (view >= 0) {
            this.numericViewRange(parsed, this.views.get(view), false);
         }

         if (accessor.has("sparse")) {
            this.validateSparse(parsed, accessor.getAsJsonObject("sparse"));
         }
      }
   }

   public void validateSparse(Accessor accessor, JsonObject sparse) throws IOException {
      int count = (int)GlbReader.integer(sparse, "count", -1L);
      GlbReader.require(count > 0 && count <= accessor.count(), "Invalid sparse accessor count");
      JsonObject indices = GlbReader.object(sparse, "indices", true);
      JsonObject values = GlbReader.object(sparse, "values", true);
      int indexView = this.viewIndex(indices);
      int valueView = this.viewIndex(values);
      int indexType = (int)GlbReader.integer(indices, "componentType", -1L);
      GlbReader.require(indexType == 5121 || indexType == 5123 || indexType == 5125, "Invalid sparse index component type");
      GlbReader.require(this.views.get(valueView).stride() == 0, "Sparse values bufferView must be tightly packed");
      GlbReader.require(this.views.get(indexView).stride() == 0, "Sparse indices bufferView must be tightly packed");
      long indexBytes = (long)count * GlbReader.componentBytes(indexType);
      long valueBytes = (long)count * accessor.components() * GlbReader.componentBytes(accessor.componentType());
      this.range(this.views.get(indexView), (int)GlbReader.integer(indices, "byteOffset", 0L), indexBytes, "sparse indices");
      this.range(this.views.get(valueView), (int)GlbReader.integer(values, "byteOffset", 0L), valueBytes, "sparse values");
   }

   public int[] readParents() throws IOException {
      JsonArray jsonNodes = GlbReader.array(this.root, "nodes");
      int[] result = new int[jsonNodes.size()];
      Arrays.fill(result, -1);

      for (int parent = 0; parent < jsonNodes.size(); parent++) {
         for (JsonElement childElement : GlbReader.array(jsonNodes.get(parent).getAsJsonObject(), "children")) {
            int child = childElement.getAsInt();
            GlbReader.require(child >= 0 && child < result.length && result[child] == -1 && child != parent, "Invalid or multiply-parented node");
            result[child] = parent;
         }
      }

      for (int node = 0; node < result.length; node++) {
         int steps = 0;

         for (int current = node; current >= 0; current = result[current]) {
            steps++;
            GlbReader.require(steps <= result.length, "Cyclic node hierarchy");
         }
      }

      return result;
   }

   public List<Node> readNodes() throws IOException {
      JsonArray source = GlbReader.array(this.root, "nodes");
      List<Node> result = new ArrayList<>(source.size());

      for (int i = 0; i < source.size(); i++) {
         JsonObject node = source.get(i).getAsJsonObject();
         int mesh = (int)GlbReader.integer(node, "mesh", -1L);
         int skin = (int)GlbReader.integer(node, "skin", -1L);
         GlbReader.require(
            mesh >= -1 && mesh < GlbReader.array(this.root, "meshes").size() && skin >= -1 && skin < GlbReader.array(this.root, "skins").size(),
            "Invalid node mesh/skin index"
         );
         GlbReader.require(
            !node.has("matrix") || !node.has("translation") && !node.has("rotation") && !node.has("scale"), "Node cannot define matrix and TRS together"
         );
         if (skin >= 0) {
            GlbReader.require(mesh >= 0, "A skinned node must reference a mesh");
         }

         float[] matrix = node.has("matrix") ? GlbReader.floatArray(node.get("matrix"), 16, "node matrix") : this.trs(node);
         float[] weights = node.has("weights")
            ? GlbReader.floatArray(node.get("weights"), -1, "node weights")
            : (mesh >= 0 ? this.meshWeights(mesh) : new float[0]);
         if (mesh >= 0 && weights.length > 0) {
            GlbReader.require(weights.length == this.meshMorphTargetCount(mesh), "Node weights do not match mesh morph target count");
         }

         result.add(new Node(GlbReader.string(node, "name", "node_" + i), this.parents[i], new Weights(matrix), mesh, skin, new Weights(weights)));
      }

      return List.copyOf(result);
   }

   public boolean[] activeSceneNodes() throws IOException {
      JsonArray source = GlbReader.array(this.root, "nodes");
      boolean[] active = new boolean[source.size()];
      JsonArray scenes = GlbReader.array(this.root, "scenes");
      if (scenes.isEmpty()) {
         Arrays.fill(active, true);
         return active;
      }

      int sceneIndex = (int)GlbReader.integer(this.root, "scene", 0L);
      GlbReader.require(sceneIndex >= 0 && sceneIndex < scenes.size(), "Default scene index is out of range");

      for (JsonElement element : GlbReader.array(scenes.get(sceneIndex).getAsJsonObject(), "nodes")) {
         this.markSceneNode(element.getAsInt(), active, 0);
      }

      return active;
   }

   public void markSceneNode(int index, boolean[] active, int depth) throws IOException {
      JsonArray source = GlbReader.array(this.root, "nodes");
      GlbReader.require(index >= 0 && index < active.length, "Scene node index is out of range");
      GlbReader.require(depth <= active.length, "Cyclic scene hierarchy");
      if (!active[index]) {
         active[index] = true;

         for (JsonElement child : GlbReader.array(source.get(index).getAsJsonObject(), "children")) {
            this.markSceneNode(child.getAsInt(), active, depth + 1);
         }
      }
   }

   public float[] meshWeights(int mesh) throws IOException {
      JsonObject source = GlbReader.array(this.root, "meshes").get(mesh).getAsJsonObject();
      return source.has("weights") ? GlbReader.floatArray(source.get("weights"), -1, "mesh weights") : new float[0];
   }

   public List<RiggedSkin> readSkins() throws IOException {
      List<RiggedSkin> result = new ArrayList<>();
      JsonArray source = GlbReader.array(this.root, "skins");

      for (int index = 0; index < source.size(); index++) {
         JsonObject skin = source.get(index).getAsJsonObject();
         JsonArray joints = GlbReader.array(skin, "joints");
         GlbReader.require(!joints.isEmpty(), "Skin has no joints");
         int[] jointValues = new int[joints.size()];

         for (int i = 0; i < joints.size(); i++) {
            jointValues[i] = joints.get(i).getAsInt();
            GlbReader.require(jointValues[i] >= 0 && jointValues[i] < this.nodes.size(), "Skin joint node is out of range");
         }

         float[] inverse = new float[joints.size() * 16];
         if (!skin.has("inverseBindMatrices")) {
            for (int i = 0; i < joints.size(); i++) {
               inverse[i * 16] = inverse[i * 16 + 5] = inverse[i * 16 + 10] = inverse[i * 16 + 15] = 1.0F;
            }
         } else {
            Accessor accessor = this.accessor(skin.get("inverseBindMatrices").getAsInt());
            GlbReader.require(
               accessor.componentType() == 5126 && accessor.components() == 16 && accessor.count() == joints.size(), "Invalid inverse bind matrix accessor"
            );
            inverse = this.readFloats(skin.get("inverseBindMatrices").getAsInt());
         }

         int skeleton = (int)GlbReader.integer(skin, "skeleton", -1L);
         GlbReader.require(skeleton < this.nodes.size(), "Skin skeleton root is out of range");
         result.add(new RiggedSkin(GlbReader.string(skin, "name", "skin_" + index), skeleton, new Joints(jointValues), new Weights(inverse)));
      }

      return List.copyOf(result);
   }

   public List<Image> readImages() throws IOException {
      List<Image> result = new ArrayList<>();
      JsonArray source = GlbReader.array(this.root, "images");

      for (int i = 0; i < source.size(); i++) {
         JsonObject image = source.get(i).getAsJsonObject();
         GlbReader.require(image.has("bufferView") && !image.has("uri"), "GLB images must use embedded bufferViews");
         String mime = GlbReader.string(image, "mimeType", "");
         GlbReader.require(mime.equals("image/png") || mime.equals("image/jpeg"), "Only embedded PNG/JPEG images are supported");
         View view = this.views.get(this.validIndex(image, "bufferView", this.views.size()));
         ByteBuffer data = this.slice(view.offset(), view.length());
         byte[] bytes = new byte[data.remaining()];
         data.get(bytes);
         result.add(new Image(GlbReader.string(image, "name", "image_" + i), mime, new BinaryBuffer(bytes)));
      }

      return List.copyOf(result);
   }

   public List<Texture> readTextures() throws IOException {
      List<Texture> result = new ArrayList<>();
      JsonArray samplers = GlbReader.array(this.root, "samplers");
      JsonArray source = GlbReader.array(this.root, "textures");

      for (int i = 0; i < source.size(); i++) {
         JsonObject texture = source.get(i).getAsJsonObject();
         int image = (int)GlbReader.integer(texture, "source", -1L);
         GlbReader.require(image >= 0 && image < this.images.size(), "Texture has no embedded image source");
         int samplerIndex = (int)GlbReader.integer(texture, "sampler", -1L);
         Sampler sampler = new Sampler(9987, 9729, 10497, 10497);
         if (samplerIndex >= 0) {
            GlbReader.require(samplerIndex < samplers.size(), "Texture sampler index is out of range");
            JsonObject samplerObject = samplers.get(samplerIndex).getAsJsonObject();
            sampler = new Sampler(
               (int)GlbReader.integer(samplerObject, "minFilter", 9987L),
               (int)GlbReader.integer(samplerObject, "magFilter", 9729L),
               (int)GlbReader.integer(samplerObject, "wrapS", 10497L),
               (int)GlbReader.integer(samplerObject, "wrapT", 10497L)
            );
         }

         result.add(new Texture(GlbReader.string(texture, "name", "texture_" + i), image, sampler));
      }

      return List.copyOf(result);
   }

   public List<Material> readMaterials() throws IOException {
      List<Material> result = new ArrayList<>();

      for (JsonElement element : GlbReader.array(this.root, "materials")) {
         JsonObject material = element.getAsJsonObject();
         JsonObject pbr = GlbReader.object(material, "pbrMetallicRoughness", false);
         float[] color = pbr != null && pbr.has("baseColorFactor")
            ? GlbReader.floatArray(pbr.get("baseColorFactor"), 4, "baseColorFactor")
            : new float[]{1.0F, 1.0F, 1.0F, 1.0F};
         float metallic = pbr == null ? 1.0F : GlbReader.number(pbr, "metallicFactor", 1.0F);
         float roughness = pbr == null ? 1.0F : GlbReader.number(pbr, "roughnessFactor", 1.0F);
         float[] emissive = GlbReader.floatArray(material.get("emissiveFactor"), 3, "emissiveFactor");
         String alpha = GlbReader.string(material, "alphaMode", "OPAQUE");
         GlbReader.require(alpha.equals("OPAQUE") || alpha.equals("MASK") || alpha.equals("BLEND"), "Invalid material alphaMode");
         float cutoff = GlbReader.number(material, "alphaCutoff", 0.5F);
         GlbReader.require(
            this.inRange(color, 0.0F, 1.0F)
               && metallic >= 0.0F
               && metallic <= 1.0F
               && roughness >= 0.0F
               && roughness <= 1.0F
               && this.inRange(emissive, 0.0F, 1.0F)
               && cutoff >= 0.0F,
            "Material factors are outside their valid ranges"
         );
         result.add(
            new Material(
               GlbReader.string(material, "name", ""),
               new Weights(color),
               metallic,
               roughness,
               new Weights(emissive),
               cutoff,
               alpha,
               GlbReader.bool(material, "doubleSided", false),
               pbr == null ? -1 : this.textureIndex(pbr, "baseColorTexture"),
               pbr == null ? -1 : this.textureIndex(pbr, "metallicRoughnessTexture"),
               this.textureIndex(material, "normalTexture"),
               this.textureIndex(material, "occlusionTexture"),
               this.textureIndex(material, "emissiveTexture")
            )
         );
      }

      return List.copyOf(result);
   }

   public boolean inRange(float[] values, float min, float max) {
      for (float value : values) {
         if (!Float.isFinite(value) || value < min || value > max) {
            return false;
         }
      }

      return true;
   }

   public int textureIndex(JsonObject object, String key) throws IOException {
      JsonObject info = GlbReader.object(object, key, false);
      if (info == null) {
         return -1;
      }

      int index = (int)GlbReader.integer(info, "index", -1L);
      GlbReader.require(index >= 0 && index < this.textures.size(), "Material texture index is out of range");
      GlbReader.require(GlbReader.integer(info, "texCoord", 0L) == 0L, "Only TEXCOORD_0 material mapping is supported");
      return index;
   }

   public void readPrimitives() throws IOException {
      JsonArray meshes = GlbReader.array(this.root, "meshes");

      for (int node = 0; node < this.nodes.size(); node++) {
         Node modelNode = this.nodes.get(node);
         if (this.activeNodes[node] && modelNode.mesh() >= 0) {
            JsonObject mesh = meshes.get(modelNode.mesh()).getAsJsonObject();

            for (JsonElement primitiveElement : GlbReader.array(mesh, "primitives")) {
               JsonObject primitive = primitiveElement.getAsJsonObject();
               JsonObject attributes = GlbReader.object(primitive, "attributes", true);
               GlbReader.require(attributes.has("POSITION"), "Mesh primitive has no POSITION attribute");
               int positionAccessor = attributes.get("POSITION").getAsInt();
               Accessor positionMeta = this.accessor(positionAccessor);
               GlbReader.require(positionMeta.components() == 3 && positionMeta.componentType() == 5126, "POSITION must be float VEC3");
               int vertexCount = positionMeta.count();
               float[] positions = this.readFloats(positionAccessor);
               if (primitive.has("indices")) {
                  GlbReader.require(this.accessor(primitive.get("indices").getAsInt()).components() == 1, "Indices accessor must be SCALAR");
               }

               int[] indices = primitive.has("indices") ? this.readInts(primitive.get("indices").getAsInt()) : GlbReader.sequential(vertexCount);
               indices = this.triangles(indices, (int)GlbReader.integer(primitive, "mode", 4L));

               for (int index : indices) {
                  GlbReader.require(index >= 0 && index < vertexCount, "Triangle index is outside POSITION data");
               }

               float[] normals = attributes.has("NORMAL") ? this.readFloats(attributes.get("NORMAL").getAsInt()) : this.calculateNormals(positions, indices);
               float[] tangents = attributes.has("TANGENT") ? this.readFloats(attributes.get("TANGENT").getAsInt()) : new float[0];
               float[] uv = attributes.has("TEXCOORD_0") ? this.readFloats(attributes.get("TEXCOORD_0").getAsInt()) : new float[0];
               float[] colors = attributes.has("COLOR_0") ? this.readFloats(attributes.get("COLOR_0").getAsInt()) : new float[0];
               GlbReader.checkAttributeLength(normals, vertexCount, 3, "NORMAL");
               if (tangents.length > 0) {
                  GlbReader.checkAttributeLength(tangents, vertexCount, 4, "TANGENT");
               }

               if (uv.length > 0) {
                  GlbReader.checkAttributeLength(uv, vertexCount, 2, "TEXCOORD_0");
               }

               int colorComponents = attributes.has("COLOR_0") ? this.accessor(attributes.get("COLOR_0").getAsInt()).components() : 4;
               GlbReader.require(colorComponents == 3 || colorComponents == 4, "COLOR_0 must be VEC3 or VEC4");
               if (colorComponents == 3) {
                  colors = GlbReader.expandRgb(colors, vertexCount);
               }

               int influenceSets = this.influenceSets(attributes);
               int skinIndex = modelNode.skin();
               GlbReader.require(skinIndex < this.skins.size(), "Node skin index is out of range");
               GlbReader.require(influenceSets == 0 == skinIndex < 0, "JOINTS/WEIGHTS and node skin must be supplied together");
               int influences = influenceSets * 4;
               int[] joints = influenceSets == 0 ? new int[0] : this.readInfluences(attributes, "JOINTS_", influenceSets, vertexCount, true);
               float[] weights = influenceSets == 0 ? new float[0] : this.readInfluenceWeights(attributes, influenceSets, vertexCount);
               if (influenceSets > 0) {
                  RiggedSkin skin = this.skins.get(skinIndex);
                  this.normalizeWeights(weights, joints, influences, skin.joints().size());
               }

               List<MorphTarget> morphTargets = this.readMorphTargets(primitive, vertexCount);
               GlbReader.require(morphTargets.size() == this.meshMorphTargetCount(modelNode.mesh()), "Mesh primitives have inconsistent morph target counts");
               int material = (int)GlbReader.integer(primitive, "material", -1L);
               GlbReader.require(material < this.materials.size(), "Primitive material index is out of range");
               this.primitives
                  .add(
                     new MemoryBuffer(
                        node,
                        material,
                        vertexCount,
                        new Joints(indices),
                        new Weights(positions),
                        new Weights(normals),
                        new Weights(tangents),
                        new Weights(uv),
                        new Weights(colors),
                        new Joints(joints),
                        new Weights(weights),
                        influences,
                        morphTargets
                     )
                  );
            }
         }
      }
   }

   public List<MorphTarget> readMorphTargets(JsonObject primitive, int vertices) throws IOException {
      List<MorphTarget> result = new ArrayList<>();

      for (JsonElement element : GlbReader.array(primitive, "targets")) {
         JsonObject target = element.getAsJsonObject();
         LinkedHashMap<String, Weights> attributes = new LinkedHashMap<>();

         for (String key : List.of("POSITION", "NORMAL", "TANGENT")) {
            if (target.has(key)) {
               float[] values = this.readFloats(target.get(key).getAsInt());
               GlbReader.checkAttributeLength(values, vertices, 3, "morph " + key);
               attributes.put(key, new Weights(values));
            }
         }

         GlbReader.require(!attributes.isEmpty(), "Morph target has no supported attributes");
         result.add(new MorphTarget(attributes));
      }

      return List.copyOf(result);
   }

   public int meshMorphTargetCount(int meshIndex) throws IOException {
      JsonArray meshPrimitives = GlbReader.array(GlbReader.array(this.root, "meshes").get(meshIndex).getAsJsonObject(), "primitives");
      return meshPrimitives.isEmpty() ? 0 : GlbReader.array(meshPrimitives.get(0).getAsJsonObject(), "targets").size();
   }

   public void readAnimations() throws IOException {
      JsonArray source = GlbReader.array(this.root, "animations");

      for (int clipIndex = 0; clipIndex < source.size(); clipIndex++) {
         JsonObject clip = source.get(clipIndex).getAsJsonObject();
         JsonArray samplers = GlbReader.array(clip, "samplers");
         JsonArray channels = GlbReader.array(clip, "channels");
         List<AnimationChannel> parsed = new ArrayList<>();
         Set<String> targets = new HashSet<>();
         float duration = 0.0F;

         for (JsonElement channelElement : channels) {
            JsonObject channel = channelElement.getAsJsonObject();
            int samplerIndex = this.validIndex(channel, "sampler", samplers.size());
            JsonObject sampler = samplers.get(samplerIndex).getAsJsonObject();
            JsonObject target = GlbReader.object(channel, "target", true);
            int node = (int)GlbReader.integer(target, "node", -1L);
            GlbReader.require(node >= 0 && node < this.nodes.size(), "Animation target node is out of range");

            Property property = switch (GlbReader.string(target, "path", "")) {
               case "translation" -> Property.TRANSLATION;
               case "rotation" -> Property.ROTATION;
               case "scale" -> Property.SCALE;
               case "weights" -> Property.WEIGHTS;
               default -> throw new IOException("Unsupported animation target path");
            };
            GlbReader.require(targets.add(node + ":" + property), "Animation targets one property more than once");

            Interpolation interpolation;
            try {
               interpolation = Interpolation.valueOf(GlbReader.string(sampler, "interpolation", "LINEAR"));
            } catch (IllegalArgumentException invalid) {
               throw new IOException("Unsupported animation interpolation", invalid);
            }

            int inputIndex = this.validIndex(sampler, "input", this.accessors.size());
            int outputIndex = this.validIndex(sampler, "output", this.accessors.size());
            Accessor input = this.accessor(inputIndex);
            Accessor output = this.accessor(outputIndex);
            GlbReader.require(input.componentType() == 5126 && input.components() == 1, "Animation input must be float SCALAR");
            GlbReader.require(output.componentType() == 5126, "Animation output must use float components");
            JsonObject inputJson = GlbReader.array(this.root, "accessors").get(inputIndex).getAsJsonObject();
            GlbReader.require(inputJson.has("min") && inputJson.has("max"), "Animation input accessor must declare min and max");
            float[] times = this.readFloats(inputIndex);

            for (int key = 0; key < times.length; key++) {
               GlbReader.require(
                  Float.isFinite(times[key]) && times[key] >= 0.0F && (key == 0 || times[key] > times[key - 1]),
                  "Animation input times must be finite, non-negative, and increasing"
               );
            }

            GlbReader.require(times.length > 0, "Animation sampler has no keys");
            duration = Math.max(duration, times[times.length - 1]);

            int components = switch (property) {
               case TRANSLATION, SCALE -> 3;
               case ROTATION -> 4;
               case WEIGHTS -> this.nodeMorphTargetCount(node);
            };
            int stride = interpolation == Interpolation.CUBICSPLINE ? 3 : 1;
            GlbReader.require(output.count() * output.components() == times.length * components * stride, "Animation output key count does not match its target");
            if (property != Property.WEIGHTS) {
               GlbReader.require(output.components() == components, "Animation output vector width does not match its target");
            } else {
               GlbReader.require(output.components() == 1, "Animation weights output must be SCALAR");
            }

            float[] values = this.readFloats(outputIndex);
            parsed.add(new AnimationChannel(node, property, interpolation, new Weights(times), new Weights(values), components));
         }

         this.animations.add(new AnimationClip(GlbReader.string(clip, "name", "animation_" + clipIndex), parsed, duration));
      }
   }

   public int nodeMorphTargetCount(int node) throws IOException {
      Node modelNode = this.nodes.get(node);
      if (modelNode.mesh() < 0) {
         return 0;
      }

      JsonObject mesh = GlbReader.array(this.root, "meshes").get(modelNode.mesh()).getAsJsonObject();
      JsonArray primitives = GlbReader.array(mesh, "primitives");
      return primitives.isEmpty() ? 0 : GlbReader.array(primitives.get(0).getAsJsonObject(), "targets").size();
   }

   public int influenceSets(JsonObject attributes) throws IOException {
      int sets;
      for (sets = 0; attributes.has("JOINTS_" + sets) || attributes.has("WEIGHTS_" + sets); sets++) {
         GlbReader.require(attributes.has("JOINTS_" + sets) && attributes.has("WEIGHTS_" + sets), "Incomplete skin influence set");
      }

      for (String key : attributes.keySet()) {
         if (key.startsWith("JOINTS_") || key.startsWith("WEIGHTS_")) {
            String digits = key.substring(key.indexOf(95) + 1);
            GlbReader.require(digits.matches("[0-9]+") && Integer.parseInt(digits) < sets, "Skin influence sets must be contiguous from zero");
         }
      }

      return sets;
   }

   public int[] readInfluences(JsonObject attributes, String prefix, int sets, int count, boolean joint) throws IOException {
      int[] result = new int[count * sets * 4];
      int offset = 0;

      for (int set = 0; set < sets; set++) {
         int accessor = attributes.get(prefix + set).getAsInt();
         Accessor layout = this.accessor(accessor);
         GlbReader.require(layout.components() == 4 && layout.count() == count, prefix + set + " must be VEC4 per vertex");
         GlbReader.require(layout.componentType() == 5121 || layout.componentType() == 5123, prefix + set + " must use unsigned byte or unsigned short values");
         int[] values = this.readInts(accessor);
         System.arraycopy(values, 0, result, offset, values.length);
         offset += values.length;
      }

      return result;
   }

   public float[] readInfluenceWeights(JsonObject attributes, int sets, int count) throws IOException {
      float[] result = new float[count * sets * 4];
      int offset = 0;

      for (int set = 0; set < sets; set++) {
         int accessor = attributes.get("WEIGHTS_" + set).getAsInt();
         Accessor layout = this.accessor(accessor);
         GlbReader.require(layout.components() == 4 && layout.count() == count, "WEIGHTS_" + set + " must be VEC4 per vertex");
         float[] values = this.readFloats(accessor);
         System.arraycopy(values, 0, result, offset, values.length);
         offset += values.length;
      }

      return result;
   }

   public void normalizeWeights(float[] weights, int[] joints, int influences, int jointCount) throws IOException {
      for (int vertex = 0; vertex < weights.length / influences; vertex++) {
         float total = 0.0F;

         for (int i = 0; i < influences; i++) {
            int at = vertex * influences + i;
            GlbReader.require(joints[at] >= 0 && joints[at] < jointCount, "Vertex joint index is outside skin joints");
            GlbReader.require(Float.isFinite(weights[at]) && weights[at] >= 0.0F, "Invalid skin weight");
            total += weights[at];
         }

         GlbReader.require(total > 1.0E-8F && Float.isFinite(total), "Skinned vertex has no valid influence");

         for (int i = 0; i < influences; i++) {
            weights[vertex * influences + i] = weights[vertex * influences + i] / total;
         }
      }
   }

   public float[] readFloats(int accessorIndex) throws IOException {
      Accessor accessor = this.accessor(accessorIndex);
      float[] result = new float[accessor.count() * accessor.components()];
      int size = GlbReader.componentBytes(accessor.componentType());
      if (accessor.view() >= 0) {
         View view = this.views.get(accessor.view());
         int stride = view.stride() == 0 ? size * accessor.components() : view.stride();
         int start = view.offset() + accessor.offset();
         ByteBuffer data = this.binary.duplicate().order(ByteOrder.LITTLE_ENDIAN);

         for (int i = 0; i < accessor.count(); i++) {
            for (int c = 0; c < accessor.components(); c++) {
               result[i * accessor.components() + c] = this.floatComponent(data, start + i * stride + c * size, accessor);
            }
         }
      }

      JsonObject jsonAccessor = GlbReader.array(this.root, "accessors").get(accessorIndex).getAsJsonObject();
      if (jsonAccessor.has("sparse")) {
         this.applySparseFloats(result, accessor, jsonAccessor.getAsJsonObject("sparse"));
      }

      return result;
   }

   public int[] readInts(int accessorIndex) throws IOException {
      Accessor accessor = this.accessor(accessorIndex);
      GlbReader.require(
         !accessor.normalized() && (accessor.componentType() == 5121 || accessor.componentType() == 5123 || accessor.componentType() == 5125),
         "Indices/joints must use unsigned integer components"
      );
      int[] result = new int[accessor.count() * accessor.components()];
      int size = GlbReader.componentBytes(accessor.componentType());
      if (accessor.view() >= 0) {
         View view = this.views.get(accessor.view());
         int stride = view.stride() == 0 ? size * accessor.components() : view.stride();
         int start = view.offset() + accessor.offset();
         ByteBuffer data = this.binary.duplicate().order(ByteOrder.LITTLE_ENDIAN);

         for (int i = 0; i < accessor.count(); i++) {
            for (int c = 0; c < accessor.components(); c++) {
               result[i * accessor.components() + c] = this.integerComponent(data, start + i * stride + c * size, accessor.componentType());
            }
         }
      }

      JsonObject jsonAccessor = GlbReader.array(this.root, "accessors").get(accessorIndex).getAsJsonObject();
      if (jsonAccessor.has("sparse")) {
         this.applySparseInts(result, accessor, jsonAccessor.getAsJsonObject("sparse"));
      }

      return result;
   }

   public void applySparseFloats(float[] base, Accessor accessor, JsonObject sparse) throws IOException {
      int count = (int)GlbReader.integer(sparse, "count", -1L);
      JsonObject index = GlbReader.object(sparse, "indices", true);
      JsonObject values = GlbReader.object(sparse, "values", true);
      int indexType = (int)GlbReader.integer(index, "componentType", -1L);
      int indexSize = GlbReader.componentBytes(indexType);
      int valueSize = GlbReader.componentBytes(accessor.componentType());
      int indexStart = this.viewOffset(index) + (int)GlbReader.integer(index, "byteOffset", 0L);
      int valueStart = this.viewOffset(values) + (int)GlbReader.integer(values, "byteOffset", 0L);
      int previous = -1;
      ByteBuffer data = this.binary.duplicate().order(ByteOrder.LITTLE_ENDIAN);

      for (int i = 0; i < count; i++) {
         int target = this.integerComponent(data, indexStart + i * indexSize, indexType);
         GlbReader.require(target > previous && target < accessor.count(), "Sparse indices must be sorted and in range");
         previous = target;

         for (int component = 0; component < accessor.components(); component++) {
            base[target * accessor.components() + component] = this.floatComponent(
               data, valueStart + (i * accessor.components() + component) * valueSize, accessor
            );
         }
      }
   }

   public void applySparseInts(int[] base, Accessor accessor, JsonObject sparse) throws IOException {
      int count = (int)GlbReader.integer(sparse, "count", -1L);
      JsonObject index = GlbReader.object(sparse, "indices", true);
      JsonObject values = GlbReader.object(sparse, "values", true);
      int indexType = (int)GlbReader.integer(index, "componentType", -1L);
      int indexSize = GlbReader.componentBytes(indexType);
      int valueSize = GlbReader.componentBytes(accessor.componentType());
      int indexStart = this.viewOffset(index) + (int)GlbReader.integer(index, "byteOffset", 0L);
      int valueStart = this.viewOffset(values) + (int)GlbReader.integer(values, "byteOffset", 0L);
      int previous = -1;
      ByteBuffer data = this.binary.duplicate().order(ByteOrder.LITTLE_ENDIAN);

      for (int i = 0; i < count; i++) {
         int target = this.integerComponent(data, indexStart + i * indexSize, indexType);
         GlbReader.require(target > previous && target < accessor.count(), "Sparse indices must be sorted and in range");
         previous = target;

         for (int component = 0; component < accessor.components(); component++) {
            base[target * accessor.components() + component] = this.integerComponent(
               data, valueStart + (i * accessor.components() + component) * valueSize, accessor.componentType()
            );
         }
      }
   }

   public int viewOffset(JsonObject sparsePart) throws IOException {
      return this.views.get(this.validIndex(sparsePart, "bufferView", this.views.size())).offset();
   }

   public int viewIndex(JsonObject sparsePart) throws IOException {
      return this.validIndex(sparsePart, "bufferView", this.views.size());
   }

   public float floatComponent(ByteBuffer data, int offset, Accessor accessor) throws IOException {
      int raw = switch (accessor.componentType()) {
         case 5120 -> data.get(offset);
         case 5121 -> Byte.toUnsignedInt(data.get(offset));
         case 5122 -> data.getShort(offset);
         case 5123 -> Short.toUnsignedInt(data.getShort(offset));
         default -> throw new IOException("Unsupported numeric component type");
         case 5125 -> data.getInt(offset);
         case 5126 -> Float.floatToRawIntBits(data.getFloat(offset));
      };
      float value;
      if (accessor.componentType() == 5126) {
         value = Float.intBitsToFloat(raw);
      } else if (!accessor.normalized()) {
         value = raw;
      } else {
         value = switch (accessor.componentType()) {
            case 5120 -> Math.max(-1.0F, raw / 127.0F);
            case 5121 -> raw / 255.0F;
            case 5122 -> Math.max(-1.0F, raw / 32767.0F);
            case 5123 -> raw / 65535.0F;
            default -> throw new IOException("Invalid normalized component type");
            case 5125 -> (float)Integer.toUnsignedLong(raw) / 4.2949673E9F;
         };
      }

      GlbReader.require(Float.isFinite(value), "Accessor contains NaN or infinity");
      return value;
   }

   public int integerComponent(ByteBuffer data, int offset, int componentType) throws IOException {
      long value = switch (componentType) {
         case 5121 -> Byte.toUnsignedInt(data.get(offset));
         default -> throw new IOException("Expected unsigned integer accessor");
         case 5123 -> Short.toUnsignedInt(data.getShort(offset));
         case 5125 -> Integer.toUnsignedLong(data.getInt(offset));
      };
      GlbReader.require(value <= 2147483647L, "Accessor integer exceeds addressable geometry");
      return (int)value;
   }

   public Accessor accessor(int index) throws IOException {
      GlbReader.require(index >= 0 && index < this.accessors.size(), "Accessor index is out of range");
      return this.accessors.get(index);
   }

   public int validIndex(JsonObject object, String key, int size) throws IOException {
      int value = (int)GlbReader.integer(object, key, -1L);
      GlbReader.require(value >= 0 && value < size, "Index '" + key + "' is out of range");
      return value;
   }

   public void numericViewRange(Accessor accessor, View view, boolean tightlyPacked) throws IOException {
      int componentSize = GlbReader.componentBytes(accessor.componentType());
      int packed = componentSize * accessor.components();
      int stride = view.stride() == 0 ? packed : view.stride();
      GlbReader.require(stride >= packed && (!tightlyPacked || stride == packed), "Accessor byteStride is too small");
      long end = accessor.offset() + (long)(accessor.count() - 1) * stride + packed;
      this.range(view, accessor.offset(), end - accessor.offset(), "accessor");
   }

   public void range(View view, int offset, long length, String label) throws IOException {
      long end = offset + length;
      GlbReader.require(offset >= 0 && length >= 0L && end >= offset && end <= view.length(), label + " exceeds bufferView");
   }

   public ByteBuffer slice(int offset, int length) throws IOException {
      GlbReader.require(offset >= 0 && length >= 0 && (long)offset + length <= this.binary.limit(), "Data exceeds BIN chunk");
      ByteBuffer result = this.binary.duplicate().order(ByteOrder.LITTLE_ENDIAN);
      result.position(offset).limit(offset + length);
      return result.slice().order(ByteOrder.LITTLE_ENDIAN).asReadOnlyBuffer();
   }

   public float[] trs(JsonObject node) throws IOException {
      float[] t = GlbReader.floatArray(node.get("translation"), 3, "translation", new float[]{0.0F, 0.0F, 0.0F});
      float[] q = GlbReader.floatArray(node.get("rotation"), 4, "rotation", new float[]{0.0F, 0.0F, 0.0F, 1.0F});
      float[] s = GlbReader.floatArray(node.get("scale"), 3, "scale", new float[]{1.0F, 1.0F, 1.0F});
      double norm = (double)q[0] * q[0] + (double)q[1] * q[1] + (double)q[2] * q[2] + (double)q[3] * q[3];
      GlbReader.require(norm > 1.0E-20, "Node rotation quaternion is zero");
      float inv = (float)(1.0 / Math.sqrt(norm));
      float x = q[0] * inv;
      float y = q[1] * inv;
      float z = q[2] * inv;
      float w = q[3] * inv;
      return new float[]{
         (1.0F - 2.0F * y * y - 2.0F * z * z) * s[0],
         (2.0F * x * y + 2.0F * z * w) * s[0],
         (2.0F * x * z - 2.0F * y * w) * s[0],
         0.0F,
         (2.0F * x * y - 2.0F * z * w) * s[1],
         (1.0F - 2.0F * x * x - 2.0F * z * z) * s[1],
         (2.0F * y * z + 2.0F * x * w) * s[1],
         0.0F,
         (2.0F * x * z + 2.0F * y * w) * s[2],
         (2.0F * y * z - 2.0F * x * w) * s[2],
         (1.0F - 2.0F * x * x - 2.0F * y * y) * s[2],
         0.0F,
         t[0],
         t[1],
         t[2],
         1.0F
      };
   }

   public int[] triangles(int[] source, int mode) throws IOException {
      if (mode == 4) {
         GlbReader.require(source.length % 3 == 0, "Triangle list has an incomplete face");
         return source;
      }

      if (mode == 5) {
         GlbReader.require(source.length >= 3, "Triangle strip needs at least three indices");
         int[] result = new int[(source.length - 2) * 3];
         int at = 0;

         for (int i = 2; i < source.length; i++) {
            int a = source[i - 2];
            int b = source[i - 1];
            int c = source[i];
            if ((i & 1) != 0) {
               int swap = a;
               a = b;
               b = swap;
            }

            result[at++] = a;
            result[at++] = b;
            result[at++] = c;
         }

         return result;
      } else {
         if (mode != 6) {
            throw new IOException("Only glTF triangle list, strip, and fan geometry is supported");
         }

         GlbReader.require(source.length >= 3, "Triangle fan needs at least three indices");
         int[] result = new int[(source.length - 2) * 3];
         int at = 0;

         for (int i = 2; i < source.length; i++) {
            result[at++] = source[0];
            result[at++] = source[i - 1];
            result[at++] = source[i];
         }

         return result;
      }
   }

   public float[] calculateNormals(float[] positions, int[] indices) {
      float[] normals = new float[positions.length];

      for (int i = 0; i < indices.length; i += 3) {
         int a = indices[i] * 3;
         int b = indices[i + 1] * 3;
         int c = indices[i + 2] * 3;
         float abx = positions[b] - positions[a];
         float aby = positions[b + 1] - positions[a + 1];
         float abz = positions[b + 2] - positions[a + 2];
         float acx = positions[c] - positions[a];
         float acy = positions[c + 1] - positions[a + 1];
         float acz = positions[c + 2] - positions[a + 2];
         float nx = aby * acz - abz * acy;
         float ny = abz * acx - abx * acz;
         float nz = abx * acy - aby * acx;

         for (int vertex : new int[]{a, b, c}) {
            normals[vertex] += nx;
            normals[vertex + 1] = normals[vertex + 1] + ny;
            normals[vertex + 2] = normals[vertex + 2] + nz;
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
}
