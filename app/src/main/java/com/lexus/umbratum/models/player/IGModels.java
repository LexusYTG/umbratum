package com.lexus.umbratum;

import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.GameLogics;

import com.lexus.umbratum.logica.mundo.Ground;
import com.lexus.umbratum.logica.jugador.Inventory;
import com.lexus.umbratum.logica.mundo.Logs;
import com.lexus.umbratum.models.HandBuilder;
import com.lexus.umbratum.models.items.BerryItem;
import com.lexus.umbratum.models.items.FlintItem;
import com.lexus.umbratum.models.items.LeafItem;
import com.lexus.umbratum.models.items.BigLeafItem;
import com.lexus.umbratum.models.items.SlimeItem;
import com.lexus.umbratum.models.items.StickItem;
import com.lexus.umbratum.models.items.StoneItem;
import com.lexus.umbratum.models.items.TorchItem;
import com.lexus.umbratum.models.items.LongStick;
import com.lexus.umbratum.models.items.Fibers;
import com.lexus.umbratum.models.items.Cloth;
import com.lexus.umbratum.models.items.Marker;
import com.lexus.umbratum.models.items.Pala;
import com.lexus.umbratum.models.items.Lanza;
import com.lexus.umbratum.models.items.Lata;
import com.lexus.umbratum.models.items.Barrita;
import com.lexus.umbratum.models.items.Metal;
import com.lexus.umbratum.models.items.Electronica;
import com.lexus.umbratum.models.weapons.Arco;
import com.lexus.umbratum.models.weapons.Flecha;
import com.lexus.umbratum.models.tools.Axe;
import com.lexus.umbratum.models.tools.Manipulador;
import com.lexus.umbratum.models.tools.Hammer;
import com.lexus.umbratum.models.tools.Pickaxe;
import com.lexus.umbratum.models.weapons.Knife;


public final class IGModels {
    private IGModels() {}

    


    public static class BagHands {
        public static final int IDLE = 0, R_REACH = 1, R_HOLD = 2, R_RETURN = 3, L_REACH = 4, WAIT_BOTH = 5, CRAFT = 6,
                         R_PLATE_REACH = 7, R_PLATE_TO = 8, R_PLATE_RET = 9;
        static final float[] REST_R = { 0.38f, -0.75f, -0.15f }, REST_L = { -0.38f, -0.75f, -0.15f };
        static final float[] HOLD_R = { 0.26f, -1.10f, 0.98f }, HOLD_L = { -0.26f, -1.10f, 0.98f };
        static final float CX = 0f, CY = -1.12f, CZ = 1.02f;
        static final float CRAFT_TIME = 1.0f;

        public int phase = IDLE;
        public int carryR = -1, carryL = -1;
        public final float[] rPos = { REST_R[0], REST_R[1], REST_R[2] };
        public final float[] lPos = { REST_L[0], REST_L[1], REST_L[2] };
        public int flashId = -1;
        public float flashT = 0f;
        
        public int depositedId = -1;

        private final float[] rGoal = { REST_R[0], REST_R[1], REST_R[2] };
        private final float[] lGoal = { REST_L[0], REST_L[1], REST_L[2] };
        private final float[] tmp = new float[3];
        private int pickId = -1, pendingId = -1, lId = -1;
        private float timer;
        private final float[] plateGoal = new float[3];

        private static void copy(float[] dst, float[] src) { dst[0] = src[0]; dst[1] = src[1]; dst[2] = src[2]; }
        private static boolean near(float[] a, float[] b, float r) {
            float dx = a[0] - b[0], dy = a[1] - b[1], dz = a[2] - b[2];
            return dx * dx + dy * dy + dz * dz < r * r;
        }

        
        public void reset() {
            phase = IDLE; carryR = carryL = -1; pickId = pendingId = lId = -1; plateCraft = false;
            copy(rGoal, REST_R); copy(lGoal, REST_L);
        }

        

        public void pickUp(int id, BagModel bag) {
            carryR = id;
            if (id < 0) { copy(rGoal, REST_R); return; }
            bag.slotLocal(id, tmp);
            copy(rGoal, tmp);
        }

        
        public void depositToPlate(int id, BagModel bag, float[] plateLocal) {
            if (phase != IDLE || id < 0) return;
            plateDepositId = id;
            bag.slotLocal(id, tmp);
            copy(rGoal, tmp);
            plateGoal[0] = plateLocal[0]; plateGoal[1] = plateLocal[1]; plateGoal[2] = plateLocal[2];
            phase = R_PLATE_REACH;
        }
        public int plateDepositId = -1;

        
        private boolean plateCraft = false;

        
        public void startCraftAnimation() {
            if (phase != IDLE) return;
            plateCraft = true;
            carryR = carryL = -1;
            copy(rGoal, HOLD_R); copy(lGoal, HOLD_L);
            phase = WAIT_BOTH;
        }

        
        public int selected() { return carryR; }

        private void startL(int id, BagModel bag) {
            lId = id; bag.slotLocal(id, tmp); copy(lGoal, tmp); phase = L_REACH;
        }
        private void startReturn(int pending, BagModel bag) {
            pendingId = pending; bag.slotLocal(carryR, tmp); copy(rGoal, tmp); phase = R_RETURN;
        }

        
        public void tap(int id, Inventory inv, BagModel bag) {
            if (phase == IDLE) {
                if (id >= 0) { pickId = id; bag.slotLocal(id, tmp); copy(rGoal, tmp); phase = R_REACH; }
                return;
            }
            if (phase != R_HOLD) return;                       
            if (id < 0) { startReturn(-1, bag); return; }
            if (id == carryR) {
                if (inv.canCraft(id, id)) startL(id, bag); else startReturn(-1, bag);
                return;
            }
            if (inv.canCraft(carryR, id)) startL(id, bag); else startReturn(id, bag);
        }

        public void update(float dt, Inventory inv, BagModel bag) {
            flashT = Math.max(0f, flashT - dt * 1.2f);
            float k = Math.min(1f, dt * 14f);
            for (int i = 0; i < 3; i++) {
                rPos[i] += (rGoal[i] - rPos[i]) * k;
                lPos[i] += (lGoal[i] - lPos[i]) * k;
            }
            switch (phase) {
                case R_REACH:
                    if (near(rPos, rGoal, 0.05f)) { carryR = pickId; copy(rGoal, HOLD_R); phase = R_HOLD; }
                    break;
                case R_RETURN:
                    if (near(rPos, rGoal, 0.05f)) {
                        carryR = -1; copy(rGoal, REST_R);
                        if (pendingId >= 0) {
                            pickId = pendingId; pendingId = -1;
                            bag.slotLocal(pickId, tmp); copy(rGoal, tmp); phase = R_REACH;
                        } else phase = IDLE;
                    }
                    break;
                case R_PLATE_REACH:
                    if (near(rPos, rGoal, 0.05f)) {
                        carryR = plateDepositId; copy(rGoal, plateGoal); phase = R_PLATE_TO;
                    }
                    break;
                case R_PLATE_TO:
                    if (near(rPos, rGoal, 0.05f)) {
                        depositedId = carryR;
                        carryR = -1;
                        copy(rGoal, REST_R);
                        phase = R_PLATE_RET;
                    }
                    break;
                case R_PLATE_RET:
                    if (near(rPos, rGoal, 0.05f)) { phase = IDLE; plateDepositId = -1; }
                    break;
                case L_REACH:
                    if (near(lPos, lGoal, 0.05f)) { carryL = lId; copy(lGoal, HOLD_L); phase = WAIT_BOTH; }
                    break;
                case WAIT_BOTH:
                    if (near(rPos, rGoal, 0.10f) && near(lPos, lGoal, 0.10f)) { phase = CRAFT; timer = 0f; }
                    break;
                case CRAFT: {
                    timer += dt;
                    float s = (float) Math.sin(timer * 22f), c = (float) Math.cos(timer * 17f);
                    rGoal[0] = CX + 0.07f + 0.03f * s; rGoal[1] = CY + 0.04f * c; rGoal[2] = CZ + 0.05f * c;
                    lGoal[0] = CX - 0.07f - 0.03f * s; lGoal[1] = CY - 0.04f * c; lGoal[2] = CZ - 0.05f * c;
                    if (timer >= CRAFT_TIME) {
                        if (!plateCraft) {
                            int res = inv.craft(carryR, carryL);
                            flashId = (res >= 0 && BagModel.hasSlot(res)) ? res : carryL;
                            flashT = 1f;
                        }
                        plateCraft = false;
                        carryR = carryL = -1;
                        copy(rGoal, REST_R); copy(lGoal, REST_L);
                        phase = IDLE;
                    }
                    break;
                }
                default: break;
            }
        }
    }

    


    public static class BagModel {
        public static final int MAX_VERTS = 40000;
        public static final float PICK_R = 0.18f;

        
        static final float U0 = -1.30f, U1 = 1.30f, V0 = 0.05f, V1 = 2.15f;
        static final int NU = 6, NV = 6;
        static final float MAT_LIFT = 0.03f;
        public static final float[][] SLOT = new float[Inventory.N][];
        static {
            
            final float A = -1.20f, B = -0.80f, C = -0.40f, D = 0.00f, E = 0.40f, F = 0.80f, G = 1.20f;

            
            SLOT[Inventory.STICK]  = new float[]{ A, 2.00f};
            SLOT[Inventory.STONE]  = new float[]{ B, 2.00f};
            SLOT[Inventory.SLIME]  = new float[]{ C, 2.00f};
            SLOT[Inventory.BERRY]  = new float[]{ D, 2.00f};
            SLOT[Inventory.FLINT]  = new float[]{ E, 2.00f};
            SLOT[Inventory.TORCH]  = new float[]{ F, 2.00f};

            
            SLOT[Inventory.LONG_STICK]     = new float[]{ A, 1.15f};
            SLOT[Inventory.FIBERS]         = new float[]{ B, 1.15f};
            SLOT[Inventory.CLOTH]          = new float[]{ C, 1.15f};
            SLOT[Inventory.LAMINA_PIEDRA]  = new float[]{ D, 1.15f};
            SLOT[Inventory.LEAF]           = new float[]{ E, 1.15f};
            SLOT[Inventory.BIG_LEAF]       = new float[]{ F, 1.15f};
            SLOT[Inventory.CANTIMPLORA]    = new float[]{ G, 1.15f};

            
            SLOT[Inventory.MEAT_SMALL]         = new float[]{ A, 0.90f};
            SLOT[Inventory.MEAT_BIG]           = new float[]{ B, 0.90f};
            SLOT[Inventory.LIZARD_MEAT]        = new float[]{ C, 0.90f};
            SLOT[Inventory.ANCA_RANA]          = new float[]{ D, 0.90f};
            SLOT[Inventory.CAPARAZON_TORTUGA]  = new float[]{ E, 0.90f};
            SLOT[Inventory.TELA_IMPERMEABLE]   = new float[]{ F, 0.90f};

            
            SLOT[Inventory.MEAT_SMALL_COOKED] = new float[]{ A, 0.55f};
            SLOT[Inventory.MEAT_BIG_COOKED]   = new float[]{ B, 0.55f};
            SLOT[Inventory.ANCA_RANA_COCIDA]  = new float[]{ C, 0.55f};
            SLOT[Inventory.BROCHETA_CRUDA]    = new float[]{ D, 0.55f};
            SLOT[Inventory.BROCHETA_COCIDA]   = new float[]{ E, 0.55f};
            SLOT[Inventory.BROCHETA_QUEMADA]  = new float[]{ F, 0.55f};

            
            SLOT[Inventory.LATA]        = new float[]{ A, 0.20f};
            SLOT[Inventory.BARRITA]     = new float[]{ B, 0.20f};
            SLOT[Inventory.METAL]       = new float[]{ C, 0.20f};
            SLOT[Inventory.ELECTRONICA] = new float[]{ D, 0.20f};
            SLOT[Inventory.FLECHA]      = new float[]{ E, 0.20f};
        }
        
