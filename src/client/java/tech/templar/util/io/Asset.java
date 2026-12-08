package tech.templar.util.io;
import tech.templar.util.misc.Node;
import tech.templar.util.render.AnimationChannel;
import tech.templar.render.core.Texture;
import tech.templar.render.AnimationClip;
import tech.templar.render.Image;
import tech.templar.render.Material;
import tech.templar.render.RiggedSkin;
import tech.templar.world.AssetPath;

import java.util.List;
import java.util.Objects;

public final class Asset {
   public final AssetPath id;
   public final List<Node> nodes;
   public final List<MemoryBuffer> primitives;
   public final List<RiggedSkin> skins;
   public final List<Material> materials;
   public final List<Texture> textures;
   public final List<Image> images;
   public final List<AnimationClip> animations;
   public final long memoryBytes;

   public Asset(
      AssetPath id,
      List<Node> nodes,
      List<MemoryBuffer> primitives,
      List<RiggedSkin> skins,
      List<Material> materials,
      List<Texture> textures,
      List<Image> images,
      List<AnimationClip> animations
   ) {
      this.id = Objects.requireNonNull(id, "id");
      this.nodes = List.copyOf(nodes);
      this.primitives = List.copyOf(primitives);
      this.skins = List.copyOf(skins);
      this.materials = List.copyOf(materials);
      this.textures = List.copyOf(textures);
      this.images = List.copyOf(images);
      this.animations = List.copyOf(animations);
      long bytes = 0L;

      for (MemoryBuffer primitive : primitives) {
         bytes = Math.addExact(bytes, primitive.memoryBytes());
      }

      for (Image image : images) {
         bytes = Math.addExact(bytes, image.data().size());
      }

      for (RiggedSkin skin : skins) {
         bytes = Math.addExact(bytes, skin.inverseBindMatrices().size() * 4);
      }

      for (Node node : nodes) {
         bytes = Math.addExact(bytes, (node.localMatrix().size() + node.weights().size()) * 4L);
      }

      for (Texture texture : textures) {
         bytes = Math.addExact(bytes, 32L);
      }

      for (Material material : materials) {
         bytes = Math.addExact(bytes, (material.baseColor().size() + material.emissive().size()) * 4L + 64L);
      }

      for (AnimationClip clip : animations) {
         for (AnimationChannel channel : clip.channels()) {
            bytes = Math.addExact(bytes, (channel.times().size() + channel.values().size()) * 4L);
         }
      }

      this.memoryBytes = bytes;
   }

   public AssetPath id() {
      return this.id;
   }

   public List<Node> nodes() {
      return this.nodes;
   }

   public List<MemoryBuffer> primitives() {
      return this.primitives;
   }

   public List<RiggedSkin> skins() {
      return this.skins;
   }

   public List<Material> materials() {
      return this.materials;
   }

   public List<Texture> textures() {
      return this.textures;
   }

   public List<Image> images() {
      return this.images;
   }

   public List<AnimationClip> animations() {
      return this.animations;
   }

   public long memoryBytes() {
      return this.memoryBytes;
   }
}
