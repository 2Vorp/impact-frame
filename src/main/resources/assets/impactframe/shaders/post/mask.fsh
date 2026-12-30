#version 330
#extension GL_ARB_separate_shader_objects : require
uniform sampler2D DepthSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

float depthAt(vec2 uv) {
    return max(texture(DepthSampler, uv).r, 0.00001);
}

void main() {
    vec2 up = vec2(0.0, 1.0 / 270.0);
    float aim = depthAt(vec2(0.5));
    float d = depthAt(texCoord);
    float slope = min(abs(depthAt(texCoord + up) - d), abs(depthAt(texCoord - up) - d)) / d;
    float body = step(slope, 0.0055);
    for (int i = 0; i < 20; i++) {
        float s = depthAt(mix(texCoord, vec2(0.5), float(i) / 20.0));
        body *= step(abs(aim / s - 1.0), 0.2);
    }
    fragColor = vec4(vec3(body), 1.0);
}
