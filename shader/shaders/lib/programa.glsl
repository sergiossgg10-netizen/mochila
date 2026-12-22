// Un solo archivo para todos los programas. Cada envoltorio define TIPO_* y VERTICE o FRAGMENTO.
#include "/lib/comun.glsl"

#if defined(TIPO_TERRENO) || defined(TIPO_AGUA) || defined(TIPO_ENTIDADES) || defined(TIPO_MANO) || defined(TIPO_PARTICULAS)
#define ILUMINADO
#endif

varying vec2 uv, lm;
varying vec4 col;
varying vec3 normal, posJ;     // normal en vista; posición respecto a la cámara (mundo)
varying float tipo;

#ifdef VERTICE
attribute vec4 mc_Entity;
attribute vec4 mc_midTexCoord;
void main() {
    uv = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lm = clamp((gl_TextureMatrix[1] * gl_MultiTexCoord1).xy * 1.0323 - 0.0323, 0.0, 1.0);
    col = gl_Color;
    normal = normalize(gl_NormalMatrix * gl_Normal);
    tipo = mc_Entity.x;
    vec4 v = gl_ModelViewMatrix * gl_Vertex;
    posJ = (gbufferModelViewInverse * v).xyz;
#if defined(TIPO_TERRENO) && defined(VEGETACION_ONDEA)
    if (tipo > 10000.5 && tipo < 10003.5) {
        bool arriba = gl_MultiTexCoord0.t < mc_midTexCoord.t;
        float amp = tipo < 10001.5 ? 0.55 : (tipo < 10002.5 ? (arriba ? 1.0 : 0.0) : (arriba ? 1.6 : 1.0));
        posJ += ondear(posJ + cameraPosition, amp);
        v = gbufferModelView * vec4(posJ, 1.0);
    }
#endif
#ifdef TIPO_CIELO
    gl_Position = ftransform();
#else
    gl_Position = gl_ProjectionMatrix * v;
#endif
}
#endif

#ifdef FRAGMENTO
uniform sampler2D gtexture;
#ifdef SOMBRAS
uniform sampler2DShadow shadowtex0;
const bool shadowHardwareFiltering = true;
#endif
uniform vec4 entityColor;
uniform int renderStage;

float sombra(vec3 N, float ndl) {
#if defined(SOMBRAS) && !defined(NETHER) && !defined(END) && !defined(TIPO_MANO)
    float dist = length(posJ);
    if (ndl <= 0.0 || dist > shadowDistance) return 1.0;
    vec3 Nw = mat3(gbufferModelViewInverse) * N;
    vec3 p = posJ + Nw * (0.04 + dist * 0.0035);
    vec4 sp = shadowProjection * (shadowModelView * vec4(p, 1.0));
    sp.xyz = distorsion(sp.xyz) * 0.5 + 0.5;
    sp.z -= 0.0002;
    float s;
#if SOMBRAS_SUAVES == 0
    s = shadow2D(shadowtex0, sp.xyz).r;
#else
    float r = 0.7 / float(shadowMapResolution);
    s = 0.0;
#if SOMBRAS_SUAVES == 1
    s += shadow2D(shadowtex0, sp.xyz + vec3(-r, -r, 0)).r + shadow2D(shadowtex0, sp.xyz + vec3(r, -r, 0)).r;
    s += shadow2D(shadowtex0, sp.xyz + vec3(-r, r, 0)).r + shadow2D(shadowtex0, sp.xyz + vec3(r, r, 0)).r;
    s *= 0.25;
#else
    for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) s += shadow2D(shadowtex0, sp.xyz + vec3(x, y, 0) * r * 1.4).r;
    s /= 9.0;
#endif
#endif
    return mix(s, 1.0, smoothstep(shadowDistance * 0.8, shadowDistance, dist));
#else
    return 1.0;
#endif
}

vec3 iluminar(vec3 albedo, vec3 N, float planta, float emite, out float sm) {
    vec3 L = normalize(shadowLightPosition), U = normalize(upPosition);
    float ndl = max(dot(N, L), 0.0);
    ndl = mix(ndl, 0.55 + 0.45 * ndl, planta);
    float cielo2 = lm.y * lm.y;
    sm = sombra(N, ndl) * smoothstep(0.0, 0.35, lm.y);
    vec3 luz = ambiente() * cielo2 * (0.72 + 0.28 * dot(N, U))
             + luzDirecta() * ndl * sm
             + vec3(1.0, 0.56, 0.27) * (pow(lm.x, 3.2) * 2.4 + lm.x * 0.10)
             + vec3(0.040, 0.040, 0.050) + nightVision * 0.6
             + emite * 1.4;
    return albedo * luz;
}

