package tech.templar.util.render;

public enum DissolveStyle {
   RADIAL("Разлёт"),
   LAYERS("Слои"),
   VORTEX("Вихрь"),
   ASH("Пепел"),
   NOVA("Сверхновая");

   public final String label;

   DissolveStyle(String label) {
      this.label = label;
   }

   public static DissolveStyle from(String label) {
      for (DissolveStyle style : values()) {
         if (style.label.equals(label)) {
            return style;
         }
      }

      return RADIAL;
   }
}
