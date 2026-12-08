package tech.templar.auth;
import tech.templar.render.Bone;
import tech.templar.render.Model;
import tech.templar.render.Transform;
import tech.templar.util.io.Socket;
import tech.templar.util.auth.Source;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public record Profile(
   String displayName,
   Transform transform,
   Map<Bone, Integer> bones,
   Map<Socket, Integer> sockets,
   Map<Source, String> clips,
   Set<String> tags,
   boolean favorite
) {

   public Profile(
      String displayName,
      Transform transform,
      Map<Bone, Integer> bones,
      Map<Socket, Integer> sockets,
      Map<Source, String> clips,
      Set<String> tags,
      boolean favorite
   ) {
      displayName = Objects.requireNonNull(displayName, "displayName").strip();
      if (displayName.isEmpty()) {
         throw new IllegalArgumentException("Model display name cannot be blank");
      }

      transform = Objects.requireNonNull(transform, "transform");
      bones = nodeMap(bones, "bone");
      sockets = nodeMap(sockets, "socket");
      clips = clipMap(clips);
      LinkedHashSet<String> cleanTags = new LinkedHashSet<>();

      for (String tag : Objects.requireNonNull(tags, "tags")) {
         String clean = Objects.requireNonNull(tag, "tag").strip();
         if (!clean.isEmpty()) {
            cleanTags.add(clean);
         }
      }

      tags = Set.copyOf(cleanTags);
      this.displayName = displayName;
      this.transform = transform;
      this.bones = bones;
      this.sockets = sockets;
      this.clips = clips;
      this.tags = tags;
      this.favorite = favorite;
   }

   public static Profile defaults(String displayName) {
      return new Profile(displayName, Transform.IDENTITY, Map.of(), Map.of(), Map.of(), Set.of(), false);
   }

   public Profile withTransform(Transform value) {
      return new Profile(this.displayName, value, this.bones, this.sockets, this.clips, this.tags, this.favorite);
   }

   public Profile withFavorite(boolean value) {
      return new Profile(this.displayName, this.transform, this.bones, this.sockets, this.clips, this.tags, value);
   }

   public static <K> Map<K, Integer> nodeMap(Map<K, Integer> source, String kind) {
      LinkedHashMap<K, Integer> result = new LinkedHashMap<>();
      Objects.requireNonNull(source, kind + "s").forEach((key, node) -> {
         if (key != null && node != null && node >= 0) {
            result.put((K)key, node);
         } else {
            throw new IllegalArgumentException("Invalid " + kind + " mapping");
         }
      });
      return Map.copyOf(result);
   }

   public static Map<Source, String> clipMap(Map<Source, String> source) {
      LinkedHashMap<Source, String> result = new LinkedHashMap<>();
      Objects.requireNonNull(source, "clips").forEach((action, clip) -> {
         String clean = Objects.requireNonNull(clip, "clip").strip();
         if (action != null && !clean.isEmpty()) {
            result.put(action, clean);
         } else {
            throw new IllegalArgumentException("Invalid action clip mapping");
         }
      });
      return Map.copyOf(result);
   }
}
