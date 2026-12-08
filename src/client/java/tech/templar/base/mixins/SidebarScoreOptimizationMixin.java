package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import tech.templar.util.cache.ScoreboardCache;
import tech.templar.render.FontGenerationUtil;
import tech.templar.util.cache.ScoreRevisionAccess;

@Mixin(Hud.class)
public abstract class SidebarScoreOptimizationMixin {
   @Shadow
   @Final
   private static Comparator<PlayerScoreEntry> SCORE_DISPLAY_ORDER;
   @Unique
   private final ScoreboardCache templar$sidebarScores = new ScoreboardCache();

   @WrapOperation(
      method = "displayScoreboardSidebar",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/scores/Scoreboard;listPlayerScores(Lnet/minecraft/world/scores/Objective;)Ljava/util/Collection;"
      )
   )
   private Collection<PlayerScoreEntry> templar$cachedRows(Scoreboard scoreboard, Objective objective, Operation<Collection<PlayerScoreEntry>> original) {
      if (FontGenerationUtil.ENABLED && scoreboard.getClass() == Scoreboard.class) {
         long revision = ((ScoreRevisionAccess)scoreboard).templar$scoreRevision();
         List<PlayerScoreEntry> hit = this.templar$sidebarScores.find(objective, revision);
         return hit != null
            ? hit
            : this.templar$sidebarScores
               .remember(objective, revision, (Collection<PlayerScoreEntry>)original.call(new Object[]{scoreboard, objective}), SCORE_DISPLAY_ORDER);
      } else {
         return (Collection<PlayerScoreEntry>)original.call(new Object[]{scoreboard, objective});
      }
   }

   @WrapOperation(
      method = "displayScoreboardSidebar",
      at = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;sorted(Ljava/util/Comparator;)Ljava/util/stream/Stream;")
   )
   private Stream<PlayerScoreEntry> templar$alreadySorted(
      Stream<PlayerScoreEntry> stream, Comparator<PlayerScoreEntry> order, Operation<Stream<PlayerScoreEntry>> original, @Local Objective objective
   ) {
      return FontGenerationUtil.ENABLED && objective.getScoreboard().getClass() == Scoreboard.class
         ? stream
         : (Stream)original.call(new Object[]{stream, order});
   }
}
