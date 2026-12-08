#version 150

layout(std140) uniform ScanData {
    vec4 ScanMotion; // seconds, slice height, direction, trail length (blocks)
    vec4 ScanColor;  // RGB tint, whole-silhouette opacity
};

uniform sampler2D Sampler0;

in vec3 modelPosition;
in vec2 texCoord0;
out vec4 fragColor;

void main() {
    // Ignore skin RGB, but preserve the real cutouts of outer skin, armor and mob textures.
    if (texture(Sampler0, texCoord0).a < 0.1) discard;

    // The slice stays perfectly level across every body part.
    float distanceToSlice = modelPosition.y - ScanMotion.y;
    float distanceAbs = abs(distanceToSlice);
    float aa = max(fwidth(distanceToSlice), 0.0005);

    float core = 1.0 - smoothstep(0.0035, 0.0035 + aa, distanceAbs);
    float band = 1.0 - smoothstep(0.011, 0.024 + aa, distanceAbs);
    float nearGlow = exp(-distanceAbs * 16.0);
    float farGlow = exp(-distanceAbs * 4.8);

    // Behind an ascending front is below it; behind a descending front is above it.
    float behind = -distanceToSlice * ScanMotion.z;
    float trailMask = smoothstep(-aa, aa, behind);
    float trail = trailMask * pow(max(1.0 - max(behind, 0.0) / ScanMotion.w, 0.0), 1.7);

    vec3 tint = ScanColor.rgb;
    vec3 fill = tint * (0.018 + 0.09 * farGlow + 0.24 * nearGlow + 0.62 * trail + 0.90 * band);
    fill += mix(tint, vec3(1.0), 0.18) * core;
    // Distance changes RGB only. Every surface point shares the same fade/alpha.
    fragColor = vec4(clamp(fill, 0.0, 1.0), ScanColor.a);
}
