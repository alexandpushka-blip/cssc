package tech.templar.render;
import tech.templar.util.render.Ticker;
import tech.templar.util.script.HmiPackManager;
import tech.templar.util.system.Mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public class HeldItemRenderContext {
   public PoseStack matrices;
   public String hmiPreset = "standard";
   public boolean bl;
   public float swingProgress;
   public ItemStack item;
   public AbstractClientPlayer player;
   public InteractionHand hand;
   public boolean mainHand;
   public float deltaTime;
   public float equipProgress;
   public float mainHandSwingProgress;
   public int mainHandSwingCount;
   public float offHandSwingProgress;
   public boolean mainHandSwitchEvent;
   public boolean offHandSwitchEvent;
   public boolean swingMHand;
   public boolean swingOHand;
   public boolean interact;
   public boolean blockBreaking;
   public List<Ticker> particles;

   public void update(
      PoseStack matrices,
      boolean bl,
      float swingProgress,
      ItemStack item,
      AbstractClientPlayer player,
      InteractionHand hand,
      boolean mainHand,
      float deltaTime,
      float equipProgress,
      float mainHandSwingProgress,
      float offHandSwingProgress,
      boolean mainHandSwitchEvent,
      boolean offHandSwitchEvent,
      boolean swingMHand,
      boolean swingOHand,
      boolean interact,
      boolean blockBreaking,
      List<Ticker> particles
   ) {
      this.matrices = matrices;
      this.hmiPreset = HmiPackManager.animationPreset();
      this.bl = bl;
      this.swingProgress = swingProgress;
      this.item = item;
      this.player = player;
      this.hand = hand;
      this.mainHand = mainHand;
      this.deltaTime = deltaTime;
      this.equipProgress = equipProgress;
      this.mainHandSwingProgress = mainHandSwingProgress;
      this.mainHandSwingCount = player instanceof Mixin accessor ? accessor.hmi$getSwingCount() : 0;
      this.offHandSwingProgress = offHandSwingProgress;
      this.mainHandSwitchEvent = mainHandSwitchEvent;
      this.offHandSwitchEvent = offHandSwitchEvent;
      this.swingMHand = swingMHand;
      this.swingOHand = swingOHand;
      this.interact = interact;
      this.blockBreaking = blockBreaking;
      this.particles = particles;
   }
}
