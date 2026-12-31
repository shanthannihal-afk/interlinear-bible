#version 300 es
precision mediump float;
uniform float uFade;
in highp float vWait;
void main() { if (uFade > 0.5 || vWait > 0.0) discard; }
