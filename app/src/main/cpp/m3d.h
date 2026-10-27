#ifndef M3D_H
#define M3D_H
#include <math.h>
typedef struct { float m[16]; } mat4;
static inline void mat4_perspective(mat4* o, float fovy, float aspect, float n, float f) {
    float t = 1.0f / tanf(fovy * 0.5f);
    for (int i = 0; i < 16; i++) o->m[i] = 0;
    o->m[0] = t / aspect; o->m[5] = t;
    o->m[10] = (f + n) / (n - f); o->m[11] = -1;
    o->m[14] = (2 * f * n) / (n - f);
}
static inline void mat4_lookat(mat4* o, const float* eye, const float* at, const float* up) {
    float fx = at[0]-eye[0], fy = at[1]-eye[1], fz = at[2]-eye[2];
    float fl = sqrtf(fx*fx+fy*fy+fz*fz); fx/=fl; fy/=fl; fz/=fl;
    float sx = fy*up[2]-fz*up[1], sy = fz*up[0]-fx*up[2], sz = fx*up[1]-fy*up[0];
    float sl = sqrtf(sx*sx+sy*sy+sz*sz); sx/=sl; sy/=sl; sz/=sl;
    float ux = sy*fz-sz*fy, uy = sz*fx-sx*fz, uz = sx*fy-sy*fx;
    o->m[0]=sx; o->m[4]=sy; o->m[8]=sz;  o->m[12]=-(sx*eye[0]+sy*eye[1]+sz*eye[2]);
    o->m[1]=ux; o->m[5]=uy; o->m[9]=uz;  o->m[13]=-(ux*eye[0]+uy*eye[1]+uz*eye[2]);
    o->m[2]=-fx; o->m[6]=-fy; o->m[10]=-fz; o->m[14]=fx*eye[0]+fy*eye[1]+fz*eye[2];
    o->m[3]=0; o->m[7]=0; o->m[11]=0; o->m[15]=1;
}
static inline void mat4_mul(mat4* o, const mat4* a, const mat4* b) {
    mat4 t;
    for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {
        float s = 0;
        for (int k = 0; k < 4; k++) s += a->m[k*4+j] * b->m[i*4+k];
        t.m[i*4+j] = s;
    }
    *o = t;
}
#endif
