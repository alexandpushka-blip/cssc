package tech.templar.util.render;

import org.joml.Matrix4f;

public final class Pool {
   public final Matrix4f[] matrices = new Matrix4f[8];
   public int depth;
}
