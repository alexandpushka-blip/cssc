#version auto

in vec2 texPos;
in vec4 vertexColor;

#include<shaderColor>
uniform sampler2D u_Texture;
uniform vec2 u_TextureSize;
uniform float u_PxRange;

out vec4 fragColor;

float median(float r, float g, float b) {
    return max(min(r, g), min(max(r, g), b));
}

float screenPxRange() {
    vec2 unitRange = vec2(u_PxRange) / u_TextureSize;
    vec2 screenTexSize = 1.0 / max(fwidth(texPos), vec2(0.000001));
    return max(0.5 * dot(unitRange, screenTexSize), 1.0);
}

void main() {
    vec3 msdf = texture(u_Texture, texPos).rgb;
    float signedDistance = median(msdf.r, msdf.g, msdf.b) - 0.5;
    float opacity = clamp(screenPxRange() * signedDistance + 0.5, 0.0, 1.0);
    fragColor = vec4(vertexColor.rgb, vertexColor.a * opacity) * shaderColor;
}
