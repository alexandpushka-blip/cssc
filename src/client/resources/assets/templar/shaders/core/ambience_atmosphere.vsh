#version 330

layout(std140) uniform Atmosphere {
    mat4 InverseViewProjection;
    vec4 FogColor;
    vec4 ZenithColor;
    vec4 SunDirectionMode;
    vec4 CameraTime;
};

out vec3 skyRay;

void main() {
    // One oversized triangle has no diagonal seam and needs no vertex buffer.
    vec2 clipPosition = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2) * 2.0 - 1.0;
    vec4 worldRay = InverseViewProjection * vec4(clipPosition, 1.0, 1.0);
    skyRay = worldRay.xyz / worldRay.w;
    // 26.2 uses reverse depth: zero is infinitely far. Never write terrain depth.
    gl_Position = vec4(clipPosition, 0.0, 1.0);
}