        public static final float[] PLATE_UV = { 0.00f, 1.55f };
        public static final float PLATE_R = 0.21f;
        
        static final float EQ_TOOLS_U = 1.55f;
        static final int[] EQ_TOOLS_ID = { Inventory.AXE, Inventory.PICKAXE, Inventory.HAMMER, Inventory.PALA };
        static final float[] EQ_TOOLS_V = { 0.55f, 0.85f, 1.15f, 1.45f };
        
        static final float EQ_WEAPONS_U = -1.55f;
        static final int[] EQ_WEAPONS_ID = { Inventory.KNIFE, Inventory.LANZA, Inventory.ARCO, Inventory.MANIPULADOR };
        static final float[] EQ_WEAPONS_V = { 0.55f, 0.85f, 1.15f, 1.45f };
        static final float EQ_PICK_R = 0.17f;

        public static boolean hasSlot(int id) { return id >= 0 && id < Inventory.N && SLOT[id] != null; }

        public final MeshBuf mb = new MeshBuf(MAX_VERTS);

        private final float[][] H = new float[NU + 1][NV + 1];
        private Ground g;
        private float px, py, pz, rx, rz, fx, fz;

        


        public void slotLocal(int id, float[] out) {
            if (hasSlot(id)) {
                out[0] = SLOT[id][0];
                out[2] = SLOT[id][1];
                out[1] = (g != null ? relY(SLOT[id][0], SLOT[id][1], 0.17f) : -PlayerModel.EYE_HEIGHT + 0.17f);
                return;
            }
            for (int k = 0; k < EQ_TOOLS_ID.length; k++) {
                if (EQ_TOOLS_ID[k] == id) {
                    out[0] = EQ_TOOLS_U;
                    out[2] = EQ_TOOLS_V[k];
                    out[1] = (g != null ? relY(EQ_TOOLS_U, EQ_TOOLS_V[k], 0.17f) : -PlayerModel.EYE_HEIGHT + 0.17f);
                    return;
                }
            }
            for (int k = 0; k < EQ_WEAPONS_ID.length; k++) {
                if (EQ_WEAPONS_ID[k] == id) {
                    out[0] = EQ_WEAPONS_U;
                    out[2] = EQ_WEAPONS_V[k];
                    out[1] = (g != null ? relY(EQ_WEAPONS_U, EQ_WEAPONS_V[k], 0.17f) : -PlayerModel.EYE_HEIGHT + 0.17f);
                    return;
                }
            }
            out[0] = 0f; out[1] = -1.5f; out[2] = 1.0f;
        }

        private float ex(float u, float v) { return u * rx + v * fx; }
        private float ez(float u, float v) { return u * rz + v * fz; }
        public float flatY = 0f;   
        private float relY(float u, float v, float lift) {
            return flatY - py + lift;
        }

