#version 300 es
precision highp float;
precision highp sampler2DShadow;
precision highp sampler2DArray;
in vec3 vPos;
in vec3 vOwn;
in vec3 vNormal;
in vec3 vCoord;
in vec3 vColor;
in float vLight;
flat in vec4 vKind;
flat in float vPhoto;
in float vWait;
out vec4 oColor;

uniform vec3 uEye;
uniform vec3 uSun;            // towards the main light
uniform mat4 uSunMap;
uniform mat4 uSkyMap;
uniform sampler2DShadow uSunDepth;
uniform sampler2DShadow uSkyDepth;
uniform sampler2D uText;
uniform float uSize;          // of the whole model, so that fine patterns stay in proportion
uniform float uFade;
uniform float uOutdoors;
uniform vec3 uBack;           // the studio's backdrop
uniform float uGround;        // 1 when drawing the floor
uniform sampler2D uRoom;       // the lamps and walls of the studio, sharp to blurred; made by tools/three/room.py
uniform sampler2DArray uPhotos;    // photos of real materials: colour, and how rough
uniform sampler2DArray uReliefs;   // the slopes of their surface
uniform vec4 uTile[24];            // their mean colour, and how often they repeat in a metre
uniform vec4 uWear[24];            // layer, strength of colour, relief and gloss
uniform vec2 uLamps;           // cosine and sine of how far they are turned
uniform float uNight;          // 0 by day, 1 by night
uniform vec4 uFire;            // the pillar of fire: the place its light comes from, and how far it reaches
uniform float uAir;            // how thick cloud and fire are drawn
uniform float uSolid;          // 1 while only the depth of cloud and fire is drawn
uniform float uFine;           // 0 while a slow phone moves the picture: fewer steps, the same look

// The light of the pillar of fire on something that faces n.
vec3 glow(vec3 n) {
    vec3 to = uFire.xyz - vPos;
    float d = length(to), k = d / uFire.w;
    return vec3(1.0, 0.50, 0.17) * 3.4 * uNight * clamp(0.35 + 0.65 * dot(n, to / d), 0.0, 1.0) / (1.0 + 3.0 * k * k);
}

float hash(vec3 p) { p = fract(p * 0.3183099 + 0.1); p *= 17.0; return fract(p.x * p.y * p.z * (p.x + p.y + p.z)); }
float noise(vec3 x) {
    vec3 i = floor(x), f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i), hash(i + vec3(1,0,0)), f.x), mix(hash(i + vec3(0,1,0)), hash(i + vec3(1,1,0)), f.x), f.y),
               mix(mix(hash(i + vec3(0,0,1)), hash(i + vec3(1,0,1)), f.x), mix(hash(i + vec3(0,1,1)), hash(i + vec3(1,1,1)), f.x), f.y), f.z);
}
float cloud(vec3 p) {
    if (uFine < 0.5) return 0.62 * noise(p) + 0.38 * noise(p * 2.1 + 3.0);
    return 0.5 * noise(p) + 0.27 * noise(p * 2.1 + 3.0) + 0.15 * noise(p * 4.3 + 7.0) + 0.08 * noise(p * 8.7);
}

// What a mirror would show in this direction: soft lamps in the studio, or the sky and the sand.
vec3 around(vec3 d, float rough) {
    float w = 0.04 + rough * 0.7;
    if (uOutdoors > 0.5) {
        vec3 sky = mix(vec3(0.80, 0.86, 0.92), vec3(0.22, 0.42, 0.75), clamp(d.y * 1.3, 0.0, 1.0));
        vec3 sand = vec3(0.50, 0.40, 0.27) * (0.75 - 0.2 * d.y);
        vec3 c = mix(sand, sky, smoothstep(-w, w, d.y));
        c = mix(c, vec3(dot(c, vec3(0.3, 0.55, 0.15))) * vec3(1.08, 1.0, 0.90), 0.75);   // blue sky in yellow gold would look green
        return c + vec3(1.0, 0.9, 0.7) * 5.0 * pow(max(dot(d, uSun), 0.0), 2.0 / (rough * rough + 0.002)) * (1.0 - rough);
    }
    d = vec3(d.x * uLamps.x - d.z * uLamps.y, d.y, d.x * uLamps.y + d.z * uLamps.x);
    vec2 at = vec2(atan(d.x, d.z) / 6.283185 + 0.5, clamp(0.5 - asin(clamp(d.y, -1.0, 1.0)) / 3.141593, 0.004, 0.996));
    float level = clamp(rough, 0.0, 1.0) * 5.0, row = min(floor(level), 4.0);
    vec3 s = mix(textureLod(uRoom, vec2(at.x, (row + at.y) / 6.0), 0.0).rgb, textureLod(uRoom, vec2(at.x, (row + 1.0 + at.y) / 6.0), 0.0).rgb, level - row);
    s *= s;
    return s / (1.0 - min(s, 0.98));
}

