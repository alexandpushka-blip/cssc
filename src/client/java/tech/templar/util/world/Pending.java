package tech.templar.util.world;

import net.minecraft.core.BlockPos;

public final class Pending {
   public final int sequence;
   public final BlockPos position;
   public final long sentAt;
   public volatile boolean acknowledged;

   public Pending(int sequence, BlockPos position, long sentAt) {
      this.sequence = sequence;
      this.position = position;
      this.sentAt = sentAt;
   }

   public int sequence() {
      return this.sequence;
   }

   public BlockPos position() {
      return this.position;
   }

   public long sentAt() {
      return this.sentAt;
   }
}
