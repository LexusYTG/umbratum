#ifndef WORLD_H
#define WORLD_H
#include <GLES3/gl3.h>
#define CHUNK_SX 16
#define CHUNK_SZ 16
#define CHUNK_SY 128
#define WORLD_XZ 1024
#define WALL_TOP 255
typedef struct { float* verts; int vcount; int cx, cz; } ChunkData;
typedef struct { GLuint vao, vbo; int vcount; int cx, cz; int loaded; } ChunkMesh;
void world_set_seed(unsigned int seed);
int  world_height(int wx, int wz);
int  world_get_block(int wx, int y, int wz);
void world_build_vertices(ChunkData* out, int cx, int cz);
void chunk_upload(ChunkMesh* m, ChunkData* d);
void chunk_free_gl(ChunkMesh* m);
void worker_start(void);
void worker_request(int cx, int cz);
int  worker_pop_ready(ChunkData* out);
#endif
