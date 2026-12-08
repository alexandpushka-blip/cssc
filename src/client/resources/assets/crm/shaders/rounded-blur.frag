#include<rounded-base>

#inputs {
    vec2 offset;
    vec2 halfSize;
    float radius;
    float opacity;
};

uniform sampler2D u_Texture;
uniform vec2 inverseScreenSize;

void main() {
    float distance = roundedBoxSDF(offset, halfSize, radius);

    ivec2 size = textureSize(u_Texture, 0);
    vec2 halfTexel = 0.5 / vec2(size);
    vec3 background = inverseScreenSize.x > 0.0
        ? texture(u_Texture, clamp(gl_FragCoord.xy * inverseScreenSize, halfTexel, 1.0 - halfTexel)).rgb
        : texelFetch(u_Texture, clamp(ivec2(gl_FragCoord.xy), ivec2(0), size - 1), 0).rgb;
    fragColor = vec4(background, (1. - smoothstep(0., edgeSoftness, distance)) * opacity) * shaderColor;
}
