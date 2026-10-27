package com.lexus.umbratum.entitys;
import com.lexus.umbratum.logica.mundo.Ground;
import com.lexus.umbratum.logica.mundo.World;

/**
 * Reglas de altura compartidas por todas las criaturas de tierra (ciervos, lobos, nativos, tortugas, ranas, slimes):
 * igual que el jugador, solo pueden subir lo que alcanza un salto (SALTO_MAX). Un arbol, una roca alta o una
 * construccion mas alta que eso es una pared: no se teletransportan encima. Si el suelo baja, caen con gravedad.
 */
public final class Pisada {
    private Pisada() {}

    /** Mayor desnivel que se sube de un salto (los saltos de las criaturas llegan un poco mas arriba). */
    public static final float SALTO_MAX = 1.0f;

    /** Suelo (terreno + props + troncos + construcciones) que ven las criaturas; lo fija cada update. */
    public static Ground top;

    /** (x,fy,z) es transitable: no hay bloque en la cabeza y el suelo ahi no supera lo que se sube desde los pies. */
    public static boolean libre(World w, float x, float fy, float z, float maxUp) {
        if (!w.freeForEntity(x, fy, z)) return false;
        return top == null || top.at(x, z, fy - 0.05f) <= fy - 0.05f + maxUp;
    }

    /** true si desde los pies a altura y se puede pasar a la columna (x,z) con un salto de hasta 'up'. */
    public static boolean alcanza(Ground g, float x, float z, float y, float up) {
        return g.at(x, z, y) <= y + up;
    }
}
