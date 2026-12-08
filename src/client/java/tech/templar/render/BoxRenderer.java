package tech.templar.render;
import tech.templar.render.core.Color;
import tech.templar.render.core.Mesh;
import tech.templar.ui.RenderColorVertexElement;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.vertex.mesh.MeshBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class BoxRenderer {
   public static void draw(Vector3f position, Color color) {
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().POSITION_COLOR);
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      MeshBuilder cubeBuilder = com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(CubeDrawMode.CUBE, CrmVertexFormats.POSITION_COLOR);
      MeshBuilder cubeOutlineBuilder = com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(CubeDrawMode.CUBE_OUTLINE, CrmVertexFormats.POSITION_COLOR);
      drawBox(cubeBuilder, position, color.multiply(Color.of(1.0F, 1.0F, 1.0F, 0.3F)));
      drawBox(cubeOutlineBuilder, position, color);
      CometRenderer.draw(cubeBuilder.buildNullable());
      CometRenderer.draw(cubeOutlineBuilder.buildNullable());
   }

   public static void drawBoundingBox(Vector3f position, Color color, AABB boundingBox) {
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().POSITION_COLOR);
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      MeshBuilder cubeBuilder = com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(CubeDrawMode.CUBE, CrmVertexFormats.POSITION_COLOR);
      MeshBuilder cubeOutlineBuilder = com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(CubeDrawMode.CUBE_OUTLINE, CrmVertexFormats.POSITION_COLOR);
      drawBoundingBox(cubeBuilder, position, color.multiply(Color.of(1.0F, 1.0F, 1.0F, 0.3F)), boundingBox);
      drawBoundingBox(cubeOutlineBuilder, position, color, boundingBox);
      CometRenderer.draw(cubeBuilder.buildNullable());
      CometRenderer.draw(cubeOutlineBuilder.buildNullable());
   }

   public static void drawBoundingBox(AABB boundingBox, Color color) {
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().POSITION_COLOR);
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      MeshBuilder cube = com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(CubeDrawMode.CUBE, CrmVertexFormats.POSITION_COLOR);
      MeshBuilder outline = com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(CubeDrawMode.CUBE_OUTLINE, CrmVertexFormats.POSITION_COLOR);
      drawExactBoundingBox(cube, color.multiply(Color.of(1.0F, 1.0F, 1.0F, 0.3F)), boundingBox);
      drawExactBoundingBox(outline, color, boundingBox);
      CometRenderer.draw(cube.buildNullable());
      CometRenderer.draw(outline.buildNullable());
   }

   public static void drawExactBoundingBoxes(Color color, Iterable<AABB> boundingBoxes) {
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().POSITION_COLOR);
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      MeshBuilder cubeBuilder = com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(CubeDrawMode.CUBE, CrmVertexFormats.POSITION_COLOR);
      MeshBuilder cubeOutlineBuilder = com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(CubeDrawMode.CUBE_OUTLINE, CrmVertexFormats.POSITION_COLOR);
      Color fillColor = color.multiply(Color.of(1.0F, 1.0F, 1.0F, 0.18F));

      for (AABB boundingBox : boundingBoxes) {
         drawExactBoundingBox(cubeBuilder, fillColor, boundingBox);
         drawExactBoundingBox(cubeOutlineBuilder, color, boundingBox);
      }

      CometRenderer.draw(cubeBuilder.buildNullable());
      CometRenderer.draw(cubeOutlineBuilder.buildNullable());
   }

   public static void drawBox(MeshBuilder meshBuilder, Vector3f position, Color color) {
      float x = position.x;
      float y = position.y;
      float z = position.z;
      vertex(meshBuilder, x + 0.5F, y - 0.5F, z - 0.5F, color);
      vertex(meshBuilder, x + 0.5F, y - 0.5F, z + 0.5F, color);
      vertex(meshBuilder, x - 0.5F, y - 0.5F, z + 0.5F, color);
      vertex(meshBuilder, x - 0.5F, y - 0.5F, z - 0.5F, color);
      vertex(meshBuilder, x - 0.5F, y + 0.5F, z - 0.5F, color);
      vertex(meshBuilder, x - 0.5F, y + 0.5F, z + 0.5F, color);
      vertex(meshBuilder, x + 0.5F, y + 0.5F, z + 0.5F, color);
      vertex(meshBuilder, x + 0.5F, y + 0.5F, z - 0.5F, color);
   }

   public static void drawBoundingBox(MeshBuilder meshBuilder, Vector3f position, Color color, AABB boundingBox) {
      Vec3 cameraPos = Minecraft.getInstance().gameRenderer.mainCamera().position();
      double cx = (boundingBox.minX + boundingBox.maxX) * 0.5;
      double cy = (boundingBox.minY + boundingBox.maxY) * 0.5;
      double cz = (boundingBox.minZ + boundingBox.maxZ) * 0.5;
      double minX = cx + (boundingBox.minX - cx) * 2.0;
      double maxX = cx + (boundingBox.maxX - cx) * 2.0;
      double minY = cy + (boundingBox.minY - cy) * 1.0;
      double maxY = cy + (boundingBox.maxY - cy) * 3.0;
      double minZ = cz + (boundingBox.minZ - cz) * 2.0;
      double maxZ = cz + (boundingBox.maxZ - cz) * 2.0;
      float x = position.x;
      float y = position.y;
      float z = position.z;
      float minCamX = (float)(minX - cameraPos.x);
      float maxCamX = (float)(maxX - cameraPos.x);
      float minCamY = (float)(minY - cameraPos.y);
      float maxCamY = (float)(maxY - cameraPos.y);
      float minCamZ = (float)(minZ - cameraPos.z);
      float maxCamZ = (float)(maxZ - cameraPos.z);
      vertex(meshBuilder, x + maxCamX, y + minCamY, z + minCamZ, color);
      vertex(meshBuilder, x + maxCamX, y + minCamY, z + maxCamZ, color);
      vertex(meshBuilder, x + minCamX, y + minCamY, z + maxCamZ, color);
      vertex(meshBuilder, x + minCamX, y + minCamY, z + minCamZ, color);
      vertex(meshBuilder, x + minCamX, y + maxCamY, z + minCamZ, color);
      vertex(meshBuilder, x + minCamX, y + maxCamY, z + maxCamZ, color);
      vertex(meshBuilder, x + maxCamX, y + maxCamY, z + maxCamZ, color);
      vertex(meshBuilder, x + maxCamX, y + maxCamY, z + minCamZ, color);
   }

   public static void drawExactBoundingBox(MeshBuilder meshBuilder, Color color, AABB boundingBox) {
      Vec3 cameraPos = Minecraft.getInstance().gameRenderer.mainCamera().position();
      float minX = (float)(boundingBox.minX - cameraPos.x);
      float maxX = (float)(boundingBox.maxX - cameraPos.x);
      float minY = (float)(boundingBox.minY - cameraPos.y);
      float maxY = (float)(boundingBox.maxY - cameraPos.y);
      float minZ = (float)(boundingBox.minZ - cameraPos.z);
      float maxZ = (float)(boundingBox.maxZ - cameraPos.z);
      vertex(meshBuilder, maxX, minY, minZ, color);
      vertex(meshBuilder, maxX, minY, maxZ, color);
      vertex(meshBuilder, minX, minY, maxZ, color);
      vertex(meshBuilder, minX, minY, minZ, color);
      vertex(meshBuilder, minX, maxY, minZ, color);
      vertex(meshBuilder, minX, maxY, maxZ, color);
      vertex(meshBuilder, maxX, maxY, maxZ, color);
      vertex(meshBuilder, maxX, maxY, minZ, color);
   }

   public static void vertex(MeshBuilder meshBuilder, float x, float y, float z, Color color) {
      meshBuilder.vertex(x, y, z).element("Color", RenderColorVertexElement.RENDER_COLOR, color);
   }
}
