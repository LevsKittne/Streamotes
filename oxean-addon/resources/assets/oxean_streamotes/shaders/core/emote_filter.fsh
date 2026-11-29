#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};

uniform sampler2D Sampler0;

layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;
layout(location = 0) out vec4 fragColor;

vec3 hueRotate(vec3 color, float angle) {
    float c = cos(angle);
    float s = sin(angle);
    return vec3(
        dot(color, vec3(.213 + .787*c - .213*s, .715 - .715*c - .715*s, .072 - .072*c + .928*s)),
        dot(color, vec3(.213 - .213*c + .143*s, .715 + .285*c + .140*s, .072 - .072*c - .283*s)),
        dot(color, vec3(.213 - .213*c - .787*s, .715 - .715*c + .715*s, .072 + .928*c + .072*s))
    );
}

void main() {
    vec4 pixel = texture(Sampler0, texCoord0);
    float alpha = pixel.a * vertexColor.a;
    if (alpha == 0.0) {
        discard;
    }

    vec3 color = pixel.rgb;
#ifdef OXEAN_CURSED
    float luminance = dot(color, vec3(.2126, .7152, .0722));
    color = vec3(clamp((luminance * .7 - .5) * 2.5 + .5, 0.0, 1.0));
#endif
#ifdef OXEAN_PARTY
    const mat3 sepia = mat3(.393, .349, .272, .769, .686, .534, .189, .168, .131);
    color = clamp(mix(color, sepia * color, .5), 0.0, 1.0);
    color = clamp(hueRotate(color, vertexColor.r * 6.2831853), 0.0, 1.0);
    float gray = dot(color, vec3(.213, .715, .072));
    color = clamp(mix(vec3(gray), color, 2.5), 0.0, 1.0);
#endif

    fragColor = vec4(color, alpha) * ColorModulator;
}
