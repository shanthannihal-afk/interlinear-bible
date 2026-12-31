#version 300 es
precision highp float;
in vec2 vAt;
out vec4 oColor;
uniform sampler2D uPicture;
uniform float uRatio;
void main() {
    float eye = step(0.5, vAt.x);
    vec2 p = vec2(vAt.x * 2.0 - eye, vAt.y) * 2.0 - 1.0;   // -1..1 within this eye's half
    vec2 q = vec2(p.x * uRatio, p.y);
    float r = dot(q, q) * 0.55;
    vec2 s = p * (1.0 + 0.34 * r + 0.30 * r * r) / 1.12;
    vec2 e = smoothstep(vec2(1.0), vec2(0.97), abs(s));
    oColor = vec4(texture(uPicture, vec2((s.x * 0.5 + 0.5 + eye) * 0.5, s.y * 0.5 + 0.5)).rgb * e.x * e.y, 1.0);
}
