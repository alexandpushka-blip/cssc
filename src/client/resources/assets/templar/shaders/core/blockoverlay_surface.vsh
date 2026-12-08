#version 150
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};
layout(std140) uniform Projection { mat4 ProjMat; };
in vec3 Position;
in vec2 UV0;
in vec4 Color;
out vec2 faceUV;
out vec2 faceSize;
out vec3 surfacePosition;
out float presence;
void main() {
    faceUV = UV0;
    faceSize = Color.rg;
    surfacePosition = Position;
    presence = Color.a;
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
}
