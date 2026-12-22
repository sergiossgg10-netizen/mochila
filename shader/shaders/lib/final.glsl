#include "/lib/ajustes.glsl"
varying vec2 uv;
#ifdef VERTICE
void main() { gl_Position = ftransform(); uv = gl_MultiTexCoord0.xy; }
#endif
#ifdef FRAGMENTO
uniform sampler2D colortex0;
/*
const int colortex0Format = RGBA16F;
*/
vec3 aces(vec3 x) { return clamp(x * (2.51 * x + 0.03) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0); }
void main() {
    vec3 c = texture2D(colortex0, uv).rgb * EXPOSICION;
    c = aces(c * 0.95);
    c *= vec3(1.0 + 0.035 * CALIDEZ, 1.0 + 0.006 * CALIDEZ, 1.0 - 0.05 * CALIDEZ);
    float g = dot(c, vec3(0.2126, 0.7152, 0.0722));
    c = max(mix(vec3(g), c, SATURACION), 0.0);
    c = pow(c, vec3(1.0 / 2.2));
    vec2 d = uv - 0.5;
    c *= 1.0 - VINETA * 0.22 * pow(dot(d, d) * 2.2, 1.4);
    gl_FragColor = vec4(c, 1.0);
}
#endif
