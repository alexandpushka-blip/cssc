package tech.templar.util.render;

public record Primitive(
   int node, int skin, int material, float[] positions, float[] normals, float[] uv, int[] indices, int[] joints, float[] weights, int influences
) {
}
