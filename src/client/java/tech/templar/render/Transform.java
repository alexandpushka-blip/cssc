package tech.templar.render;

public record Transform(float x, float y, float z, float rotateX, float rotateY, float rotateZ, float scaleX, float scaleY, float scaleZ) {
   public static final Transform IDENTITY = new Transform(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);

   public Transform(float x, float y, float z, float rotateX, float rotateY, float rotateZ, float scaleX, float scaleY, float scaleZ) {
      if (Float.isFinite(x)
         && Float.isFinite(y)
         && Float.isFinite(z)
         && Float.isFinite(rotateX)
         && Float.isFinite(rotateY)
         && Float.isFinite(rotateZ)
         && Float.isFinite(scaleX)
         && Float.isFinite(scaleY)
         && Float.isFinite(scaleZ)) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.rotateX = rotateX;
         this.rotateY = rotateY;
         this.rotateZ = rotateZ;
         this.scaleX = scaleX;
         this.scaleY = scaleY;
         this.scaleZ = scaleZ;
      } else {
         throw new IllegalArgumentException("Model transform values must be finite");
      }
   }
}
