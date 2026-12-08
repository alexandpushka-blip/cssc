package tech.templar.ui;
import tech.templar.util.math.Easing;
import tech.templar.util.render.Animation;

import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;

public final class Rows {
   public final Animation anim = new Animation(220L, Easing.EASE_OUT_QUAD);
   public Holder<MobEffect> effect;
   public String name = "";
   public int amplifier;
   public int durationTicks;
   public int maxDurationTicks = 1;
   public boolean infinite;
   public int color;
   public boolean active;
   public String durationText = "";
   public String levelText = "";
   public float nameWidth;
   public float levelWidth;
   public float timerWidth;
   public int formattedSeconds = Integer.MIN_VALUE;
   public Locale durationLocale;
}
