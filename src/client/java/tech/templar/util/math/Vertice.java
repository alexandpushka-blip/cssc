package tech.templar.util.math;

public record Vertice(float x, float y, float z, float u, float v, float nx, float ny, float nz) {

   public Vertice withNormal(float nx, float ny, float nz) {
      return new Vertice(this.x, this.y, this.z, this.u, this.v, nx, ny, nz);
   }
}
