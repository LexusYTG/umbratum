package com.lexus.umbratum.logica.jugador;
import com.lexus.umbratum.logica.builds.Campfires;
import com.lexus.umbratum.logica.builds.Cocinas;
import com.lexus.umbratum.logica.builds.Estructuras;
import com.lexus.umbratum.logica.builds.Recolectores;
import com.lexus.umbratum.logica.builds.Shelters;
import com.lexus.umbratum.models.builds.vehicles.Aladelta;
import com.lexus.umbratum.models.builds.vehicles.Carts;

/**
 * Datos del libro de construcciones: categorias y recetas.
 * Ids de receta (se conservan los viejos): 0 fogata, 1 refugio, 2 carro, 3 ala delta, 4 cocina, 5 recolector,
 * 6 mesa, 7 banco, 8 valla, 9 estacas, 10 farol, 11 secadero (6..11 = Estructuras.kind + 6).
 */
public final class Recetas {
    private Recetas() {}

    public static final int N = 12;
    public static final int ESTRUCT_BASE = 6;

    public static final String[] CAT_NOMBRE = { "Fuego", "Refugio", "Provisiones", "Defensa", "Transporte" };
    public static final int[][] CAT_RECETAS = { { 0, 4, 10 }, { 1, 6, 7 }, { 5, 11 }, { 8, 9 }, { 2, 3 } };
    public static final String[] NOMBRE = { "Fogata", "Refugio", "Carro", "Ala delta", "Cocina", "Recolector",
                                            "Mesa", "Banco", "Valla", "Estacas", "Farol", "Secadero" };

    public static int catOf(int id) {
        for (int c = 0; c < CAT_RECETAS.length; c++)
            for (int r : CAT_RECETAS[c]) if (r == id) return c;
        return 0;
    }

    public static int idxInCat(int id) {
        int[] l = CAT_RECETAS[catOf(id)];
        for (int i = 0; i < l.length; i++) if (l[i] == id) return i;
        return 0;
    }

    public static boolean esEstructura(int id) { return id >= ESTRUCT_BASE; }

    /** Requisitos: { id de inventario, cantidad } (1 a 3). */
    public static int[][] req(int id) {
        switch (id) {
            case 0: return new int[][] { { Inventory.STICK, Campfires.STICKS }, { Inventory.STONE, Campfires.STONES } };
            case 1: return new int[][] { { Inventory.STICK, Shelters.STICKS }, { Inventory.STONE, Shelters.STONES }, { Inventory.BIG_LEAF, Shelters.LEAVES } };
            case 2: return new int[][] { { Inventory.STICK, Carts.STICKS }, { Inventory.STONE, Carts.STONES } };
            case 3: return new int[][] { { Inventory.STICK, Aladelta.STICKS }, { Inventory.BIG_LEAF, Aladelta.LEAVES } };
            case 4: return new int[][] { { Inventory.LAMINA_PIEDRA, Cocinas.LAMINAS }, { Inventory.STONE, Cocinas.STONES } };
            case 5: return new int[][] { { Inventory.CAPARAZON_TORTUGA, Recolectores.CAPARAZONES }, { Inventory.LONG_STICK, Recolectores.PALOS_LARGOS } };
            default: return Estructuras.COSTO[id - ESTRUCT_BASE];
        }
    }

    /** Valor de placeKind al colocar la receta. 7 = estructura nueva. */
    public static int placeKind(int id) {
        switch (id) {
            case 0: return 0;
            case 1: return 1;
            case 2: return 3;
            case 3: return 4;
            case 4: return 5;
            case 5: return 6;
            default: return 7;
        }
    }
}
