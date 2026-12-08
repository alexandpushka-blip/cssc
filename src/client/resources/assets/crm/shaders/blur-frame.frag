#version auto

#define MAX_RADIUS 50

uniform float weights[MAX_RADIUS + 1];
#uniforms {
    sampler2D u_Texture;
    vec2 offsets;
    int radius;
    vec2 texelSize;
};

out vec4 fragColor;

void main() {
    vec2 halfTexel = 0.5 * texelSize;
    vec2 pos = clamp(gl_FragCoord.xy * texelSize, halfTexel, 1.0 - halfTexel);
    vec3 color = texture(u_Texture, pos).rgb * weights[0];

    for (int i = 1; i <= radius; ++i) {
        vec2 off = texelSize * offsets * float(i);
        color += texture(u_Texture, clamp(pos + off, halfTexel, 1.0 - halfTexel), 0).rgb * weights[i];
        color += texture(u_Texture, clamp(pos - off, halfTexel, 1.0 - halfTexel), 0).rgb * weights[i];
    }

    fragColor = vec4(color, 1.);
}
