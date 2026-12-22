#include "/lib/comun.glsl"
varying vec2 uv;
varying vec4 col;
#ifdef VERTICE
attribute vec4 mc_Entity;
attribute vec4 mc_midTexCoord;
uniform mat4 shadowModelViewInverse;
void main() {
    uv = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    col = gl_Color;
    vec4 v = gl_ModelViewMatrix * gl_Vertex;
#ifdef VEGETACION_ONDEA
    float t = mc_Entity.x;
    if (t > 10000.5 && t < 10003.5) {
        vec3 p = (shadowModelViewInverse * v).xyz;
        bool arriba = gl_MultiTexCoord0.t < mc_midTexCoord.t;
        float amp = t < 10001.5 ? 0.55 : (t < 10002.5 ? (arriba ? 1.0 : 0.0) : (arriba ? 1.6 : 1.0));
        v = shadowModelView * vec4(p + ondear(p + cameraPosition, amp), 1.0);
    }
#endif
    if (abs(mc_Entity.x - 10008.0) < 0.5) { gl_Position = vec4(10.0); return; }   // el agua no da sombra
    gl_Position = gl_ProjectionMatrix * v;
    gl_Position.xyz = distorsion(gl_Position.xyz);
}
#endif
#ifdef FRAGMENTO
uniform sampler2D gtexture;
void main() {
    vec4 c = texture2D(gtexture, uv) * col;
    if (c.a < 0.1) discard;
    gl_FragData[0] = c;
}
#endif
