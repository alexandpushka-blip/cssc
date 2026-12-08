package tech.templar.util.net;
import tech.templar.util.system.SendMode;
import tech.templar.base.event.Packet;

import org.jetbrains.annotations.Nullable;

public final class Previous {
   public net.minecraft.network.protocol.Packet<?> packet;
   public SendMode mode;
   @Nullable
   public Previous previous;
   public boolean eventPhaseClaimed;
   @Nullable
   public Previous nextFree;
}