        public void update(Inventory inv, Ground ground, float px, float py, float pz, float yaw, float time,
                           int selected, int carryR, int carryL, int flashId, float flashT) {
            mb.clear();
            this.g = ground; this.px = px; this.py = py; this.pz = pz;
            fx = (float) Math.sin(yaw); fz = (float) Math.cos(yaw);
            rx = -fz; rz = fx;
            flatY = -1e9f;
            for (int ii = 0; ii <= NU; ii++)
                for (int jj = 0; jj <= NV; jj++) {
                    float uu = U0 + (U1 - U0) * ii / NU, vv = V0 + (V1 - V0) * jj / NV;
                    float yy = g.at(px + ex(uu, vv), pz + ez(uu, vv));
                    if (yy > flatY) flatY = yy;
                }
            for (int id2 = 0; id2 < Inventory.N; id2++) {
                if (SLOT[id2] == null) continue;
                float yy = g.at(px + ex(SLOT[id2][0], SLOT[id2][1]), pz + ez(SLOT[id2][0], SLOT[id2][1]));
                if (yy > flatY) flatY = yy;
            }
            for (int k2 = 0; k2 < EQ_TOOLS_V.length; k2++) {
                float yy = g.at(px + ex(EQ_TOOLS_U, EQ_TOOLS_V[k2]), pz + ez(EQ_TOOLS_U, EQ_TOOLS_V[k2]));
                if (yy > flatY) flatY = yy;
            }
            for (int k2 = 0; k2 < EQ_WEAPONS_V.length; k2++) {
                float yy = g.at(px + ex(EQ_WEAPONS_U, EQ_WEAPONS_V[k2]), pz + ez(EQ_WEAPONS_U, EQ_WEAPONS_V[k2]));
                if (yy > flatY) flatY = yy;
            }
            {
                float yy = g.at(px + ex(PLATE_UV[0], PLATE_UV[1]), pz + ez(PLATE_UV[0], PLATE_UV[1]));
                if (yy > flatY) flatY = yy;
            }

            mat();
            for (int id = 0; id < Inventory.N; id++) {
                if (SLOT[id] == null || inv.count[id] <= 0) continue;
                int c = inv.count[id] - (id == carryR ? 1 : 0) - (id == carryL ? 1 : 0);   
                if (c > 0) pile(inv, id, c, id == selected ? 1.12f : 1f, time);
            }
            
            for (int i = 0; i < EQ_TOOLS_ID.length; i++) {
                int id = EQ_TOOLS_ID[i];
                if (inv.count[id] <= 0) continue;
                switch (id) {
                    case Inventory.AXE:     axeOnCloth(EQ_TOOLS_U, EQ_TOOLS_V[i]); break;
                    case Inventory.HAMMER:  hammerOnCloth(EQ_TOOLS_U, EQ_TOOLS_V[i]); break;
                    case Inventory.PALA:    palaOnCloth(EQ_TOOLS_U, EQ_TOOLS_V[i]); break;
                    default:                           pickOnCloth(EQ_TOOLS_U, EQ_TOOLS_V[i]); break;
                }
                if (inv.tool == id) {
                    float pulse = 0.5f + 0.5f * (float) Math.sin(time * 6f);
                    ring(EQ_TOOLS_U, EQ_TOOLS_V[i], 0.150f, 0.172f, 0.55f, 0.90f + 0.1f * pulse, 1f);
                }
            }
            
            for (int i = 0; i < EQ_WEAPONS_ID.length; i++) {
                int id = EQ_WEAPONS_ID[i];
                if (inv.count[id] <= 0) continue;
                switch (id) {
                    case Inventory.KNIFE:   knifeOnCloth(EQ_WEAPONS_U, EQ_WEAPONS_V[i]); break;
                    case Inventory.LANZA:   lanzaOnCloth(EQ_WEAPONS_U, EQ_WEAPONS_V[i]); break;
                    case Inventory.ARCO:    arcoOnCloth(EQ_WEAPONS_U, EQ_WEAPONS_V[i]); break;
                    case Inventory.MANIPULADOR: manipuladorOnCloth(EQ_WEAPONS_U, EQ_WEAPONS_V[i]); break;
                    default: break;
                }
                if (inv.tool == id) {
                    float pulse = 0.5f + 0.5f * (float) Math.sin(time * 6f);
                    ring(EQ_WEAPONS_U, EQ_WEAPONS_V[i], 0.150f, 0.172f, 0.95f, 0.55f + 0.1f * pulse, 0.65f);
                }
            }
            if (hasSlot(selected) && inv.count[selected] > 0) {
                float pulse = 0.5f + 0.5f * (float) Math.sin(time * 8f);
                ring(SLOT[selected][0], SLOT[selected][1], 0.145f, 0.170f, 1f, 0.85f + 0.1f * pulse, 0.45f);
            }
            if (hasSlot(flashId) && flashT > 0f) {
                float e = 1f - flashT;
                ring(SLOT[flashId][0], SLOT[flashId][1], 0.12f + 0.20f * e, 0.15f + 0.20f * e, 0.65f, 1f, 0.65f);
            }
            plate(plateItems, time);
        }

        
        public final java.util.ArrayList<Integer> plateItems = new java.util.ArrayList<Integer>();

        
        private void plate(java.util.List<Integer> items, float time) {
            float u = PLATE_UV[0], v = PLATE_UV[1];
            
            final int SEG = 20;
            for (int i = 0; i < SEG; i++) {
                float a0 = 6.2831853f * i / SEG, a1 = 6.2831853f * (i + 1) / SEG;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                float iu0 = u + c0 * PLATE_R, iv0 = v + s0 * PLATE_R;
                float iu1 = u + c1 * PLATE_R, iv1 = v + s1 * PLATE_R;
                float L = MAT_LIFT + 0.010f;
                
                mb.tri(ex(u, v), relY(u, v, L), ez(u, v),
                       ex(iu0, iv0), relY(iu0, iv0, L), ez(iu0, iv0),
                       ex(iu1, iv1), relY(iu1, iv1, L), ez(iu1, iv1),
                       0, 1, 0, 0.44f, 0.44f, 0.46f, false);
            }
            
            for (int i = 0; i < SEG; i++) {
                float a0 = 6.2831853f * i / SEG, a1 = 6.2831853f * (i + 1) / SEG;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                float iu0 = u + c0 * PLATE_R, iv0 = v + s0 * PLATE_R;
                float iu1 = u + c1 * PLATE_R, iv1 = v + s1 * PLATE_R;
                float L0 = MAT_LIFT, L1 = MAT_LIFT + 0.012f;
                mb.quad(ex(iu0, iv0), relY(iu0, iv0, L1), ez(iu0, iv0),
                        ex(iu1, iv1), relY(iu1, iv1, L1), ez(iu1, iv1),
                        ex(iu1, iv1), relY(iu1, iv1, L0), ez(iu1, iv1),
                        ex(iu0, iv0), relY(iu0, iv0, L0), ez(iu0, iv0),
                        0, 0, 0, 0.32f, 0.32f, 0.34f, false);
            }
            
            if (items != null) {
                int n = Math.min(items.size(), 3);
                for (int k = 0; k < n; k++) {
                    int id = items.get(k);
                    float ang = k * 1.8f;
                    float rad = n <= 1 ? 0f : 0.075f;
                    float iu = u + (float) Math.cos(ang) * rad;
                    float iv = v + (float) Math.sin(ang) * rad * 0.6f;
                    float px2 = ex(iu, iv), pz2 = ez(iu, iv);
                    float py2 = relY(iu, iv, MAT_LIFT + 0.020f + (k % 2) * 0.006f);
                    float var = 1f;
                    float sc = 0.72f;
                    switch (id) {
                        case Inventory.STICK: StickItem.onGround(mb, px2, py2, pz2, ang, var, sc); break;
                        case Inventory.STONE: StoneItem.onGround(mb, px2, py2, pz2, k, var, sc); break;
                        case Inventory.SLIME: SlimeItem.onGround(mb, px2, py2, pz2, k, var, sc); break;
                        case Inventory.BERRY: BerryItem.onGround(mb, px2, py2, pz2, k, var, sc); break;
                        case Inventory.FLINT: FlintItem.onGround(mb, px2, py2, pz2, k, var, sc); break;
                        case Inventory.LEAF:  LeafItem.onGround(mb, px2, py2, pz2, k, var, sc); break;
                        case Inventory.BIG_LEAF: BigLeafItem.onGround(mb, px2, py2, pz2, k, var, sc); break;
                        case Inventory.LONG_STICK: LongStick.onGround(mb, px2, py2, pz2, ang, var, sc); break;
                        case Inventory.FIBERS: Fibers.onGround(mb, px2, py2, pz2, ang, var, sc); break;
                        case Inventory.CLOTH: Cloth.onGround(mb, px2, py2, pz2, ang, var, sc); break;
                        case Inventory.MARKER: Marker.onGround(mb, px2, py2, pz2, ang, var, sc); break;
                        case Inventory.LIZARD_MEAT: com.lexus.umbratum.models.items.LizardMeat.onGround(mb, px2, py2, pz2, k, var, sc); break;
                        case Inventory.MEAT_SMALL: com.lexus.umbratum.models.items.Meat.small(mb, px2, py2, pz2, k, var, sc); break;
                        case Inventory.MEAT_BIG:   com.lexus.umbratum.models.items.Meat.big(mb, px2, py2, pz2, k, var, sc); break;
                        case Inventory.BROCHETA_CRUDA:   com.lexus.umbratum.models.items.BrochetaItem.onGround(mb, px2, py2, pz2, ang, var, sc, 0); break;
                        case Inventory.BROCHETA_COCIDA:  com.lexus.umbratum.models.items.BrochetaItem.onGround(mb, px2, py2, pz2, ang, var, sc, 1); break;
                        case Inventory.BROCHETA_QUEMADA: com.lexus.umbratum.models.items.BrochetaItem.onGround(mb, px2, py2, pz2, ang, var, sc, 2); break;
                        case Inventory.LAMINA_PIEDRA: com.lexus.umbratum.models.items.LaminaPiedra.onGround(mb, px2, py2, pz2, ang, var, sc); break;
                        case Inventory.ANCA_RANA: com.lexus.umbratum.models.items.AncaRana.onGround(mb, px2, py2, pz2, ang, var, sc); break;
                        case Inventory.CAPARAZON_TORTUGA: com.lexus.umbratum.models.items.CaparazonTortuga.onGround(mb, px2, py2, pz2, ang, var, sc); break;
                        case Inventory.TELA_IMPERMEABLE: com.lexus.umbratum.models.items.TelaImpermeable.onGround(mb, px2, py2, pz2, ang, var, sc); break;
                        case Inventory.CANTIMPLORA: com.lexus.umbratum.models.items.Cantimplora.onGround(mb, px2, py2, pz2, ang, var, sc, false); break;
                        case Inventory.MEAT_SMALL_COOKED: com.lexus.umbratum.models.items.Meat.small(mb, px2, py2, pz2, k, var, sc); break;
                        case Inventory.MEAT_BIG_COOKED: com.lexus.umbratum.models.items.Meat.big(mb, px2, py2, pz2, k, var, sc); break;
                        case Inventory.ANCA_RANA_COCIDA: com.lexus.umbratum.models.items.AncaRana.onGround(mb, px2, py2, pz2, ang, var, sc); break;
                        case Inventory.PALA: Pala.onGround(mb, px2, py2, pz2, ang, var, sc); break;
                        case Inventory.LANZA: Lanza.onGround(mb, px2, py2, pz2, ang, var, sc); break;
                        case Inventory.LATA:        Lata.onGround(mb, px2, py2, pz2, ang, var, sc); break;
                        case Inventory.BARRITA:     Barrita.onGround(mb, px2, py2, pz2, ang, var, sc); break;
                        case Inventory.METAL:       Metal.onGround(mb, px2, py2, pz2, ang, var, sc); break;
                        case Inventory.ELECTRONICA: Electronica.onGround(mb, px2, py2, pz2, ang, var, sc); break;
                        case Inventory.ARCO:        Arco.onGround(mb, px2, py2, pz2, ang, var, sc); break;
                        case Inventory.FLECHA:      Flecha.onGround(mb, px2, py2, pz2, ang, var, sc); break;
                        default: break;
                    }
                }
            }
        }

        
        public void plateLocal(float[] out) {
            out[0] = PLATE_UV[0];
            out[1] = relY(PLATE_UV[0], PLATE_UV[1], 0.12f);
            out[2] = PLATE_UV[1];
        }

        
        public int pick(float u, float v, Inventory inv) {
            int best = -1;
            float bd = PICK_R * PICK_R;
            for (int id = 0; id < Inventory.N; id++) {
                if (SLOT[id] == null || inv.count[id] <= 0) continue;
                float du = u - SLOT[id][0], dv = v - SLOT[id][1];
                float d2 = du * du + dv * dv;
                if (d2 < bd) { bd = d2; best = id; }
            }
            return best;
        }

        
        public int pickTool(float u, float v, Inventory inv) {
            int best = -1;
            float bd = EQ_PICK_R * EQ_PICK_R;
            for (int i = 0; i < EQ_TOOLS_ID.length; i++) {
                if (inv.count[EQ_TOOLS_ID[i]] <= 0) continue;
                float du = u - EQ_TOOLS_U, dv = v - EQ_TOOLS_V[i];
                float d2 = du * du + dv * dv;
                if (d2 < bd) { bd = d2; best = EQ_TOOLS_ID[i]; }
            }
            for (int i = 0; i < EQ_WEAPONS_ID.length; i++) {
                if (inv.count[EQ_WEAPONS_ID[i]] <= 0) continue;
                float du = u - EQ_WEAPONS_U, dv = v - EQ_WEAPONS_V[i];
                float d2 = du * du + dv * dv;
                if (d2 < bd) { bd = d2; best = EQ_WEAPONS_ID[i]; }
            }
            return best;
        }

        
        private void mat() {
            for (int i = 0; i <= NU; i++)
                for (int j = 0; j <= NV; j++) {
                    float u = U0 + (U1 - U0) * i / NU, v = V0 + (V1 - V0) * j / NV;
                    H[i][j] = relY(u, v, MAT_LIFT);
                }
            for (int i = 0; i < NU; i++)
                for (int j = 0; j < NV; j++) {
                    float ua = U0 + (U1 - U0) * i / NU, ub = U0 + (U1 - U0) * (i + 1) / NU;
                    float va = V0 + (V1 - V0) * j / NV, vb = V0 + (V1 - V0) * (j + 1) / NV;
                    boolean border = i == 0 || i == NU - 1 || j == 0 || j == NV - 1;
                    float k = ((i + j) & 1) == 0 ? 1f : 0.93f;
                    float cr = (border ? 0.17f : 0.30f) * k, cg = (border ? 0.12f : 0.22f) * k, cb = (border ? 0.08f : 0.15f) * k;
                    mb.quad(ex(ua, va), H[i][j], ez(ua, va),
                            ex(ub, va), H[i + 1][j], ez(ub, va),
                            ex(ub, vb), H[i + 1][j + 1], ez(ub, vb),
                            ex(ua, vb), H[i][j + 1], ez(ua, vb),
                            0f, 1f, 0f, cr, cg, cb, false);
                }
        }

