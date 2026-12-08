package tech.templar.util.ui;
import tech.templar.util.misc.Forget;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class UnpinnedUtil {
   public static List<AllEntry> unpinned(List<AllEntry> entries) {
      return entries.stream().filter(entry -> !entry.pinned()).toList();
   }

   public static RemovalResult remove(List<AllEntry> all, List<AllEntry> requested, Forget forget) {
      Set<String> requestedKeys = new HashSet<>();

      for (AllEntry entry : requested) {
         requestedKeys.add(entry.key());
      }

      Set<String> retainedCredentials = new HashSet<>();

      for (AllEntry entry : all) {
         if (!requestedKeys.contains(entry.key()) && !entry.credentialId().isBlank()) {
            retainedCredentials.add(entry.credentialId());
         }
      }

      Set<String> forgotten = new HashSet<>();
      Set<String> failedCredentials = new HashSet<>();
      List<String> removed = new ArrayList<>();
      List<String> failed = new ArrayList<>();

      for (AllEntry entry : requested) {
         try {
            String id = entry.credentialId();
            if (failedCredentials.contains(id)) {
               failed.add(entry.key());
            } else {
               if (!id.isBlank() && !retainedCredentials.contains(id) && !forgotten.contains(id)) {
                  forget.forget(id);
                  forgotten.add(id);
               }

               removed.add(entry.key());
            }
         } catch (Exception failure) {
            failed.add(entry.key());
            failedCredentials.add(entry.credentialId());
         }
      }

      return new RemovalResult(List.copyOf(removed), List.copyOf(failed));
   }
}
