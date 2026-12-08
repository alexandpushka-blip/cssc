#version 330

layout(std140) uniform OceanOverlay {
    mat4 InverseViewProjection;
    vec4 CameraDepthTime;
    vec4 WaterParams;
    vec4 EffectParams;
};

out vec2 TexCoord;

void main() {
    vec2 clipPosition = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2) * 2.0 - 1.0;
    TexCoord = clipPosition * 0.5 + 0.5;
    gl_Position = vec4(clipPosition, 0.0, 1.0);
}
