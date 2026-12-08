package com.ferra13671.cometrenderer.vertex.mesh;

import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.format.VertexFormat;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "1.7")
public interface IMesh extends AutoCloseable {
   int getVertexCount();

   int getIndexCount();

   GpuBuffer getVertexBuffer();

   DrawMode getDrawMode();

   VertexFormat getVertexFormat();

   @Override
   void close();
}