/* DRAWBUFFERS:0 */
void main() {
    vec4 c = texture2D(gtexture, uv) * col;
#ifdef TIPO_BASICO
    c = col;
#endif
#ifdef TIPO_CIELO
    vec4 p = gbufferProjectionInverse * vec4(gl_FragCoord.xy / vec2(viewWidth, viewHeight) * 2.0 - 1.0, 1.0, 1.0);
    vec3 dir = normalize(p.xyz / p.w);
    if (renderStage == MC_RENDER_STAGE_STARS) { gl_FragData[0] = vec4(col.rgb * (1.0 - dia()) * (1.0 - rainStrength), col.a); return; }
    if (renderStage == MC_RENDER_STAGE_SUNSET) discard;
    gl_FragData[0] = vec4(nieblar(cielo(dir), vec3(0.0)), 1.0);
    return;
#endif
    if (c.a < 0.1) discard;
    c.rgb = lin(c.rgb);
#ifdef TIPO_BRILLA
    gl_FragData[0] = vec4(c.rgb * 2.0, c.a);
    return;
#endif
#ifdef TIPO_ASTRO
    gl_FragData[0] = vec4(c.rgb * (renderStage == MC_RENDER_STAGE_SUN ? 3.0 : 1.4) * (1.0 - rainStrength), c.a);
    return;
#endif
#ifdef TIPO_NUBES
    c.rgb = c.rgb * (ambiente() * 0.95 + luzDirecta() * 0.45);
    c.a *= 0.8;
    c.rgb = nieblar(c.rgb, (gbufferModelView * vec4(posJ, 0.0)).xyz * 0.35);
    gl_FragData[0] = c;
    return;
#endif
#ifdef TIPO_LLUVIA
    c.rgb *= ambiente() * 1.5 + vec3(0.1);
    c.a *= 0.45;
    gl_FragData[0] = c;
    return;
#endif
    vec3 N = normalize(normal);
    vec3 posV = (gbufferModelView * vec4(posJ, 0.0)).xyz;
#ifdef ILUMINADO
    float planta = (tipo > 10000.5 && tipo < 10003.5) ? 1.0 : 0.0;
    float emite = abs(tipo - 10010.0) < 0.5 ? 1.0 : 0.0;
#ifdef TIPO_PARTICULAS
    N = normalize(upPosition) * 0.6 + normalize(shadowLightPosition) * 0.4; planta = 1.0;
#endif
    float sm;
#ifdef TIPO_AGUA
    bool agua = abs(tipo - 10008.0) < 0.5;
    if (agua) {
        vec3 Nw = vec3(0.0, 1.0, 0.0);
#ifdef AGUA_OLAS
        if (dot(N, normalize(upPosition)) > 0.6) {
            vec2 p = posJ.xz + cameraPosition.xz; float t = frameTimeCounter;
            vec2 g = vec2(0.9, 0.4) * cos(dot(p, vec2(0.9, 0.4)) * 1.1 + t * 1.3) * 0.5
                   + vec2(-0.3, 1.0) * cos(dot(p, vec2(-0.3, 1.0)) * 2.3 + t * 1.9) * 0.3
                   + vec2(0.7, -0.7) * cos(dot(p, vec2(0.7, -0.7)) * 4.1 + t * 2.6) * 0.15;
            Nw = normalize(vec3(-g.x * 0.12, 1.0, -g.y * 0.12));
            N = normalize(mat3(gbufferModelView) * Nw);
        }
#endif
        c.rgb = mix(c.rgb, vec3(0.03, 0.12, 0.13), 0.55);
        c.a = 0.72;
    }
#endif
    c.rgb = iluminar(c.rgb, N, planta, emite, sm);
#ifdef TIPO_ENTIDADES
    c.rgb = mix(c.rgb, lin(entityColor.rgb), entityColor.a);
#endif
#ifdef TIPO_AGUA
    if (agua) {
        vec3 V = normalize(posV), R = reflect(V, N);
        float fr = 0.03 + 0.97 * pow(1.0 - max(dot(-V, N), 0.0), 5.0);
#ifdef AGUA_REFLEJOS
        vec3 refl = cielo(R) * (lm.y * lm.y);
#else
        vec3 refl = ambiente() * lm.y * lm.y;
#endif
        if (isEyeInWater == 1) fr = 0.0;   // desde debajo no refleja el cielo
        c.rgb = mix(c.rgb, refl, fr * 0.9);
        c.a = mix(c.a, 1.0, fr);
        c.rgb += luzDirecta() * sm * pow(max(dot(R, normalize(shadowLightPosition)), 0.0), 140.0) * 2.0;
    }
#endif
#endif
#ifndef TIPO_MANO
    c.rgb = nieblar(c.rgb, posV);
#endif
    gl_FragData[0] = c;
}
#endif
