#version 300 es
layout(location=0) in vec3 aPos;
layout(location=1) in vec4 aNormal;
layout(location=2) in vec4 aSurface; // roughness, pattern, how much light gets here, metal
layout(location=3) in vec4 aColor;
layout(location=4) in vec4 aCoord;   // place in the material in half millimetres, scale of the pattern
layout(location=5) in float aBuilt;  // when this is built; below zero it grows upwards in its place
uniform float uBuilt;               // how far the building has come
uniform float uDrop;                // how far above its place a piece appears
uniform mat4 uViewProj;
uniform vec3 uLift;
uniform mat4 uModel;
invariant gl_Position;   // the depth drawn before must match
out vec3 vPos;      // in the world
out vec3 vOwn;      // in the model, for patterns
out vec3 vNormal;
out vec3 vCoord;
out vec3 vColor;
out float vLight;
flat out vec4 vKind;
flat out float vPhoto; // which photo it wears, from 1; 0 for none
out float vWait;    // above zero: not built yet
void main() {
    float late = 1.0 - clamp((uBuilt - abs(aBuilt)) / 0.28, 0.0, 1.0);
    vWait = abs(aBuilt) - uBuilt;
    vec4 p = uModel * vec4(aPos + uLift + (aBuilt < 0.0 ? vec3(0.0) : vec3(0.0, uDrop * late * late * late, 0.0)), 1.0);
    vPos = p.xyz;
    vOwn = aPos;
    vNormal = mat3(uModel) * aNormal.xyz;
    vCoord = aCoord.xyz / 2000.0;
    vColor = pow(aColor.rgb, vec3(2.2));
    vLight = aSurface.z;
    vPhoto = aColor.a * 255.0;
    vKind = vec4(aSurface.w, aSurface.x, aSurface.y * 255.0, aCoord.w / 256.0);
    gl_Position = uViewProj * p;
}
