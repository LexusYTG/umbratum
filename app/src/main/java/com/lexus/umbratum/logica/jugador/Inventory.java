package com.lexus.umbratum.logica.jugador;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.mundo.*;
import com.lexus.umbratum.logica.jugador.*;
import java.util.*;

public class Inventory {
    public static final int STICK = 0, STONE = 1, SLIME = 2, BERRY = 3, FLINT = 4, TORCH = 5, KNIFE = 6, LEAF = 7, AXE = 8, PICKAXE = 9, HAMMER = 10,
                            LONG_STICK = 11, FIBERS = 12, CLOTH = 13, MARKER = 14, PALA = 15, LANZA = 16, BIG_LEAF = 17, LIZARD_MEAT = 18,
                            MEAT_SMALL = 19, MEAT_BIG = 20,
                            BROCHETA_CRUDA = 21, BROCHETA_COCIDA = 22, BROCHETA_QUEMADA = 23,
                            LAMINA_PIEDRA = 24, ANCA_RANA = 25,
                            CAPARAZON_TORTUGA = 26, TELA_IMPERMEABLE = 27, CANTIMPLORA = 28,
                            MEAT_SMALL_COOKED = 29, MEAT_BIG_COOKED = 30, ANCA_RANA_COCIDA = 31,
                            LATA = 32, BARRITA = 33, TABLETA_DEV = 34,
                            MANIPULADOR = 35,
                            METAL = 36, ELECTRONICA = 37,
                            ARCO = 38,
                            FLECHA = 39,
                            N = 40;

    


    public static final int[][] PLATE_RECIPES = {
        
        { STICK, STONE, KNIFE },
        { STONE, STONE, FLINT },
        { SLIME, STICK, TORCH },
        { FLINT, TORCH, TORCH },     
        { FIBERS, FIBERS, CLOTH },
        
        { SLIME, STICK, STICK, LONG_STICK },
        { LEAF, SLIME, STONE, FIBERS },
        { SLIME, FLINT, STICK, AXE },              
        
        { SLIME, FLINT, FLINT, STICK, PICKAXE },   
        { SLIME, STICK, STICK, STONE, HAMMER },    
        { LONG_STICK, SLIME, STONE, PALA },
        { LONG_STICK, FLINT, SLIME, LANZA },
        { FIBERS, SLIME, SLIME, SLIME, LONG_STICK, ARCO },   
        { FLINT, FIBERS, SLIME, STICK, FLECHA },             
        
        { STICK, MEAT_SMALL, MEAT_SMALL, MEAT_SMALL, BROCHETA_CRUDA },
        { STICK, ANCA_RANA, BROCHETA_CRUDA },
        
        { CLOTH, SLIME, TELA_IMPERMEABLE },
        { TELA_IMPERMEABLE, TELA_IMPERMEABLE, TELA_IMPERMEABLE, SLIME, CANTIMPLORA },
    };

    
    public static String name(int id) {
        switch (id) {
            case STICK: return "Palo";
            case STONE: return "Piedra";
            case SLIME: return "Limo";
            case BERRY: return "Baya";
            case FLINT: return "Pedernal";
            case TORCH: return "Antorcha";
            case KNIFE: return "Cuchillo";
            case LEAF: return "Hoja";
            case AXE: return "Hacha";
            case PICKAXE: return "Pico";
            case HAMMER: return "Martillo";
            case LONG_STICK: return "PaloLargo";
            case FIBERS: return "Fibras";
            case CLOTH: return "Tela";
            case MARKER: return "Marca";
            case PALA: return "Pala";
            case LANZA: return "Lanza";
            case BIG_LEAF: return "HojaGrande";
            case LIZARD_MEAT: return "CarneLagarto";
            case MEAT_SMALL: return "PedacitoCarne";
            case MEAT_BIG: return "TrozoCarne";
            case BROCHETA_CRUDA:   return "Brocheta cruda";
            case BROCHETA_COCIDA:  return "Brocheta cocida";
            case BROCHETA_QUEMADA: return "Brocheta quemada";
            case LAMINA_PIEDRA:    return "Lamina de piedra";
            case ANCA_RANA:        return "Anca de rana";
            case CAPARAZON_TORTUGA: return "Caparazon de tortuga";
            case TELA_IMPERMEABLE: return "Tela impermeable";
            case CANTIMPLORA:      return "Cantimplora";
            case MEAT_SMALL_COOKED: return "Carne chica cocida";
            case MEAT_BIG_COOKED:   return "Carne grande cocida";
            case ANCA_RANA_COCIDA:  return "Anca de rana cocida";
            case LATA:              return "Lata";
            case BARRITA:           return "Barrita";
            case TABLETA_DEV:       return "Tableta dev";
            case METAL:             return "Metal";
            case ELECTRONICA:       return "Electronica";
            case ARCO:              return "Arco";
            case FLECHA:            return "Flecha";
            case MANIPULADOR:       return "Manipulador";
            default: return "?";
        }
    }

    


