#include "world.h"
#include <math.h>
#include <stdlib.h>
#include <pthread.h>
static unsigned int g_seed;
static unsigned char* s_h = 0;
static unsigned int hash(unsigned int x) {
    x = ((x >> 16) ^ x) * 0x45d9f3bu;
    x = ((x >> 16) ^ x) * 0x45d9f3bu;
    return (x >> 16) ^ x;
}
static float noise2d(int x, int z) {
    unsigned int h = hash((unsigned int)(x * 374761393 + z * 668265263) + g_seed);
    return (float)(h & 0xffffu) / 65535.0f;
}
static float vnoise(float x, float z) {
    int xi = (int)floorf(x), zi = (int)floorf(z);
    float xf = x - xi, zf = z - zi;
    float a = noise2d(xi, zi),   b = noise2d(xi+1, zi);
    float c = noise2d(xi, zi+1), d = noise2d(xi+1, zi+1);
    float u = xf*xf*(3-2*xf), v = zf*zf*(3-2*zf);
    return a*(1-u)*(1-v) + b*u*(1-v) + c*(1-u)*v + d*u*v;
}
static int compute_height(int wx, int wz) {
    float h = 0, amp = 1, tot = 0, freq = 1.0f/180.0f;
    for (int o = 0; o < 5; o++) { h += vnoise(wx*freq, wz*freq)*amp; tot += amp; amp *= 0.5f; freq *= 2.0f; }
    h /= tot;
    int v = 40 + (int)(h * 40.0f);
    if (v < 1) v = 1; if (v > 120) v = 120;
    return v;
}
static void world_precompute(void) {
    if (s_h) free(s_h);
    s_h = (unsigned char*)malloc((size_t)WORLD_XZ * WORLD_XZ);
    for (int z = 0; z < WORLD_XZ; z++)
        for (int x = 0; x < WORLD_XZ; x++)
            s_h[z * WORLD_XZ + x] = (unsigned char)compute_height(x, z);
}
void world_set_seed(unsigned int seed) { g_seed = seed; }
int world_height(int wx, int wz) {
    if (!s_h || wx < 0 || wx >= WORLD_XZ || wz < 0 || wz >= WORLD_XZ) return compute_height(wx, wz);
    return (int)s_h[wz * WORLD_XZ + wx];
}
int world_get_block(int wx, int y, int wz) {
    if (y < 0) return 0;
    if (y == 0) return 1;
    if (wx < 0 || wx >= WORLD_XZ || wz < 0 || wz >= WORLD_XZ) return (y <= WALL_TOP) ? 1 : 0;
    int h = world_height(wx, wz);
    if (y > h) return 0;
    if (y == h) return 4;
    if (y >= h - 3) return 3;
    return 2;
}
static void color_of(int b, float* c) {
    switch (b) {
        case 1: c[0]=0.10f; c[1]=0.10f; c[2]=0.11f; break;
        case 2: c[0]=0.42f; c[1]=0.42f; c[2]=0.44f; break;
        case 3: c[0]=0.38f; c[1]=0.26f; c[2]=0.16f; break;
        case 4: c[0]=0.26f; c[1]=0.52f; c[2]=0.26f; break;
        default: c[0]=c[1]=c[2]=1;
    }
}
void world_build_vertices(ChunkData* out, int cx, int cz) {
    int bx = cx * CHUNK_SX, bz = cz * CHUNK_SZ;
    int cap = CHUNK_SX * CHUNK_SZ * CHUNK_SY * 6 * 6;
    float* verts = (float*)malloc(sizeof(float) * cap);
    int v = 0;
    static const int dirs[6][3] = {{-1,0,0},{1,0,0},{0,-1,0},{0,1,0},{0,0,-1},{0,0,1}};
    int order[6] = {0,1,2,0,2,3};
    for (int x = 0; x < CHUNK_SX; x++)
    for (int z = 0; z < CHUNK_SZ; z++) {
        int wx = bx + x, wz = bz + z;
        if (wx < 0 || wx >= WORLD_XZ || wz < 0 || wz >= WORLD_XZ) continue;
        int h = world_height(wx, wz);
        for (int y = 0; y <= h; y++) {
            int b = world_get_block(wx, y, wz);
            if (!b) continue;
            float col[3]; color_of(b, col);
            for (int d = 0; d < 6; d++) {
                int nb = world_get_block(wx + dirs[d][0], y + dirs[d][1], wz + dirs[d][2]);
                if (nb) continue;
                float x0=x, y0=y, z0=z, x1=x+1, y1=y+1, z1=z+1;
                float q[4][3];
                switch (d) {
                    case 0: q[0][0]=x0;q[0][1]=y0;q[0][2]=z0; q[1][0]=x0;q[1][1]=y0;q[1][2]=z1; q[2][0]=x0;q[2][1]=y1;q[2][2]=z1; q[3][0]=x0;q[3][1]=y1;q[3][2]=z0; break;
                    case 1: q[0][0]=x1;q[0][1]=y0;q[0][2]=z1; q[1][0]=x1;q[1][1]=y0;q[1][2]=z0; q[2][0]=x1;q[2][1]=y1;q[2][2]=z0; q[3][0]=x1;q[3][1]=y1;q[3][2]=z1; break;
                    case 2: q[0][0]=x1;q[0][1]=y0;q[0][2]=z1; q[1][0]=x0;q[1][1]=y0;q[1][2]=z1; q[2][0]=x0;q[2][1]=y0;q[2][2]=z0; q[3][0]=x1;q[3][1]=y0;q[3][2]=z0; break;
                    case 3: q[0][0]=x0;q[0][1]=y1;q[0][2]=z0; q[1][0]=x0;q[1][1]=y1;q[1][2]=z1; q[2][0]=x1;q[2][1]=y1;q[2][2]=z1; q[3][0]=x1;q[3][1]=y1;q[3][2]=z0; break;
                    case 4: q[0][0]=x1;q[0][1]=y0;q[0][2]=z0; q[1][0]=x0;q[1][1]=y0;q[1][2]=z0; q[2][0]=x0;q[2][1]=y1;q[2][2]=z0; q[3][0]=x1;q[3][1]=y1;q[3][2]=z0; break;
                    case 5: q[0][0]=x0;q[0][1]=y0;q[0][2]=z1; q[1][0]=x1;q[1][1]=y0;q[1][2]=z1; q[2][0]=x1;q[2][1]=y1;q[2][2]=z1; q[3][0]=x0;q[3][1]=y1;q[3][2]=z1; break;
                }
                for (int k = 0; k < 6; k++) {
                    int vi = order[k];
                    verts[v++] = q[vi][0]; verts[v++] = q[vi][1]; verts[v++] = q[vi][2];
                    verts[v++] = col[0];   verts[v++] = col[1];   verts[v++] = col[2];
                }
            }
        }
    }
    out->verts = verts; out->vcount = v / 6; out->cx = cx; out->cz = cz;
}
void chunk_upload(ChunkMesh* m, ChunkData* d) {
    if (!m->vao) { glGenVertexArrays(1, &m->vao); glGenBuffers(1, &m->vbo); }
    glBindVertexArray(m->vao);
    glBindBuffer(GL_ARRAY_BUFFER, m->vbo);
    glBufferData(GL_ARRAY_BUFFER, sizeof(float) * d->vcount * 6, d->verts, GL_STATIC_DRAW);
    glEnableVertexAttribArray(0);
    glVertexAttribPointer(0, 3, GL_FLOAT, GL_FALSE, 6*sizeof(float), (void*)0);
    glEnableVertexAttribArray(1);
    glVertexAttribPointer(1, 3, GL_FLOAT, GL_FALSE, 6*sizeof(float), (void*)(3*sizeof(float)));
    m->vcount = d->vcount; m->cx = d->cx; m->cz = d->cz; m->loaded = 1;
}
void chunk_free_gl(ChunkMesh* m) {
    if (m->vao) glDeleteVertexArrays(1, &m->vao);
    if (m->vbo) glDeleteBuffers(1, &m->vbo);
    m->vao = m->vbo = 0; m->vcount = 0; m->loaded = 0;
}
#define QCAP 256
static pthread_mutex_t g_mx = PTHREAD_MUTEX_INITIALIZER;
static pthread_cond_t  g_cv = PTHREAD_COND_INITIALIZER;
static int g_req_x[QCAP], g_req_z[QCAP], g_req_n = 0;
static ChunkData g_ready[QCAP]; static int g_ready_n = 0;
static int g_running = 1;
void worker_request(int cx, int cz) {
    pthread_mutex_lock(&g_mx);
    if (g_req_n < QCAP) { g_req_x[g_req_n]=cx; g_req_z[g_req_n]=cz; g_req_n++; pthread_cond_signal(&g_cv); }
    pthread_mutex_unlock(&g_mx);
}
int worker_pop_ready(ChunkData* out) {
    pthread_mutex_lock(&g_mx);
    int ok = 0;
    if (g_ready_n > 0) {
        *out = g_ready[0];
        for (int i = 1; i < g_ready_n; i++) g_ready[i-1] = g_ready[i];
        g_ready_n--; ok = 1;
    }
    pthread_mutex_unlock(&g_mx);
    return ok;
}
static void* worker_main(void* a) {
    world_precompute();
    for (;;) {
        pthread_mutex_lock(&g_mx);
        while (g_req_n == 0 && g_running) pthread_cond_wait(&g_cv, &g_mx);
        if (!g_running) { pthread_mutex_unlock(&g_mx); return NULL; }
        int cx = g_req_x[0], cz = g_req_z[0];
        for (int i = 1; i < g_req_n; i++) { g_req_x[i-1]=g_req_x[i]; g_req_z[i-1]=g_req_z[i]; }
        g_req_n--;
        pthread_mutex_unlock(&g_mx);
        ChunkData d; world_build_vertices(&d, cx, cz);
        pthread_mutex_lock(&g_mx);
        if (g_ready_n < QCAP) g_ready[g_ready_n++] = d; else free(d.verts);
        pthread_mutex_unlock(&g_mx);
    }
}
void worker_start(void) {
    pthread_t t; pthread_create(&t, NULL, worker_main, NULL); pthread_detach(t);
}
