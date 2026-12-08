package tech.templar.render.particle;

public enum ParticleMode {
   HELIX("Спиральный вихрь"),
   SINGULARITY("Сингулярность"),
   ASCENSION("Возрождение"),
   FRACTURE("Кристаллический распад"),
   REWIND("Обратный распад");

   public final String label;

   ParticleMode(String label) {
      this.label = label;
   }

   public static ParticleMode from(String label) {
      for (ParticleMode mode : values()) {
         if (mode.label.equals(label)) {
            return mode;
         }
      }

      return null;
   }
}
