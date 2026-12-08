package tech.templar.util.system;
import tech.templar.util.cache.FrameSnapshot;
import tech.templar.util.script.LuaSafe;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public class PInstance {
   @LuaSafe
   public double getHealth(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).health;
   }

   @LuaSafe
   public boolean isSneaking(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).sneaking;
   }

   @LuaSafe
   public boolean isOnGround(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).grounded;
   }

   @LuaSafe
   public boolean isSwimming(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).swimming;
   }

   @LuaSafe
   public boolean isClimbing(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).climbing;
   }

   @LuaSafe
   public boolean isCrawling(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).crawling;
   }

   @LuaSafe
   public boolean isSubmergedInWater(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).submerged;
   }

   @LuaSafe
   public boolean isTouchingWater(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).touchingWater;
   }

   @LuaSafe
   public boolean isUsingSpyglass(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).spyglass;
   }

   @LuaSafe
   public boolean isUsingRiptide(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).riptide;
   }

   @LuaSafe
   public double getX(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).x;
   }

   @LuaSafe
   public double getY(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).y;
   }

   @LuaSafe
   public double getZ(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).z;
   }

   @LuaSafe
   public double getXSpeed(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).xSpeed;
   }

   @LuaSafe
   public double getYSpeed(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).ySpeed;
   }

   @LuaSafe
   public double getZSpeed(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).zSpeed;
   }

   @LuaSafe
   public double getSpeed(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).speed;
   }

   @LuaSafe
   public boolean isUsingItem(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).usingItem;
   }

   @LuaSafe
   public double getYaw(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).yaw;
   }

   @LuaSafe
   public double getPitch(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).pitch;
   }

   @LuaSafe
   public ItemStack getMainItem(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).mainItem;
   }

   @LuaSafe
   public ItemStack getOffhandItem(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).offItem;
   }

   @LuaSafe
   public InteractionHand getActiveHand(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).activeHand;
   }

   @LuaSafe
   public int getAge(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).age;
   }

   @LuaSafe
   public boolean isItemCoolingDown(ItemStack item, AbstractClientPlayer player) {
      return player.getCooldowns().isOnCooldown(item);
   }

   @LuaSafe
   public double getSwingCount(AbstractClientPlayer player) {
      return FrameSnapshot.get(player).swingCount;
   }

   @LuaSafe
   public String getStandingBlock(AbstractClientPlayer player) {
      return player.level().getBlockState(player.blockPosition().below()).typeHolder().getRegisteredName();
   }

   @LuaSafe
   public String getBlockBelow(AbstractClientPlayer player, int steps) {
      return player.level().getBlockState(player.blockPosition().below().below(steps)).typeHolder().getRegisteredName();
   }

   @LuaSafe
   public String getBlockAbove(AbstractClientPlayer player, int steps) {
      return player.level().getBlockState(player.blockPosition().above().above().above(steps)).typeHolder().getRegisteredName();
   }

   @LuaSafe
   public boolean hasVehicle(AbstractClientPlayer player, int steps) {
      return FrameSnapshot.get(player).passenger;
   }
}
