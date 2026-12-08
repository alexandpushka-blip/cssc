#version 150

uniform sampler2D ScanSampler;

out vec4 fragColor;

void main() {
    // Exact texels keep the effect inside the silhouette, including one-pixel texture cutouts.
    fragColor = texelFetch(ScanSampler, ivec2(gl_FragCoord.xy), 0);
}
