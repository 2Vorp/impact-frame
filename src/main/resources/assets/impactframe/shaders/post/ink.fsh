#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D DepthSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

const bool INVERT = false;

float depthAt(vec2 uv) {
    return max(texture(DepthSampler, uv).r, 0.00001);
}

// 1.0 if this pixel is about as far away as what you are aiming at
float mob(vec2 uv, float aim) {
    float near = step(abs(aim / depthAt(uv) - 1.0), 0.22);
    vec2 p = (uv - 0.5) * vec2(1.0, 1.4);
    return near * step(length(p), 0.55);
}

void main() {
    vec2 px = 3.0 / vec2(textureSize(DepthSampler, 0));
    float aim = depthAt(vec2(0.5));
    float d = depthAt(texCoord);
    float body = mob(texCoord, aim);
    float outline = 0.0;
    float detail = 0.0;

    for (int i = 0; i < 8; i++) {
        float a = float(i) * 0.785398;
        vec2 o = vec2(cos(a), sin(a)) * px;
        outline = max(outline, abs(mob(texCoord + o * 2.0, aim) - body));
        float n = depthAt(texCoord + o);
        detail = max(detail, step(0.06, abs(n - d) / max(n, d)));
    }

    float ink = max(body, detail * 0.8);   // black mob, sketched world
    ink = mix(ink, 0.0, outline);          // white rim around the mob
    float v = 1.0 - ink;
    if (INVERT) v = 1.0 - v;
    fragColor = vec4(vec3(v), 1.0);
}
