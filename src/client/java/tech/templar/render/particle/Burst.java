package tech.templar.render.particle;

public record Burst(float x, float y, float z, float scale, float yaw, float tilt, float opacity, int part) {
   public static final Burst STILL = new Burst(0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, -1);
}
