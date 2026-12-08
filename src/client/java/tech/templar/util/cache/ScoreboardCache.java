package tech.templar.util.cache;

import java.lang.ref.WeakReference;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;

public final class ScoreboardCache {
   public WeakReference<Objective> objective = new WeakReference<>(null);
   public long revision;
   public List<PlayerScoreEntry> entries = List.of();

   public List<PlayerScoreEntry> find(Objective target, long revision) {
      return this.objective.get() == target && this.revision == revision ? this.entries : null;
   }

   public List<PlayerScoreEntry> remember(Objective target, long revision, Collection<PlayerScoreEntry> scores, Comparator<PlayerScoreEntry> order) {
      this.entries = scores.stream().filter(entry -> !entry.isHidden()).sorted(order).limit(15L).toList();
      this.objective = new WeakReference<>(target);
      this.revision = revision;
      return this.entries;
   }
}
