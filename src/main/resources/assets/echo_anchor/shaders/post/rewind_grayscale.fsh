#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;
layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};
layout(location = 0) out vec4 fragColor;

vec3 srgbToLinear(vec3 value) {
    vec3 cutoff = step(value, vec3(0.04045));
    vec3 low = value / 12.92;
    vec3 high = pow((value + 0.055) / 1.055, vec3(2.4));
    return mix(high, low, cutoff);
}

vec3 linearToSrgb(vec3 value) {
    vec3 cutoff = step(value, vec3(0.0031308));
    vec3 low = value * 12.92;
    vec3 high = 1.055 * pow(max(value, vec3(0.0)), vec3(1.0 / 2.4)) - 0.055;
    return mix(high, low, cutoff);
}

void main() {
    vec4 source = texture(InSampler, texCoord);
    vec3 linearColor = srgbToLinear(source.rgb);
    float luminance = dot(linearColor, vec3(0.2126, 0.7152, 0.0722));
    float grayscale = linearToSrgb(vec3(luminance)).r;
    fragColor = vec4(vec3(grayscale), source.a);
}
