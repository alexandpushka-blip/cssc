package tech.templar.base.mixins;

import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.util.cache.ScoreRevisionAccess;

@Mixin(Scoreboard.class)
public abstract class ScoreboardRevisionMixin implements ScoreRevisionAccess {
   @Unique
   private long templar$scoreRevision;

   @Override
   public long templar$scoreRevision() {
      return this.templar$scoreRevision;
   }

   @Inject(
      method = {
            "onScoreChanged",
            "onPlayerRemoved",
            "onPlayerScoreRemoved",
            "onObjectiveAdded",
            "onObjectiveChanged",
            "onObjectiveRemoved",
            "resetAllPlayerScores",
            "resetSinglePlayerScore"
      },
      at = @At("HEAD")
   )
   private void templar$scoreChanged(CallbackInfo ci) {
      this.templar$scoreRevision++;
   }

   @Inject(method = "getOrCreatePlayerScore", at = @At("RETURN"))
   private void templar$scoreMayHaveBeenCreated(CallbackInfoReturnable<ScoreAccess> cir) {
      this.templar$scoreRevision++;
   }
}
