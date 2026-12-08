#version 150

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

layout(std140) uniform Projection {
    mat4 ProjMat;
};

out vec3 skyDirection;

void main() {
    vec2 positions[6] = vec2[](
        vec2(-1.0, -1.0),
        vec2( 1.0, -1.0),
        vec2( 1.0,  1.0),
        vec2(-1.0, -1.0),
        vec2( 1.0,  1.0),
        vec2(-1.0,  1.0)
    );

    vec2 clipPosition = positions[gl_VertexID];
    vec4 clipRay = vec4(clipPosition, 1.0, 1.0);
    vec4 viewRay = inverse(ProjMat) * clipRay;
    vec3 viewDirection = normalize(viewRay.xyz / viewRay.w);
    skyDirection = normalize(transpose(mat3(ModelViewMat)) * viewDirection);

    gl_Position = vec4(clipPosition, 0.0, 1.0);
}
