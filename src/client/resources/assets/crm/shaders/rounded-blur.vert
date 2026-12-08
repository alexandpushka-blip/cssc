#version auto

#inputs {
    vec4 pos;
    vec2 rectPosition;
    vec2 _halfSize;
    float _radius;
    float _opacity;
};

#include<matrices>

#outputs {
    vec2 offset;
    vec2 halfSize;
    float radius;
    float opacity;
};

void main() {
    gl_Position = projMat * modelViewMat * pos;
    offset = pos.xy - rectPosition;
    halfSize = _halfSize;
    radius = _radius;
    opacity = _opacity;
}
