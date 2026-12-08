package tech.templar.render.particle;

import com.mojang.blaze3d.pipeline.TextureTarget;

public final class Trail {
   public TextureTarget history;
   public TextureTarget output;
   public long lastFrameNanos;
   public float hitFade;
   public boolean wasSwinging;
   public float lastYaw;
   public float lastPitch;
   public boolean cameraValid;
   public int mode = -1;
}
