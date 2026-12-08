package tech.templar.util.world;

public enum Explosion {
   RISE("Подъём"),
   SCATTER("Разлёт"),
   IMPULSE("Импульс"),
   COLLAPSE("Схлопывание"),
   VORTEX("Воронка"),
   SPLIT("Расслоение"),
   TRAIL("Шлейф");

   public final String label;

   Explosion(String label) {
      this.label = label;
   }

   public static Explosion from(String label) {
      for (Explosion value : values()) {
         if (value.label.equals(label)) {
            return value;
         }
      }

      return RISE;
   }
}
