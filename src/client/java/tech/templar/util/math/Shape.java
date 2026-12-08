package tech.templar.util.math;

public enum Shape {
   CLASSIC("Классика"),
   VORTEX("Вихрь"),
   CONSTELLATION("Созвездие"),
   CONTOUR("Контур"),
   FACETS("Грани"),
   CORE("Ядро");

   public final String label;

   Shape(String label) {
      this.label = label;
   }

   public static Shape from(String label) {
      for (Shape value : values()) {
         if (value.label.equals(label)) {
            return value;
         }
      }

      return CLASSIC;
   }
}
