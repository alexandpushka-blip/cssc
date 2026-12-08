#version 330

layout(std140) uniform Atmosphere {
    mat4 InverseViewProjection;
    vec4 FogColor;
    vec4 ZenithColor;
    vec4 SunDirectionMode;
    vec4 CameraTime;
};

in vec3 skyRay;
out vec4 fragColor;

float hash(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z);
}

float noise(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i), hash(i + vec3(1,0,0)), f.x),
                   mix(hash(i + vec3(0,1,0)), hash(i + vec3(1,1,0)), f.x), f.y),
               mix(mix(hash(i + vec3(0,0,1)), hash(i + vec3(1,0,1)), f.x),
                   mix(hash(i + vec3(0,1,1)), hash(i + vec3(1,1,1)), f.x), f.y), f.z);
}

float fbm(vec3 p) {
    float result = 0.0;
    float amplitude = 0.55;
    for (int i = 0; i < 4; ++i) {
        result += noise(p) * amplitude;
        p = p.yzx * 2.03 + vec3(3.7, 9.2, 1.4);
        amplitude *= 0.48;
    }
    return result;
}

vec3 starField(vec3 ray, float time) {
    // A three-dimensional directional grid stays continuous across the entire sky.
    vec3 grid = ray * 190.0;
    vec3 cell = floor(grid);
    float seed = hash(cell);
    vec3 point = fract(grid) - vec3(0.25 + hash(cell + 11.0) * 0.5);
    float radius = length(point);
    float aa = max(length(fwidth(grid)), 0.025);
    float star = 1.0 - smoothstep(0.045, 0.045 + aa, radius);
    star *= step(0.986, seed) * (0.70 + 0.30 * sin(time * 1.3 + seed * 93.0));
    return mix(vec3(0.62,0.80,1.0), vec3(1.0,0.85,0.64), hash(cell + 5.7)) * star;
}

vec3 clouds(vec3 ray, vec3 sun, vec3 sky, bool winter, bool sunset, float time) {
    vec3 domain = ray * vec3(3.8, 8.0, 3.8) + vec3(time * 0.025, 0.0, time * 0.009);
    float density = fbm(domain);
    float shade = fbm(domain + sun * 0.18);
    float coverage = smoothstep(winter ? 0.30 : 0.49, winter ? 0.70 : 0.73, density);
    float volume = clamp(0.5 + (density - shade) * 4.0, 0.0, 1.0);
    vec3 shadow = winter ? vec3(0.29,0.36,0.46) : sunset ? vec3(0.36,0.25,0.44) : vec3(0.60,0.59,0.65);
    vec3 light = winter ? vec3(0.68,0.76,0.82) : sunset ? vec3(1.0,0.67,0.53) : vec3(1.0,0.92,0.80);
    vec3 color = mix(shadow, light, volume);
    float facing = max(dot(ray, sun), 0.0);
    color += vec3(1.0,0.64,0.35) * pow(facing, 18.0) * (winter ? 0.03 : 0.16);
    return mix(sky, color, coverage * smoothstep(-0.02,0.24,ray.y) * 0.92);
}

vec3 aurora(vec3 ray, float time) {
    vec3 color = mix(vec3(0.055,0.10,0.17), vec3(0.009,0.020,0.065), smoothstep(0.0,0.8,ray.y));
    float elevation = smoothstep(0.04, 0.25, ray.y);
    float bands = 0.0;
    for (int i = 0; i < 6; ++i) {
        float layer = float(i);
        float wave = ray.z * 3.3 + sin(ray.x * 4.0 + time * 0.10 + layer * 0.15) * 0.36;
        wave += sin(ray.x * 9.0 - time * 0.055) * 0.10;
        float curtain = exp(-abs(wave + layer * 0.08 - 0.5) * 19.0);
        float fold = 0.5 + 0.5 * sin(ray.x * 36.0 + layer * 1.8 + time * 0.16);
        bands += curtain * (0.4 + fold * 0.6) * 0.15;
    }
    vec3 ribbon = mix(vec3(0.13,0.86,0.63), vec3(0.47,0.28,0.91), smoothstep(0.20,0.85,ray.y));
    color += ribbon * bands * elevation;
    return color + starField(ray, time) * smoothstep(0.02,0.2,ray.y) * 0.80;
}

vec3 cosmos(vec3 ray, float time) {
    vec3 domain = ray * 3.0 + vec3(time * 0.009, 0.0, -time * 0.005);
    float wisps = fbm(domain + fbm(domain * 1.7));
    float band = exp(-pow((ray.y - ray.x * 0.48 - 0.24) * 2.8, 2.0));
    float dust = smoothstep(0.30,0.80,wisps) * band;
    vec3 color = mix(vec3(0.025,0.030,0.075), vec3(0.12,0.065,0.22), dust);
    color += mix(vec3(0.19,0.38,0.74), vec3(0.73,0.25,0.51), wisps) * dust * 0.52;
    color += starField(ray, time) * (0.55 + band * 0.45);
    return color;
}

vec3 ocean(vec3 ray) {
    // An unobstructed underwater background: no projected ceiling, sun disc or wave pattern overhead.
    vec3 deep = vec3(0.035, 0.25, 0.38);
    vec3 above = vec3(0.09, 0.43, 0.55);
    vec3 color = mix(deep, FogColor.rgb, smoothstep(-0.65, 0.08, ray.y));
    return mix(color, above, smoothstep(0.08, 0.95, ray.y));
}

void main() {
    vec3 ray = normalize(skyRay);
    vec3 sun = normalize(SunDirectionMode.xyz);
    int mode = int(SunDirectionMode.w + 0.5);
    float time = CameraTime.w * CameraTime.y;
    vec3 color;
    if (mode == 5) {
        color = ocean(ray);
    } else if (mode == 3) {
        color = aurora(ray, time);
    } else if (mode == 4) {
        color = cosmos(ray, time);
    } else {
        bool winter = mode == 1;
        bool sunset = mode == 2;
        if (sunset) sun = normalize(vec3(-0.72,0.10,-0.68));
        float height = smoothstep(-0.02,0.94,ray.y);
        vec3 zenith = sunset ? vec3(0.16,0.17,0.36) : ZenithColor.rgb;
        color = mix(FogColor.rgb, zenith, pow(height,0.64));
        float facing = max(dot(ray,sun),0.0);
        vec3 sunlight = winter ? vec3(0.83,0.90,1.0) : vec3(1.0,0.75,0.43);
        color += sunlight * pow(facing, sunset ? 7.0 : 14.0) * (winter ? 0.06 : 0.26);
        color = clouds(ray,sun,color,winter,sunset,time);
        float angle = length(ray - sun);
        float aa = max(fwidth(angle),0.0004);
        float disc = 1.0 - smoothstep(0.022-aa,0.022+aa,angle);
        color = mix(color,sunlight,disc * (winter ? 0.35 : 0.90));
    }
    if (mode != 5) color = mix(FogColor.rgb,color,smoothstep(-0.06,0.13,ray.y));
    float dither = (hash(vec3(gl_FragCoord.xy,0.0))-0.5)/255.0;
    fragColor = vec4(clamp(color+dither,0.0,1.0),1.0);
}
