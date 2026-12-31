#version 300 es
precision mediump float;
in highp vec2 vAt;
out vec4 oColor;
uniform sampler2D uPicture;
void main() { oColor = texture(uPicture, vAt); }
