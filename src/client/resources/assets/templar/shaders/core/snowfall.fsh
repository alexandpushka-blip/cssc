#version 330
#moj_import <minecraft:fog.glsl>

in vec2 flakeUV;
in vec3 flakePosition;
in vec4 flakeColor;
flat in int detailed;
in float sphericalVertexDistance;
in float cylindricalVertexDistance;
out vec4 fragColor;

void main() {
    vec4 color = flakeColor;
    if (detailed == 0) {
        float r = length(flakeUV);
        float edge = max(fwidth(r), 0.09);
        color.a *= 1.0 - smoothstep(0.52 - edge, 0.90 + edge, r);
    } else {
        vec3 n = normalize(cross(dFdx(flakePosition), dFdy(flakePosition)));
        float light = abs(dot(n, normalize(vec3(-0.42,0.44,-0.79))));
        color.rgb *= 0.64 + light * 0.36;
    }
    if (color.a < 0.008) discard;
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance,
        FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
