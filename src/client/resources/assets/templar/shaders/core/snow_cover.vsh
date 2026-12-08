#version 330
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:sample_lightmap.glsl>

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in ivec2 UV2;
uniform sampler2D Sampler2;
out vec3 surfacePosition;
out vec2 snowUV;
out vec3 illumination;
out vec3 snowNormal;
out float compaction;
out float sphericalVertexDistance;
out float cylindricalVertexDistance;

void main() {
    surfacePosition = Position + ModelOffset;
    gl_Position = ProjMat * ModelViewMat * vec4(surfacePosition, 1.0);
    snowUV = UV0;
    illumination = sample_lightmap(Sampler2, UV2).rgb;
    snowNormal = Color.rgb * 2.0 - 1.0;
    compaction = 1.0 - Color.a;
    sphericalVertexDistance = fog_spherical_distance(surfacePosition);
    cylindricalVertexDistance = fog_cylindrical_distance(surfacePosition);
}
