#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 InSize;
uniform float Mode;
in vec2 texCoord;
out vec4 fragColor;

vec3 sepia(vec3 color) {
    return vec3(
        dot(color, vec3(0.393, 0.769, 0.189)),
        dot(color, vec3(0.349, 0.686, 0.168)),
        dot(color, vec3(0.272, 0.534, 0.131))
    );
}

void main() {
    vec2 uv = texCoord;
    if (Mode > 5.5) {
        uv.y = 1.0 - uv.y;
    }

    if (Mode > 4.5 && Mode < 5.5) {
        vec2 grid = vec2(4.0, 2.0);
        vec2 cell = fract(uv * grid);
        vec2 centered = cell * 2.0 - 1.0;
        float eyeMask = smoothstep(1.0, 0.82, dot(centered, centered));
        vec2 sampleUv = cell;
        if (mod(floor(uv.x * grid.x) + floor(uv.y * grid.y), 2.0) > 0.5) {
            sampleUv.x = 1.0 - sampleUv.x;
        }
        vec3 eye = texture(DiffuseSampler, sampleUv).rgb;
        fragColor = vec4(mix(vec3(0.025), eye * vec3(1.0, 0.78, 0.78), eyeMask), 1.0);
        return;
    }

    vec3 color = texture(DiffuseSampler, uv).rgb;
    if (Mode < 1.5) {
        float luma = dot(color, vec3(0.299, 0.587, 0.114));
        color = vec3(luma);
    } else if (Mode < 2.5) {
        color = vec3(1.0) - color;
    } else if (Mode < 3.5) {
        color = clamp(sepia(color), 0.0, 1.0);
        float scanline = 0.93 + 0.07 * sin(texCoord.y * InSize.y * 1.57);
        color *= scanline;
        color += (fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) - 0.5) * 0.025;
    } else if (Mode < 4.5) {
        color = mix(color, vec3(1.0) - color, 0.76);
        color *= vec3(0.82, 0.60, 1.05);
    }
    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
