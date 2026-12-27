#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform CombatConfig {
    float Chromatic;
    float RadialBlur;
    float Desaturation;
    float Exposure;
    float Vignette;
};

layout(location = 0) out vec4 fragColor;

void main() {
    vec2 centered = texCoord - vec2(0.5);
    float distanceFromCenter = length(centered);
    vec2 direction = centered / max(distanceFromCenter, 0.0001);
    vec2 chromaticOffset = direction * Chromatic * 4.0 / InSize;
    vec3 color;
    color.r = texture(InSampler, texCoord + chromaticOffset).r;
    color.g = texture(InSampler, texCoord).g;
    color.b = texture(InSampler, texCoord - chromaticOffset).b;
    vec2 blurOffset = direction * RadialBlur * 0.008;
    vec3 blurColor = (texture(InSampler, texCoord - blurOffset).rgb + texture(InSampler, texCoord + blurOffset).rgb) * 0.5;
    color = mix(color, blurColor, RadialBlur * 0.38);
    float luminance = dot(color, vec3(0.2126, 0.7152, 0.0722));
    color = mix(color, vec3(luminance), Desaturation);
    color *= 1.0 + Exposure;
    float edge = smoothstep(0.25, 0.78, distanceFromCenter);
    color *= 1.0 - edge * Vignette;
    fragColor = vec4(color, 1.0);
}