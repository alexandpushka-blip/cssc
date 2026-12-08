package tech.templar.render;
import tech.templar.base.event.CapeMovementMode;
import tech.templar.util.render.WindMode;

public final class CapePhysicsConfig {
   public static final WindMode WIND_MODE = WindMode.WAVES;
   public static final CapeStyle CAPE_STYLE = CapeStyle.SMOOTH;
   public static final CapeMovementMode CAPE_MOVEMENT = CapeMovementMode.BASIC_SIMULATION;
   public static final int GRAVITY = 25;
   public static final int HEIGHT_MULTIPLIER = 5;
   public static final int STRAFE_MULTIPLIER = 3;
}