    public int craftPlate(int[] ids, int n) {
        if (n <= 0) return -1;
        int[] sorted = new int[n];
        System.arraycopy(ids, 0, sorted, 0, n);
        java.util.Arrays.sort(sorted);
        for (int[] r : PLATE_RECIPES) {
            int rn = r.length - 1;
            if (rn != n) continue;
            int[] rs = new int[rn];                                  
            System.arraycopy(r, 0, rs, 0, rn);
            java.util.Arrays.sort(rs);
            boolean ok = true;
            for (int i = 0; i < n; i++) if (rs[i] != sorted[i]) { ok = false; break; }
            if (!ok) continue;
            int result = r[rn];
            
            if (result == KNIFE && count[KNIFE] > 0) return -1;
            
            if (result == TORCH) {
                boolean lighting = false;                               
                for (int i = 0; i < n; i++) if (sorted[i] == FLINT) lighting = true;
                if (lighting && torchLit) return -1;                    
                if (!lighting && (count[TORCH] > 0 || torchLit)) return -1;   
            }
            if (result == AXE && count[AXE] > 0) return -1;
            if (result == PICKAXE && count[PICKAXE] > 0) return -1;
            if (result == HAMMER && count[HAMMER] > 0) return -1;
            if (result == MARKER && count[MARKER] > 0) return -1;
            if (result == PALA && count[PALA] > 0) return -1;
            return result;
        }
        return -1;
    }

    
    public int applyPlateCraft(java.util.List<Integer> plate) {
        int n = plate.size();
        if (n == 0) return -1;
        int[] ids = new int[n];
        for (int i = 0; i < n; i++) ids[i] = plate.get(i);
        int result = craftPlate(ids, n);
        if (result < 0) return -1;
        
        boolean torchLighting = false;
        if (result == TORCH) for (int id : ids) if (id == FLINT) torchLighting = true;
        
        if (torchLighting) {
            torchLit = true;
            
            for (int id : ids) count[id]++;
            return TORCH;
        }
        
        if (result == TORCH) {
            count[TORCH] = 1; torchLit = false;
            return TORCH;
        }
        
        
        if (isTool(result) || result == TORCH) {
            count[result] = 1;
            if (isTool(result)) tool = result;
            lastCrafted = result;
        } else {
            count[result]++;
        }
        return result;
    }

    public final int[] count = new int[N];
    public boolean torchLit = false;
    public int tool = -1;                 
    public int lastCrafted = -1;          

    
    public final int[] hotbar = new int[6];
    public int hotSel = 0;
    public int hotItem = KNIFE;
    { hotbar[0]=KNIFE; hotbar[1]=AXE; hotbar[2]=PICKAXE; hotbar[3]=HAMMER; hotbar[4]=PALA; hotbar[5]=LANZA; }
    