// Tilts the normal as if the surface were [h] metres higher here.
vec3 bump(vec3 n, float h) {
    vec3 px = dFdx(vPos), py = dFdy(vPos);
    vec3 r1 = cross(py, n), r2 = cross(n, px);
    float det = dot(px, r1);
    vec3 g = sign(det) * (dFdx(h) * r1 + dFdy(h) * r2);
    return normalize(abs(det) * n - g);
}

vec3 slope(vec3 n, float hx, float hy) {   // the same for a height that is known by how fast it rises over the screen
    vec3 px = dFdx(vPos), py = dFdy(vPos);
    vec3 r1 = cross(py, n), r2 = cross(n, px);
    float det = dot(px, r1);
    return normalize(abs(det) * n - sign(det) * (hx * r1 + hy * r2));
}

// A photo laid on from three sides; q counts tiles, dx and dy say how fast q changes over the screen.
vec4 photo(vec3 q, vec3 dx, vec3 dy, vec3 w, float layer) {
    vec4 t = vec4(0.0);
    if (w.x > 0.01) t += w.x * textureGrad(uPhotos, vec3(q.zy, layer), dx.zy, dy.zy);
    if (w.y > 0.01) t += w.y * textureGrad(uPhotos, vec3(q.xz, layer), dx.xz, dy.xz);
    if (w.z > 0.01) t += w.z * textureGrad(uPhotos, vec3(q.xy, layer), dx.xy, dy.xy);
    return t;
}
vec3 rises(vec3 q, vec3 dx, vec3 dy, vec3 w, float layer) {
    vec3 g = vec3(0.0);
    if (w.x > 0.01) g.zy += w.x * (textureGrad(uReliefs, vec3(q.zy, layer), dx.zy, dy.zy).xy * 2.0 - 1.0);
    if (w.y > 0.01) g.xz += w.y * (textureGrad(uReliefs, vec3(q.xz, layer), dx.xz, dy.xz).xy * 2.0 - 1.0);
    if (w.z > 0.01) g.xy += w.z * (textureGrad(uReliefs, vec3(q.xy, layer), dx.xy, dy.xy).xy * 2.0 - 1.0);
    return g;
}

float lit(sampler2DShadow map, mat4 m, vec3 n, float spread, float push) {
    vec4 q = m * vec4(vPos + n * push, 1.0);
    vec3 s = q.xyz * 0.5 + 0.5;
    if (any(greaterThan(abs(q.xyz), vec3(1.0)))) return 1.0;
    float a = 6.2831 * hash(vec3(gl_FragCoord.xy, 1.0)), sum = 0.0;
    vec2 t = spread / vec2(textureSize(map, 0));
    int all = uFine < 0.5 ? 4 : 10;
    for (int i = 0; i < all; i++) {
        float r = sqrt((float(i) + 0.5) / float(all));
        sum += texture(map, vec3(s.xy + t * r * vec2(cos(a), sin(a)), s.z - 0.0006));
        a += 2.39996;
    }
    return sum / float(all);
}

vec3 toneMap(vec3 c) {
    c *= 0.92;
    c = (c * (2.51 * c + 0.03)) / (c * (2.43 * c + 0.59) + 0.14);
    return pow(clamp(c, 0.0, 1.0), vec3(1.0 / 2.2));
}

