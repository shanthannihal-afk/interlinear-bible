#version 300 es
precision highp float;
in vec2 vAt;
out vec4 oColor;
uniform mat4 uRay;       // from the screen to a direction in the world
uniform float uOutdoors;
uniform vec3 uBack;
uniform vec3 uSun;
uniform float uNight;
void main() {
    vec3 c = uBack;
    if (uOutdoors > 0.5) {
        vec4 q = uRay * vec4(vAt * 2.0 - 1.0, 1.0, 1.0);
        vec3 d = normalize(q.xyz);
        c = mix(vec3(0.80, 0.84, 0.86), vec3(0.20, 0.40, 0.72), pow(clamp(d.y * 1.2, 0.0, 1.0), 0.6));
        c += vec3(1.0, 0.88, 0.62) * (0.35 * pow(max(dot(d, uSun), 0.0), 24.0) + 3.0 * smoothstep(0.9994, 0.9997, dot(d, uSun)));
    }
    if (uOutdoors > 0.5) c *= mix(vec3(1.0), vec3(0.020, 0.032, 0.075), uNight);
    c *= 0.92;
    c = (c * (2.51 * c + 0.03)) / (c * (2.43 * c + 0.59) + 0.14);
    oColor = vec4(pow(clamp(c, 0.0, 1.0), vec3(1.0 / 2.2)), 1.0);
}
