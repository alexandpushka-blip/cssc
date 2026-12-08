#version 150

in vec3 Position;
in vec2 UV0;

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

layout(std140) uniform Projection {
    mat4 ProjMat;
};

out vec3 modelPosition;
out vec2 texCoord0;

void main() {
    modelPosition = Position;
    texCoord0 = UV0;
    gl_Position = ProjMat * ModelViewMat * vec4(Position + ModelOffset, 1.0);
}
