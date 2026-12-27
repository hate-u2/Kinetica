#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;
uniform sampler2D PrevSampler;
uniform sampler2D ParamsSampler;

layout(location = 0) in vec2 texCoord;

layout(std140) uniform MotionBlurConfig {
    float History;
};

layout(location = 0) out vec4 fragColor;

void main() {
    // your settings, one pixel each
    vec3 amounts = texelFetch(ParamsSampler, ivec2(0, 0), 0).rgb;   // trail, zoom, clear middle
    vec3 tint = texelFetch(ParamsSampler, ivec2(1, 0), 0).rgb;
    vec2 flags = texelFetch(ParamsSampler, ivec2(2, 0), 0).rg;      // light trails, tint on

    // 0 near the crosshair, 1 further out
    vec2 size = vec2(textureSize(InSampler, 0));
    vec2 centered = texCoord - vec2(0.5);
    float far = smoothstep(0.08, 0.5, length(centered * vec2(size.x / size.y, 1.0)));
    float edge = mix(1.0, far, amounts.b);

    vec3 now = texture(InSampler, texCoord).rgb;
    vec4 last = texture(PrevSampler, texCoord);
    // an empty history (first frame, resized window) has no alpha
    vec3 trail = (last.rgb - now) * step(0.5, last.a);
    // light trails only keep things brighter than what's behind them
    if (flags.r > 0.5) trail = max(trail, vec3(0.0));
    // round down to whole colour steps, otherwise 8-bit rounding leaves ghosts behind
    vec3 kept = sign(trail) * floor(abs(trail) * amounts.r * edge * 255.0 + 0.001) / 255.0;

    // the next frame gets the trail without zoom or colour, so they don't pile up
    if (History > 0.5) {
        fragColor = vec4(now + kept, 1.0);
        return;
    }

    vec3 color = now;
    if (amounts.g > 0.0) {
        vec3 sum = vec3(0.0);
        for (int i = 0; i < 8; i++) {
            sum += texture(InSampler, texCoord - centered * amounts.g * edge * 0.08 * float(i) / 7.0).rgb;
        }
        color = sum / 8.0;
    }
    vec3 change = kept + (color - now);
    color += kept;

    // colour only the parts that are blurring
    if (flags.g > 0.5) {
        float light = dot(color, vec3(0.2126, 0.7152, 0.0722));
        float mixed = clamp(length(change) * 3.0, 0.0, 1.0);
        color = mix(color, tint * max(light, 0.15) * 1.5, mixed);
    }
    fragColor = vec4(color, 1.0);
}
