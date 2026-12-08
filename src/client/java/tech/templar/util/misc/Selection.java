package tech.templar.util.misc;

public record Selection(long mask, String reason) {

   public boolean available() {
      return this.mask != 0L;
   }
}
