package com.ferra13671.cometrenderer.vertex.mesh;

import com.ferra13671.cometrenderer.vertex.element.VertexElementType;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;
import org.joml.Matrix4f;

@API(status = Status.MAINTAINED, since = "1.7")
public interface IMeshBuilder {
   IMesh build();

   IMesh buildNullable();

   IMeshBuilder vertex(float var1, float var2, float var3);

   IMeshBuilder vertex(Matrix4f var1, float var2, float var3, float var4);

   <S> IMeshBuilder element(String var1, VertexElementType<S> var2, S... var3);
}
