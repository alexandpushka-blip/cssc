#version auto

in vec2 texPos;
in vec4 vertexColor;
#include<shaderColor>
out vec4 fragColor;

vec3 hueColor(float hue) {
    vec3 p = abs(fract(vec3(hue) + vec3(0.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0);
    return clamp(p - 1.0, 0.0, 1.0);
}

void main() {
    vec2 delta = texPos * 2.0 - 1.0;
    float radius = length(delta);
    float aa = max(fwidth(radius), 0.0001);
    float alpha = 1.0 - smoothstep(1.0 - aa, 1.0, radius);
    float hue = fract(atan(delta.y, delta.x) / 6.28318530718 + 1.0);
    // The center is colorful, not white: no achromatic accent colors.
    float saturation = mix(0.30, 1.0, clamp(radius, 0.0, 1.0));
    vec3 color = mix(vec3(1.0), hueColor(hue), saturation);
    fragColor = vec4(color * vertexColor.rgb, alpha * vertexColor.a) * shaderColor;
}