        private void ring(float u, float v, float r0, float r1, float cr, float cg, float cb) {
            final int S = 14;
            for (int s = 0; s < S; s++) {
                float a0 = 6.2831853f * s / S, a1 = 6.2831853f * (s + 1) / S;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                float iu0 = u + c0 * r0, iv0 = v + s0 * r0, ou0 = u + c0 * r1, ov0 = v + s0 * r1;
                float iu1 = u + c1 * r0, iv1 = v + s1 * r0, ou1 = u + c1 * r1, ov1 = v + s1 * r1;
                float L = MAT_LIFT + 0.015f;
                mb.quad(ex(iu0, iv0), relY(iu0, iv0, L), ez(iu0, iv0),
                        ex(ou0, ov0), relY(ou0, ov0, L), ez(ou0, ov0),
                        ex(ou1, ov1), relY(ou1, ov1, L), ez(ou1, ov1),
                        ex(iu1, iv1), relY(iu1, iv1, L), ez(iu1, iv1),
                        0f, 1f, 0f, cr, cg, cb, true);
            }
        }

        
        private void knifeOnCloth(float u, float v) {
            float a = -(float) Math.atan2(fx, fz) + 0.3f;          
            float dx = -(float) Math.sin(a), dz = (float) Math.cos(a);
            float x = ex(u, v), z = ez(u, v);
            float y = relY(u, v, 0.012f);
            mb.box(x - dx * 0.05f, y + 0.014f, z - dz * 0.05f, 0.016f, 0.014f, 0.055f, a, 0.36f, 0.23f, 0.12f, false);
            mb.box(x + dx * 0.10f, y + 0.008f, z + dz * 0.10f, 0.012f, 0.008f, 0.095f, a, 0.62f, 0.64f, 0.70f, false);
        }

        
        private void axeOnCloth(float u, float v) {
            float a = -(float) Math.atan2(fx, fz) + 0.3f;
            float dx = -(float) Math.sin(a), dz = (float) Math.cos(a);
            float x = ex(u, v), z = ez(u, v);
            float y = relY(u, v, 0.012f);
            mb.box(x, y + 0.016f, z, 0.016f, 0.016f, 0.15f, a, 0.36f, 0.23f, 0.12f, false);                          
            mb.box(x + dx * 0.14f, y + 0.030f, z + dz * 0.14f, 0.050f, 0.032f, 0.030f, a, 0.20f, 0.21f, 0.26f, false); 
            mb.box(x + dx * 0.14f, y + 0.026f, z + dz * 0.14f, 0.062f, 0.010f, 0.010f, a, 0.55f, 0.57f, 0.62f, false); 
        }

        
        private void hammerOnCloth(float u, float v) {
            float a = -(float) Math.atan2(fx, fz) + 0.3f;
            float dx = -(float) Math.sin(a), dz = (float) Math.cos(a);
            float x = ex(u, v), z = ez(u, v);
            float y = relY(u, v, 0.012f);
            mb.box(x, y + 0.014f, z, 0.016f, 0.016f, 0.11f, a, 0.36f, 0.23f, 0.12f, false);
            mb.box(x + dx * 0.10f, y + 0.026f, z + dz * 0.10f, 0.055f, 0.045f, 0.038f, a, 0.45f, 0.45f, 0.48f, false);
        }

        
        private void pickOnCloth(float u, float v) {
            float a = -(float) Math.atan2(fx, fz) + 0.3f;
            float dx = -(float) Math.sin(a), dz = (float) Math.cos(a);
            float x = ex(u, v), z = ez(u, v);
            float y = relY(u, v, 0.012f);
            mb.box(x, y + 0.016f, z, 0.016f, 0.016f, 0.15f, a, 0.36f, 0.23f, 0.12f, false);                          
            mb.box(x + dx * 0.14f, y + 0.030f, z + dz * 0.14f, 0.095f, 0.022f, 0.022f, a + 1.5708f, 0.50f, 0.50f, 0.52f, false); 
            mb.box(x + dx * 0.14f, y + 0.030f, z + dz * 0.14f, 0.030f, 0.030f, 0.030f, a, 0.40f, 0.40f, 0.43f, false);  
        }

        
        private void palaOnCloth(float u, float v) {
            float a = -(float) Math.atan2(fx, fz) + 0.3f;
            float dx = -(float) Math.sin(a), dz = (float) Math.cos(a);
            float x = ex(u, v), z = ez(u, v);
            float y = relY(u, v, 0.012f);
            mb.box(x, y + 0.016f, z, 0.016f, 0.016f, 0.18f, a, 0.36f, 0.23f, 0.12f, false);
            mb.box(x + dx * 0.17f, y + 0.014f, z + dz * 0.17f, 0.055f, 0.010f, 0.075f, a, 0.50f, 0.50f, 0.52f, false);
        }

        
        private void manipuladorOnCloth(float u, float v) {
            float a = -(float) Math.atan2(fx, fz) + 0.3f;
            float x = ex(u, v), z = ez(u, v);
            float y = relY(u, v, 0.012f);
            
            mb.box(x, y + 0.020f, z, 0.20f, 0.020f, 0.020f, a, 0.30f, 0.32f, 0.36f, false);
            
            mb.box(x + 0.05f, y + 0.045f, z, 0.06f, 0.008f, 0.010f, a, 0.35f, 0.75f, 1.00f, true);
            
            mb.box(x + 0.20f, y + 0.020f, z, 0.030f, 0.030f, 0.030f, a, 0.35f, 0.75f, 1.00f, true);
        }

        
        private void arcoOnCloth(float u, float v) {
            float ang = -(float) Math.atan2(fx, fz) + 0.3f;   
            float x = ex(u, v), z = ez(u, v);
            float y = relY(u, v, 0.012f);
            
            final int N = 7;
            float radio = 0.18f;
            float arcoIni = -1.4f, arcoFin = 1.4f;
            float antX = 0f, antZ = 0f;
            for (int i = 0; i <= N; i++) {
                float ang2 = arcoIni + (arcoFin - arcoIni) * i / N;
                
                float lx = (float) Math.cos(ang2) * radio;
                float lv = (float) Math.sin(ang2) * radio;
                
                float cs = (float) Math.cos(ang), sn = (float) Math.sin(ang);
                float wx = x + lx * cs - lv * sn;
                float wz = z + lx * sn + lv * cs;
                if (i > 0) {
                    float mx = (antX + wx) * 0.5f, mz = (antZ + wz) * 0.5f;
                    float segL = (float) Math.sqrt((wx - antX) * (wx - antX) + (wz - antZ) * (wz - antZ));
                    float segA = (float) Math.atan2(wz - antZ, wx - antX);
                    mb.box(mx, y + 0.018f, mz, segL * 0.55f, 0.014f, 0.014f, segA,
                           0.42f, 0.28f, 0.14f, false);
                }
                antX = wx; antZ = wz;
            }
            
            float p1x = x + (float) Math.cos(arcoIni) * radio * (float) Math.cos(ang)
                       - (float) Math.sin(arcoIni) * radio * (float) Math.sin(ang);
            float p1z = z + (float) Math.cos(arcoIni) * radio * (float) Math.sin(ang)
                       + (float) Math.sin(arcoIni) * radio * (float) Math.cos(ang);
            float p2x = x + (float) Math.cos(arcoFin) * radio * (float) Math.cos(ang)
                       - (float) Math.sin(arcoFin) * radio * (float) Math.sin(ang);
            float p2z = z + (float) Math.cos(arcoFin) * radio * (float) Math.sin(ang)
                       + (float) Math.sin(arcoFin) * radio * (float) Math.cos(ang);
            float cmx = (p1x + p2x) * 0.5f, cmz = (p1z + p2z) * 0.5f;
            float cml = (float) Math.sqrt((p2x - p1x) * (p2x - p1x) + (p2z - p1z) * (p2z - p1z));
            float cma = (float) Math.atan2(p2z - p1z, p2x - p1x);
            mb.box(cmx, y + 0.018f, cmz, cml * 0.55f, 0.004f, 0.004f, cma,
                   0.85f, 0.82f, 0.72f, false);
        }

        
        private void lanzaOnCloth(float u, float v) {
            float a = -(float) Math.atan2(fx, fz) + 0.3f;
            float dx = -(float) Math.sin(a), dz = (float) Math.cos(a);
            float x = ex(u, v), z = ez(u, v);
            float y = relY(u, v, 0.012f);
            mb.box(x, y + 0.014f, z, 0.014f, 0.014f, 0.28f, a, 0.36f, 0.23f, 0.12f, false);
            mb.box(x + dx * 0.30f, y + 0.014f, z + dz * 0.30f, 0.022f, 0.008f, 0.045f, a, 0.60f, 0.62f, 0.68f, false);
        }

        
        private void pile(Inventory inv, int id, int count, float sc, float time) {
            float[] s = SLOT[id];
            int cnt = Math.min(count, 3);
            float commonAng = (float) Math.atan2(fx, fz);
            for (int k = 0; k < cnt; k++) {
                float ang = commonAng;
                float offU = 0f, offV = 0f;
                if (cnt > 1) {
                    float slotAngle = id * 0.7f;
                    float perpU = (float) Math.cos(slotAngle), perpV = (float) Math.sin(slotAngle);
                    float spread = 0.055f * (k - (cnt - 1) * 0.5f);
                    offU = perpU * spread; offV = perpV * spread;
                }
                float u = s[0] + offU, v = s[1] + offV;
                float x = ex(u, v), z = ez(u, v);
                float y = relY(u, v, MAT_LIFT) + (k / 6) * 0.03f;
                float var = 0.88f + 0.24f * MeshBuf.rnd(k, id * 17);
                switch (id) {
                    case Inventory.STICK: StickItem.onGround(mb, x, y, z, ang, var, sc); break;
                    case Inventory.STONE: StoneItem.onGround(mb, x, y, z, k, var, sc); break;
                    case Inventory.SLIME: SlimeItem.onGround(mb, x, y, z, k, var, sc); break;
                    case Inventory.BERRY: BerryItem.onGround(mb, x, y, z, k, var, sc); break;
                    case Inventory.FLINT: FlintItem.onGround(mb, x, y, z, k, var, sc); break;
                    case Inventory.TORCH: TorchItem.onGround(mb, x, y, z, sc, inv.torchLit, time); break;
                    case Inventory.LEAF:  LeafItem.onGround(mb, x, y, z, k, var, sc); break;
                    case Inventory.BIG_LEAF: BigLeafItem.onGround(mb, x, y, z, k, var, sc); break;
                    case Inventory.LONG_STICK: LongStick.onGround(mb, x, y, z, ang, var, sc); break;
                    case Inventory.FIBERS: Fibers.onGround(mb, x, y, z, ang, var, sc); break;
                    case Inventory.CLOTH: Cloth.onGround(mb, x, y, z, ang, var, sc); break;
                    case Inventory.MARKER: Marker.onGround(mb, x, y, z, ang, var, sc); break;
                    case Inventory.LIZARD_MEAT: com.lexus.umbratum.models.items.LizardMeat.onGround(mb, x, y, z, k, var, sc); break;
                    case Inventory.MEAT_SMALL: com.lexus.umbratum.models.items.Meat.small(mb, x, y, z, k, var, sc); break;
                    case Inventory.MEAT_BIG:   com.lexus.umbratum.models.items.Meat.big(mb, x, y, z, k, var, sc); break;
                    case Inventory.BROCHETA_CRUDA:   com.lexus.umbratum.models.items.BrochetaItem.onGround(mb, x, y, z, ang, var, sc, 0); break;
                    case Inventory.BROCHETA_COCIDA:  com.lexus.umbratum.models.items.BrochetaItem.onGround(mb, x, y, z, ang, var, sc, 1); break;
                    case Inventory.BROCHETA_QUEMADA: com.lexus.umbratum.models.items.BrochetaItem.onGround(mb, x, y, z, ang, var, sc, 2); break;
                    case Inventory.LAMINA_PIEDRA: com.lexus.umbratum.models.items.LaminaPiedra.onGround(mb, x, y, z, ang, var, sc); break;
                    case Inventory.ANCA_RANA: com.lexus.umbratum.models.items.AncaRana.onGround(mb, x, y, z, ang, var, sc); break;
                    case Inventory.CAPARAZON_TORTUGA: com.lexus.umbratum.models.items.CaparazonTortuga.onGround(mb, x, y, z, ang, var, sc); break;
                    case Inventory.TELA_IMPERMEABLE: com.lexus.umbratum.models.items.TelaImpermeable.onGround(mb, x, y, z, ang, var, sc); break;
                    case Inventory.CANTIMPLORA: com.lexus.umbratum.models.items.Cantimplora.onGround(mb, x, y, z, ang, var, sc, false); break;
                    case Inventory.MEAT_SMALL_COOKED: com.lexus.umbratum.models.items.Meat.small(mb, x, y, z, k, var, sc); break;
                    case Inventory.MEAT_BIG_COOKED: com.lexus.umbratum.models.items.Meat.big(mb, x, y, z, k, var, sc); break;
                    case Inventory.ANCA_RANA_COCIDA: com.lexus.umbratum.models.items.AncaRana.onGround(mb, x, y, z, ang, var, sc); break;
                    case Inventory.PALA: Pala.onGround(mb, x, y, z, ang, var, sc); break;
                    case Inventory.LANZA: Lanza.onGround(mb, x, y, z, ang, var, sc); break;
                    case Inventory.LATA:        Lata.onGround(mb, x, y, z, ang, var, sc); break;
                    case Inventory.BARRITA:     Barrita.onGround(mb, x, y, z, ang, var, sc); break;
                    case Inventory.METAL:       Metal.onGround(mb, x, y, z, ang, var, sc); break;
                    case Inventory.ELECTRONICA: Electronica.onGround(mb, x, y, z, ang, var, sc); break;
                    case Inventory.ARCO:        Arco.onGround(mb, x, y, z, ang, var, sc); break;
                    case Inventory.FLECHA:      Flecha.onGround(mb, x, y, z, ang, var, sc); break;
                    default: break;
                }
            }
        }
    }

    


