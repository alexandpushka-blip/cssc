package tech.templar.util.render;
import tech.templar.util.cache.Recent;

import java.util.ArrayList;

public final class Scope {
   public final ArrayList<Recent> atlases = new ArrayList<>(2);
   public Recent recent;

   public void flush() {
      for (int i = 0; i < this.atlases.size(); i++) {
         this.atlases.get(i).templar$flushItemBatch();
      }
   }
}
