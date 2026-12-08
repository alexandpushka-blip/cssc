package tech.templar.util.world;
import tech.templar.util.player.PilotTaskType;
import tech.templar.world.Block;
import tech.templar.world.Entity;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;

public final class Intent {
   public PilotTaskType kind;
   public net.minecraft.world.level.block.Block block;
   public String blockId;
   public int count;
   public BlockPos pos;
   public BlockPos pos2;
   public int[] xz;
   public int yLevel = Integer.MIN_VALUE;
   public String schematic;
   public Predicate<net.minecraft.world.entity.Entity> entityFilter;
   public String entityLabel;
   public int extraA;
   public int extraB;

   public static Intent mine(net.minecraft.world.level.block.Block b, String id, int count) {
      Intent i = new Intent();
      i.kind = PilotTaskType.MINE;
      i.block = b;
      i.blockId = id;
      i.count = count;
      return i;
   }

   public static Intent gotoPos(BlockPos p) {
      Intent i = new Intent();
      i.kind = PilotTaskType.GOTO;
      i.pos = p;
      return i;
   }

   public static Intent gotoXZ(int x, int z) {
      Intent i = new Intent();
      i.kind = PilotTaskType.GOTO;
      i.xz = new int[]{x, z};
      return i;
   }

   public static Intent gotoY(int y) {
      Intent i = new Intent();
      i.kind = PilotTaskType.GOTO;
      i.yLevel = y;
      return i;
   }

   public static Intent gotoBlock(net.minecraft.world.level.block.Block b, String id) {
      Intent i = new Intent();
      i.kind = PilotTaskType.GOTO;
      i.block = b;
      i.blockId = id;
      return i;
   }

   public static Intent farm(int range) {
      Intent i = new Intent();
      i.kind = PilotTaskType.FARM;
      i.count = range;
      return i;
   }

   public static Intent explore(int[] xz) {
      Intent i = new Intent();
      i.kind = PilotTaskType.EXPLORE;
      i.xz = xz;
      return i;
   }

   public static Intent build(String name) {
      Intent i = new Intent();
      i.kind = PilotTaskType.BUILD;
      i.schematic = name;
      return i;
   }

   public static Intent follow(Predicate<net.minecraft.world.entity.Entity> f, String label) {
      Intent i = new Intent();
      i.kind = PilotTaskType.FOLLOW;
      i.entityFilter = f;
      i.entityLabel = label;
      return i;
   }

   public static Intent pickup() {
      Intent i = new Intent();
      i.kind = PilotTaskType.PICKUP;
      return i;
   }

   public static Intent kill(Predicate<net.minecraft.world.entity.Entity> f, String label, int n) {
      Intent i = new Intent();
      i.kind = PilotTaskType.KILL;
      i.entityFilter = f;
      i.entityLabel = label;
      i.count = n;
      return i;
   }

   public static Intent tunnel(int h, int w, int d) {
      Intent i = new Intent();
      i.kind = PilotTaskType.TUNNEL;
      i.count = h;
      i.extraA = w;
      i.extraB = d;
      return i;
   }

   public static Intent clear(BlockPos a, BlockPos b) {
      Intent i = new Intent();
      i.kind = PilotTaskType.CLEAR;
      i.pos = a;
      i.pos2 = b;
      return i;
   }

   public static Intent raw(String cmd) {
      Intent i = new Intent();
      i.kind = PilotTaskType.RAW;
      i.schematic = cmd;
      return i;
   }
}
