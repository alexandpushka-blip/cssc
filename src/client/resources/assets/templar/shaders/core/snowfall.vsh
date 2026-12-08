#version 330
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

layout(std140) uniform Snowfall {
    vec4 FieldOrigin;
    vec4 RelativeOrigin;
    vec4 GridSize;
    vec4 TimeView;
    vec4 HeightMap;
    vec4 Eye;
};
uniform sampler2D HeightSampler;
out vec2 flakeUV;
out vec3 flakePosition;
out vec4 flakeColor;
flat out int detailed;
out float sphericalVertexDistance;
out float cylindricalVertexDistance;

uint hash(uint n) {
    n ^= n >> 16u; n *= 0x7feb352du; n ^= n >> 15u; n *= 0x846ca68bu; return n ^ (n >> 16u);
}
float unit(uint n) { return float(hash(n) >> 8u) / 16777216.0; }

vec3 crystal(int vertex) {
    int arm = vertex / 24;
    int triangle = (vertex % 24) / 3;
    int corner = vertex % 3;
    int side = triangle % 4;
    vec3 ring[4] = vec3[4](vec3(0.52, 0.11, 0.0), vec3(0.52, 0.0, 0.085),
        vec3(0.52, -0.11, 0.0), vec3(0.52, 0.0, -0.085));
    vec3 p = corner == 0 ? (triangle < 4 ? vec3(0.06, 0.0, 0.0) : vec3(1.0, 0.0, 0.0))
        : ring[(side + (corner == 1 ? (triangle < 4 ? 1 : 0) : (triangle < 4 ? 0 : 1))) % 4];
    float angle = float(arm) * 1.0471975512;
    return vec3(p.x * cos(angle) - p.y * sin(angle), p.x * sin(angle) + p.y * cos(angle), p.z);
}

void main() {
    ivec3 dimensions = ivec3(GridSize.xyz);
    int index = gl_InstanceID / 2;
    ivec3 offset = ivec3(index % dimensions.x, (index / dimensions.x) % dimensions.y,
        index / (dimensions.x * dimensions.y));
    ivec3 cell = ivec3(FieldOrigin.xyz) + offset;
    uint seed = hash(uint(cell.x) * 1597334677u ^ uint(cell.y) * 3812015801u
        ^ uint(cell.z) * 2798796415u ^ uint(gl_InstanceID % 2) * 747796405u);
    float phase = unit(seed + 1u) * 6.2831853;
    float time = TimeView.x;
    float scale = FieldOrigin.w;
    float cycle = fract(unit(seed + 2u) - time * (0.45 + unit(seed + 3u) * 0.68) / scale);
    vec3 local = vec3((0.15 + unit(seed + 4u) * 0.70) * scale, cycle * scale,
        (0.15 + unit(seed + 5u) * 0.70) * scale);
    local.x += sin(time * 0.33 + phase) * 0.65 + sin(time * 0.09) * 1.1;
    local.z += cos(time * 0.27 + phase * 1.3) * 0.65 + cos(time * 0.07) * 0.9;
    vec3 center = RelativeOrigin.xyz + vec3(offset) * scale + local;
    float distance = length(center);
    detailed = GridSize.w < 0.5 ? 1 : 0;
    float alpha = min(cycle * scale, (1.0 - cycle) * scale);
    alpha = smoothstep(0.0, 0.85, alpha);
    alpha *= smoothstep(0.20, 0.75, distance);
    alpha *= 1.0 - smoothstep(TimeView.y * 0.84, TimeView.y, distance);
    if (detailed == 0) alpha *= smoothstep(TimeView.w, TimeView.w + scale, distance);
    ivec2 worldXZ = cell.xz * int(scale) + ivec2(floor(local.xz));
    int edge = int(HeightMap.w);
    ivec2 texel = (worldXZ % edge + edge) % edge;
    vec3 height = texelFetch(HeightSampler, texel, 0).rgb;
    float roof = round(height.r * 255.0) + round(height.g * 255.0) * 256.0 + HeightMap.z;
    float y = float(cell.y) * scale + local.y;
    if (height.b < 0.5 || y <= roof + 0.12 || any(lessThan(vec2(worldXZ), HeightMap.xy))
        || any(greaterThanEqual(vec2(worldXZ), HeightMap.xy + HeightMap.ww))) alpha = 0.0;
    if (alpha < 0.004) {
        gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
        flakeUV = vec2(0.0); flakePosition = center; flakeColor = vec4(0.0);
        sphericalVertexDistance = distance; cylindricalVertexDistance = length(center.xz); return;
    }
    float size = 0.022 + unit(seed + 6u) * 0.043;
    vec3 p;
    if (detailed == 1) {
        p = crystal(gl_VertexID) * size;
        float yaw = phase + time * (0.17 + unit(seed + 7u) * 0.35);
        float tilt = phase * 1.7 + time * 0.21;
        p.xy = mat2(cos(yaw), -sin(yaw), sin(yaw), cos(yaw)) * p.xy;
        p.yz = mat2(cos(tilt), -sin(tilt), sin(tilt), cos(tilt)) * p.yz;
        flakeUV = vec2(0.0);
    } else {
        vec2 corners[6] = vec2[6](vec2(-1,1),vec2(1,1),vec2(1,-1),vec2(-1,1),vec2(1,-1),vec2(-1,-1));
        flakeUV = corners[gl_VertexID];
        // Distant crystals become a small screen footprint, with constant work per world cell.
        size *= max(1.0, distance / 65.0);
        p = transpose(mat3(ModelViewMat)) * vec3(flakeUV * size, 0.0);
    }
    flakePosition = center + p;
    gl_Position = ProjMat * ModelViewMat * vec4(flakePosition, 1.0);
    float ambient = mix(1.0, 0.30, TimeView.z);
    flakeColor = vec4(vec3(0.85, 0.91, 1.0) * ambient, alpha * (detailed == 1 ? 0.96 : 0.76));
    sphericalVertexDistance = distance;
    cylindricalVertexDistance = length(center.xz);
}
