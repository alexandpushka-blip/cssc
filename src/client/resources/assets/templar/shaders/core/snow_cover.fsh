#version 330
#moj_import <minecraft:fog.glsl>

in vec3 surfacePosition;
in vec2 snowUV;
in vec3 illumination;
in vec3 snowNormal;
in float compaction;
in float sphericalVertexDistance;
in float cylindricalVertexDistance;
out vec4 fragColor;

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1,0)), f.x),
        mix(hash(i + vec2(0,1)), hash(i + vec2(1,1)), f.x), f.y);
}

void main() {
    vec3 n = normalize(snowNormal);
    float surfaceDetail = 1.0 - smoothstep(12.0, 40.0, sphericalVertexDistance);
    float ridge = snowUV.x * 7.0 + sin(snowUV.y * 1.6) * 1.2;
    float ripple = cos(ridge) * 0.055 * surfaceDetail * max(n.y, 0.0);
    n = normalize(n + vec3(-ripple, 0.0, ripple * 0.28));
    vec3 sun = normalize(vec3(-0.42, 0.44, -0.79));
    vec3 view = normalize(-surfacePosition);
    float diffuse = max(dot(n, sun), 0.0);
    float powder = hash(floor(snowUV * 180.0));
    float detail = 1.0 - smoothstep(0.2, 1.2, length(fwidth(snowUV * 180.0)));
    vec3 base = mix(vec3(0.70, 0.80, 0.91), vec3(0.97, 0.985, 1.0), 0.56 + diffuse * 0.44);
    float grain = noise(snowUV * 20.0);
    base *= 0.94 + 0.04 * grain * surfaceDetail + 0.02 * powder * detail;
    // Side faces and compressed footprints receive cool shade; powder stays opaque.
    base *= mix(0.77, 1.0, max(n.y, 0.0));
    base = mix(base, vec3(0.51, 0.64, 0.77), compaction * 0.42);
    float frost = pow(max(dot(n, normalize(sun + view)), 0.0), 64.0);
    float crystals = smoothstep(0.975, 1.0, powder) * detail;
    vec3 color = base * illumination + frost * crystals * 0.26 * illumination;
    fragColor = apply_fog(vec4(color, 1.0), sphericalVertexDistance, cylindricalVertexDistance,
        FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
