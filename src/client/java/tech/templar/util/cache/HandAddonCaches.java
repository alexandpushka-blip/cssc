package tech.templar.util.cache;
import tech.templar.render.ItemModelCache;

import java.io.IOException;
import java.util.ArrayList;

public class HandAddonCaches {
   public static ArrayList<ItemAddonsCache> handAddonsCache = new ArrayList<>();
   public static ArrayList<ItemAddonsCache> handRelativeAddonsCache = new ArrayList<>();
   public static ArrayList<ItemAddonsCache> itemAddonsCache = new ArrayList<>();
   public static ArrayList<ItemModelCache> itemModelAddonsCache = new ArrayList<>();
   public static ItemAddonsCache handScriptCache;
   public static ItemAddonsCache handRelativeScriptCache;
   public static ItemAddonsCache itemScriptCache;
   public static ItemModelCache itemModelCache;

   static {
      try {
         handScriptCache = new ItemAddonsCache("return");
         handRelativeScriptCache = new ItemAddonsCache("return");
         itemScriptCache = new ItemAddonsCache("return");
         itemModelCache = new ItemModelCache("return");
      } catch (IOException iOException) {
         throw new RuntimeException(iOException);
      }
   }
}
