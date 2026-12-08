#version 330
#moj_import <templar:depth.glsl>
#moj_import <templar:ocean.glsl>

layout(std140) uniform OceanOverlay {
    mat4 InverseViewProjection;
    vec4 CameraDepthTime;
    vec4 WaterParams;
    vec4 EffectParams;
};

uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
in vec2 TexCoord;
out vec4 fragColor;

vec3 reconstruct(vec2 uv, float depth) {
    vec4 point = InverseViewProjection * vec4(uv * 2.0 - 1.0, templarDepthToNdc(depth), 1.0);
    return point.xyz / max(abs(point.w), 0.000001);
}

void main() {
    float rawDepth = texture(DepthSampler, TexCoord).r;
    bool isSky = rawDepth <= 0.000001;
    vec3 position = reconstruct(TexCoord, max(rawDepth, 0.00001));
    vec3 ray = normalize(reconstruct(TexCoord, 0.0001));
    float visibility = WaterParams.z;
    float distance = isSky ? visibility : min(length(position), visibility * 2.0);
    float time = CameraDepthTime.w;
    vec3 origin = vec3(CameraDepthTime.x, EffectParams.y, CameraDepthTime.z);
    vec3 normal = cross(dFdx(position), dFdy(position));
    normal /= max(length(normal), 0.000001);
    if (dot(normal, ray) > 0.0) normal = -normal;

    // Keep the image and empty sky still when the camera moves vertically.
    vec3 color = texture(SceneSampler, TexCoord).rgb;

    if (!isSky) {
        // Red attenuates fastest; nearby material remains readable through the clear water.
        vec3 transmission = exp(-vec3(2.5, 0.70, 0.38) * distance / visibility);
        vec3 water = vec3(0.055, 0.40, 0.55);
        color = color * transmission + water * (1.0 - transmission);
        vec3 worldPosition = origin + position;
        vec2 lightPoint = worldPosition.xz - OCEAN_SUN.xz * worldPosition.y / OCEAN_SUN.y;
        float caustics = oceanCaustics(lightPoint, time);
        float fade = 1.0 - smoothstep(visibility * 0.4, visibility * 1.15, distance);
        float facing = max(dot(normal, OCEAN_SUN), 0.0);
        float strength = EffectParams.x * WaterParams.w * facing * fade * exp(-CameraDepthTime.y * 0.025);
        color += vec3(0.64, 0.84, 0.77) * caustics * strength * (0.20 + color * 0.30);
    }

    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
