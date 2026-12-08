package tech.templar.util.math;
import tech.templar.util.render.Pool;

import org.joml.Matrix4f;

public final class MatrixPool {
   public static final ThreadLocal<Pool> POOLS = ThreadLocal.withInitial(Pool::new);

   public static int depth() {
      return POOLS.get().depth;
   }

   public static Matrix4f borrow() {
      Pool pool = POOLS.get();
      int slot = pool.depth++;
      if (slot >= pool.matrices.length) {
         return new Matrix4f();
      }

      Matrix4f matrix = pool.matrices[slot];
      if (matrix == null) {
         pool.matrices[slot] = matrix = new Matrix4f();
      }

      return matrix.identity();
   }

   public static void restore(int depth) {
      POOLS.get().depth = depth;
   }
}