    public static class PlayerModel implements HandBuilder {
        public static final int VF = 10;
        public static final float EYE_HEIGHT = 1.7f;
        public static final int MAX_VERTS = 30000;

        
        static final float HIP_Y = -0.80f, SHOULDER_Y = -0.26f, TORSO_Z = -0.14f, LEG_Z = 0.03f;
        static final float HIP_X = 0.11f, SHOULDER_X = 0.23f;
        static final float THIGH = 0.42f, SHIN = 0.40f;
        static final float UPPER = 0.28f, FORE = 0.26f;
        
        static final float HAND_X = 0.27f, HAND_Y = -0.33f, HAND_Z = 0.42f;

        
        static final float[] SHIRT = {0.20f, 0.27f, 0.33f, 1f};
        static final float[] SHIRT_DK = {0.15f, 0.20f, 0.25f, 1f};
        static final float[] PANTS = {0.22f, 0.20f, 0.19f, 1f};
        static final float[] BOOT = {0.14f, 0.10f, 0.07f, 1f};
        static final float[] SKIN = {0.78f, 0.58f, 0.46f, 1f};
        static final float[] PAPER = {0.90f, 0.84f, 0.66f, 1f};
        static final float[] COVER = {0.40f, 0.24f, 0.13f, 1f};      // cuero marron
        static final float[] COVER_DK = {0.27f, 0.15f, 0.08f, 1f};
        static final float[] RIBBON = {0.72f, 0.20f, 0.17f, 1f};
        static final float[] BRASS = {0.80f, 0.64f, 0.22f, 1f};

        public final float[] verts = new float[MAX_VERTS * VF];
        public int vertCount;

        
        public final float[] torchPos = {-0.3f, -0.3f, 0.4f};
        
        public final float[] rightHandPos = new float[3];
        public final float[] rightHandDir = new float[3];

        
        private float bagK = 0f;
        private final float[] bagR = new float[3], bagL = new float[3];
        private int heldR = -1, heldL = -1;
        private boolean stretch = false;

        
        public void setBagHands(float k, float[] r, float[] l, int carryR, int carryL) {
            bagK = k; heldR = carryR; heldL = carryL;
            for (int i = 0; i < 3; i++) { bagR[i] = r[i]; bagL[i] = l[i]; }
        }

        
        private float logK = 0f;
        private int carryKind = 0;                                    
        static final float[] LOG_HAND_SHOULDER = { 0.30f, -0.05f, 0.05f };  
        static final float[] LOG_HAND_SHOULDER_L = { -0.30f, -0.05f, 0.05f }; 
        static final float[] LOGC = {0.30f, 0.20f, 0.12f, 1f}, LOGC_END = {0.72f, 0.57f, 0.36f, 1f}, LOGC_DK = {0.27f, 0.18f, 0.11f, 1f};
        public void setCarryLog(float k, int kind) { logK = k; carryKind = kind; }

        
        private float alaK = 0f;
        private final float[] alaR = new float[3], alaL = new float[3];
        private int heldItem = -1;
        public void setHeldItem(int id) { heldItem = id; }
        private float arcoCharge = 0f;
        public void setArcoCharge(float c) { arcoCharge = c; }
        private float arcoCa = 1f, arcoSa = 0f;

        public void setAlaGrabbed(float k, float[] r, float[] l) {
            alaK = k;
            if (r != null) System.arraycopy(r, 0, alaR, 0, 3);
            if (l != null) System.arraycopy(l, 0, alaL, 0, 3);
        }

        
        private float nbK = 0f;
        private final float[] nbR = new float[3], nbL = new float[3];
        public void setNotebook(float k) { nbK = k; }

        
        private float mapK = 0f;
        public void setMap(float k) { mapK = k; }

        private int n;
        private float lastTime;
        private int toolId = -1;                 
        private int torchSt;                     
        private boolean swinging = false;        
        private float swingPhase = 0f;           
        private float rx, rz, fx, fz;           

        
        private final float[] pA = new float[3], pB = new float[3], pH = new float[3];
        private final float[] u = new float[3], s = new float[3], t = new float[3];
        private final float[][] cp = new float[8][3];
        private final float[][] cc = new float[8][];
        private final float[] cen = new float[3];
        private final float[] elbow = new float[3], wrist = new float[3];

        
        private void toCam(float x, float y, float z, float[] o) {
            o[0] = x * rx + z * fx; o[1] = y; o[2] = x * rz + z * fz;
        }

        


        public void update(float yaw, float pitch, float phase, float move, boolean grounded, float time,
                           float swing, int tool, int torchState) {
            n = 0; vertCount = 0; lastTime = time;
            toolId = tool; torchSt = torchState;
            swinging = swing > 0f;
            swingPhase = swinging ? (1f - swing) : 0f;
            float sy = (float) Math.sin(yaw), cy = (float) Math.cos(yaw);
            fx = sy; fz = cy; rx = -cy; rz = sy;

            float breathe = (float) Math.sin(time * 1.7f) * 0.006f;
            float sw = (float) Math.sin(phase);
            float cs = (float) Math.cos(phase);

            
            limb(0, HIP_Y, TORSO_Z, 0, SHOULDER_Y + breathe, TORSO_Z, 0, 0, 1,
                 0.31f, 0.20f, 0.43f, 0.22f, SHIRT_DK, SHIRT, false);

            
            float amp = 0.50f * Math.min(move, 1.6f);
            float thL, thR, kfL, kfR;
            if (grounded) {
                thL = amp * sw;             thR = -amp * sw;
                kfL = 0.75f * Math.min(move, 1.2f) * Math.max(0f, cs);
                kfR = 0.75f * Math.min(move, 1.2f) * Math.max(0f, -cs);
            } else {
                thL = 0.35f; thR = -0.18f; kfL = 0.55f; kfR = 0.20f;
            }
            leg(-HIP_X, thL, kfL);
            leg(HIP_X, thR, kfR);

            
            float bob = 0.012f * (float) Math.sin(phase * 2f) * Math.min(move, 1.2f);
            float al = pitch * 0.55f;        
            float ca = (float) Math.cos(al), sa = (float) Math.sin(al);
            arcoCa = ca; arcoSa = sa;
            float bagS = bagK * bagK * (3f - 2f * bagK);      
            stretch = bagK > 0.02f || logK > 0.02f || mapK > 0.02f || alaK > 0.02f;
            float nbS = nbK * nbK * (3f - 2f * nbK);
            float logS = logK * logK * (3f - 2f * logK);
            if (nbK > 0.001f) book(nbK);
            if (logK > 0.001f) carriedLog(logS);

            
            {
                float tx = HAND_X, ty = HAND_Y - 0.03f + breathe + bob, tz = HAND_Z - 0.03f + 0.10f * sw * Math.min(move, 1.2f);
                if (arcoCharge > 0.001f) { tx = -0.08f; ty = -0.18f; tz = 0.62f; }
                if (swing > 0f) {
                    
                    
                    
                    float sp = 1f - swing;
                    float dxs, dys, dzs;
                    if (toolId == Inventory.AXE || toolId == Inventory.HAMMER) {
                        if (sp < 0.35f) {
                            
                            float k = sp / 0.35f; k = k * k * (3f - 2f * k);
                            dxs = 0.15f * k;
                            dys = 0.50f * k;
                            dzs = -0.25f * k;
                        } else if (sp < 0.65f) {
                            
                            float k = (sp - 0.35f) / 0.30f; k = k * k * (3f - 2f * k);
                            dxs = 0.15f - 0.25f * k;
                            dys = 0.50f - 0.85f * k;
                            dzs = -0.25f + 0.70f * k;
                        } else {
                            
                            float k = (sp - 0.65f) / 0.35f; k = k * k * (3f - 2f * k);
                            dxs = -0.10f + 0.10f * k;
                            dys = -0.35f + 0.35f * k;
                            dzs = 0.45f - 0.45f * k;
                        }
                    } else {
                        
                        if (sp < 0.25f) {
                            float k = sp / 0.25f; k = k * k * (3f - 2f * k);
                            dxs = 0.18f * k;
                            dys = 0.08f * k;
                            dzs = -0.22f * k;
                        } else if (sp < 0.55f) {
                            float k = (sp - 0.25f) / 0.30f; k = k * k * (3f - 2f * k);
                            dxs = 0.18f + (-0.20f - 0.18f) * k;
                            dys = 0.08f + (-0.05f - 0.08f) * k;
                            dzs = -0.22f + (0.15f + 0.22f) * k;
                        } else {
                            float k = (sp - 0.55f) / 0.45f; k = k * k * (3f - 2f * k);
                            dxs = -0.20f + 0.20f * k;
                            dys = -0.05f + 0.05f * k;
                            dzs = 0.15f - 0.15f * k;
                        }
                    }
                    tx += dxs; ty += dys; tz += dzs;
                }
                float dy = ty - SHOULDER_Y, dz = tz - TORSO_Z;
                float ny = dy * ca + dz * sa, nz = dz * ca - dy * sa;
                float fxT = tx, fyT = SHOULDER_Y + ny, fzT = TORSO_Z + nz;
                if (bagS > 0f) {                       
                    fxT += (bagR[0] - fxT) * bagS; fyT += (bagR[1] - fyT) * bagS; fzT += (bagR[2] - fzT) * bagS;
                }
                if (nbS > 0f) {                        
                    fxT += (nbR[0] - fxT) * nbS; fyT += (nbR[1] - fyT) * nbS; fzT += (nbR[2] - fzT) * nbS;
                }
                if (logS > 0f) {                       
                    float[] hR = carryHandR();
                    fxT += (hR[0] - fxT) * logS; fyT += (hR[1] - fyT) * logS; fzT += (hR[2] - fzT) * logS;
                }
                if (mapK > 0.01f) {                    
                    float mk = mapK * mapK * (3f - 2f * mapK);
                    
                    float mx = 0.24f, my = -0.56f, mz = 0.44f;
                    fxT += (mx - fxT) * mk; fyT += (my - fyT) * mk; fzT += (mz - fzT) * mk;
                }
                if (alaK > 0.01f) {
                    float ak = alaK * alaK * (3f - 2f * alaK);
                    fxT += (alaR[0] - fxT) * ak; fyT += (alaR[1] - fyT) * ak; fzT += (alaR[2] - fzT) * ak;
                }
                arm(SHOULDER_X, SHOULDER_Y, TORSO_Z, fxT, fyT, fzT, 0.55f, -0.8f, -0.1f, true);
            }
            
            {
                float tx = -HAND_X, ty = HAND_Y + breathe + bob * 1.5f, tz = HAND_Z;
                if (arcoCharge > 0.001f) { tx = -0.08f; ty = -0.20f; tz = 0.45f - 0.40f * arcoCharge; }
                float dy = ty - SHOULDER_Y, dz = tz - TORSO_Z;
                float ny = dy * ca + dz * sa, nz = dz * ca - dy * sa;
                float fxT = tx, fyT = SHOULDER_Y + ny, fzT = TORSO_Z + nz;
                if (bagS > 0f) {
                    fxT += (bagL[0] - fxT) * bagS; fyT += (bagL[1] - fyT) * bagS; fzT += (bagL[2] - fzT) * bagS;
                }
                if (nbS > 0f) {
                    fxT += (nbL[0] - fxT) * nbS; fyT += (nbL[1] - fyT) * nbS; fzT += (nbL[2] - fzT) * nbS;
                }
                if (logS > 0f) {
                    float[] hL = carryHandL();
                    if (hL != null) { fxT += (hL[0] - fxT) * logS; fyT += (hL[1] - fyT) * logS; fzT += (hL[2] - fzT) * logS; }
                }
                if (alaK > 0.01f) {
                    float ak = alaK * alaK * (3f - 2f * alaK);
                    fxT += (alaL[0] - fxT) * ak; fyT += (alaL[1] - fyT) * ak; fzT += (alaL[2] - fzT) * ak;
                }
                arm(-SHOULDER_X, SHOULDER_Y, TORSO_Z, fxT, fyT, fzT, -0.55f, -0.8f, -0.1f, false);
            }

            if (arcoCharge > 0.001f) dibujarArcoCargando();
            vertCount = n / VF;
        }

        
        private void pitchRot(float x, float y, float z, float[] out) {
            out[0] = x;
            out[1] = y * arcoCa + z * arcoSa;
            out[2] = z * arcoCa - y * arcoSa;
        }
        private final float[] pk1 = new float[3], pk2 = new float[3];

        

