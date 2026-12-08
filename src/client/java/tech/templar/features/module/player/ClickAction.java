package tech.templar.features.module.player;

import net.minecraft.ChatFormatting;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.SwingSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import tech.templar.Templar;
import tech.templar.base.setting.ActionType;
import tech.templar.util.world.BasicThrowUtil;
import tech.templar.base.setting.Bind;
import tech.templar.base.module.Category;
import tech.templar.base.event.PreMotionEvent;
import tech.templar.base.event.TickEvent;
import tech.templar.base.setting.ColorMode;
import tech.templar.util.render.CreatePrefixUtil;
import tech.templar.world.DidRayTraceHitUtil;
import tech.templar.base.event.Event;
import tech.templar.util.player.FriendManager;
import tech.templar.base.event.GetBindEvent;
import tech.templar.base.setting.Glow;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.util.net.Mouse;
import tech.templar.base.event.SkipEvent;
import tech.templar.util.net.Sprint;
import tech.templar.util.player.SwapKey;
import tech.templar.base.setting.Targets;

@ModuleInfo(name = "ClickAction", category = Category.Player)
public final class ClickAction extends Module {
   public static final String CLICK_PEARL = "ClickPearl";
   public static final String CLICK_FRIEND = "ClickFriend";
   public static final double FRIEND_RANGE = 99999.0;
   public final Targets functions = new Targets("Функции").values(new Glow("ClickPearl").defaultValue(true), new Glow("ClickFriend").defaultValue(true));
   public final ColorMode pearlMode = new ColorMode("Мод")
      .defaultValue("Обычный")
      .values("Обычный", "Легитный")
      .setVisible(() -> this.functions.isEnabled("ClickPearl"));
   public final SwapKey pearlKey = new SwapKey("Клавиша броска")
      .defaultValue(new Bind(2, ActionType.TOGGLE))
      .setVisible(() -> this.functions.isEnabled("ClickPearl"));
   public final SwapKey friendKey = new SwapKey("Клавиша друга")
      .defaultValue(new Bind(2, ActionType.TOGGLE))
      .setVisible(() -> this.functions.isEnabled("ClickFriend"));
   public boolean pearlUsed;

   @Override
   public void onEvent(Event event) {
      if (mc.player != null && mc.level != null && mc.gameMode != null) {
         if (event instanceof GetBindEvent key) {
            this.handleClick(key.getBind());
         } else if (event instanceof Mouse mouse) {
            this.handleClick(mouse.getBind());
         }

         if (!this.functions.isEnabled("ClickPearl")) {
            this.clearPearlState();
         } else if (event instanceof SkipEvent || event instanceof Sprint || event instanceof TickEvent || event instanceof PreMotionEvent) {
            if (this.pearlMode.is("Обычный")) {
               if (event instanceof SkipEvent && this.pearlUsed) {
                  BasicThrowUtil.basicThrow(Items.ENDER_PEARL);
                  this.pearlUsed = false;
               }
            } else {
               this.handleLegitPearl(event);
            }
         }
      } else {
         this.clearPearlState();
      }
   }

   public void handleClick(Bind pressed) {
      if (pressed.getActionType() != ActionType.HOLD && mc.gui.screen() == null) {
         boolean friendPressed = this.functions.isEnabled("ClickFriend") && pressed.getKey() == this.friendKey.getValue().getKey();
         boolean pearlPressed = this.functions.isEnabled("ClickPearl") && pressed.getKey() == this.pearlKey.getValue().getKey();
         if (friendPressed || pearlPressed) {
            if (!friendPressed || !this.toggleFriendUnderCrosshair()) {
               if (pearlPressed) {
                  this.pearlUsed = true;
               }
            }
         }
      }
   }

   public boolean toggleFriendUnderCrosshair() {
      Player player = this.findFriendTarget();
      if (player == null) {
         return false;
      }

      String name = player.getScoreboardName();
      FriendManager friends = Templar.getInstance().getFriendManager();
      if (friends.isFriend(name)) {
         friends.removeFriend(name);
         CreatePrefixUtil.send(ChatFormatting.GRAY + "Игрок " + ChatFormatting.WHITE + name + ChatFormatting.GRAY + " удалён из друзей");
      } else {
         friends.addFriend(name);
         CreatePrefixUtil.send(ChatFormatting.GRAY + "Игрок " + ChatFormatting.WHITE + name + ChatFormatting.GRAY + " добавлен в друзья");
      }

      return true;
   }

   public Player findFriendTarget() {
      Vec3 eye = mc.player.getEyePosition(1.0F);
      Player closest = null;
      double closestDistance = Double.POSITIVE_INFINITY;

      for (Player candidate : mc.level.players()) {
         if (candidate != mc.player && candidate.isAlive() && !candidate.isRemoved()) {
            Vec3 hit = candidate.getBoundingBox().contains(eye) ? eye : DidRayTraceHitUtil.raycastEntity(candidate, 99999.0);
            if (hit != null) {
               double distance = eye.distanceToSqr(hit);
               if (distance < closestDistance) {
                  closest = candidate;
                  closestDistance = distance;
               }
            }
         }
      }

      return closest;
   }

   public void handleLegitPearl(Event event) {
      if (event instanceof TickEvent) {
         if (this.pearlUsed) {
            BasicThrowUtil.superLegitThrow(Items.ENDER_PEARL);
            this.pearlUsed = false;
         }
      }
   }

   public boolean usePearlFromHand(InteractionHand hand) {
      if (!mc.player.getItemInHand(hand).is(Items.ENDER_PEARL)) {
         return false;
      }

      if (mc.gameMode.useItem(mc.player, hand) instanceof Success success) {
         if (success.swingSource() == SwingSource.CLIENT) {
            mc.player.swing(hand);
         }

         mc.gameRenderer.itemInHandRenderer.itemUsed(hand);
         return true;
      } else {
         return false;
      }
   }

   public void clearPearlState() {
      this.pearlUsed = false;
   }

   @Override
   public void onDisable() {
      this.clearPearlState();
      super.onDisable();
   }
}
