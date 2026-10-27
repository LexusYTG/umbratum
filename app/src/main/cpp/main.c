#include <jni.h>
#include <android/log.h>
#include <GLES3/gl3.h>
#include <math.h>
#include <stdlib.h>
#include "m3d.h"
#include "world.h"
#define LOG(...) __android_log_print(ANDROID_LOG_INFO, "umbratum", __VA_ARGS__)
#define RADIUS 4
#define MAX_CHUNKS ((2*RADIUS+1)*(2*RADIUS+1))
static GLuint prog; static GLint u_mvp;
static ChunkMesh chunks[MAX_CHUNKS];
static int screen_w = 1, screen_h = 1;
static float px=512.0f, py=64.0f, pz=512.0f;
static float yaw=0.0f, pitch=0.0f, vy=0.0f;
static int joyId=-1; static float joyOx=0, joyOy=0, joyX=0, joyY=0;
static int dragId=-1; static float dragLx=0, dragLy=0;
static int pending_q[512][2]; static int pending_n = 0;
static int is_pending(int cx, int cz) {
    for (int i=0;i<pending_n;i++) if (pending_q[i][0]==cx && pending_q[i][1]==cz) return 1;
    return 0;
}
static void add_pending(int cx, int cz) {
    if (pending_n < 512) { pending_q[pending_n][0]=cx; pending_q[pending_n][1]=cz; pending_n++; }
}
static void rm_pending(int cx, int cz) {
    for (int i=0;i<pending_n;i++) if (pending_q[i][0]==cx && pending_q[i][1]==cz) {
        for (int j=i+1;j<pending_n;j++){ pending_q[j-1][0]=pending_q[j][0]; pending_q[j-1][1]=pending_q[j][1]; }
        pending_n--; return;
    }
}
static const char* VS =
"#version 300 es\n"
"layout(location=0) in vec3 a_pos;\n"
"layout(location=1) in vec3 a_color;\n"
"uniform mat4 u_mvp;\n"
"out vec3 v_color;\n"
"void main(){ v_color=a_color; gl_Position=u_mvp*vec4(a_pos,1.0); }\n";
static const char* FS =
"#version 300 es\n"
"precision mediump float;\n"
"in vec3 v_color;\n"
"out vec4 fragColor;\n"
"void main(){ fragColor=vec4(v_color,1.0); }\n";
static GLuint compile(GLenum t, const char* s) {
    GLuint o = glCreateShader(t); glShaderSource(o,1,&s,NULL); glCompileShader(o);
    GLint ok; glGetShaderiv(o,GL_COMPILE_STATUS,&ok);
    if (!ok){ char l[2048]; glGetShaderInfoLog(o,2048,NULL,l);
        __android_log_print(ANDROID_LOG_ERROR,"umbratum","shader: %s",l);}
    return o;
}
static int find_chunk(int cx, int cz) {
    for (int i=0;i<MAX_CHUNKS;i++)
        if (chunks[i].loaded && chunks[i].cx==cx && chunks[i].cz==cz) return 1;
    return 0;
}
JNIEXPORT jint JNI_OnLoad(JavaVM* vm, void* r){ LOG("lib cargada"); return JNI_VERSION_1_6; }
JNIEXPORT void JNICALL Java_com_lexus_umbratum_GameActivity_nativeSurfaceCreated(JNIEnv* e, jclass c) {
    glClearColor(1.0f,0.0f,0.0f,1.0f);
    glEnable(GL_DEPTH_TEST); //glEnable(GL_CULL_FACE);
    glCullFace(GL_BACK); glFrontFace(GL_CCW);
    GLuint vs=compile(GL_VERTEX_SHADER,VS), fs=compile(GL_FRAGMENT_SHADER,FS);
    prog=glCreateProgram(); glAttachShader(prog,vs); glAttachShader(prog,fs);
    glLinkProgram(prog);
    u_mvp=glGetUniformLocation(prog,"u_mvp");
    for (int i=0;i<MAX_CHUNKS;i++){ chunks[i].vao=0; chunks[i].loaded=0; }
    world_set_seed(1337u);
    worker_start();
}
JNIEXPORT void JNICALL Java_com_lexus_umbratum_GameActivity_nativeSurfaceChanged(JNIEnv* e, jclass c, jint w, jint h) {
    glViewport(0,0,w,h); screen_w=w; screen_h=h;
}
JNIEXPORT void JNICALL Java_com_lexus_umbratum_GameActivity_nativeTouch(JNIEnv* e, jclass c, jint action, jint id, jfloat x, jfloat y, jint w, jint h) {
    float half = w * 0.5f;
    if (action == 0 || action == 5) {
        if (x < half && joyId < 0) { joyId=id; joyOx=x; joyOy=y; joyX=0; joyY=0; }
        else if (x >= half && dragId < 0) { dragId=id; dragLx=x; dragLy=y; }
    } else if (action == 1 || action == 6) {
        if (id == joyId) { joyId=-1; joyX=joyY=0; }
        if (id == dragId) dragId=-1;
    } else if (action == 2) {
        if (id == joyId) {
            float dx = x - joyOx, dy = y - joyOy;
            float r = 200.0f, len = sqrtf(dx*dx+dy*dy);
            if (len > r) { dx = dx*r/len; dy = dy*r/len; }
            joyX = dx/r; joyY = dy/r;
        } else if (id == dragId) {
            yaw   += (x - dragLx) * 0.005f;
            pitch -= (y - dragLy) * 0.005f;
            if (pitch >  1.5f) pitch =  1.5f;
            if (pitch < -1.5f) pitch = -1.5f;
            dragLx = x; dragLy = y;
        }
    }
}
static int solid_at(float x, float y, float z) {
    return world_get_block((int)floorf(x),(int)floorf(y),(int)floorf(z)) != 0;
}
JNIEXPORT void JNICALL Java_com_lexus_umbratum_GameActivity_nativeDrawFrame(JNIEnv* e, jclass c) {
    glClear(GL_COLOR_BUFFER_BIT|GL_DEPTH_BUFFER_BIT);
    float speed = 4.5f / 60.0f;
    float fx = sinf(yaw), fz = cosf(yaw);
    float rx = cosf(yaw), rz = -sinf(yaw);
    float mvx = (fx * (-joyY) + rx * joyX) * speed;
    float mvz = (fz * (-joyY) + rz * joyX) * speed;
    float nx = px + mvx, nz = pz + mvz;
    if (!solid_at(nx, py-1.5f, pz)) px = nx;
    if (!solid_at(px, py-1.5f, nz)) pz = nz;
    vy -= 0.06f;
    float ny = py + vy;
    if (solid_at(px, ny-1.7f, pz)) vy = 0; else py = ny;
    if (py < 2.0f) py = 2.0f;
    int pcx = (int)floorf(px / CHUNK_SX);
    int pcz = (int)floorf(pz / CHUNK_SZ);
    /* unload out-of-range: GL calls OK on render thread */
    for (int i=0;i<MAX_CHUNKS;i++) if (chunks[i].loaded) {
        int dx = chunks[i].cx - pcx, dz = chunks[i].cz - pcz;
        if (dx<-RADIUS||dx>RADIUS||dz<-RADIUS||dz>RADIUS) chunk_free_gl(&chunks[i]);
    }
    /* upload up to 4 ready chunks per frame */
    int uploaded = 0;
    ChunkData d;
    while (uploaded < 4 && worker_pop_ready(&d)) {
        int slot = -1;
        for (int i=0;i<MAX_CHUNKS;i++) if (!chunks[i].loaded) { slot=i; break; }
        if (slot >= 0) { chunk_upload(&chunks[slot], &d); rm_pending(d.cx, d.cz); uploaded++; }
        free(d.verts);
    }
    /* request missing chunks near player (queue at most 8 per frame) */
    int queued = 0;
    for (int dz=-RADIUS; dz<=RADIUS && queued<8; dz++)
    for (int dx=-RADIUS; dx<=RADIUS && queued<8; dx++) {
        int cx = pcx+dx, cz = pcz+dz;
        if (find_chunk(cx,cz) || is_pending(cx,cz)) continue;
        worker_request(cx, cz); add_pending(cx, cz); queued++;
    }
    mat4 proj, view, mvp;
    mat4_perspective(&proj, 1.3f, (float)screen_w/(float)screen_h, 0.1f, 400.0f);
    float cp = cosf(pitch);
    float eye[3] = { px, py, pz };
    float at[3]  = { px + sinf(yaw)*cp, py + sinf(pitch), pz + cosf(yaw)*cp };
    float up[3]  = { 0, 1, 0 };
    mat4_lookat(&view, eye, at, up);
    mat4_mul(&mvp, &proj, &view);
    glUseProgram(prog);
    glUniformMatrix4fv(u_mvp, 1, GL_FALSE, mvp.m);
    for (int i=0;i<MAX_CHUNKS;i++) if (chunks[i].loaded && chunks[i].vcount) {
        glBindVertexArray(chunks[i].vao);
        glDrawArrays(GL_TRIANGLES, 0, chunks[i].vcount);
    }
}
