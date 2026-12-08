package tech.templar.base.setting;
import tech.templar.util.math.Easing;
import tech.templar.util.render.Animation;

import lombok.Generated;

public class CategoryAnimations {
   public final Animation categoryAnimation = new Animation(300L, Easing.EASE_OUT_QUART);
   public final Animation hoveredAnimation = new Animation(300L, Easing.EASE_OUT_QUART);
}
