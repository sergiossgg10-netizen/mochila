#include "/lib/ajustes.glsl"
uniform vec3 sunPosition, upPosition, shadowLightPosition, cameraPosition, fogColor;
uniform int isEyeInWater;
uniform float rainStrength, frameTimeCounter, far, nightVision, blindness, viewWidth, viewHeight;
uniform ivec2 eyeBrightnessSmooth;
uniform mat4 gbufferModelView, gbufferModelViewInverse, gbufferProjectionInverse, shadowModelView, shadowProjection;

vec3 lin(vec3 c) { return c * c * (c * 0.2 + 0.8); }          // aproximación barata a sRGB -> lineal
float elevSol() { return dot(normalize(sunPosition), normalize(upPosition)); }
float dia() { return smoothstep(-0.12, 0.22, elevSol()); }
float ocaso() { float e = elevSol(); return (1.0 - smoothstep(0.0, 0.32, abs(e - 0.04))); }

// Luz directa: sol cálido de día, luna azulada de noche, con un bajón al cruzar el horizonte.
vec3 luzDirecta() {
#if defined(NETHER) || defined(END)
    return vec3(0.0);
#else
    float e = elevSol();
    vec3 sol = mix(vec3(1.0, 0.42, 0.16), vec3(1.0, 0.90, 0.76), smoothstep(0.02, 0.45, e)) * 2.3;
    vec3 luna = vec3(0.32, 0.42, 0.68) * 0.32;
    vec3 c = e > 0.0 ? sol * smoothstep(0.0, 0.10, e) : luna * smoothstep(0.0, 0.10, -e);
    return c * (1.0 - 0.85 * rainStrength);
#endif
}

vec3 cielo(vec3 v) {       // v: dirección en espacio de vista, normalizada
#if defined(NETHER) || defined(END)
    return lin(fogColor);
#else
    vec3 U = normalize(upPosition), S = normalize(sunPosition);
    float d = dia(), o = ocaso(), arriba = dot(v, U);
    vec3 cenit = mix(vec3(0.006, 0.010, 0.026), vec3(0.055, 0.16, 0.50), d);
    vec3 horiz = mix(vec3(0.020, 0.028, 0.055), vec3(0.34, 0.50, 0.78), d);
    float s = max(dot(v, S), 0.0);
    horiz = mix(horiz, vec3(1.0, 0.46, 0.20), o * (0.45 + 0.55 * s * s));
    vec3 c = mix(cenit, horiz, pow(1.0 - clamp(arriba, 0.0, 1.0), 4.0));
    if (arriba < 0.0) c = mix(horiz, horiz * 0.55, clamp(-arriba * 2.0, 0.0, 1.0));
    c += luzDirecta() * (pow(s, 6.0) * 0.16 * o + pow(s, 24.0) * 0.12);
    float g = dot(c, vec3(0.3, 0.55, 0.15));
    return mix(c, vec3(g) * 0.55, rainStrength * 0.8);
#endif
}

vec3 ambiente() {
#if defined(NETHER)
    return vec3(0.42, 0.24, 0.17);
#elif defined(END)
    return vec3(0.22, 0.18, 0.28);
#else
    vec3 U = normalize(upPosition);
    return (cielo(U) * 0.55 + cielo(normalize(U * 0.25 + normalize(sunPosition))) * 0.45) * 0.95 + vec3(0.010, 0.012, 0.022);
#endif
}

vec3 distorsion(vec3 p) { return vec3(p.xy / (length(p.xy) * 0.88 + 0.12), p.z * 0.22); }

vec3 ondear(vec3 mundo, float amp) {
    float t = frameTimeCounter * VIENTO;
    float a = sin(t * 1.6 + mundo.x * 0.55 + mundo.z * 0.35) * 0.65 + sin(t * 2.7 + mundo.x * 1.25 - mundo.z * 0.9) * 0.35;
    float b = cos(t * 1.25 + mundo.z * 0.65 + mundo.x * 0.2);
    return vec3(a, a * b * 0.15, b * 0.6) * amp * 0.055 * (1.0 + rainStrength * 1.2);
}

// Niebla de distancia + bruma; tapa además el borde de los chunks.
vec3 nieblar(vec3 color, vec3 posVista) {
    float dist = length(posVista);
    vec3 nc; float dens;
    if (isEyeInWater == 1) { nc = vec3(0.02, 0.10, 0.12) * (0.25 + ambiente()); dens = 0.07; }
    else if (isEyeInWater == 2) { nc = vec3(0.9, 0.25, 0.04); dens = 1.2; }
    else if (isEyeInWater == 3) { nc = vec3(0.7, 0.75, 0.8); dens = 1.0; }
    else {
        nc = cielo(normalize(posVista));
#if defined(NETHER)
        dens = 0.012 * NIEBLA;
#elif defined(END)
        dens = 0.004 * NIEBLA;
#else
        nc *= mix(0.25, 1.0, eyeBrightnessSmooth.y / 240.0);
        dens = (0.0008 + 0.0028 * ocaso() + 0.010 * rainStrength) * NIEBLA;
#endif
    }
    float f = 1.0 - exp(-dist * dens);
    if (isEyeInWater == 0) f = max(f, smoothstep(far * 0.72, far, dist));
    f = max(f, blindness);
    return mix(color, nc * (1.0 - blindness), clamp(f, 0.0, 1.0));
}
