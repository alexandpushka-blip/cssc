package tech.templar.util.render;
import tech.templar.util.math.Easing;
import tech.templar.util.player.PrefixSegment;

import java.util.List;

public final class AnimationState {
   public final Animation anim = new Animation(220L, Easing.EASE_OUT_QUAD);
   public String name = "";
   public String displayName = "";
   public String status = "ONLINE";
   public List<PrefixSegment> prefix = List.of();
   public boolean vanished;
   public boolean active;
   public float displayWidth;
}
