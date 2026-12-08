package tech.templar.render;
import tech.templar.util.cache.Recent;
import tech.templar.util.render.Scope;
import tech.templar.util.text.TextScopes;

public final class GlyphBatchScope {
   public static final ThreadLocal<TextScopes> SCOPES = ThreadLocal.withInitial(TextScopes::new);

   public static boolean begin() {
      if (!FontGenerationUtil.ENABLED) {
         return false;
      }

      TextScopes context = SCOPES.get();
      if (context.depth > 0) {
         context.scopes.get(context.depth - 1).flush();
      }

      if (context.depth == context.scopes.size()) {
         context.scopes.add(new Scope());
      }

      context.depth++;
      return true;
   }

   public static boolean active() {
      return FontGenerationUtil.ENABLED && SCOPES.get().depth > 0;
   }

   public static void register(Recent atlas) {
      TextScopes context = SCOPES.get();
      Scope scope = context.scopes.get(context.depth - 1);
      if (scope.recent != atlas) {
         if (!scope.atlases.contains(atlas)) {
            scope.atlases.add(atlas);
         }

         scope.recent = atlas;
      }
   }

   public static void end() {
      TextScopes context = SCOPES.get();
      Scope scope = context.scopes.get(context.depth - 1);

      try {
         scope.flush();
      } finally {
         scope.atlases.clear();
         scope.recent = null;
         context.depth--;
      }
   }
}
