package tech.templar.render;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;

public final class PlayerPose {
   public double x;
   public double y;
   public double z;
   public float bbWidth;
   public float bbHeight;
   public float yBodyRot;
   public float yHeadRot;
   public float xRot;
   public float limbPos;
   public float limbAmt;
   public float health;
   public Identifier skin;
   public AbstractClientPlayer source;

   public PlayerPose set(AbstractClientPlayer player) {
      this.source = player;
      this.x = player.getX();
      this.y = player.getY();
      this.z = player.getZ();
      this.bbWidth = player.getBbWidth();
      this.bbHeight = player.getBbHeight();
      this.yBodyRot = player.yBodyRot;
      this.yHeadRot = player.yHeadRot;
      this.xRot = player.getXRot();
      this.limbPos = player.walkAnimation.position();
      this.limbAmt = Math.min(1.0F, player.walkAnimation.speed());
      this.health = player.getHealth();
      this.skin = player.getSkin().body().texturePath();
      return this;
   }
}