        private void dibujarArcoCargando() {
            float ch = arcoCharge;
            float radio = 0.42f;
            float cxA = -0.02f, cyA = -0.30f, czA = 0.62f - radio;
            float lx = -0.08f, ly = -0.30f, lz = 0.55f - 0.40f * ch;
            float[] MADERA = {0.42f, 0.28f, 0.14f, 1f};
            float[] MADERA_D = {0.28f, 0.18f, 0.09f, 1f};
            float[] CUERDA = {0.85f, 0.82f, 0.72f, 1f};
            float[] FLECHA_M = {0.42f, 0.28f, 0.14f, 1f};
            float[] PUNTA = {0.22f, 0.24f, 0.30f, 1f};
            final int NN = 8;
            float a0 = -1.45f, a1 = 1.45f;
            float antY = 0f, antZ = 0f; boolean p = false;
            for (int i = 0; i <= NN; i++) {
                float ang = a0 + (a1 - a0) * i / NN;
                float ca = (float) Math.cos(ang), sa = (float) Math.sin(ang);
                float yy = cyA + sa * radio;
                float zz = czA + ca * radio * 0.3f;
                pitchRot(cxA, yy, zz, pk1);
                if (p) {
                    pitchRot(cxA, antY, antZ, pk2);
                    limb(pk2[0], pk2[1], pk2[2], pk1[0], pk1[1], pk1[2], 0f, 0f, 1f,
                         0.014f, 0.014f, 0.014f, 0.014f, MADERA, MADERA_D, false);
                }
                antY = yy; antZ = zz; p = true;
            }
            
            float topY = cyA + (float) Math.sin(a0) * radio;
            float botY = cyA + (float) Math.sin(a1) * radio;
            pitchRot(cxA, topY, czA, pk1); pitchRot(lx, ly, lz, pk2);
            limb(pk1[0], pk1[1], pk1[2], pk2[0], pk2[1], pk2[2], 0f, 0f, 1f,
                 0.005f,0.005f,0.005f,0.005f, CUERDA, CUERDA, false);
            pitchRot(cxA, botY, czA, pk1);
            limb(pk2[0], pk2[1], pk2[2], pk1[0], pk1[1], pk1[2], 0f, 0f, 1f,
                 0.005f,0.005f,0.005f,0.005f, CUERDA, CUERDA, false);
            
            pitchRot(lx, ly + 0.02f, lz + 0.05f, pk1);
            pitchRot(lx + 0.02f, ly + 0.02f, lz + 0.85f, pk2);
            limb(pk1[0], pk1[1], pk1[2], pk2[0], pk2[1], pk2[2], 0f, 0f, 1f,
                 0.008f, 0.008f, 0.008f, 0.008f, FLECHA_M, FLECHA_M, false);
            
            pitchRot(lx, ly + 0.02f, lz + 0.02f, pk1);
            pitchRot(lx, ly + 0.02f, lz + 0.08f, pk2);
            limb(pk1[0], pk1[1], pk1[2], pk2[0], pk2[1], pk2[2], 0f, 0f, 1f,
                 0.016f, 0.003f, 0.012f, 0.003f, CUERDA, CUERDA, false);
            
            pitchRot(lx - 0.02f, ly + 0.02f, lz + 0.80f, pk1);
            pitchRot(lx + 0.00f, ly + 0.02f, lz + 0.90f, pk2);
            limb(pk1[0], pk1[1], pk1[2], pk2[0], pk2[1], pk2[2], 0f, 0f, 1f,
                 0.014f, 0.014f, 0.005f, 0.005f, PUNTA, PUNTA, false);
        }

        private float[] carryHandR() { return LOG_HAND_SHOULDER; }
        private float[] carryHandL() {
            if (torchSt > 0) return null;      
            return LOG_HAND_SHOULDER_L;        
        }

        
        private void leg(float hx, float th, float kf) {
            float tdY = -(float) Math.cos(th), tdZ = (float) Math.sin(th);
            float kx = hx, ky = HIP_Y + tdY * THIGH, kz = LEG_Z + tdZ * THIGH;
            limb(hx, HIP_Y, LEG_Z, kx, ky, kz, 0, 0, 1, 0.17f, 0.19f, 0.145f, 0.16f, PANTS, PANTS, false);
            float ph = th - kf;
            float sdY = -(float) Math.cos(ph), sdZ = (float) Math.sin(ph);
            float ax = hx, ay = ky + sdY * SHIN, az = kz + sdZ * SHIN;
            limb(kx, ky, kz, ax, ay, az, 0, 0, 1, 0.145f, 0.16f, 0.12f, 0.13f, PANTS, BOOT, false);
            
            float fy = (float) Math.sin(ph), fz2 = (float) Math.cos(ph);
            float oy = ay + sdY * 0.035f, oz = az + sdZ * 0.035f;
            limb(ax, oy - fy * 0.06f, oz - fz2 * 0.06f, ax, oy + fy * 0.23f, oz + fz2 * 0.23f,
                 0, sdY, sdZ, 0.125f, 0.10f, 0.115f, 0.075f, BOOT, BOOT, false);
        }

        
        private void arm(float sx, float sy, float sz, float tx, float ty, float tz,
                         float px, float py, float pz, boolean right) {
            float dx = tx - sx, dy = ty - sy, dz = tz - sz;
            float d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            
            float up = UPPER, fo = FORE;
            if (stretch) { float sc = Math.max(1f, d / (UPPER + FORE) * 1.06f); up = UPPER * sc; fo = FORE * sc; }
            float maxD = up + fo - 0.01f;
            if (d > maxD) { dx *= maxD / d; dy *= maxD / d; dz *= maxD / d; d = maxD; }
            if (d < 0.12f) d = 0.12f;
            float ux = dx / Math.max(d, 1e-5f), uy = dy / Math.max(d, 1e-5f), uz = dz / Math.max(d, 1e-5f);
            float a = (up * up - fo * fo + d * d) / (2f * d);
            float h = (float) Math.sqrt(Math.max(up * up - a * a, 0f));
            float pd = px * ux + py * uy + pz * uz;
            float qx = px - ux * pd, qy = py - uy * pd, qz = pz - uz * pd;
            float ql = (float) Math.sqrt(qx * qx + qy * qy + qz * qz);
            if (ql < 1e-5f) { qx = 0; qy = -1; qz = 0; ql = 1; }
            qx /= ql; qy /= ql; qz /= ql;
            float ex = sx + ux * a + qx * h, ey = sy + uy * a + qy * h, ez = sz + uz * a + qz * h;
            float wx = sx + ux * d, wy = sy + uy * d, wz = sz + uz * d;

            
            limb(sx, sy, sz, ex, ey, ez, qx, qy, qz, 0.115f, 0.115f, 0.10f, 0.10f, SHIRT, SHIRT, false);
            limb(ex, ey, ez, wx, wy, wz, qx, qy, qz, 0.10f, 0.10f, 0.082f, 0.082f, SHIRT, SHIRT_DK, false);

            
            float fx2 = wx - ex, fy2 = wy - ey, fz2 = wz - ez;
            float fl = (float) Math.sqrt(fx2 * fx2 + fy2 * fy2 + fz2 * fz2);
            fx2 /= fl; fy2 /= fl; fz2 /= fl;
            float hxx = wx + fx2 * 0.095f, hyy = wy + fy2 * 0.095f, hzz = wz + fz2 * 0.095f;
            limb(wx, wy, wz, hxx, hyy, hzz, qx, qy, qz, 0.088f, 0.062f, 0.082f, 0.05f, SKIN, SKIN, false);

            if (right) {
                toCam(wx + fx2 * 0.05f, wy + fy2 * 0.05f, wz + fz2 * 0.05f, rightHandPos);
                toCam(fx2, fy2, fz2, rightHandDir);
                if (bagK >= 0.3f) { if (heldR >= 0) held(heldR, hxx, hyy, hzz); }
                else if (alaK < 0.3f && nbK < 0.3f && logK < 0.3f && mapK < 0.3f && toolId < 0 && heldItem >= 0) {
                    held(heldItem, hxx, hyy, hzz);
                }
                else if (alaK < 0.3f && nbK < 0.3f && logK < 0.3f && mapK < 0.3f && toolId >= 0) {
                    
                    
                    
                    float tdx = fx2, tdy = fy2, tdz = fz2;
                    if (swinging) {
                        float sp = swingPhase;
                        if (toolId == Inventory.KNIFE) {
                            float rx_, ry_, rz_;
                            if (sp < 0.25f) {
                                float k = sp / 0.25f; k = k * k * (3f - 2f * k);
                                rx_ = 0.30f * k; ry_ = -0.30f; rz_ = -0.80f + 0.30f * k;
                            } else if (sp < 0.55f) {
                                float k = (sp - 0.25f) / 0.30f; k = k * k * (3f - 2f * k);
                                rx_ = 0.30f - 0.30f * k; ry_ = -0.30f - 0.10f * k; rz_ = -0.50f + 1.50f * k;
                            } else {
                                float k = (sp - 0.55f) / 0.45f; k = k * k * (3f - 2f * k);
                                rx_ = 0f + (fx2 - 0f) * k;
                                ry_ = -0.40f + (fy2 + 0.40f) * k;
                                rz_ = 1.00f + (fz2 - 1.00f) * k;
                            }
                            float tl = (float) Math.sqrt(rx_ * rx_ + ry_ * ry_ + rz_ * rz_);
                            if (tl > 1e-5f) { tdx = rx_ / tl; tdy = ry_ / tl; tdz = rz_ / tl; }
                        } else if (toolId == Inventory.AXE || toolId == Inventory.HAMMER) {
                            
                            
                            
                            if (sp < 0.35f) {
                                float k = sp / 0.35f; k = k * k * (3f - 2f * k);
                                tdx = 0f;
                                tdy = 0.15f * k;
                                tdz = -0.30f * k;
                            } else if (sp < 0.65f) {
                                float k = (sp - 0.35f) / 0.30f; k = k * k * (3f - 2f * k);
                                tdx = 0f;
                                tdy = 0.15f - 1.70f * k;      
                                tdz = -0.30f + 0.90f * k;     
                            } else {
                                float k = (sp - 0.65f) / 0.35f; k = k * k * (3f - 2f * k);
                                tdx = fx2 * k;
                                tdy = -1.55f + (fy2 + 1.55f) * k;
                                tdz = 0.60f + (fz2 - 0.60f) * k;
                            }
                        }
                    }
                    tool(hxx, hyy, hzz, tdx, tdy, tdz);
                }
            } else if (bagK >= 0.3f) {
                if (heldL >= 0) held(heldL, hxx, hyy, hzz);
            } else if (nbK < 0.3f && torchSt > 0 && arcoCharge < 0.001f) {
                torch(wx + fx2 * 0.045f, wy + fy2 * 0.045f, wz + fz2 * 0.045f);
            }
        }

        
        
