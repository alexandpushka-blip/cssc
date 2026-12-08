package com.ferra13671.cometrenderer.device.vertexformat;

import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.vertex.format.VertexFormat;

public interface VertexFormatManager {
   void applyFormatToBuffer(GpuBuffer var1, VertexFormat var2);
}
