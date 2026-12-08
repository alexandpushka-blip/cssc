#ifndef TEMPLAR_OCEAN_GLSL
#define TEMPLAR_OCEAN_GLSL

const vec3 OCEAN_SUN = vec3(-0.321, 0.862, -0.391);
const float OCEAN_TAU = 6.28318530718;

// All spatial periods divide 1024 blocks, matching the wrapped camera origin.
vec3 oceanWave(vec2 position, float time) {
    vec2 p = position * (OCEAN_TAU / 1024.0);
    vec2 k0 = vec2(71.0, 37.0);
    vec2 k1 = vec2(-43.0, 93.0);
    vec2 k2 = vec2(151.0, -67.0);
    vec2 k3 = vec2(269.0, 183.0);
    float a = dot(p, k0) - time * 0.81;
    float b = dot(p, k1) + time * 0.67;
    float c = dot(p, k2) - time * 1.13;
    float d = dot(p, k3) + time * 1.47;
    float height = sin(a) * 0.24 + sin(b) * 0.17 + sin(c) * 0.07 + sin(d) * 0.025;
    vec2 slope = (cos(a) * k0 * 0.24 + cos(b) * k1 * 0.17
        + cos(c) * k2 * 0.07 + cos(d) * k3 * 0.025) * (OCEAN_TAU / 1024.0);
    return vec3(slope, height);
}

vec2 oceanHash(vec2 cell) {
    vec3 p = fract(vec3(mod(cell, 512.0).xyx) * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yzx + 33.33);
    return fract((p.xx + p.yz) * p.zy);
}

float oceanCellular(vec2 p, float time) {
    vec2 cell = floor(p);
    vec2 local = fract(p);
    float nearest = 8.0;
    float second = 8.0;
    for (int y = -1; y <= 1; ++y) {
        for (int x = -1; x <= 1; ++x) {
            vec2 offset = vec2(x, y);
            vec2 seed = oceanHash(cell + offset);
            vec2 center = 0.5 + 0.33 * sin(seed * OCEAN_TAU + vec2(time * 0.39, time * 0.31));
            vec2 delta = offset + center - local;
            float distance = dot(delta, delta);
            second = max(nearest, min(second, distance));
            nearest = min(nearest, distance);
        }
    }
    float edge = (second - nearest) / max(sqrt(second) + sqrt(nearest), 0.01);
    float aa = max(length(fwidth(p)) * 0.55, 0.012);
    return 1.0 - smoothstep(0.015, 0.075 + aa, edge);
}

float oceanCaustics(vec2 position, float time) {
    vec3 wave = oceanWave(position, time);
    vec2 p = position * 0.5 + wave.xy * 0.8;
    float broad = oceanCellular(p, time);
    float fine = oceanCellular(p * 2.0 + vec2(19.7, 3.4), time * 0.87);
    return broad * (0.72 + fine * 0.50);
}

#endif