        private void plate(float px, float py, float pz, float dx, float dy, float dz, float len,
                           float nx, float ny, float nz, float ux, float uy, float uz, float h) {
            limb(px + nx * 0.005f, py + ny * 0.005f, pz + nz * 0.005f,
                 px + nx * 0.005f + dx * len, py + ny * 0.005f + dy * len, pz + nz * 0.005f + dz * len,
                 ux, uy, uz, 0.008f, h * 0.96f, 0.008f, h * 0.96f, PAPER, PAPER, false);
            limb(px - nx * 0.010f, py - ny * 0.010f, pz - nz * 0.010f,
                 px - nx * 0.010f + dx * len, py - ny * 0.010f + dy * len, pz - nz * 0.010f + dz * len,
                 ux, uy, uz, 0.012f, h, 0.012f, h, COVER, COVER, false);
        }

        
        private void book(float k) {
            float e = k * k * (3f - 2f * k);
            final float W = 0.23f, H = 0.30f;
            float sx = -0.115f * (1f - e), sy = -0.47f + 0.10f * (1f - e), sz = 0.60f;   
            float ux = 0f, uy = 0.80f, uz = 0.60f;                                       
            float nx = 0f, ny = 0.60f, nz = -0.80f;                                      
            limb(sx - ux * H * 0.5f, sy - uy * H * 0.5f, sz - uz * H * 0.5f,
                 sx + ux * H * 0.5f, sy + uy * H * 0.5f, sz + uz * H * 0.5f,
                 1f, 0f, 0f, 0.03f, 0.03f, 0.03f, 0.03f, COVER, COVER, false);
            
            plate(sx, sy, sz, 1f, 0f, 0f, W, nx, ny, nz, ux, uy, uz, H);
            
            float al = e * 3.1416f, ca = (float) Math.cos(al), sa = (float) Math.sin(al);
            float lift = 0.024f * (1f - e);
            float dx = ca, dy = sa * ny, dz = sa * nz;                 
            float pnx = sa - ca * nx, pny = -ca * ny, pnz = -ca * nz;   
            plate(sx + nx * lift, sy + ny * lift, sz + nz * lift, dx, dy, dz, W, pnx, pny, pnz, ux, uy, uz, H);
            
            // lomo mas oscuro, cinta marcadora y esquineros de laton
            limb(sx - 0.012f, sy - uy * H * 0.5f - 0.0f, sz - 0.012f * nz - uz * H * 0.5f,
                 sx - 0.012f, sy + uy * H * 0.5f, sz - 0.012f * nz + uz * H * 0.5f,
                 1f, 0f, 0f, 0.018f, 0.032f, 0.018f, 0.032f, COVER_DK, COVER_DK, false);
            limb(sx + 0.02f - ux * 0f, sy - uy * H * 0.5f, sz - uz * H * 0.5f,
                 sx + 0.02f, sy - uy * (H * 0.5f + 0.075f), sz - uz * (H * 0.5f + 0.075f),
                 1f, 0f, 0f, 0.008f, 0.004f, 0.008f, 0.004f, RIBBON, RIBBON, false);
            limb(sx + W * 0.97f, sy - uy * H * 0.47f, sz - uz * H * 0.47f,
                 sx + W * 1.0f, sy - uy * H * 0.5f, sz - uz * H * 0.5f,
                 0f, 0f, 1f, 0.012f, 0.014f, 0.012f, 0.014f, BRASS, BRASS, false);
            float hy = -(H * 0.55f);
            nbR[0] = sx + W * 0.80f;                   nbR[1] = sy + uy * hy - ny * 0.06f; nbR[2] = sz + uz * hy - nz * 0.06f;
            nbL[0] = sx - (0.05f + 0.18f * e);         nbL[1] = nbR[1];                    nbL[2] = nbR[2];
        }

        
        private void held(int id, float x, float y, float z) {
            switch (id) {
                case Inventory.STICK: StickItem.inHand(this, x, y, z); break;
                case Inventory.STONE: StoneItem.inHand(this, x, y, z); break;
                case Inventory.SLIME: SlimeItem.inHand(this, x, y, z); break;
                case Inventory.BERRY: BerryItem.inHand(this, x, y, z); break;
                case Inventory.FLINT: FlintItem.inHand(this, x, y, z); break;
                case Inventory.LEAF:  LeafItem.inHand(this, x, y, z); break;
                case Inventory.BIG_LEAF: BigLeafItem.inHand(this, x, y, z); break;
                case Inventory.TORCH: torch(x, y, z); break;
                case Inventory.LONG_STICK: LongStick.inHand(this, x, y, z); break;
                case Inventory.FIBERS: Fibers.inHand(this, x, y, z); break;
                case Inventory.CLOTH: Cloth.inHand(this, x, y, z); break;
                case Inventory.MARKER: Marker.inHand(this, x, y, z); break;
                case Inventory.LIZARD_MEAT: com.lexus.umbratum.models.items.LizardMeat.inHand(this, x, y, z); break;
                case Inventory.MEAT_SMALL: com.lexus.umbratum.models.items.Meat.smallInHand(this, x, y, z); break;
                case Inventory.MEAT_BIG:   com.lexus.umbratum.models.items.Meat.bigInHand(this, x, y, z); break;
                case Inventory.BROCHETA_CRUDA:   com.lexus.umbratum.models.items.BrochetaItem.inHand(this, x, y, z, 0f, 0f, 1f, 0); break;
                case Inventory.BROCHETA_COCIDA:  com.lexus.umbratum.models.items.BrochetaItem.inHand(this, x, y, z, 0f, 0f, 1f, 1); break;
                case Inventory.BROCHETA_QUEMADA: com.lexus.umbratum.models.items.BrochetaItem.inHand(this, x, y, z, 0f, 0f, 1f, 2); break;
                case Inventory.LAMINA_PIEDRA: com.lexus.umbratum.models.items.LaminaPiedra.inHand(this, x, y, z); break;
                case Inventory.ANCA_RANA: com.lexus.umbratum.models.items.AncaRana.inHand(this, x, y, z); break;
                case Inventory.CAPARAZON_TORTUGA: com.lexus.umbratum.models.items.CaparazonTortuga.inHand(this, x, y, z); break;
                case Inventory.TELA_IMPERMEABLE: com.lexus.umbratum.models.items.TelaImpermeable.inHand(this, x, y, z); break;
                case Inventory.CANTIMPLORA: com.lexus.umbratum.models.items.Cantimplora.inHand(this, x, y, z, false); break;
                case Inventory.MEAT_SMALL_COOKED: com.lexus.umbratum.models.items.Meat.smallInHand(this, x, y, z); break;
                case Inventory.MEAT_BIG_COOKED: com.lexus.umbratum.models.items.Meat.bigInHand(this, x, y, z); break;
                case Inventory.ANCA_RANA_COCIDA: com.lexus.umbratum.models.items.AncaRana.inHand(this, x, y, z); break;
                case Inventory.PALA: Pala.inHand(this, x, y, z, 0f, 0f, 1f); break;
                case Inventory.LANZA: Lanza.inHand(this, x, y, z, 0f, 0f, 1f); break;
                case Inventory.TABLETA_DEV: com.lexus.umbratum.models.items.TabletaDev.inHand(this, x, y, z); break;
                case Inventory.LATA:        Lata.inHand(this, x, y, z); break;
                case Inventory.BARRITA:     Barrita.inHand(this, x, y, z); break;
                case Inventory.METAL:       Metal.inHand(this, x, y, z); break;
                case Inventory.ELECTRONICA: Electronica.inHand(this, x, y, z); break;
                case Inventory.FLECHA:      Flecha.inHand(this, x, y, z); break;
                default: break;
            }
        }

        
        