// The surface of the material: changes the colour, the roughness and the normal's direction.
void surface(inout vec3 c, inout float rough, inout float metal, inout vec3 n, int kind, float scale) {
    float grain = min(uSize, 3.0) * 0.02 * scale;   // a length that suits the size of the model
    vec3 p = vOwn / grain;
    vec3 base = c;
    vec3 m = dot(vCoord, vCoord) > 0.0 ? vCoord : vOwn;   // metres; along the threads where the model says how they run
    bool worn = false;
    if (vPhoto > 0.5 && kind != 20) {     // a photo of the real thing
        int i = int(vPhoto - 0.5);
        vec4 tile = uTile[i], wear = uWear[i];
        bool own = dot(vCoord, vCoord) > 0.0;
        vec3 mx = dFdx(m), my = dFdy(m), side = own ? normalize(cross(mx, my)) : normalize(vNormal);
        vec3 w = pow(abs(side), vec3(6.0));
        w /= w.x + w.y + w.z;
        vec3 q = m * tile.w, dx = mx * tile.w, dy = my * tile.w;
        vec4 t = photo(q, dx, dy, w, wear.x);
        vec3 look = c * pow(t.rgb, vec3(2.2)) / tile.rgb;
        if (kind == 1 && w.y > 0.01) {    // sawn across: rings instead
            float ring = fract((length(m.xz * vec2(0.8, 1.0) - vec2(0.3, -0.05)) + 0.03 * cloud(m * 9.0)) * 95.0);
            look = mix(look, c * (0.62 + 0.4 * smoothstep(0.0, 0.75, ring) * smoothstep(1.0, 0.86, ring)), w.y);
        }
        c = mix(c, look, min(wear.y, 1.0));
        if (wear.y > 1.0) c = max(c + (c - base) * (wear.y - 1.0), base * 0.1);
        c *= 0.9 + 0.2 * cloud(m * tile.w * 0.37 + 5.0);   // so that one does not see the tiles repeat
        rough += (t.a - 0.5) * wear.w;
        vec3 g = rises(q, dx, dy, w, wear.x) * wear.z;
        n = slope(n, dot(g, mx), dot(g, my));
        worn = true;
    }
    if (worn && (kind == 1 || kind == 5 || kind == 6 || kind == 7 || kind == 12 || kind >= 21)) return;
    if (kind == 1) {                      // wood; its grain runs along y
        vec3 w = vCoord / scale;
        float near = clamp(0.0012 / length(fwidth(w)), 0.0, 1.0);
        float wave = cloud(vec3(w.x * 9.0, w.y * 1.4, w.z * 9.0));
        float r = (length(vec2(w.x * 0.8 - 0.3, w.z + 0.05)) + 0.030 * wave) * 95.0;
        float ring = fract(r);
        ring = smoothstep(0.0, 0.75, ring) * smoothstep(1.0, 0.86, ring);
        float line = noise(vec3(w.x * 700.0, w.y * 14.0, w.z * 700.0));
        float pore = smoothstep(0.72, 0.9, noise(vec3(w.x * 420.0, w.y * 26.0, w.z * 420.0))) * near;
        c *= 0.74 + 0.22 * ring + 0.30 * (wave - 0.35) + 0.16 * (line - 0.5) * near;
        c *= 1.0 - 0.35 * pore;
        rough += 0.12 * (line - 0.5) + 0.1 * pore;
    } else if (kind == 3 || kind == 4) {  // cut stone; bricks
        float h = scale, l = h * (kind == 3 ? 2.3 : 3.4);   // the height of a course, in metres
        float side = abs(n.x) > abs(n.z) ? vOwn.z : vOwn.x;
        float high = abs(n.y) > 0.8 ? vOwn.x : vOwn.y;
        float course = floor(high / h);
        vec2 cell = vec2((abs(n.y) > 0.8 ? vOwn.z : side) / l + 0.5 * mod(course, 2.0), high / h);
        vec2 f = abs(fract(cell) - 0.5);
        float soft = fwidth(cell.y) * 1.2 + (kind == 3 ? 0.014 : 0.03);
        float joint = max(smoothstep(0.5 - soft, 0.5, f.y), smoothstep(0.5 - soft / 2.3, 0.5, f.x));
        float near = clamp(0.35 / fwidth(cell.y), 0.0, 1.0);
        joint *= near;
        c *= 1.0 + (0.28 * hash(vec3(floor(cell), 4.0)) - 0.14) * (kind == 3 ? 0.55 : 1.0) * near;
        if (!worn) c *= 0.8 + 0.4 * cloud(vOwn / h * 0.9);
        c *= 1.0 - (kind == 3 ? 0.36 : 0.5) * joint;
        c *= 0.82 + 0.36 * cloud(vOwn / uSize * vec3(14.0, 7.0, 14.0));   // weather
    } else if (kind == 5) {               // rough stone
        c *= 0.68 + 0.62 * cloud(p);
        c = mix(c, base * 1.25, 0.35 * smoothstep(0.62, 0.8, noise(p * 3.0)));
        n = normalize(n + 0.35 * (vec3(noise(p * 2.0), noise(p * 2.0 + 9.0), noise(p * 2.0 + 21.0)) - 0.5));
    } else if (kind == 6 || kind == 7) {  // cloth; goat hair
        vec2 g = vec2(m.x + m.z, m.y) * (kind == 7 ? 260.0 : 900.0) / scale;   // threads
        float close = clamp(0.5 / max(fwidth(g.x), fwidth(g.y)), 0.0, 1.0);
        float weave = sin(g.x * 3.14159) * sin(g.y * 3.14159);
        c *= 1.0 + 0.16 * weave * close;
        c *= 0.88 + 0.24 * cloud(m / scale * vec3(9.0, 2.5, 9.0));
        if (kind == 7) c *= 0.55 + 0.9 * mix(0.5, noise(vec3(g.x * 0.4, g.y * 0.02, 1.0)), clamp(1.5 / fwidth(g.x), 0.0, 1.0));
    } else if (kind == 8) {               // blue, purple and scarlet yarn on linen
        float band = fract(m.y / scale);   // one round of the four colours
        vec3 yarn = band < 0.3 ? vec3(0.012, 0.030, 0.150) : band < 0.6 ? vec3(0.090, 0.010, 0.120) : band < 0.9 ? vec3(0.260, 0.008, 0.014) : vec3(0.55, 0.36, 0.09);
        c = yarn * (worn ? 0.4 + 0.75 * dot(c, vec3(0.34)) : 0.85 + 0.3 * noise(vec3(m.xy * 220.0, 0.0)));
    } else if (kind == 9) {               // beaten metal: many shallow dents
        vec3 q = mat3(0.36, 0.48, -0.80, -0.80, 0.60, 0.0, 0.48, 0.64, 0.60) * p * 1.6;
        vec3 dent = vec3(cloud(q), cloud(q + 9.0), cloud(q + 21.0)) - 0.5;
        n = normalize(n + 0.075 * dent * clamp(1.2 / length(fwidth(q)), 0.0, 1.0));
        rough += 0.10 * (cloud(q * 0.35) - 0.5);
    } else if (kind == 13) {              // feathers of metal: barbs that slant from the shaft to the tip
        float across = abs(vCoord.x), s = (vCoord.y - across * 1.1) * 1150.0;
        float near = clamp(0.35 / fwidth(s), 0.0, 1.0);
        n = bump(n, 0.00016 * near * abs(fract(s) - 0.5) * smoothstep(0.0004, 0.0016, across));
        c *= 1.0 - 0.18 * near * smoothstep(0.30, 0.5, abs(fract(s) - 0.5));
    } else if (kind == 11) {              // water
        vec3 q = p * 0.5;
        n = normalize(n + 0.04 * (vec3(noise(q), 0.5, noise(q + 21.0)) - 0.5));
        c *= 0.30 + 0.55 * clamp(dot(n, normalize(uEye - vPos)), 0.0, 1.0);   // from above one sees the bottom, from the side the sky
    } else if (kind == 12) {              // bread, wool, earth
        c *= 0.6 + 0.8 * cloud(p * 1.6);
        n = normalize(n + 0.7 * (vec3(noise(p * 4.0), noise(p * 4.0 + 9.0), noise(p * 4.0 + 21.0)) - 0.5));
    } else if (kind == 14 || kind == 15) { // writing: cut into the stone, or in ink
        vec4 t = texture(uText, vec2(vCoord.x, 1.0 - vCoord.y));
        if (kind == 14) c *= 0.75 + 0.5 * cloud(p);
        c *= 1.0 - 0.82 * t.a;
    } else if (kind == 16) {              // horn: streaks along it, darker towards the tip
        c *= 0.72 + 0.55 * noise(vec3(m.x * 260.0, m.y * 9.0, m.z * 260.0)) + 0.25 * (cloud(m * vec3(60.0, 14.0, 60.0)) - 0.5);
        rough += 0.15 * (noise(m * vec3(500.0, 30.0, 500.0)) - 0.5);
    } else if (kind == 21) {              // bands: agate, onyx, sardonyx
        float w = length(vOwn * vec3(0.8, 1.0, 1.1) + 0.12 * uSize * cloud(vOwn / uSize * 3.0)) / uSize * 9.0 * scale;
        float b = 0.5 + 0.5 * sin(w * 6.2831), thin = 0.5 + 0.5 * sin(w * 21.0 + 2.0);
        c = mix(c, mix(vec3(0.85, 0.78, 0.68), c * 1.7, 0.25), smoothstep(0.55, 0.75, b) * 0.95);
        c *= 0.82 + 0.25 * thin;
    } else if (kind == 22) {              // lapis lazuli: white clouds and flecks of fool's gold
        vec3 q = vOwn / uSize * 7.0 * scale;
        c *= 0.55 + 0.95 * cloud(q * 1.6);
        c = mix(c, vec3(0.45, 0.5, 0.62), 0.55 * smoothstep(0.62, 0.78, cloud(q * 0.9 + 5.0)));
        float fleck = smoothstep(0.80, 0.86, noise(q * 9.0)) * smoothstep(0.45, 0.6, noise(q * 1.7 + 2.0));
        c = mix(c, vec3(0.85, 0.6, 0.2), fleck);
        metal = mix(metal, 1.0, fleck);
    } else if (kind == 23) {              // turquoise and its dark veins
        vec3 q = vOwn / uSize * 6.0 * scale;
        c *= 0.8 + 0.4 * cloud(q);
        float vein = abs(cloud(q * 1.2 + 4.0) - 0.5);
        c = mix(vec3(0.10, 0.06, 0.035), c, smoothstep(0.004, 0.03, vein));
    } else if (kind == 24) {              // jasper: clouds of two colours
        vec3 q = vOwn / uSize * 5.0 * scale;
        c = mix(c, vec3(0.42, 0.27, 0.10), 0.75 * smoothstep(0.45, 0.62, cloud(q * vec3(1.0, 2.2, 1.0))));
        c *= 0.7 + 0.6 * cloud(q * 2.6 + 8.0);
    }
}