    public void refreshHotItem() {
        int id = (hotSel >= 0 && hotSel < hotbar.length) ? hotbar[hotSel] : -1;
        if (id >= 0 && count[id] > 0) hotItem = id; else hotItem = -1;
        if (hotItem >= 0 && isTool(hotItem)) tool = hotItem; else tool = -1;
    }

    public void add(int id, int n) { count[id] += n; }
    public boolean hasKnife() { return count[KNIFE] > 0; }
    public static boolean isTool(int id) { return id == KNIFE || id == AXE || id == PICKAXE || id == HAMMER || id == PALA || id == LANZA || id == MANIPULADOR || id == ARCO; }
    public boolean hasTool(int id) { return isTool(id) && count[id] > 0; }
    public boolean anyTool() { return count[KNIFE] > 0 || count[AXE] > 0 || count[PICKAXE] > 0 || count[HAMMER] > 0 || count[PALA] > 0 || count[LANZA] > 0; }
    
    public void cycleTool() {
        final int[] order = { KNIFE, AXE, PICKAXE, HAMMER, PALA, LANZA };
        int idx = -1;
        for (int i = 0; i < order.length; i++) if (order[i] == tool) idx = i;
        for (int step = 1; step <= order.length; step++) {
            int cand = order[(idx + step) % order.length];
            if (count[cand] > 0) { tool = cand; return; }
        }
    }
    private int made(int id) { count[id] = 1; tool = id; lastCrafted = id; return id; }
    
    public int torchState() { return count[TORCH] <= 0 ? 0 : (torchLit ? 2 : 1); }

    private static boolean match(int a, int b, int x, int y) {
        return (a == x && b == y) || (a == y && b == x);
    }

    
    public boolean canCraft(int a, int b) {
        if (a < 0 || b < 0 || a >= N || b >= N) return false;
        if (count[a] < 1 || count[b] < 1) return false;
        if (a == b && count[a] < 2) return false;
        if (match(a, b, STICK, STONE) && count[KNIFE] == 0) return true;
        if (a == STONE && b == STONE && count[FLINT] == 0) return true;
        if (match(a, b, STICK, SLIME) && count[TORCH] == 0) return true;
        if (match(a, b, FLINT, TORCH) && !torchLit) return true;
        if (match(a, b, STICK, FLINT) && count[AXE] == 0) return true;
        if (match(a, b, STONE, FLINT) && count[PICKAXE] == 0) return true;
        if (match(a, b, STICK, STONE) && count[HAMMER] == 0 && count[KNIFE] > 0) return true;
        return false;
    }

    
    public int craft(int a, int b) {
        if (a < 0 || b < 0 || a >= N || b >= N) return -1;
        if (count[a] < 1 || count[b] < 1) return -1;
        if (a == b && count[a] < 2) return -1;

        if (match(a, b, STICK, STONE) && count[KNIFE] == 0) {
            count[STICK]--; count[STONE]--;
            return made(KNIFE);
        }
        if (a == STONE && b == STONE && count[FLINT] == 0) {
            count[STONE] -= 2; count[FLINT] = 1;
            return FLINT;
        }
        if (match(a, b, STICK, SLIME) && count[TORCH] == 0) {
            count[STICK]--; count[SLIME]--; count[TORCH] = 1; torchLit = false;
            return TORCH;
        }
        if (match(a, b, FLINT, TORCH) && !torchLit) {
            torchLit = true;
            return TORCH;
        }
        if (match(a, b, STICK, FLINT) && count[AXE] == 0) {
            count[STICK]--; count[FLINT]--;          
            return made(AXE);
        }
        if (match(a, b, STONE, FLINT) && count[PICKAXE] == 0) {
            count[STONE]--; count[FLINT]--;
            return made(PICKAXE);
        }
        if (match(a, b, STICK, STONE) && count[HAMMER] == 0 && count[KNIFE] > 0) {
            count[STICK]--; count[STONE]--;
            return made(HAMMER);
        }
        return -1;
    }
}
