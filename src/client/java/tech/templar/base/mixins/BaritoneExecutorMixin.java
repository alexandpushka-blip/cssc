package tech.templar.base.mixins;

import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "baritone.a", remap = false)
public class BaritoneExecutorMixin {
   @Shadow
   private static ThreadPoolExecutor a;

   @Inject(method = "<clinit>", at = @At("RETURN"))
   private static void templar$daemonCacheWorkers(CallbackInfo ci) {
      ThreadFactory factory = Executors.defaultThreadFactory();
      a.setThreadFactory(task -> {
         Thread worker = factory.newThread(task);
         worker.setDaemon(true);
         return worker;
      });
   }
}