void main() {
    if (vWait > 0.0 && uGround < 0.5) discard;
    if (uFade > 0.0 && hash(vec3(gl_FragCoord.xy, 7.0)) < uFade) discard;
    vec3 view = normalize(uEye - vPos);
    vec3 n = normalize(vNormal);
    if (dot(n, view) < 0.0) n = -n;

    if (uGround > 0.5) {
        float push = uSize * 0.002;
        float sun = lit(uSunDepth, uSunMap, vec3(0, 1, 0), 5.0, push), sky = lit(uSkyDepth, uSkyMap, vec3(0, 1, 0), 60.0, push);
        float shade = mix(0.42, 1.0, sun) * mix(0.62, 1.0, sky);
        vec3 c;
        if (uOutdoors > 0.5) {
            float far = length(uEye - vPos);
            float detail = clamp(1.0 - far / 25.0, 0.0, 1.0);
            c = vec3(0.56, 0.43, 0.27) * (0.8 + 0.4 * cloud(vPos * 0.35)) * mix(1.0, 0.75 + 0.5 * noise(vPos * 30.0), detail * 0.7);
            c *= mix(0.45, 1.0, sun) * mix(0.62, 1.0, sky) * 1.25;
            c = c * mix(vec3(1.0), vec3(0.06, 0.08, 0.14), uNight) + c * glow(vec3(0, 1, 0));
            c = mix(c, vec3(0.80, 0.84, 0.86) * mix(vec3(1.0), vec3(0.020, 0.032, 0.075), uNight), 1.0 - exp(-far / 260.0));
        } else {
            c = uBack * shade;
        }
        oColor = vec4(toneMap(c), 1.0);
        return;
    }

    if (vKind.z > 16.5 && vKind.z < 18.5) {   // cloud and fire: thinner where one looks along them
        vec3 q = vOwn / vKind.w;
        float nv = max(dot(n, view), 0.0), a;
        vec3 o;
        if (vKind.z < 17.5) {
            float fluff = cloud(q * 1.7), top = 0.5 + 0.5 * n.y;
            o = mix(vec3(0.36, 0.42, 0.55), vec3(1.75, 1.70, 1.60), smoothstep(0.18, 1.12, 0.45 * top + 0.45 * max(dot(n, uSun), 0.0) + 0.75 * (fluff - 0.35)));
            o = o * mix(vec3(1.0), vec3(0.030, 0.042, 0.080), uNight) + 0.38 * glow(n);
            a = smoothstep(0.04, 0.62, nv - 0.42 * (fluff - 0.2)) * vKind.x;
            a *= mix(1.0, 0.35, smoothstep(0.55, 0.92, view.y));   // from high above one looks through it at the people
            if (uNight > 0.0) {                 // the fire shines through it
                vec2 ahead = vPos.xz - uEye.xz, fire = uFire.xz - uEye.xz;
                float far = length(ahead), off = (ahead.x * fire.y - ahead.y * fire.x) / far / (uFire.w * 0.10), along = dot(fire, ahead) / (far * far);
                float high = (uEye.y + (vPos.y - uEye.y) * along - uFire.y) / uFire.w;   // where this ray passes the pillar
                float shine = uNight * exp(-off * off) * smoothstep(0.75, 0.50, high) * step(1.0, along);
                o += vec3(1.0, 0.42, 0.09) * 1.3 * shine;
                a *= 1.0 - 0.7 * shine;
            }
        } else {
            float heat = nv + 0.10 - 0.62 * (cloud(q * vec3(2.2, 0.62, 2.2)) - 0.25);
            o = mix(vec3(0.95, 0.09, 0.005), vec3(2.6, 0.80, 0.07), smoothstep(0.02, 0.55, heat));
            o = mix(o, vec3(4.6, 2.9, 0.95), smoothstep(0.62, 1.05, heat));
            a = smoothstep(-0.02, 0.24, heat);
        }
        if (uSolid > 0.5 && a < 0.45 * vKind.x) discard;
        oColor = vec4(toneMap(o), a * uAir);
        return;
    }

    vec3 c = vColor;
    float metal = vKind.x, rough = vKind.y;
    int kind = int(vKind.z + 0.5);
    surface(c, rough, metal, n, kind, vKind.w);
    rough = clamp(rough, 0.05, 1.0);

    float sun = lit(uSunDepth, uSunMap, n, 2.5, uSize * 0.003) * smoothstep(-0.05, 0.15, dot(normalize(vNormal) * sign(dot(normalize(vNormal), view)), uSun));
    float facing = max(dot(n, uSun), 0.0), up = 0.5 + 0.5 * n.y;
    float open = vLight, sky = vLight;    // how much of the surroundings this spot can see
    if (metal > 0.5) c = pow(c, vec3(1.0 + 0.5 * (1.0 - vLight)));   // light in a corner has bounced off the metal before
    vec3 lamp = (uOutdoors > 0.5 ? vec3(1.0, 0.90, 0.74) : vec3(1.0, 0.94, 0.85)) * 2.3;
    vec3 fill = uOutdoors > 0.5 ? mix(vec3(0.34, 0.27, 0.18), vec3(0.55, 0.66, 0.85), up) : mix(uBack * 0.42, vec3(0.86, 0.86, 0.90), up);
    lamp = mix(lamp, vec3(0.10, 0.15, 0.27), uNight);      // the moon
    fill = mix(fill, vec3(0.045, 0.065, 0.125), uNight);

    vec3 half_ = normalize(uSun + view);
    float nv = max(dot(n, view), 0.02), nh = max(dot(n, half_), 0.0), a = rough * rough, a2 = a * a;
    if (kind == 10) {                     // a flame has no hard edge: it frays where one looks along it
        float fray = nv - 0.22 - 0.38 * noise(vOwn / min(uSize, 3.0) * vec3(60.0, 22.0, 60.0));
        if (fray < 0.0) discard;
    }
    float d = a2 / (3.14159 * pow(nh * nh * (a2 - 1.0) + 1.0, 2.0) + 1e-5);
    vec3 f0 = mix(vec3(0.04), c, metal);
    vec3 fres = f0 + (max(vec3(1.0 - rough), f0) - f0) * pow(1.0 - nv, 5.0);
    vec3 mirror = around(reflect(-view, n), rough) * mix(vec3(1.0), vec3(0.05, 0.07, 0.13), uNight);
    if (metal > 0.5) mirror = mix(dot(mirror, vec3(0.34)) * c / max(max(c.r, c.g), c.b), mirror, open * open);   // closed in by more of the same metal
    sky = clamp(pow(nv + vLight, exp2(-16.0 * rough - 1.0)) - 1.0 + vLight, 0.0, 1.0);   // what a mirror here can see
    vec3 o;
    if (kind >= 20) {                     // stones that let light in
        float clear = metal;              // for a gem this number says how clear it is
        vec3 inside = refract(-view, n, 1.0 / 1.55);
        vec3 through = around(normalize(inside + 0.25 * (vec3(noise(vOwn / uSize * 9.0), noise(vOwn / uSize * 9.0 + 5.0), noise(vOwn / uSize * 9.0 + 9.0)) - 0.5)), 0.35);
        float depth = 0.35 + 1.5 * nv;
        vec3 veil = vec3(0.0);               // the flaws within, seen at three depths
        if (vPhoto > 0.5) {
            int i = int(vPhoto - 0.5);
            vec4 tile = uTile[i], wear = uWear[i];
            vec3 w = pow(abs(normalize(vNormal)), vec3(6.0)), dx = dFdx(vOwn) * tile.w, dy = dFdy(vOwn) * tile.w;
            w /= w.x + w.y + w.z;
            for (int k = 0; k < 3; k++) {
                float far = 0.04 + 0.11 * float(k);
                vec3 t = photo(vOwn * tile.w * (1.0 + 0.35 * float(k)) + inside * far + float(k) * 0.37, dx, dy, w, wear.x).rgb;
                veil += (pow(t, vec3(2.2)) / tile.rgb - 1.0) * (0.55 - 0.13 * float(k));
            }
            veil *= wear.y;
            through *= clamp(1.0 + 0.7 * veil, 0.2, 2.4);
        }
        vec3 glass = through * pow(c, vec3(depth)) * 1.15 + max(veil, 0.0) * mix(c, vec3(dot(c, vec3(0.34))), 0.25) * (fill * 0.35 + lamp * facing * 0.22) + c * 0.55 * pow(max(dot(-n, uSun) * 0.5 + 0.5, 0.0), 2.0) * lamp * 0.6;
        vec3 body = c * (lamp * facing * sun * 0.75 + fill * open);
        o = mix(body * 0.8, glass * mix(0.55, 1.0, open), clear);
        fres = vec3(0.05) + 0.75 * pow(1.0 - nv, 5.0);
        if (kind == 25) o += 0.10 * (0.5 + 0.5 * cos(6.2831 * (nv * 1.2 + vec3(0.0, 0.33, 0.67)))) * (1.0 - nv);
        o += mirror * fres * mix(0.5, 1.0, sky) + lamp * d * 0.05 * sun;
    } else {
        o = c * (1.0 - metal) * (lamp * facing * sun * 0.75 + fill * open * 0.85);
        o += mirror * fres * mix(0.12, 1.0, sky) * mix(1.0, 0.5, rough * (1.0 - metal));
        o += lamp * facing * sun * min(d, 12.0) * fres * 0.25;
        o += metal * c * (fill * open * 0.17 + lamp * facing * sun * 0.10);   // the many small faces of worked metal, which a smooth mirror lacks
        if (kind == 10) {                 // fire: paler within, red at the edge
            float heat = nv - 0.45 * noise(vOwn / min(uSize, 3.0) * vec3(46.0, 15.0, 46.0));
            o = mix(vec3(0.75, 0.07, 0.01), vColor * vec3(1.5, 1.15, 0.7), smoothstep(0.10, 0.62, heat));
            o = mix(o, vColor * vec3(2.6, 2.5, 2.2), smoothstep(0.66, 0.98, heat));
        }
    }
    o += c * glow(n) * mix(0.4, 1.0, vLight);
    if (uOutdoors > 0.5) o = mix(o, vec3(0.80, 0.84, 0.86) * mix(vec3(1.0), vec3(0.020, 0.032, 0.075), uNight), 1.0 - exp(-length(uEye - vPos) / 420.0));
    oColor = vec4(toneMap(o), 1.0);
}