        private void carriedLog(float k) {
            boolean plank = Logs.isPlank(carryKind);
            float hl = carryKind == Logs.KIND_FULL || carryKind == Logs.KIND_PLANK_FULL ? 0.50f
                     : carryKind == Logs.KIND_HALF || carryKind == Logs.KIND_PLANK_HALF ? 0.25f
                     : 0.13f;
            final float R = 0.13f;
            
            final float cx = 0.34f;
            final float cy = 0.02f + 0.04f * k;
            final float cz = -0.10f;
            toCam(cx, cy, cz, cen);
            if (plank) {
                
                float[] ang = {0f, 0.7853982f, 1.5707963f, 2.3561945f, 3.1415927f};
                for (int i = 0; i < 4; i++) {
                    float a0 = ang[i], a1 = ang[i + 1];
                    float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                    float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                    float x0 = cx + c0 * R, y0 = cy + s0 * R;
                    float x1 = cx + c1 * R, y1 = cy + s1 * R;
                    toCam(x0, y0, cz - hl, cp[0]); toCam(x1, y1, cz - hl, cp[1]);
                    toCam(x1, y1, cz + hl, cp[2]); toCam(x0, y0, cz + hl, cp[3]);
                    cc[0] = cc[1] = cc[2] = cc[3] = (i & 1) == 0 ? LOGC_DK : LOGC;
                    face(0, 1, 2, 3, false);
                }
                
                toCam(cx + R, cy, cz - hl, cp[0]); toCam(cx + R, cy, cz + hl, cp[1]);
                toCam(cx - R, cy, cz + hl, cp[2]); toCam(cx - R, cy, cz - hl, cp[3]);
                cc[0] = cc[1] = cc[2] = cc[3] = LOGC_END;
                face(0, 1, 2, 3, false);
                
                for (int e = -1; e <= 1; e += 2) {
                    float zEnd = cz + e * hl;
                    for (int i = 0; i < 4; i++) {
                        float a0 = ang[i], a1 = ang[i + 1];
                        toCam(cx, cy, zEnd, cp[0]);
                        toCam(cx + (float) Math.cos(a0) * R, cy + (float) Math.sin(a0) * R, zEnd, cp[1]);
                        toCam(cx + (float) Math.cos(a1) * R, cy + (float) Math.sin(a1) * R, zEnd, cp[2]);
                        cp[3][0] = cp[2][0]; cp[3][1] = cp[2][1]; cp[3][2] = cp[2][2];
                        cc[0] = cc[1] = cc[2] = cc[3] = LOGC_END;
                        face(0, 1, 2, 2, false);
                    }
                }
            } else {
                
                for (int i = 0; i < 8; i++) {
                    int j = (i + 1) & 7;
                    float a0 = 0.3927f + i * 0.7853982f, a1 = 0.3927f + j * 0.7853982f;
                    float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                    float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                    float x0 = cx + c0 * R, y0 = cy + s0 * R;
                    float x1 = cx + c1 * R, y1 = cy + s1 * R;
                    toCam(x0, y0, cz - hl, cp[0]); toCam(x1, y1, cz - hl, cp[1]);
                    toCam(x1, y1, cz + hl, cp[2]); toCam(x0, y0, cz + hl, cp[3]);
                    cc[0] = cc[1] = cc[2] = cc[3] = (i & 1) == 0 ? LOGC_DK : LOGC;
                    face(0, 1, 2, 3, false);
                }
                for (int e = -1; e <= 1; e += 2) {
                    float zEnd = cz + e * hl;
                    for (int i = 0; i < 8; i++) {
                        int j = (i + 1) & 7;
                        float a0 = 0.3927f + i * 0.7853982f, a1 = 0.3927f + j * 0.7853982f;
                        toCam(cx, cy, zEnd, cp[0]);
                        toCam(cx + (float) Math.cos(a0) * R, cy + (float) Math.sin(a0) * R, zEnd, cp[1]);
                        toCam(cx + (float) Math.cos(a1) * R, cy + (float) Math.sin(a1) * R, zEnd, cp[2]);
                        cp[3][0] = cp[2][0]; cp[3][1] = cp[2][1]; cp[3][2] = cp[2][2];
                        cc[0] = cc[1] = cc[2] = cc[3] = LOGC_END;
                        face(0, 1, 2, 2, false);
                    }
                }
            }
        }


        
        private void tool(float gx, float gy, float gz, float dx, float dy, float dz) {
            if (toolId == Inventory.MANIPULADOR) Manipulador.inHand(this, gx, gy, gz, dx, dy, dz);
            else if (toolId == Inventory.AXE) Axe.inHand(this, gx, gy, gz, dx, dy, dz);
            else if (toolId == Inventory.PICKAXE) Pickaxe.inHand(this, gx, gy, gz, dx, dy, dz);
            else if (toolId == Inventory.HAMMER) Hammer.inHand(this, gx, gy, gz, dx, dy, dz);
            else if (toolId == Inventory.PALA) Pala.inHand(this, gx, gy, gz, dx, dy, dz);
            else if (toolId == Inventory.LANZA) Lanza.inHand(this, gx, gy, gz, dx, dy, dz);
            else if (toolId == Inventory.ARCO) { if (arcoCharge <= 0.001f) Arco.inHand(this, gx, gy, gz, dx, dy, dz); }
            else Knife.inHand(this, gx, gy, gz, dx, dy, dz);
        }

        
        
        private final float[] torchTip = new float[3];
        private void torch(float gx, float gy, float gz) {
            TorchItem.inHand(this, gx, gy, gz, torchSt >= 2, lastTime, torchTip);
            if (torchSt >= 2) toCam(torchTip[0], torchTip[1], torchTip[2], torchPos);
        }

        
        private static void norm(float[] v) {
            float l = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
            if (l < 1e-9f) return;
            v[0] /= l; v[1] /= l; v[2] /= l;
        }
        private static void cross(float[] a, float[] b, float[] o) {
            o[0] = a[1] * b[2] - a[2] * b[1];
            o[1] = a[2] * b[0] - a[0] * b[2];
            o[2] = a[0] * b[1] - a[1] * b[0];
        }

        


        @Override
        public void limb(float ax, float ay, float az, float bx, float by, float bz,
                          float hx, float hy, float hz,
                          float w0, float d0, float w1, float d1,
                          float[] c0, float[] c1, boolean emissive) {
            toCam(ax, ay, az, pA); toCam(bx, by, bz, pB); toCam(hx, hy, hz, pH);
            u[0] = pB[0] - pA[0]; u[1] = pB[1] - pA[1]; u[2] = pB[2] - pA[2];
            norm(u);
            cross(u, pH, s);
            if (s[0] * s[0] + s[1] * s[1] + s[2] * s[2] < 1e-8f) { pH[0] += 0.3f; pH[2] += 0.7f; cross(u, pH, s); }
            norm(s);
            cross(s, u, t);
            for (int i = 0; i < 4; i++) {
                float sg = (i == 1 || i == 2) ? 1f : -1f;
                float tg = (i >= 2) ? 1f : -1f;
                for (int k = 0; k < 3; k++) {
                    cp[i][k] = pA[k] + s[k] * sg * w0 * 0.5f + t[k] * tg * d0 * 0.5f;
                    cp[i + 4][k] = pB[k] + s[k] * sg * w1 * 0.5f + t[k] * tg * d1 * 0.5f;
                }
                cc[i] = c0; cc[i + 4] = c1;
            }
            cen[0] = (pA[0] + pB[0]) * 0.5f; cen[1] = (pA[1] + pB[1]) * 0.5f; cen[2] = (pA[2] + pB[2]) * 0.5f;
            face(0, 1, 2, 3, emissive);
            face(4, 5, 6, 7, emissive);
            face(0, 1, 5, 4, emissive);
            face(1, 2, 6, 5, emissive);
            face(2, 3, 7, 6, emissive);
            face(3, 0, 4, 7, emissive);
        }

        private void face(int i0, int i1, int i2, int i3, boolean emissive) {
            float[] a = cp[i0], b = cp[i1], c = cp[i2], d = cp[i3];
            float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2];
            float vx = c[0] - a[0], vy = c[1] - a[1], vz = c[2] - a[2];
            float ux2 = d[0] - a[0], uy2 = d[1] - a[1], uz2 = d[2] - a[2];
            
            float nx = (uy * vz - uz * vy) + (vy * uz2 - vz * uy2);
            float ny = (uz * vx - ux * vz) + (vz * ux2 - vx * uz2);
            float nz = (ux * vy - uy * vx) + (vx * uy2 - vy * ux2);
            if (nx * nx + ny * ny + nz * nz < 1e-12f) return;       
            float qx = (a[0] + b[0] + c[0] + d[0]) * 0.25f - cen[0];
            float qy = (a[1] + b[1] + c[1] + d[1]) * 0.25f - cen[1];
            float qz = (a[2] + b[2] + c[2] + d[2]) * 0.25f - cen[2];
            if (nx * qx + ny * qy + nz * qz >= 0f) {
                tri(i0, i1, i2, emissive); tri(i0, i2, i3, emissive);
            } else {
                tri(i0, i2, i1, emissive); tri(i0, i3, i2, emissive);
            }
        }

        private void tri(int ia, int ib, int ic, boolean emissive) {
            if (n + 3 * VF > verts.length) return;
            float[] a = cp[ia], b = cp[ib], c = cp[ic];
            float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2];
            float vx = c[0] - a[0], vy = c[1] - a[1], vz = c[2] - a[2];
            float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
            float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (l < 1e-9f) return;                                   
            if (emissive) { nx = ny = nz = 0f; } else { nx /= l; ny /= l; nz /= l; }
            put(a, cc[ia], nx, ny, nz); put(b, cc[ib], nx, ny, nz); put(c, cc[ic], nx, ny, nz);
        }

        private void put(float[] p, float[] col, float nx, float ny, float nz) {
            verts[n++] = p[0]; verts[n++] = p[1]; verts[n++] = p[2];
            verts[n++] = col[0]; verts[n++] = col[1]; verts[n++] = col[2]; verts[n++] = col[3];
            verts[n++] = nx; verts[n++] = ny; verts[n++] = nz;
        }
    }
}
