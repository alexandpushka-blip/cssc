package tech.templar.util.misc;

public record Match(int start, int end, String x, String z) {

   public String command() {
      return ".gps " + this.x + " " + this.z;
   }
}
