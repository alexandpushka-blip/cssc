package tech.templar.render;
import tech.templar.util.render.AnimationChannel;

import java.util.List;
import java.util.Objects;

public record AnimationClip(String name, List<AnimationChannel> channels, float duration) {

   public AnimationClip(String name, List<AnimationChannel> channels, float duration) {
      name = Objects.requireNonNull(name, "name");
      channels = List.copyOf(channels);
      if (Float.isFinite(duration) && !(duration < 0.0F)) {
         this.name = name;
         this.channels = channels;
         this.duration = duration;
      } else {
         throw new IllegalArgumentException("Invalid clip duration");
      }
   }
}
