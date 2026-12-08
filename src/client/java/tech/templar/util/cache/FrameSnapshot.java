package tech.templar.util.cache;
import tech.templar.util.system.Mixin;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.lib.jse.CoerceJavaToLua;

public final class FrameSnapshot {
   public static final FrameSnapshot SNAPSHOT = new FrameSnapshot();
   public static long frame;
   public long captured = -1L;
   public AbstractClientPlayer owner;
   public final LuaTable lua = new LuaTable();
   public boolean luaReady;
   public double health;
   public double x;
   public double y;
   public double z;
   public double xSpeed;
   public double ySpeed;
   public double zSpeed;
   public double speed;
   public double yaw;
   public double pitch;
   public double swingCount;
   public boolean sneaking;
   public boolean grounded;
   public boolean swimming;
   public boolean climbing;
   public boolean crawling;
   public boolean submerged;
   public boolean touchingWater;
   public boolean spyglass;
   public boolean riptide;
   public boolean usingItem;
   public boolean passenger;
   public int age;
   public ItemStack mainItem;
   public ItemStack offItem;
   public InteractionHand activeHand;

   public static void beginFrame() {
      frame++;
   }

   public static FrameSnapshot get(AbstractClientPlayer player) {
      if (SNAPSHOT.captured != frame || SNAPSHOT.owner != player) {
         SNAPSHOT.capture(player);
      }

      return SNAPSHOT;
   }

   public void capture(AbstractClientPlayer player) {
      this.luaReady = false;
      this.captured = frame;
      this.owner = player;
      this.health = player.getHealth();
      this.x = player.getX();
      this.y = player.getY();
      this.z = player.getZ();
      Vec3 movement = player.getDeltaMovement();
      this.xSpeed = movement.x();
      this.ySpeed = movement.y();
      this.zSpeed = movement.z();
      this.speed = movement.length();
      this.yaw = player.getYHeadRot();
      this.pitch = player.getXRot();
      this.sneaking = player.isShiftKeyDown();
      this.grounded = player.onGround();
      this.swimming = player.isSwimming();
      this.climbing = player.onClimbable();
      this.crawling = player.isVisuallyCrawling();
      this.submerged = player.isUnderWater();
      this.touchingWater = player.isInWater();
      this.spyglass = player.isScoping();
      this.riptide = player.isAutoSpinAttack();
      this.usingItem = player.isUsingItem();
      this.passenger = player.isPassenger();
      this.age = player.tickCount;
      this.mainItem = player.getMainHandItem();
      this.offItem = player.getOffhandItem();
      this.activeHand = player.getUsedItemHand();
      this.swingCount = player instanceof Mixin access ? access.hmi$getSwingCount() : 0.0;
   }

   public static LuaTable lua(AbstractClientPlayer player) {
      FrameSnapshot state = get(player);
      if (!state.luaReady) {
         state.lua.set("speed", LuaValue.valueOf(state.speed));
         state.lua.set("ySpeed", LuaValue.valueOf(state.ySpeed));
         state.lua.set("pitch", LuaValue.valueOf(state.pitch));
         state.lua.set("yaw", LuaValue.valueOf(state.yaw));
         state.lua.set("age", LuaValue.valueOf(state.age));
         state.lua.set("swingCount", LuaValue.valueOf(state.swingCount));
         state.lua.set("sneaking", LuaValue.valueOf(state.sneaking));
         state.lua.set("grounded", LuaValue.valueOf(state.grounded));
         state.lua.set("swimming", LuaValue.valueOf(state.swimming));
         state.lua.set("climbing", LuaValue.valueOf(state.climbing));
         state.lua.set("crawling", LuaValue.valueOf(state.crawling));
         state.lua.set("submerged", LuaValue.valueOf(state.submerged));
         state.lua.set("touchingWater", LuaValue.valueOf(state.touchingWater));
         state.lua.set("spyglass", LuaValue.valueOf(state.spyglass));
         state.lua.set("riptide", LuaValue.valueOf(state.riptide));
         state.lua.set("usingItem", LuaValue.valueOf(state.usingItem));
         state.lua.set("mainItem", CoerceJavaToLua.coerce(state.mainItem));
         state.lua.set("offItem", CoerceJavaToLua.coerce(state.offItem));
         state.lua.set("activeHand", CoerceJavaToLua.coerce(state.activeHand));
         state.luaReady = true;
      }

      return state.lua;
   }

   public static void clear() {
      SNAPSHOT.owner = null;
      SNAPSHOT.mainItem = SNAPSHOT.offItem = null;
      SNAPSHOT.activeHand = null;
      SNAPSHOT.captured = -1L;
      SNAPSHOT.luaReady = false;
      SNAPSHOT.lua.set("mainItem", LuaValue.NIL);
      SNAPSHOT.lua.set("offItem", LuaValue.NIL);
      SNAPSHOT.lua.set("activeHand", LuaValue.NIL);
   }
}
