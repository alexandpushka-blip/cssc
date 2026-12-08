#version 330

uniform sampler2D InSampler;
layout(std140) uniform BlurInfo { float Offset; };
in vec2 texCoord;
out vec4 fragColor;

vec3 sampleScene(vec2 uv) {
    vec2 edge = 0.5 / vec2(textureSize(InSampler, 0));
    return texture(InSampler, clamp(uv, edge, 1.0 - edge)).rgb;
}

void main() {
    vec2 o = Offset / vec2(textureSize(InSampler, 0));
    vec3 sum = sampleScene(texCoord) * 4.0;
    sum += sampleScene(texCoord - o);
    sum += sampleScene(texCoord + o);
    sum += sampleScene(texCoord + vec2(o.x, -o.y));
    sum += sampleScene(texCoord + vec2(-o.x, o.y));
    fragColor = vec4(sum * 0.125, 1.0);
}
