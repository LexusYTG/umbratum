package com.lexus.umbratum.logica;

import com.lexus.umbratum.GameActivity;
import com.lexus.umbratum.IGModels.BagHands;
import com.lexus.umbratum.IGModels.BagModel;
import com.lexus.umbratum.IGModels.PlayerModel;
import com.lexus.umbratum.Settings;
import com.lexus.umbratum.entitys.WorldAI;
import com.lexus.umbratum.entitys.aggressive.Lobos;
import com.lexus.umbratum.entitys.aggressive.Nativos;
import com.lexus.umbratum.entitys.aggressive.Slimes;
import com.lexus.umbratum.entitys.passive.Critters;
import com.lexus.umbratum.entitys.passive.Deer;
import com.lexus.umbratum.entitys.passive.Frogs;
import com.lexus.umbratum.entitys.passive.Medusas;
import com.lexus.umbratum.entitys.passive.Tortugas;
import com.lexus.umbratum.logica.builds.Brochetas;
import com.lexus.umbratum.logica.builds.Campfires;
import com.lexus.umbratum.logica.builds.Cocinas;
import com.lexus.umbratum.logica.builds.Recolectores;
import com.lexus.umbratum.logica.builds.Estructuras;
import com.lexus.umbratum.logica.builds.Shelters;
import com.lexus.umbratum.logica.capsulas.Capsulas;
import com.lexus.umbratum.logica.capsulas.CapsulasSuministro;
import com.lexus.umbratum.logica.capsulas.EscombrosMetalicos;
import com.lexus.umbratum.logica.entorno.Mushrooms;
import com.lexus.umbratum.logica.entorno.Rain;
import com.lexus.umbratum.logica.intro.IntroCinematic;
import com.lexus.umbratum.logica.jugador.Inventory;
import com.lexus.umbratum.logica.jugador.Recetas;
import com.lexus.umbratum.logica.mundo.Ground;
import com.lexus.umbratum.logica.mundo.Logs;
import com.lexus.umbratum.logica.mundo.RefGround;
import com.lexus.umbratum.logica.mundo.SaveGame;
import com.lexus.umbratum.logica.mundo.SaveManager;
import com.lexus.umbratum.logica.mundo.Trees;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.models.MapModel;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.models.builds.misc.Cocina;
import com.lexus.umbratum.models.builds.vehicles.Aladelta;
import com.lexus.umbratum.models.builds.vehicles.Carts;
import com.lexus.umbratum.models.effects.Debris;
import com.lexus.umbratum.models.effects.Destellos;
import com.lexus.umbratum.models.effects.Water;
import com.lexus.umbratum.models.effects.Wind;
import com.lexus.umbratum.models.items.Brocheta;
import com.lexus.umbratum.models.player.PlayerBody;
import com.lexus.umbratum.models.sky.Clouds;
import com.lexus.umbratum.models.weapons.FlechaProjectil;
import com.lexus.umbratum.models.weapons.Lanzas;
import com.lexus.umbratum.renderizado.GameLogicsShaders;
import com.lexus.umbratum.renderizado.GameRenderer;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Align;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.RunnableFuture;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public class GameLogics extends ApplicationAdapter {


    // (Ground, PlatformGround, RefGround, Inventory, Logs, Trees, Rain y SaveGame viven ahora en sus propios archivos)


    static final int MAX_RADIUS = 6;
    public static final int MAX_CHUNKS = (2*MAX_RADIUS+1)*(2*MAX_RADIUS+1);   // 169
    static int RADIUS = 3;   // cambiable por Settings (2..MAX_RADIUS)
    static final int LOAD_SIDE = 7;
    static final int LOAD_TOTAL = LOAD_SIDE * LOAD_SIDE;
    static final float STEP_TOL = 0.6f;
    public static final float REACH = 3.2f;            // alcance del golpe, en bloques
    static final float BAG_PITCH = -1.2f;       // hacia dónde mira la cámara con la mochila abierta
    static final float NB_PITCH = -0.45f;       // hacia dónde mira la cámara con la libreta abierta
    static final float PLACE_MAX = 6f;          // alcance del fantasma de la fogata
    public static final float FIRE_RADIUS = 14f;       // alcance de la luz de una fogata
    // Crecimiento natural: tiempos, etapas y mapa de calor en World (RESPAWN_MIN/MAX, SMALL_DAYS, SAPLING_DAYS, MATURE_DAYS).
    static final int WORLD_SEED = 1337;           // semilla de un mundo nuevo (la partida guardada trae la suya)
    static final float AUTOSAVE_EVERY = 60f;      // segundos de juego entre autoguardados
    static final boolean SLEEP_ONLY_AT_NIGHT = true;   // false = se puede dormir a cualquier hora
    static final float SLEEP_WAKE_TOD = 0.27f;    // hora a la que amaneces al dormir (0.25 = salida del sol)
    static final String SAVE_FILE = "umbratum_save.dat";
    // ---- selector de partidas: seteado por GameActivity antes de initialize() ----
    public static int pendingSaveSlot = 1;
    public static boolean pendingNewGame = false;
    // Modulo con el panel de desarrollo, UI tactil, interacciones y estadisticas (GameLogicsDev.java)
    public final GameLogicsDev dev = new GameLogicsDev(this);

    // slot activo (para guardar). Siempre guardamos en slot 1 con rotacion.
    int saveSlot = 1;

    // ---- Mundo-planeta ----
    // El mundo es plano y da la vuelta (toroide); la curvatura es solo visual, en el vertex
    // shader. CURVE_DEG_PER_CHUNK = cuántos grados se "inclina" el suelo por cada chunk de
    // distancia (1.0 = suave pero visible; 1.4 = coincide con un planeta de circunferencia
    // 4096; 0 = plano). La caída a distancia d es d² / (2R) con R = CSX / radianes.
    static final float CURVE_DEG_PER_CHUNK = 1.0f;
    public static final float CURVE_K = (float)(Math.toRadians(CURVE_DEG_PER_CHUNK) / (2.0 * World.CSX));
    public static final float WORLD_SIZE = World.WORLD_XZ;

    // ---- Día/noche, sol, niebla y antorcha ----
    static final float DAY_SECONDS = 1200f;       // duración de un día completo
    static final float START_TOD = 0.32f;         // 0 = medianoche, 0.25 = amanecer, 0.5 = mediodía, 0.75 = atardecer
    public static final float TORCH_RADIUS = 10f;        // alcance de la luz de la antorcha, en bloques
    // Niebla lineal. De día tipo Minecraft viejo (termina justo antes del borde de los chunks
    // cargados: RADIUS*CSX); de noche y al atardecer se cierra a ~17 bloques.
    static final float FOG_DAY_START = RADIUS * World.CSX * 0.25f;
    static final float FOG_DAY_END = RADIUS * World.CSX - 4f;
    static final float FOG_NIGHT_START = 2f, FOG_NIGHT_END = 17f;

    public float tod = START_TOD, gameTime = 0f;
    public float dayAmt = 1f;                 // 0 noche .. 1 día pleno (apaga la antorcha de día)
    public final Vector3 sunDir = new Vector3(), sunCol = new Vector3(), skyAmb = new Vector3(),
                  groundAmb = new Vector3(), fogCol = new Vector3();
    public float fogStart = FOG_DAY_START, fogEnd = FOG_DAY_END;

    static float smooth(float e0, float e1, float x) {
        float t = MathUtils.clamp((x - e0) / (e1 - e0), 0f, 1f);
        return t * t * (3f - 2f * t);
    }
    static void mix3(Vector3 o, float ar, float ag, float ab, float br, float bg, float bb, float t) {
        o.set(ar + (br - ar) * t, ag + (bg - ag) * t, ab + (bb - ab) * t);
    }

    /** Recalcula sol, ambiente y niebla a partir de la hora del día (tod). */
    void updateLighting() {
        float a = MathUtils.PI2 * (tod - 0.25f);
        sunDir.set(MathUtils.cos(a), MathUtils.sin(a), 0.35f).nor();
        float h = sunDir.y;                              // altura del sol: -1 .. 1
        float day  = smooth(-0.12f, 0.30f, h);           // 0 noche .. 1 día pleno
        dayAmt = day;
        float dusk = MathUtils.clamp(1f - Math.abs(h) / 0.30f, 0f, 1f);   // pico en el horizonte
        float fogDay = smooth(-0.05f, 0.45f, h);         // la niebla tarda más en abrirse que la luz

        // luz directa: se prende al asomar el sol; naranja cerca del horizonte
        mix3(sunCol, 1.00f, 0.55f, 0.30f, 0.66f, 0.62f, 0.55f, smooth(0.05f, 0.45f, h));
        sunCol.scl(smooth(-0.05f, 0.20f, h));
        // ambiente hemisférico (cielo arriba, suelo abajo)
        mix3(skyAmb,    0.035f, 0.040f, 0.075f, 0.50f, 0.55f, 0.66f, day);
        mix3(groundAmb, 0.020f, 0.020f, 0.030f, 0.28f, 0.27f, 0.26f, day);
        // niebla = color del cielo en el horizonte
        mix3(fogCol, 0.015f, 0.017f, 0.030f, 0.62f, 0.74f, 0.90f, day);
        float d = dusk * 0.55f;
        fogCol.set(fogCol.x + (0.78f - fogCol.x) * d, fogCol.y + (0.42f - fogCol.y) * d, fogCol.z + (0.28f - fogCol.z) * d);

        fogStart = FOG_NIGHT_START + (FOG_DAY_START - FOG_NIGHT_START) * fogDay;
        fogEnd   = FOG_NIGHT_END   + (FOG_DAY_END   - FOG_NIGHT_END)   * fogDay;

        // lluvia: cierra la niebla, la oscurece y baja la luz global. Se siente opresivo.
        float wet = rainIntensity;
        if (wet > 0.01f) {
            float close = 1f - wet * 0.75f;
            fogStart *= close;
            fogEnd   *= close;
            if (fogEnd < fogStart + 4f) fogEnd = fogStart + 4f;
            fogCol.scl(1f - wet * 0.55f);
            sunCol.scl(1f - wet * 0.85f);
            skyAmb.scl(1f - wet * 0.60f);
            groundAmb.scl(1f - wet * 0.45f);
        }
    }

    static int wrapC(int c) { return c & (World.CHUNKS - 1); }
    // diferencia con signo a - b en chunks, tomando el camino corto alrededor del mundo
    static int deltaC(int a, int b) {
        return ((a - b + World.CHUNKS / 2) & (World.CHUNKS - 1)) - World.CHUNKS / 2;
    }

    enum State { LOADING, PLAYING }
    State state = State.LOADING;
    boolean paused = false;

    public volatile World world;
    public ShaderProgram shader;
    public ShapeRenderer shapes;
    public Matrix4 uiMatrix = new Matrix4();
    public Mesh[] meshes = new Mesh[MAX_CHUNKS];
    public int[] meshCx = new int[MAX_CHUNKS];
    public int[] meshCz = new int[MAX_CHUNKS];
    public boolean[] meshLoaded = new boolean[MAX_CHUNKS];

    public PerspectiveCamera cam;
    public final PlayerModel body = new PlayerModel();
    final GameRenderer renderer = new GameRenderer();
    public Mesh bodyMesh;
    public float walkPhase = 0f, moveAmt = 0f;
    public Vector3 playerPos = new Vector3(World.SPAWN_X, 100f, World.SPAWN_Z);
    public float yaw = 0, pitch = 0, vy = 0;
    // --- fisicas del jugador: CAPSULA vertical de radio 0.30 y alto 1.8 (ojos a 1.7 sobre los pies) ---
    // La semiesfera de abajo rueda sobre el terreno (rampas suaves, sin "pegarse"); el cilindro choca con paredes.
    // Salto: PHY_JUMP_H bloques de apice (planetoide chico = poca gravedad). La gravedad sale de ahi:
    // g = v^2 / (2 h). Caminar 4.317 b/s, correr 5.612 b/s, auto-escalon de 0.6.
    static final float PHY_R = 0.30f;             // radio de la capsula
    static final float PHY_HW = PHY_R;            // (alias viejo, lo usa el chequeo de techos)
    static final float PHY_H = 1.8f;              // alto total de la capsula
    static final float PHY_EYE = 1.7f;            // altura de los ojos sobre los pies
    static final float PHY_JUMP_H = 2.1f;         // apice del salto en bloques  <-- tocar ACA para cambiar el salto
    static final float PHY_JUMP = 9.0f;           // blocks/s (velocidad inicial del salto)
    static final float PHY_GRAV = PHY_JUMP * PHY_JUMP / (2f * PHY_JUMP_H);   // = 19.29 b/s^2 -> apice exacto PHY_JUMP_H
    static final float CAP_SUB = 0.10f;           // largo maximo de cada subpaso horizontal
    static final float CAP_AIR_TOL = 0.16f;       // en el aire solo se tolera lo que sube una pendiente (1.5 * CAP_SUB)
    static final float LOG_RING = PHY_R - 0.12f;  // los troncos ya traen 12 cm de margen (WALK_PAD)
    // puntos de muestreo del disco de la capsula: centro + 4 internos + 8 en el borde, con la "caida" de la semiesfera
    static final int CAP_N = 13;
    static final float[] CAP_DX = new float[CAP_N], CAP_DZ = new float[CAP_N], CAP_DROP = new float[CAP_N];
    static {
        int n = 1;                                               // [0] = centro (caida 0)
        for (int k = 0; k < 4; k++) {
            double a = Math.toRadians(45 + 90 * k);
            float d = PHY_R * 0.55f;
            CAP_DX[n] = (float) Math.sin(a) * d; CAP_DZ[n] = (float) Math.cos(a) * d;
            CAP_DROP[n] = PHY_R - (float) Math.sqrt(PHY_R * PHY_R - d * d);
            n++;
        }
        for (int k = 0; k < 8; k++) {
            double a = Math.toRadians(45 * k);
            CAP_DX[n] = (float) Math.sin(a) * PHY_R; CAP_DZ[n] = (float) Math.cos(a) * PHY_R;
            CAP_DROP[n] = PHY_R;                                 // en el borde la esfera esta a la altura de su centro
            n++;
        }
    }
    static final float PHY_TERMINAL = 78f;        // velocidad terminal de caida (3.92 b/tick)
    static final float PHY_WALK = 4.317f, PHY_SPRINT = 5.612f;
    static final float ALPHA_BASE = 0.15f;   // incidencia propia del ala delta
    public float hvx = 0f, hvz = 0f;                     // velocidad horizontal (inercia)
    public boolean pOnGround = false;
    float jumpCd = 0f;                            // pausa entre saltos al mantener el boton (10 ticks)
    public float air = 1f;                 // 0 = ahogandose, 1 = pulmones llenos
    public boolean underwater = false;     // cabeza bajo el agua (para el overlay y el HUD)

    // ---- Mochila, ítems, slimes ----
    final Random rng = new Random();
    public final Inventory inv = new Inventory();
    public final BagModel bag = new BagModel();
    public final Slimes slimes = new Slimes();
    public Mesh bagMesh, slimeMesh;
    public boolean bagOpen = false;
    float bagT = 0f;                  // 0 = cerrada .. 1 = abierta (anima la cámara hacia el suelo)
    final float[] tmpSlot = new float[3];
    final BagHands hands = new BagHands();   // manos de la mochila: agarrar, levantar, craftear
    // ---- Libreta y fogatas
    public static final int NB_NONE = 0, NB_PAGE = 1, NB_PLACE = 2;
    public int nbMode = NB_NONE;
    float nbT = 0f;                   // 0 = guardada .. 1 = abierta (anima cámara y manos)
    public final Campfires fires = new Campfires();
    Mesh fireMesh;
    public final Cocinas cocinas = new Cocinas();
    public Mesh cocinaMesh;
    Campfires.Fire cocinaBase = null;
    public final Capsulas capsulas = new Capsulas();
    public Mesh capsulasMesh;
    public final CapsulasSuministro capsulasSum = new CapsulasSuministro();
    public Mesh capsulasSumMesh;
    public final com.lexus.umbratum.models.effects.Destellos destellos =
        new com.lexus.umbratum.models.effects.Destellos();
    Mesh destellosMesh;
    float nextCapsuleT = 75f;
    Sound sBoom;
    Sound sReentry;
    long reentryLoopId = -1;
    Sound sAlarm, sCabinHum, sHullCreak, sImpact, sDoorKnock, sDoorClang, sBookOpen, sBookClose, sPageFlip, sUiClick, sCraftOk;
    long alarmLoopId = -1, humLoopId = -1;
    int introSnd = 0;                 // bits de eventos de sonido de la intro ya disparados
    static final float DOOR_CLANG_DELAY = 0.12f;   // seg. de retraso del golpe de la puerta respecto al evento visual (subir/bajar para ajustar)
    public final EscombrosMetalicos escombrosMet = new EscombrosMetalicos();
    public final Medusas medusas = new Medusas();
    /** Slime adherido a la cabeza del jugador. null = ninguno. */
    Slimes.Slime slimeAdherido = null;
    public final MeshBuf slimeHeadBuf = new MeshBuf(4000);
    public Mesh slimeHeadMesh;
    public final com.lexus.umbratum.models.weapons.FlechaProjectil flechas = new com.lexus.umbratum.models.weapons.FlechaProjectil();
    public Mesh flechaProjMesh;
    public boolean frFlechasProj;
    int arcoTouchId = -1;
    boolean arcoTensando = false;
    float arcoCharge = 0f;
    long arcoPressT0 = 0L;
    boolean arcoEsperando = false;   // true entre touchDown y el long press (200 ms sin mover)
    // Manipulador de materia: bloque flotando en el rayo.
    int manipBloque = -1;
    int manipOrigenX, manipOrigenY, manipOrigenZ;
    float manipAnimT = 0f;
    int manipFase = 0;   // 0 = nada, 1 = pickup, 2 = idle con bloque, 3 = place
    public final MeshBuf manipBuf = new MeshBuf(2000);
    Mesh manipMesh;
    public Mesh escombrosMetMesh;
    public final Frogs frogs = new Frogs();
    public Mesh frogMesh;
    public final Tortugas tortugas = new Tortugas();
    public Mesh tortugaMesh;
    public final Recolectores recolectores = new Recolectores();
    public final Estructuras estructuras = new Estructuras();
    public Estructuras.Est aimEstructura; public float aimEstructuraT = 1e9f;
    public Mesh estMesh;
    public boolean frEstructuras;
    public int placeRecipe = 0;          // receta del libro que se esta colocando (6..11 = estructuras nuevas)
    public Mesh recMesh;
    Tortugas.T aimTortuga;
    public Recolectores.Rec aimRecolector; public float aimRecolectorT = 1e9f;
    CapsulasSuministro.C aimCapsula; float aimCapsulaT = 1e9f;
    public IntroCinematic intro = null;
    public Mesh introMesh;
    Mesh introHeatMesh;
    float rainAccumT = 0f;       // segundos de lluvia fuerte sostenida (para ranas)
    float rainDryT = 0f;         // segundos desde que paro la lluvia fuerte
    float frogSpawnT = 5f;
    Sound sCroak, sDrink, sEat, sFillWater, sTurtleHit, sTurtleDeath;
    boolean introPendiente = false;
    public final Brochetas brochetas = new Brochetas();
    Mesh brochetaMesh;
    public final Shelters shelters = new Shelters();
    public Mesh shelterMesh;
    public final Mushrooms mushrooms = new Mushrooms();   // hongos que crecen con la lluvia
    public Mesh mushMesh;
    // ---- Mapa en la mano
    public final MeshBuf mapBuf = new MeshBuf(MapModel.MAX_VERTS);
    final MapModel mapModel = new MapModel(mapBuf);
    public Mesh mapMesh;
    boolean mapOpen = false;
    float mapT = 0f;
    int mapBtnId = -1;
    public float mapBtnCx, mapBtnCy, mapBtnR;
    int mapAimIdx = -1;
    final ArrayList<float[]> mapMarks = new ArrayList<float[]>();   // {x, z, type}
    // ---- Plato de crafteo
    final float[] plateLocal = new float[3];                        // posicion local del plato (relativa al ojo)
    int craftBtnId = -1;
    float craftBtnCx, craftBtnCy, craftBtnR;                        // boton de craftear (ruedita, abajo del plato)
    boolean plateMatchesRecipe = false;                             // true si lo que hay en el plato completa una receta
    // ---- Troncos y tala
    public final Logs logs = new Logs();
    public final Trees trees = new Trees();
    public final Lanzas lanzas = new Lanzas();
    final Water water = new Water();
    public final Wind wind = new Wind();
    public final Debris debris = new Debris();
    public final Critters critters = new Critters();
    public final Deer deer = new Deer();
    public final Lobos lobos = new Lobos();
    public final Nativos nativos = new Nativos();
    public final Aladelta aladelta = new Aladelta();
    public Mesh alaMesh;
    Aladelta.Glider aimAla; float aimAlaT = 1e9f;
    public Aladelta.Glider carriedAla = null;
    public boolean alaFlying = false;
    float lookYaw = 0f, lookPitch = 0f;   // look libre SOLO en vuelo; se va a 0 al aterrizar

    // Manos agarradas a la barra del arnes cuando tenes el ala (volando o colgando)
    float alaGrabT = 0f;                                          // 0..1 suavizado
    // targets en frame del ojo (barra del arnes, derivados de bbX/Y/Z + LIFT_Y/ZOFF)
    static final float[] ALA_BAR_R = {  0.62f, -0.36f, 0.62f };
    static final float[] ALA_BAR_L = { -0.62f, -0.36f, 0.62f };
    float alaFlightT = 0f;   // tiempo desde el despegue, para el ramp de suavizado
    float alaSpeed = 0f;     // velocidad escalar actual del ala (respecto al aire)
    boolean alaStalled = false;    // en perdida: el ala no vuela, cae
    float alaStallVx = 0f, alaStallVy = 0f, alaStallVz = 0f;   // velocidad lineal durante el stall
    float alaVx = 0f, alaVy = 0f, alaVz = 0f;
    float alaPitch = 0f;
    float alaRoll = 0f;
    float alaRollSm = 0f;
    public int alaUpId = -1, alaDownId = -1, alaReleaseId = -1;
    public float alaUpCx, alaUpCy, alaUpR;
    public float alaDownCx, alaDownCy, alaDownR;
    public float alaRelCx, alaRelCy, alaRelR;
    WorldAI worldAI = null;
    byte[] pendingWorldAISnapshot = null;   // blob del mundo 2D leido del save, se aplica al crear worldAI
    boolean cavesDugInWorld = false;        // ya corrio el minero en este mundo (para el save)
    final HashMap<Integer, Deer.D> activeDeer = new HashMap<>();
    final HashMap<Integer, Lobos.L> activeLobos = new HashMap<>();
    final HashMap<Integer, Nativos.N> activeNativos = new HashMap<>();
    final NativoSync nativoSync = new NativoSync(this);
    final HashMap<Integer, Slimes.Slime> activeSlimes = new HashMap<>();
    final HashMap<Integer, Tortugas.T> activeTortugas = new HashMap<>();
    // Buffers reutilizables para materializar entidades sin allocation por llamada.
    final float[] deerVisData = new float[2048 * WorldAI.VIS_STRIDE];
    final Lobos.Env lobosEnv = new Lobos.Env();
    final Nativos.Env nativosEnv = new Nativos.Env();
    Lobos.L aimLobo; float aimLoboT = 1e9f;
    Nativos.N aimNativo; float aimNativoT = 1e9f;
    Deer.D aimDeer; float aimDeerT = 1e9f;
    final int[] deerVisIds = new int[2048];
    float worldAISyncT = 0f;
    public final Carts carts = new Carts();
    public Mesh logMesh, fallMesh, lanzaMesh, waterMesh, cartMesh, debrisMesh, windMesh, crittersMesh, deerMesh, loboMesh, nativoMesh;
    Mesh medusaMesh;
    // Agua: la simulacion y la malla se arman en el worker. Aca solo vive el ultimo buffer listo.
    public volatile float[] waterReady = null;
    final java.util.concurrent.atomic.AtomicReference<float[]> waterPending =
        new java.util.concurrent.atomic.AtomicReference<>();
    float waterTickAcc = 0f;
    static final float INF = 1e9f;
    public Logs.Log aimLog; float aimLogT = INF;
    public World.TreeHit aimTree;
    World.BlockHit aimBlock;
    World.BlockHit miningHit = null;           // bloque apuntado con progreso activo
    float miningT = 0f;                        // segundos de trabajo acumulados
    float timeSinceLastTap = 0f;               // para saber cuando empezar a decaer
    static final float STONE_HARDNESS = 35f;   // segundos totales de tapping
    static final float DIRT_HARDNESS  = 10f;   // la tierra se excava mucho mas rapido
    static final float PROGRESS_PER_TAP = 0.7f;// cada toque suma esto
    static final float RECOVER_DELAY = 5f;     // segundos sin tocar antes de recuperar
    static final float RECOVER_RATE = 2.5f;    // progreso por segundo que se pierde
    public Mesh blockMesh;
    public final MeshBuf blockOverlayBuf = new MeshBuf(2048);
    final HashMap<Long, Integer> propHits = new HashMap<Long, Integer>();   // golpes acumulados: árboles y rocas grandes
    int carryingKind = -1;            // tipo de pieza que llevas (Logs.KIND_*), o -1 = manos libres
    boolean uprightGhost = false;     // fantasma de tronco: acostado o parado
    float carryT = 0f;                // 0 = manos libres .. 1 = tronco en brazos
    float toolCx, toolCy, toolR;      // botón para cambiar de herramienta
    int toolBtnId = -1;
    public Shelters.Shelter aimShelter; float aimShelterT = 1e9f;
    public Carts.Cart aimCart; public float aimCartT = 1e9f;
    Critters.Bug aimCritter; float aimCritterT = 1e9f;
    Frogs.Frog aimFrog;
    public Carts.Cart grabbedCart = null;   // el jugador lo lleva como carrito de compras
    // Botones contextuales del carro (aparecen cuando apuntas a uno armado).
    public float cartGrabCx, cartGrabCy, cartGrabR;
    public float cartTakeCx, cartTakeCy, cartTakeR;
    int cartGrabBtnId = -1, cartTakeBtnId = -1;
    public float cookBtnCx, cookBtnCy, cookBtnR;
    public int cookBtnId = -1;
    public float asarBtnCx, asarBtnCy, asarBtnR;
    public int asarBtnId = -1;
    final Vector3 cookScr = new Vector3();
    static final int PAGES = com.lexus.umbratum.logica.jugador.Recetas.N;   // recetas del libro (ver Recetas)
    final Texture[] uiPageTex = new Texture[com.lexus.umbratum.logica.jugador.Recetas.N];
    final Texture[] uiCatTex = new Texture[5];
    Texture uiIconLongStick, uiIconFibers, uiIconFlint, uiIconTorch;
    final Texture[] uiItem = new Texture[Inventory.N];   // un icono por cada item del inventario (ui/it_XX.png)
    final Texture[] uiBuild = new Texture[Recetas.N];    // un icono por cada construccion (ui/bi_XX.png)
    Texture uiPix, uiDot;                                 // pixel blanco y circulo: barras y puntitos
    final int[] catLast = { 0, 1, 5, 8, 2 };      // ultima receta vista en cada categoria
    float nbFlip = 0f;                            // 1 -> 0 al pasar de pagina (efecto de hoja que se da vuelta)
    float tabCx0, tabDx, tabCy, tabR, lpX, lpW, rpX, rpW, artY, artS;
    int nbPage = 0;
    public int placeKind = 0;                // lo que se esta colocando (= hoja desde la que se coloco)
    float pgPrevCx, pgNextCx, pgCy, pgR;                       // flechas de pagina
    int sleepPhase = 0;               // 0 = despierto, 1 = se oscurece, 2 = amanece
    float sleepT = 0f;
    int worldSeed = WORLD_SEED;

    // ---- hambre, sed y vida ----
    public static final float MAX_KCAL = 2000f;
    public static final float MAX_AGUA = 2000f;
    public static final float MAX_VIDA = 5000f;
    public float kcal = MAX_KCAL;
    public float agua = MAX_AGUA;
    public float vida = MAX_VIDA;
    /** 0..1: cuanto se ve el flash rojo de daño en pantalla. */
    float dmgFlash = 0f;
    /** Segundos restantes de lentitud por impacto/calda fuerte. */
    float danioSlowT = 0f;
    /** Velocidad vertical antes de tocar el piso, para el daño por caida. */
    float vyAntesDeAterrizar = 0f;
    /** Velocidad del ala antes de chocar, para el daño por impacto. */
    float alaVelAntesDeChocar = 0f;
    public int cantimploraMl = 0;

    float autosaveT = 0f;

    final Object saveLock = new Object();
    /** Thumbnail cacheado en el primer frame de PLAYING. Al salir, se usa esto y no se toca la GPU. */
    byte[] thumbCache = null;
    boolean thumbPendiente = true;
    public Campfires.Fire aimFire; public float aimFireT = 1e9f;
    int bagSel = -1;                          // item seleccionado en la mochila
    float bagPreY = Float.NaN;                // Y del jugador antes de abrir la mochila
    final Vector3 bagLabelScr = new Vector3();
    int lastBagSelId = -1; long lastBagSelT = 0;
    int lastHotSlot = -1; long lastHotT = 0;
    Brochetas.Brocheta aimBrocheta; float aimBrochetaT = 1e9f;
    Cocinas.Cocina aimCocina; float aimCocinaT = 1e9f;
    public boolean ghostOk; float ghostX, ghostY, ghostZ, ghostRot;
    float ghostYaw;                    // rumbo final del fantasma de tronco (ghostRot ya alineado con troncos vecinos)
    final float[] snapTmp = new float[3];
    float logSndT = 0f;                // antirrepeticion del sonido de choque de troncos
    static final float LOG_STEP_EXTRA = 0.30f;   // un tronco se sube de un paso solo si su cara superior <= STEP_TOL - esto
    int rotLId = -1, rotRId = -1, upId = -1, nbBtnId = -1;
    float upCx, upCy, upR;             // boton parado/acostado del fantasma de tronco
    String msg = ""; float msgT = 0f;
    BitmapFont font; public SpriteBatch batch;
    // Texturas UI (assets/ui/).
    Texture uiBookBg, uiPageFogata, uiPageRefugio, uiPageCarro, uiPageAladelta, uiPageCocina;
    Texture hudReqStick, hudReqStone, hudReqLeaf;
    public Texture iconCart, iconFire, iconShelter, iconFull, iconEmpty;
    Texture uiBtnClose, uiBtnArrowL, uiBtnArrowR, uiBtnPlace;
    Texture uiIconStick, uiIconStone, uiIconLeaf, uiIconBigLeaf, uiIconLamina;
    Texture uiPageRecolector;
    Texture uiIconCaparazon, uiIconTela, uiIconCantimplora;
    // Hotbar + botones redondos
    public Texture uiHbSlot, uiHbSlotSel;
    public Texture uiToolKnife, uiToolAxe, uiToolPickaxe, uiToolHammer, uiToolPala, uiToolLanza, uiToolHands;
    public Texture uiToolArco, uiToolManipulador;
    public Texture uiBtnPause, uiBtnBag, uiBtnBook, uiBtnMap, uiBtnDpad, uiBtnJump, uiBtnSprint;
    public Texture iconPlay, iconDoorOut, iconSettings, iconCheck, iconCross;
    Texture hudReqKnife, hudReqAxe, hudReqPickaxe, hudReqHammer, hudReqPala, hudReqLanza, hudReqHands;
    Sound sStepGrass, sStepWood, sStepStone;
    Sound sChopTree, sCutLog, sMineStone, sBreakStone, sBreakBush, sBreakRock;
    Sound sSlimeHit, sSlimeJump;
    Sound sPlaceWood, sPlaceBar;
    Sound sHitDirt, sHitStone, sHitBush, sHitHand, sThrowSpear;
    Sound sSpearImpact, sWindLoop;
    Sound sFireLoop, sRainLoop, sTreeFall;
    Sound sHowl, sBite;
    long rainLoopId = -1, fireLoopId = -1, windLoopId = -1;
    // Ambiente del viento (se recalcula cada 0.5s)
    float windCeilAmt  = 0f;   // 0 = cielo abierto, 1 = bajo techo
    float windTreeAmt  = 0f;   // 0 = sin arboles, 1 = muchos
    float windVegAmt   = 0f;   // 0 = limpio, 1 = mucha vegetacion baja
    float windEnvTimer = 0f;
    float windVolSm    = 0f;   // volumen suavizado
    float ambientLizT = 2f;
    float deerSpawnT = 5f;
    float windPitchSm  = 1f;   // pitch suavizado
    float stepAccum = 0f;
    volatile World loadingWorld = null;   // el World mientras se precalienta (world sigue null hasta terminar)
    float loadShown = 0f;   // 0..1, progreso falsa de la barra de carga
    public float fTorchK=0, fTpx=0, fTpy=0, fTpz=0;
    // Luces de fogata: hasta 4 en simultaneo (antes habia una sola y solo la mas cercana iluminaba).
    public static final int MAX_FIRE_LIGHTS = 3;
    public final float[] fireLightPos = new float[MAX_FIRE_LIGHTS * 3];   // x,y,z relativos al ojo, por fogata
    public final float[] fireLightK   = new float[MAX_FIRE_LIGHTS];       // intensidad 0..1 por fogata

    // ---- Audio espacial ----
    static class PendingSound {
        Sound s;
        float volume, pitch, pan, delay;
    }
    final ArrayList<PendingSound> pendingSounds = new ArrayList<>();
    float enclosureCache = 0f;
    float enclosureTimer = 0f;
    static final float AUDIO_MAX_DIST = 45f;
    // ---- Clima ----
    // Variables globales 0..1 que evolucionan con random walk. Solo llueve si las 3 altas.
    public boolean raining = false;
    float temperature = 0.50f;
    float humidity    = 0.50f;
    float airMoisture = 0.50f;
    public float rainIntensity = 0f;         // 0 despejado .. 1 torrencial
    int lastRainBucket = 0;
    float weatherStep = 0f;
    public final Rain rain = new Rain(1337);
    public final Clouds clouds = new Clouds();
    public Mesh cloudMesh;
    public float nbCx, nbCy, nbBtnR;                                  // botón de la libreta
    float pnX, pnY, pnW, pnH, closeCx, closeCy, closeR;        // hoja
    float plX, plY, plW, plH;                                  // botón "Colocar"
    float okCx, okCy, okR, cnCx, cnCy, cnR, rlCx, rlCy, rrCx, rrCy, rotR, rotCx, rotCy, dialR;   // colocación
    public float bagPulse = 0f;              // destello del botón al juntar algo
    float swing = 0f;                 // golpe de la mano derecha (1 -> 0)
    public float aimFlash = 0f;
    double playTime = 0;              // reloj que no da la vuelta (regeneración de arbustos)
    float regrowTimer = 0f;

    // ---- Modo developer ----
    public boolean devMode = false;
    int devTapCount = 0;
    long devTapLast = 0;

    // ---- DIAG DEL HILO RENDER (temporal) ----
    // El render solo copia 4 floats a volatile. El hilo `saver` escribe el archivo.
    boolean diagMode = false;
    boolean diagFirstWrite = false;
    int diagTapCount = 0;
    long diagTapLast = 0;
    volatile float diagSim, diagPrep, diagDraw, diagUi;
    volatile int diagFps;
    float diagAccum = 0f;
    volatile boolean diagWriting = false;

    public boolean devFlying = false;
    long devLastJumpTap = 0;
    static final int DEV_TAPS_NEEDED = 8;
    static final long DEV_TAP_WINDOW_MS = 2000;
    static final int[] DEV_INF_RES = {
        Inventory.STICK, Inventory.STONE, Inventory.SLIME, Inventory.BERRY,
        Inventory.FLINT, Inventory.TORCH, Inventory.LEAF, Inventory.BIG_LEAF,
        Inventory.LONG_STICK, Inventory.FIBERS, Inventory.CLOTH, Inventory.MARKER,
        Inventory.LIZARD_MEAT, Inventory.MEAT_SMALL, Inventory.MEAT_BIG, Inventory.LAMINA_PIEDRA,
        Inventory.ANCA_RANA, Inventory.CAPARAZON_TORTUGA, Inventory.TELA_IMPERMEABLE, Inventory.CANTIMPLORA,
        Inventory.MEAT_SMALL_COOKED, Inventory.MEAT_BIG_COOKED, Inventory.ANCA_RANA_COCIDA
    };
    static final int DEV_INF_QTY = 10;
    static final int DEV_MAP_SIZE = 240;
    final float[] devDeerBuf = new float[4096];
    final float[] devMedusaBuf = new float[8192];   // triples (x, z, esGigante)
    int devMedusaCount = 0;
    int devMedusaTick = 0;
    final float[] devLoboBuf = new float[4096];    // pares (x, z)
    int devLoboCount = 0;
    final float[] devSlimeBuf = new float[8192];   // triples (x, z, esGigante)
    int devSlimeCount = 0;
    final float[] devTortugaBuf = new float[4096]; // pares (x, z)
    int devTortugaCount = 0;
    final float[] devCapsulaBuf = new float[1024]; // pares (x, z)
    int devCapsulaCount = 0;
    final float[] devCaveBuf = new float[256];
    int devCaveCount = -1;   // -1 = no poblado todavia
    int devDeerCount = 0;
    float devMapX, devMapY, devMapSize;   // posicion y tamano del minimapa (para el tap-to-tp)
    // Boton + lista de cuevas del modo dev
    boolean devCaveListOpen = false;
    float devCaveBtnX, devCaveBtnY, devCaveBtnW, devCaveBtnH;
    float devCaveListX, devCaveListY, devCaveListW, devCaveListH;
    static final float DEV_CAVE_ROW_H = 38f;
    static final int DEV_CAVE_COLS = 2;
    static final int DEV_CAVE_ROWS = 15;   // 2x15 = 30 items visibles
    // Lista de spawn de entidades (dev)
    boolean devSpawnListOpen = false;
    boolean devTabletOpen = false;
    int devTab = 0;   // 0=entidades 1=cuevas 2=tiempo 3=builds 4=IA 5=eventos 6=debug 7=actions 8=mapa
    public float tabletBtnCx, tabletBtnCy, tabletBtnR = 46f;
    public int tabletBtnId = -1;
    float devSidebarX, devSidebarY, devSidebarW, devSidebarH, devSidebarRowH;
    float[] devSidebarBtnY = new float[9];
    float devPanelX, devPanelY, devPanelW, devPanelH;
    float devEventBtnX, devEventBtnY, devEventBtnW, devEventBtnH;
    float devEvtBoomX, devEvtBoomY, devEvtBoomW, devEvtBoomH;
    float devEvtCapX, devEvtCapY, devEvtCapW, devEvtCapH;
    float devEvtFireX, devEvtFireY, devEvtFireW, devEvtFireH;
    float devEvtRainX, devEvtRainY, devEvtRainW, devEvtRainH;
    final StringBuilder devDebugSb = new StringBuilder(512);
    float devGiveTabletX, devGiveTabletY, devGiveTabletW, devGiveTabletH;
    float devTestCapX, devTestCapY, devTestCapW, devTestCapH;
    float devTestBoomX, devTestBoomY, devTestBoomW, devTestBoomH;
    // --- scroll del panel ---
    final float[] devScroll = new float[9];
    final float[] devScrollMax = new float[9];
    int devScrollPtr = -1;
    float devScrollStartY = 0f;
    float devScrollStartOff = 0f;
    boolean devScrollMoved = false;
    int devSpawnHover = -1;
    boolean devAiPaused = false;
    float devPauseBtnX, devPauseBtnY, devPauseBtnW, devPauseBtnH;
    float devSpawnBtnX, devSpawnBtnY, devSpawnBtnW, devSpawnBtnH;
    float devSpawnListX, devSpawnListY, devSpawnListW, devSpawnListH;
    static final int DEV_SPAWN_ROWS = 12;
    static final int DEV_SPAWN_COLS = 3;
    static final String[] DEV_SPAWN_NAMES = {
        "Slime",        "Ciervo",
        "Ciervo M",     "Ciervo bebe",
        "Cucaracha",    "Catarina",
        "Ciempies",     "Luciernaga",
        "Mariposa",     "Lagartija",
        "Lobo M",       "Loba F",
        "Cachorro",     "Fogata",
        "Refugio",      "Carro",
        "Ala delta",    "Tronco",
        "Tablón",       "Mitad tablón",
        "Cuarto tablón","Mitad tronco",
        "Cuarto tronco","Rana",
        "Cocina",       "Capsula",
        "Tortuga",      "Recolector",
        "Ciervo cadaver","Lobo cadaver",
        "Tortuga cadaver",
        "Medusa",       "Slime gigante", "nativo M", "nativo F", "nativo cria", "nativo muerto", "tribu nativa"
    };
    /** Indices de DEV_SPAWN_NAMES que son ENTIDADES (no builds). */
    static final int[] DEV_ENT_IDS = { 0,1,2,3,4,5,6,7,8,9,10,11,12,23,26,28,29,30,31,32,33,34,35,36,37 };
    /** Indices de DEV_SPAWN_NAMES que son BUILDS (construcciones y props). */
    static final int[] DEV_BUILD_IDS = { 13,14,15,16,17,18,19,20,21,22,24,25,27 };
    // Boton Build test
    float devBuildBtnX, devBuildBtnY, devBuildBtnW, devBuildBtnH;
    boolean hideUi = false;
    float devHideBtnX, devHideBtnY, devHideBtnW, devHideBtnH;
    // Panel de tiempo
    boolean devTiempoOpen = false;
    int devTiempoDrag = -1;                        // puntero activo sobre la barra, o -1
    float devTiempoBtnX, devTiempoBtnY, devTiempoBtnW, devTiempoBtnH;
    public boolean devNightVision = false;
    float devNightBtnX, devNightBtnY, devNightBtnW, devNightBtnH;
    public float eatBtnCx, eatBtnCy, eatBtnR;
    public int eatBtnId = -1;
    public float drinkBtnCx, drinkBtnCy, drinkBtnR;
    public int drinkBtnId = -1;
    final Vector3 hudScr = new Vector3();
    float devTiempoPanelX, devTiempoPanelY, devTiempoPanelW, devTiempoPanelH;
    float devTiempoBarX, devTiempoBarY, devTiempoBarW, devTiempoBarH;
    float[] devTiempoPresetX = new float[4];
    float devTiempoPresetY, devTiempoPresetW, devTiempoPresetH;
    // ---- panel Tiempo: sub-controles (lluvia y viento) ----
    float devLluviaW, devLluviaH, devLluviaY;
    final float[] devLluviaX = new float[3];
    int devLluviaMode = 0;   // 0 = natural, 1 = seco, 2 = lluvia
    float devVientoW, devVientoH, devVientoY;
    final float[] devVientoX = new float[4];
    float devVientoBarX, devVientoBarY, devVientoBarW, devVientoBarH;
    boolean devVientoOn = false;
    int devVientoDir = 0;    // 0 = N, 1 = S, 2 = E, 3 = O
    float devVientoIntensity = 0.40f;
    int devVientoDrag = -1;

    // Overlay de territorio: 0 = off, 1 = ciervos, 2 = lobos, 3 = tribus
    int devTerritoryMode = 0;
    final float[] devNativoBuf = new float[512 * 2];   // nativos (mapa dev)
    int devNativoCount = 0;
    float devTerrBtnX, devTerrBtnY, devTerrBtnW, devTerrBtnH;
    final float[] devHerdBuf = new float[1024 * 3];   // 1024 manadas * 3 floats
    int devDeerTick = 0;
    // ---- stats para el tab Debug info (cacheadas a 1 Hz) ----
    float devStatsT = 0f;
    long devCpuLastTicks = -1L;
    long devCpuLastNanos = 0L;
    float devCpuPct = 0f;
    // instrumentacion por-frame: ms de cada bloque (suavizado exponencial, alpha 0.05)
    float msSim = 0f, msPrep = 0f, msDraw = 0f, msUi = 0f;
    long devRamHeapMb = 0;
    long devRamHeapMaxMb = 0;
    long devRamPssMb = 0;
    long devVramMb = 0;
    long devVramVerts = 0;
    // vertices del ultimo frame dibujado (los llena GameRenderer): para el panel de depuracion
    public int frVertsChunksDrawn = 0, frVertsDynDrawn = 0, frVertsDynScene = 0;
    // ---- CPU por hilo (corre en el saver; publica string, el main solo lo muestra) ----
    final DevThreadMon devThreadMon = new DevThreadMon();
    volatile String devThreadsPub = "";
    float devThreadsNextT = 0f;

    /** Lee /proc/self/task/\u003c tid \u003e/stat y devuelve el top de hilos por CPU. Estado interno:
     *  guarda el snapshot anterior para calcular delta. Llamado UNICAMENTE desde el saver
     *  (single thread), asi que no necesita sincronizacion. */
    static final class DevThreadMon {
        final java.util.HashMap<Integer, long[]> last = new java.util.HashMap<>();
        final java.util.HashMap<Integer, String> names = new java.util.HashMap<>();
        long lastNanos = 0L;
        String run() {
            java.io.File taskDir = new java.io.File("/proc/self/task");
            String[] tids = taskDir.list();
            if (tids == null) return "hilos: sin /proc";
            long nowNanos = System.nanoTime();
            long dNanos = lastNanos == 0L ? 0L : nowNanos - lastNanos;
            lastNanos = nowNanos;
            java.util.ArrayList<float[]> rows = new java.util.ArrayList<>(tids.length);
            for (String tidS : tids) {
                try {
                    int tid = Integer.parseInt(tidS);
                    String nm = names.get(tid);
                    if (nm == null) {
                        try (java.io.FileInputStream in = new java.io.FileInputStream("/proc/self/task/" + tid + "/comm")) {
                            byte[] b = new byte[32];
                            int k = in.read(b);
                            if (k > 0) nm = new String(b, 0, k).trim();
                        }
                        if (nm == null || nm.isEmpty()) nm = "?";
                        names.put(tid, nm);
                    }
                    byte[] buf;
                    try (java.io.FileInputStream in = new java.io.FileInputStream("/proc/self/task/" + tid + "/stat")) {
                        buf = in.readAllBytes();
                    }
                    if (buf.length == 0) continue;
                    String line = new String(buf);
                    int close = line.lastIndexOf(')');
                    if (close <= 0) continue;
                    String[] rest = line.substring(close + 2).trim().split("\\s+");
                    if (rest.length < 13) continue;
                    long utime = Long.parseLong(rest[11]);
                    long stime = Long.parseLong(rest[12]);
                    long curT = utime + stime;
                    long[] prev = last.get(tid);
                    long dT = prev == null ? 0L : curT - prev[0];
                    last.put(tid, new long[]{curT});
                    if (dT < 0) dT = 0;
                    float pct = dNanos > 0 ? (dT * 10_000_000f) / (float) dNanos : 0f;
                    rows.add(new float[]{ tid, pct });
                } catch (Throwable ignored) {}
            }
            rows.sort((a, b) -> Float.compare(b[1], a[1]));
            int top = Math.min(8, rows.size());
            int cores = Runtime.getRuntime().availableProcessors();
            StringBuilder sb = new StringBuilder(320);
            sb.append("--- hilos ---");
            for (int i = 0; i < top; i++) {
                float[] e = rows.get(i);
                int tid = (int) e[0];
                float pct = e[1];             // 1.0 = un core al 100%
                String nm = names.get(tid);
                sb.append('\n').append(nm).append("  ").append(Math.round(pct * 100f)).append("%");
                sb.append("  (").append(Math.round(pct / cores * 100f)).append("% tot)");
            }
            return sb.toString();
        }
    }
    static final int DEV_DEER_CACHE_FRAMES = 10;
    static final int DEV_DEER_DRAW_CAP = 800;
    public int flyUpId = -1, flyDownId = -1;
    public float flyUpCx, flyUpCy, flyUpR;
    public float flyDownCx, flyDownCy, flyDownR;

    /** Los brotes nuevos no nacen encima de fogatas, refugios ni troncos del jugador. */
    final World.SpotFilter plantFilter = new World.SpotFilter() {
        @Override public boolean ok(float x, float z) {
            for (Campfires.Fire f : fires.list) if (nearXZ(x, z, f.x, f.z, 4f)) return false;
            for (Shelters.Shelter sh : shelters.list) if (nearXZ(x, z, sh.x, sh.z, 6f)) return false;
            for (Logs.Log l : logs.list) if (nearXZ(x, z, l.x, l.z, 3f)) return false;
            return true;
        }
    };
    static boolean nearXZ(float ax, float az, float bx, float bz, float r) {
        float dx = World.wrapD(ax - bx), dz = World.wrapD(az - bz);
        return dx * dx + dz * dz < r * r;
    }
    public World.PropHit aimProp;
    public Slimes.Slime aimSlime;
    float aimSlimeT = 1e9f;
    long hitKey = -1; float hitCount = 0f, hitTimer = 0f;
    int bagBtnId = -1;
    public float bagCx, bagCy, bagR;
    float tapX0, tapY0; long tapT0; boolean tapMoved;
    /** Terreno + props + troncos. at(x,z) = el mas alto; at(x,z,pies) = el que hay a la altura de esos pies. */
    final Ground groundTop = new Ground() {
        @Override public float at(float x, float z) { return topSurfaceAt(x, z); }
        @Override public float at(float x, float z, float feetY) { return topSurfaceAt(x, z, feetY); }
        @Override public boolean solidAt(float x, float y, float z) { return blockSolidAt(x, y, z); }
    };
    /** Solo terreno voxel. */
    final Ground groundTerr = new Ground() {
        @Override public float at(float x, float z) { return terrainSurfaceAt(x, z); }
        @Override public float at(float x, float z, float feetY) { return terrainSurfaceAt(x, z, feetY); }
        @Override public boolean solidAt(float x, float y, float z) { return blockSolidAt(x, y, z); }
    };
    /** Suelo de la mochila: relativo a los pies del jugador (se abre donde estas parado, no en la superficie de arriba). */
    final RefGround bagGround = new RefGround();
    float ghostFloor = 0f;            // suelo (voxel) bajo el punto apuntado por el fantasma
    float ghostCap = Float.POSITIVE_INFINITY;   // tope de apoyo sobre otras piezas (ver Logs.capTop)

    ExecutorService worker;

    /** Tarea con prioridad: 0 = urgente (el jugador rompio algo y quiere verlo YA), 1 = normal (streaming, clima). */
    static final class PrioRunnable implements Runnable {
        final int prio; final Runnable r;
        PrioRunnable(int prio, Runnable r) { this.prio = prio; this.r = r; }
        @Override public void run() { r.run(); }
    }
    static final class PrioTask<T> extends FutureTask<T> implements Comparable<PrioTask<?>> {
        final int prio; final long seq;
        PrioTask(Runnable r, T v, int prio, long seq) { super(r, v); this.prio = prio; this.seq = seq; }
        PrioTask(Callable<T> c, long seq) { super(c); this.prio = 1; this.seq = seq; }
        @Override public int compareTo(PrioTask<?> o) { return prio != o.prio ? Integer.compare(prio, o.prio) : Long.compare(seq, o.seq); }
    }
    /** Un solo hilo (World.buildChunk usa un MeshBuilder compartido, no es reentrante), pero la cola es de
     *  prioridad: reconstruir el chunk del bloque roto se salta toda la cola de chunks por cargar. */
    static ExecutorService newPrioWorker() {
        final AtomicLong counter = new AtomicLong();
        return new ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS, new PriorityBlockingQueue<Runnable>()) {
            @Override protected <T> RunnableFuture<T> newTaskFor(Runnable r, T v) {
                int p = (r instanceof PrioRunnable) ? ((PrioRunnable) r).prio : 1;
                return new PrioTask<T>(r, v, p, counter.getAndIncrement());
            }
            @Override protected <T> RunnableFuture<T> newTaskFor(Callable<T> c) {
                return new PrioTask<T>(c, counter.getAndIncrement());
            }
        };
    }
    final ExecutorService saver = Executors.newSingleThreadExecutor();   // codifica y escribe partidas, sin bloquear GL ni el worker de chunks
    volatile boolean exiting = false;
    // streaming de chunks / apuntado: throttles
    int streamPcx = Integer.MIN_VALUE, streamPcz = Integer.MIN_VALUE;
    float streamT = 0f; boolean streamMore = false;
    int aimTick = 0; float lastVp = 0f;
    // estado de dibujo preparado por prepareMeshes() para el renderer
    public boolean frIntro, frCapsulas, frCapsulasSum, frDestellos, frEscombrosMet, frMedusas, frManip, frSlimeHead, frFrogs, frTortugas, frRecolectores, frSlimes, frShelters, frFires, frCocinas, frBrochetas, frMush, frLogs, frTrees, frLanzas, frWater, frCarts, frDebris, frWind, frCritters, frDeer, frLobos, frNativos, frAla, frBag, frClouds, frCloudsDirty, frOverlay, frMap;
    public float frCloudVis, frOverlayAlpha;
    final Set<Long> pending = new HashSet<>();
    final ConcurrentLinkedQueue<float[]> readyData = new ConcurrentLinkedQueue<>();
    final ConcurrentLinkedQueue<long[]> readyMeta = new ConcurrentLinkedQueue<>();
    final long[] loadingKeys = new long[LOAD_TOTAL];

    int dpadId = -1;
    int dragId = -1;
    int jumpId = -1, sprintId = -1, pauseId = -1;
    float dragLx, dragLy;
    float fwd = 0, side = 0;
    public boolean sprint = false;

    public float dpadCx, dpadCy, dpadR;
    public float jumpCx, jumpCy, jumpR;
    public float sprintCx, sprintCy, sprintR;
    public float pauseX, pauseY, pauseW, pauseH;
    public float hbX, hbY, hbSlotSize, hbGap, hbW;
    static final int[] HB_TOOLS = {
        Inventory.KNIFE, Inventory.AXE, Inventory.PICKAXE,
        Inventory.HAMMER, Inventory.PALA, Inventory.LANZA,
        Inventory.MANIPULADOR, Inventory.ARCO
    };
    float resumeX, resumeY, resumeW, resumeH;
    float exitX, exitY, exitW, exitH;

    static long k(int cx, int cz) { return ((long)cx << 32) | (cz & 0xffffffffL); }
    boolean isPending(int cx, int cz) { synchronized(pending) { return pending.contains(k(cx,cz)); } }
    void addPending(int cx, int cz) { synchronized(pending) { pending.add(k(cx,cz)); } }
    void rmPending(int cx, int cz) { synchronized(pending) { pending.remove(k(cx,cz)); } }

    /** Indice chunk -> slot de los chunks cargados (solo se toca desde el hilo GL). O(1) en vez de recorrer MAX_CHUNKS. */
    final java.util.HashMap<Long, Integer> slotOf = new java.util.HashMap<Long, Integer>();
    boolean hasLoaded(int cx, int cz) { return slotOf.containsKey(k(cx, cz)); }
    int loadingLoaded() {
        int n = 0;
        for (long key : loadingKeys) {
            int cx = (int)(key >> 32), cz = (int)key;
            if (hasLoaded(cx, cz)) n++;
        }
        return n;
    }

    void submitChunk(final int cx, final int cz) {
        addPending(cx, cz);
        worker.submit(() -> {
            while (world == null) { try { Thread.sleep(5); } catch (InterruptedException e) { return; } }
            float[] d = world.buildChunk(cx, cz);
            readyData.add(d);
            readyMeta.add(new long[]{cx, cz});
        });
    }

    @Override
    public void create() {
        Settings.load();
        saveSlot = pendingSaveSlot;
        RADIUS = Math.max(2, Math.min(MAX_RADIUS, Settings.renderDistance));
        worker = newPrioWorker();
        migrarSaveViejo();
        final SaveGame.Data sd = readSave();       // null = mundo nuevo
        if (sd != null) { worldSeed = sd.seed; applySave(sd); }
        // la intro solo corre cuando NO habia save. pendingNewGame se resetea
        final boolean esMundoNuevo = (sd == null);
        introPendiente = esMundoNuevo;
        pendingNewGame = false;
        final int seed = worldSeed;
        final java.io.File tileFile = Gdx.files.local("tiles_" + seed + ".bin").file();
        worker.submit(() -> {
            World w = new World(seed);
            loadingWorld = w;
            // pantalla de carga: todos los tiles de altura en RAM antes de jugar (archivo si ya existe)
            w.prewarmTiles(tileFile, Math.max(1, Runtime.getRuntime().availableProcessors() - 1));
            w.dayLen = DAY_SECONDS;
            w.setNow(sd != null ? (float) sd.playTime : 0f);                 // el reloj de crecimiento, antes de construir chunks
            if (sd != null) w.restoreBroken(sd.brokenKeys, sd.brokenVals);   // antes de que se construya ningun chunk
            if (sd != null) { w.restorePlanted(sd.plantedKeys, sd.plantedVals); w.restorePending(sd.pending); w.restoreHeat(sd.heat); }
            if (sd != null) w.restoreOverrides(sd.overrideKeys, sd.overrideVals);
            // Minero de cuevas: UNA VEZ por mundo. Si el save viejo no trae cavesDug, corre ahora.
            if (sd == null || !sd.cavesDug) {
                int dug = w.digCaves();
                android.util.Log.i("umbratum", "cuevas excavadas: " + dug + " bloques");
            }
            cavesDugInWorld = true;
            world = w;
        });

        // u_origin = (origen del chunk envuelto - posición de la cámara): los vértices llegan
        // relativos a la cámara (precisión intacta lejos del 0,0). Después el suelo "cae"
        // con el cuadrado de la distancia horizontal => horizonte curvo.
        // La iluminación (sol + ambiente + antorcha) y la niebla van por fragmento.
        String vs = GameLogicsShaders.VS;
        String fs = GameLogicsShaders.FS;
        shader = new ShaderProgram(vs, fs);
        if (!shader.isCompiled()) Gdx.app.error("shader", shader.getLog());

        shapes = new ShapeRenderer();
        bodyMesh = new Mesh(false, PlayerModel.MAX_VERTS, 0,
            new VertexAttribute(VertexAttributes.Usage.Position, 3, "a_position"),
            new VertexAttribute(VertexAttributes.Usage.ColorUnpacked, 4, "a_color"),
            new VertexAttribute(VertexAttributes.Usage.Normal, 3, "a_normal"));

        bagMesh = newDynMesh(BagModel.MAX_VERTS);
        slimeMesh = newDynMesh(Slimes.MAX_VERTS);
        fireMesh = newDynMesh(Campfires.MAX_VERTS);
        cocinaMesh = newDynMesh(Cocinas.MAX_VERTS);
        introMesh = newDynMesh(6000);
        introHeatMesh = newDynMesh(12000);
        capsulasMesh = newDynMesh(Capsulas.MAX_VERTS);
        capsulasSumMesh = newDynMesh(CapsulasSuministro.MAX_VERTS);
        destellosMesh = newDynMesh(com.lexus.umbratum.models.effects.Destellos.MAX_VERTS);
        escombrosMetMesh = newDynMesh(EscombrosMetalicos.MAX_VERTS);
        medusaMesh = newDynMesh(Medusas.MAX_VERTS);
        manipMesh = newDynMesh(2000);
        flechaProjMesh = newDynMesh(com.lexus.umbratum.models.weapons.FlechaProjectil.MAX_VERTS);
        slimeHeadMesh = newDynMesh(4000);
        frogMesh = newDynMesh(Frogs.MAX_VERTS);
        tortugaMesh = newDynMesh(Tortugas.MAX_VERTS);
        recMesh = newDynMesh(Recolectores.MAX_VERTS);
        estMesh = newDynMesh(Estructuras.MAX_VERTS);
        brochetaMesh = newDynMesh(Brochetas.MAX_VERTS);
        shelterMesh = newDynMesh(Shelters.MAX_VERTS);
        mushMesh = newDynMesh(Mushrooms.MAX_VERTS);
        logMesh = newDynMesh(Logs.MAX_VERTS);
        fallMesh = newDynMesh(Trees.MAX_VERTS);
        lanzaMesh = newDynMesh(Lanzas.MAX_VERTS);
        waterMesh = newDynMesh(Water.MAX_VERTS);
        debrisMesh = newDynMesh(Debris.MAX_VERTS);
        windMesh = newDynMesh(Wind.MAX_VERTS);
        crittersMesh = newDynMesh(Critters.MAX_VERTS);
        deerMesh = newDynMesh(Deer.MAX_VERTS);
        loboMesh = newDynMesh(Lobos.MAX_VERTS);
        nativoMesh = newDynMesh(Nativos.MAX_VERTS);
        alaMesh = newDynMesh(Aladelta.MAX_VERTS);
        cartMesh = newDynMesh(Carts.MAX_VERTS);
        cloudMesh = newDynMesh(Clouds.MAX_VERTS);
        mapMesh = newDynMesh(MapModel.MAX_VERTS);
        blockMesh = newDynMesh(2048);
        batch = new SpriteBatch();
        try {
            sStepGrass  = Gdx.audio.newSound(Gdx.files.internal("sounds/step_grass.wav"));
            sStepWood   = Gdx.audio.newSound(Gdx.files.internal("sounds/step_wood.wav"));
            sStepStone  = Gdx.audio.newSound(Gdx.files.internal("sounds/step_stone.wav"));
            sChopTree   = Gdx.audio.newSound(Gdx.files.internal("sounds/chop_wood.wav"));
            sCutLog     = Gdx.audio.newSound(Gdx.files.internal("sounds/cut_log.wav"));
            sMineStone  = Gdx.audio.newSound(Gdx.files.internal("sounds/mine_stone.wav"));
            sBreakStone = Gdx.audio.newSound(Gdx.files.internal("sounds/break_stone.wav"));
            sBreakBush  = Gdx.audio.newSound(Gdx.files.internal("sounds/break_bush.wav"));
            sBreakRock  = Gdx.audio.newSound(Gdx.files.internal("sounds/break_rock.wav"));
            sSlimeHit   = Gdx.audio.newSound(Gdx.files.internal("sounds/hit_slime.wav"));
            sSlimeJump  = Gdx.audio.newSound(Gdx.files.internal("sounds/slime_jump.wav"));
            sPlaceWood  = Gdx.audio.newSound(Gdx.files.internal("sounds/place_wood.wav"));
            sPlaceBar   = Gdx.audio.newSound(Gdx.files.internal("sounds/place_bar.wav"));
            sFireLoop   = Gdx.audio.newSound(Gdx.files.internal("sounds/fire_loop.wav"));
            sRainLoop   = Gdx.audio.newSound(Gdx.files.internal("sounds/rain_loop.wav"));
            sTreeFall   = Gdx.audio.newSound(Gdx.files.internal("sounds/tree_fall.wav"));
            sHitDirt    = Gdx.audio.newSound(Gdx.files.internal("sounds/hit_dirt.wav"));
            sHitStone   = Gdx.audio.newSound(Gdx.files.internal("sounds/hit_stone.wav"));
            sHitBush    = Gdx.audio.newSound(Gdx.files.internal("sounds/hit_bush.wav"));
            sHitHand    = Gdx.audio.newSound(Gdx.files.internal("sounds/hit_hand.wav"));
            sThrowSpear = Gdx.audio.newSound(Gdx.files.internal("sounds/throw_spear.wav"));
            sSpearImpact = Gdx.audio.newSound(Gdx.files.internal("sounds/spear_impact.wav"));
            sWindLoop    = Gdx.audio.newSound(Gdx.files.internal("sounds/wind_loop.wav"));
            sHowl        = Gdx.audio.newSound(Gdx.files.internal("sounds/howl.wav"));
            sBite        = Gdx.audio.newSound(Gdx.files.internal("sounds/bite.wav"));
            sCroak       = Gdx.audio.newSound(Gdx.files.internal("sounds/croak.wav"));
            sDrink       = Gdx.audio.newSound(Gdx.files.internal("sounds/drink.wav"));
            sEat         = Gdx.audio.newSound(Gdx.files.internal("sounds/eat.wav"));
            sFillWater   = Gdx.audio.newSound(Gdx.files.internal("sounds/fill_water.wav"));
            sTurtleHit   = Gdx.audio.newSound(Gdx.files.internal("sounds/turtle_hit.wav"));
            sTurtleDeath = Gdx.audio.newSound(Gdx.files.internal("sounds/turtle_death.wav"));
            try { sBoom = Gdx.audio.newSound(Gdx.files.internal("sounds/boom.wav")); } catch (Throwable t) { sBoom = null; }
            try { sReentry = Gdx.audio.newSound(Gdx.files.internal("sounds/reentry.wav")); } catch (Throwable t) { sReentry = null; }
            try { sAlarm      = Gdx.audio.newSound(Gdx.files.internal("sounds/alarm_loop.wav")); } catch (Throwable t) { sAlarm = null; }
            try { sCabinHum   = Gdx.audio.newSound(Gdx.files.internal("sounds/cabin_hum_loop.wav")); } catch (Throwable t) { sCabinHum = null; }
            try { sHullCreak  = Gdx.audio.newSound(Gdx.files.internal("sounds/hull_creak.wav")); } catch (Throwable t) { sHullCreak = null; }
            try { sImpact     = Gdx.audio.newSound(Gdx.files.internal("sounds/impact_crash.wav")); } catch (Throwable t) { sImpact = null; }
            try { sDoorKnock  = Gdx.audio.newSound(Gdx.files.internal("sounds/door_knock.wav")); } catch (Throwable t) { sDoorKnock = null; }
            try { sDoorClang  = Gdx.audio.newSound(Gdx.files.internal("sounds/door_clang.wav")); } catch (Throwable t) { sDoorClang = null; }
            try { sBookOpen   = Gdx.audio.newSound(Gdx.files.internal("sounds/book_open.wav")); } catch (Throwable t) { sBookOpen = null; }
            try { sBookClose  = Gdx.audio.newSound(Gdx.files.internal("sounds/book_close.wav")); } catch (Throwable t) { sBookClose = null; }
            try { sPageFlip   = Gdx.audio.newSound(Gdx.files.internal("sounds/page_flip.wav")); } catch (Throwable t) { sPageFlip = null; }
            try { sUiClick    = Gdx.audio.newSound(Gdx.files.internal("sounds/ui_click.wav")); } catch (Throwable t) { sUiClick = null; }
            try { sCraftOk    = Gdx.audio.newSound(Gdx.files.internal("sounds/craft_ok.wav")); } catch (Throwable t) { sCraftOk = null; }
            initCapsulasHooks();
        } catch (Throwable t) { Gdx.app.error("sound", "no se pudieron cargar", t); }
        lanzas.onImpact = p3 -> playSoundAt(sSpearImpact, p3[0], p3[1], p3[2], 0.75f, 0.95f + (rng.nextFloat() - 0.5f) * 0.1f);
        flechas.onImpact = p3 -> playSoundAt(sSpearImpact, p3[0], p3[1], p3[2], 0.6f, 1.15f + (rng.nextFloat() - 0.5f) * 0.1f);
        lobos.onHowl = (float hx, float hy, float hz, float ex, float ez) -> {
            playSoundAt(sHowl, hx, hy + 0.5f, hz, 1.0f, 1.0f + (rng.nextFloat() - 0.5f) * 0.08f);
            lobos.broadcastCome(hx, hz, ex, ez, 40f);
        };
        frogs.onCroak = (float[] p) -> {
            if (sCroak != null) playSoundAt(sCroak, p[0], p[1] + 0.1f, p[2], 0.55f, 0.90f + (rng.nextFloat() - 0.5f) * 0.20f);
        };
        lobos.onKilledByPlayer = (float kx, float ky, float kz) -> {
            playSoundAt(sTreeFall, kx, ky, kz, 0.4f, 1.6f);   // "aullido" reutilizando
        };
        lobos.onAttack = (float ax, float ay, float az) -> {
            playSoundAt(sBite, ax, ay + 0.9f, az, 0.95f, 1.0f + (rng.nextFloat() - 0.5f) * 0.08f);
            recibirDanio(350f, ax, az);
        };
        nativos.onAttack = (float nax, float nay, float naz) -> {
            playSoundAt(sHitHand, nax, nay + 0.9f, naz, 0.9f, 0.8f + (rng.nextFloat() - 0.5f) * 0.08f);
            recibirDanio(200f, nax, naz);
        };
        nativos.onKilledByPlayer = (float nkx, float nky, float nkz) -> {
            playSoundAt(sTreeFall, nkx, nky, nkz, 0.3f, 1.8f);
        };
        nativos.onCall = (float ncx, float ncy, float ncz, boolean nAngry) ->
            nativoSync.onVoice(ncx, ncy + 1.2f, ncz, nAngry ? Nativos.V_CALL : Nativos.V_GREET);
        slimes.onJump = sl -> playSoundAt(sSlimeJump, sl.x, sl.y + 0.3f, sl.z,
                                          0.55f, 0.95f + (rng.nextFloat() - 0.5f) * 0.1f);
        slimes.onAttack = sl -> {
            playSoundAt(sBite, sl.x, sl.y + 0.3f, sl.z, 0.7f, 1.3f + (rng.nextFloat() - 0.5f) * 0.1f);
            // Se adhiere a la cabeza. Si ya hay uno, hace daño normal.
            if (slimeAdherido == null) {
                sl.headHits = 4;
                sl.digestT = 1.5f;   // primer daño a los 1.5 s
                slimeAdherido = sl;
                slimes.list.remove(sl);
                say("Un slime se te pego en la cabeza! Golpealo para sacarlo");
            } else {
                recibirDanio(200f, sl.x, sl.z);
            }
        };
        slimes.onKillTortuga = t -> {
            // El slime la dissolve: la saco del 3D y aviso al WorldAI.
            if (t.worldId >= 0 && worldAI != null) worldAI.kill(t.worldId);
            activeTortugas.remove(t.worldId);
            tortugas.list.remove(t);
            playSoundAt(sBite, t.x, t.y + 0.2f, t.z, 0.7f, 1.1f + (rng.nextFloat() - 0.5f) * 0.1f);
        };
        font = new BitmapFont();
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        uiBookBg      = new Texture(Gdx.files.internal("ui/book_bg.png"));
        uiPageFogata  = new Texture(Gdx.files.internal("ui/page_fogata.png"));
        uiPageRefugio = new Texture(Gdx.files.internal("ui/page_refugio.png"));
        uiPageCarro   = new Texture(Gdx.files.internal("ui/page_carro.png"));
        uiPageAladelta = new Texture(Gdx.files.internal("ui/page_aladelta.png"));
        uiPageCocina   = new Texture(Gdx.files.internal("ui/page_cocina.png"));
        uiBtnClose    = new Texture(Gdx.files.internal("ui/btn_close.png"));
        uiBtnArrowL   = new Texture(Gdx.files.internal("ui/btn_arrow_l.png"));
        uiBtnArrowR   = new Texture(Gdx.files.internal("ui/btn_arrow_r.png"));
        uiBtnPlace    = new Texture(Gdx.files.internal("ui/btn_place.png"));
        uiIconStick   = new Texture(Gdx.files.internal("ui/icon_stick.png"));
        uiIconStone   = new Texture(Gdx.files.internal("ui/icon_stone.png"));
        uiIconLeaf    = new Texture(Gdx.files.internal("ui/icon_leaf.png"));
        uiIconBigLeaf = new Texture(Gdx.files.internal("ui/icon_big_leaf.png"));
        uiIconLamina  = new Texture(Gdx.files.internal("ui/icon_lamina_piedra.png"));
        uiPageRecolector    = new Texture(Gdx.files.internal("ui/page_recolector.png"));
        {
            final String[] pn = { "fogata", "refugio", "carro", "aladelta", "cocina", "recolector", "mesa", "banco", "valla", "estacas", "farol", "secadero" };
            for (int i = 0; i < pn.length; i++) uiPageTex[i] = new Texture(Gdx.files.internal("ui/page_" + pn[i] + ".png"));
            final String[] cn = { "fuego", "refugio", "provisiones", "defensa", "transporte" };
            for (int i = 0; i < cn.length; i++) uiCatTex[i] = new Texture(Gdx.files.internal("ui/cat_" + cn[i] + ".png"));
            uiIconLongStick = new Texture(Gdx.files.internal("ui/icon_long_stick.png"));
            uiIconFibers    = new Texture(Gdx.files.internal("ui/icon_fibers.png"));
            uiIconFlint     = new Texture(Gdx.files.internal("ui/icon_flint.png"));
            uiIconTorch     = new Texture(Gdx.files.internal("ui/icon_torch.png"));
            for (int i = 0; i < uiItem.length; i++) {
                uiItem[i] = new Texture(Gdx.files.internal(String.format(java.util.Locale.US, "ui/it_%02d.png", i)));
                uiItem[i].setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            }
            for (int i = 0; i < uiBuild.length; i++) {
                uiBuild[i] = new Texture(Gdx.files.internal(String.format(java.util.Locale.US, "ui/bi_%02d.png", i)));
                uiBuild[i].setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            }
            com.badlogic.gdx.graphics.Pixmap pxm = new com.badlogic.gdx.graphics.Pixmap(1, 1, com.badlogic.gdx.graphics.Pixmap.Format.RGBA8888);
            pxm.setColor(1f, 1f, 1f, 1f); pxm.fill();
            uiPix = new Texture(pxm); pxm.dispose();
            com.badlogic.gdx.graphics.Pixmap dpm = new com.badlogic.gdx.graphics.Pixmap(32, 32, com.badlogic.gdx.graphics.Pixmap.Format.RGBA8888);
            dpm.setColor(1f, 1f, 1f, 1f); dpm.fillCircle(16, 16, 15);
            uiDot = new Texture(dpm); dpm.dispose();
            uiDot.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            for (Texture t : uiPageTex) t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            for (Texture t : uiCatTex) t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            for (Texture t : new Texture[]{ uiIconLongStick, uiIconFibers, uiIconFlint, uiIconTorch })
                t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        }
        uiIconCaparazon     = new Texture(Gdx.files.internal("ui/icon_caparazon.png"));
        uiIconTela          = new Texture(Gdx.files.internal("ui/icon_tela_impermeable.png"));
        uiIconCantimplora   = new Texture(Gdx.files.internal("ui/icon_cantimplora.png"));
        uiHbSlot     = new Texture(Gdx.files.internal("ui/hb_slot.png"));
        uiHbSlotSel  = new Texture(Gdx.files.internal("ui/hb_slot_sel.png"));
        uiToolKnife   = new Texture(Gdx.files.internal("ui/tool_knife.png"));
        uiToolAxe     = new Texture(Gdx.files.internal("ui/tool_axe.png"));
        uiToolPickaxe = new Texture(Gdx.files.internal("ui/tool_pickaxe.png"));
        uiToolHammer  = new Texture(Gdx.files.internal("ui/tool_hammer.png"));
        uiToolPala    = new Texture(Gdx.files.internal("ui/tool_pala.png"));
        uiToolLanza   = new Texture(Gdx.files.internal("ui/tool_lanza.png"));
        uiToolHands   = new Texture(Gdx.files.internal("ui/tool_hands.png"));
        uiToolArco    = new Texture(Gdx.files.internal("ui/tool_arco.png"));
        uiToolManipulador = new Texture(Gdx.files.internal("ui/tool_manipulador.png"));
        uiBtnPause = new Texture(Gdx.files.internal("ui/btn_pause.png"));
        uiBtnBag   = new Texture(Gdx.files.internal("ui/btn_bag.png"));
        uiBtnBook  = new Texture(Gdx.files.internal("ui/btn_book.png"));
        uiBtnMap   = new Texture(Gdx.files.internal("ui/btn_map.png"));
        uiBtnDpad   = new Texture(Gdx.files.internal("ui/btn_dpad.png"));
        uiBtnJump   = new Texture(Gdx.files.internal("ui/btn_jump.png"));
        uiBtnSprint = new Texture(Gdx.files.internal("ui/btn_sprint.png"));
        iconPlay    = new Texture(Gdx.files.internal("ui/icon_play.png"));
        iconDoorOut = new Texture(Gdx.files.internal("ui/icon_door_out.png"));
        iconSettings = new Texture(Gdx.files.internal("ui/icon_settings.png"));
        iconCheck = new Texture(Gdx.files.internal("ui/icon_check.png"));
        iconCross = new Texture(Gdx.files.internal("ui/icon_cross.png"));
        hudReqKnife   = new Texture(Gdx.files.internal("ui/hud_req_knife.png"));
        hudReqAxe     = new Texture(Gdx.files.internal("ui/hud_req_axe.png"));
        hudReqPickaxe = new Texture(Gdx.files.internal("ui/hud_req_pickaxe.png"));
        hudReqHammer  = new Texture(Gdx.files.internal("ui/hud_req_hammer.png"));
        hudReqPala    = new Texture(Gdx.files.internal("ui/hud_req_pala.png"));
        hudReqLanza   = new Texture(Gdx.files.internal("ui/hud_req_lanza.png"));
        hudReqHands   = new Texture(Gdx.files.internal("ui/hud_req_hands.png"));
        iconCart    = new Texture(Gdx.files.internal("ui/icon_cart.png"));
        iconFire    = new Texture(Gdx.files.internal("ui/icon_fire.png"));
        iconShelter = new Texture(Gdx.files.internal("ui/icon_shelter.png"));
        iconFull    = new Texture(Gdx.files.internal("ui/icon_full.png"));
        iconEmpty   = new Texture(Gdx.files.internal("ui/icon_empty.png"));
        hudReqStick   = new Texture(Gdx.files.internal("ui/icon_stick.png"));
        hudReqStone   = new Texture(Gdx.files.internal("ui/icon_stone.png"));
        hudReqLeaf    = new Texture(Gdx.files.internal("ui/icon_big_leaf.png"));
        for (Texture t : new Texture[]{ uiBookBg, uiPageFogata, uiPageRefugio, uiPageCarro, uiPageAladelta,
                uiBtnClose, uiBtnArrowL, uiBtnArrowR, uiBtnPlace,
                uiIconStick, uiIconStone, uiIconLeaf, uiIconBigLeaf, uiIconLamina, uiPageRecolector,
                uiIconCaparazon, uiIconTela, uiIconCantimplora,
                uiHbSlot, uiHbSlotSel,
                uiToolKnife, uiToolAxe, uiToolPickaxe, uiToolHammer, uiToolPala, uiToolLanza, uiToolHands,
                uiBtnPause, uiBtnBag, uiBtnBook, uiBtnMap, uiBtnDpad, uiBtnJump, uiBtnSprint, iconPlay, iconDoorOut, hudReqKnife, hudReqAxe, hudReqPickaxe, hudReqHammer, hudReqPala, hudReqLanza, hudReqHands })
            t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);

        cam = new PerspectiveCamera(67, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        cam.near = 0.05f;
        cam.far = 400f;

        layoutUi();

        int pcx = (int)Math.floor(playerPos.x / World.CSX);
        int pcz = (int)Math.floor(playerPos.z / World.CSZ);
        int idx = 0;
        for (int dz = -(LOAD_SIDE / 2); dz <= LOAD_SIDE / 2; dz++)
            for (int dx = -(LOAD_SIDE / 2); dx <= LOAD_SIDE / 2; dx++)
                loadingKeys[idx++] = k(wrapC(pcx + dx), wrapC(pcz + dz));
        for (long key : loadingKeys) submitChunk((int)(key >> 32), (int)key);

        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override public boolean touchDown(int sx, int sy, int p, int b) {
                if (state == State.LOADING) {
                    // DIAG: 8 taps rapidos en la esquina superior IZQUIERDA. Una vez activo no se apaga.
                    if (!diagMode) {
                        float sw2 = Gdx.graphics.getWidth(), sh2 = Gdx.graphics.getHeight();
                        if (sx <= sw2 * 0.20f && sy <= sh2 * 0.20f) {
                            long now2 = System.currentTimeMillis();
                            if (now2 - diagTapLast > DEV_TAP_WINDOW_MS) diagTapCount = 0;
                            diagTapLast = now2;
                            diagTapCount++;
                            if (diagTapCount >= DEV_TAPS_NEEDED) {
                                diagMode = true;
                                diagFirstWrite = true;
                                diagTapCount = 0;
                                say("Diag render ON");
                            }
                        }
                    }
                    // 8 taps rapidos en la esquina superior derecha activan el modo developer
                    if (!devMode) {
                        float sw = Gdx.graphics.getWidth(), sh = Gdx.graphics.getHeight();
                        if (sx >= sw * 0.7f && sy <= sh * 0.3f) {
                            long now = System.currentTimeMillis();
                            if (now - devTapLast > DEV_TAP_WINDOW_MS) devTapCount = 0;
                            devTapLast = now;
                            devTapCount++;
                            if (devTapCount >= DEV_TAPS_NEEDED) {
                                devMode = true; devTapCount = 0;
                                inv.count[Inventory.TABLETA_DEV] = Math.max(1, inv.count[Inventory.TABLETA_DEV]);
                                // Una sola vez: 10 de los items nuevos + 1 manipulador (no crafteable).
                                // ARCO y FLECHA son crafteables, no se dan.
                                if (inv.count[Inventory.LATA] < 10)        inv.count[Inventory.LATA] = 10;
                                if (inv.count[Inventory.BARRITA] < 10)     inv.count[Inventory.BARRITA] = 10;
                                if (inv.count[Inventory.METAL] < 10)       inv.count[Inventory.METAL] = 10;
                                if (inv.count[Inventory.ELECTRONICA] < 10) inv.count[Inventory.ELECTRONICA] = 10;
                                if (inv.count[Inventory.MANIPULADOR] < 1)  inv.count[Inventory.MANIPULADOR] = 1;
                                // equiparla en el primer slot vacio o en el 0
                                boolean puesta = false;
                                for (int k = 0; k < inv.hotbar.length; k++) {
                                    if (inv.hotbar[k] == Inventory.TABLETA_DEV) { inv.hotSel = k; puesta = true; break; }
                                }
                                if (!puesta) {
                                    inv.hotbar[0] = Inventory.TABLETA_DEV;
                                    inv.hotSel = 0;
                                }
                                bagPulse = 1f;
                                say("Modo dev activado. Tableta equipada.");
                            }
                        }
                    }
                    return true;
                }
                if (state != State.PLAYING) return true;
                if (intro != null && intro.activa) return true;
                if (sleepPhase != 0) return true;
                float x = sx, y = Gdx.graphics.getHeight() - sy;
                // ============ TOUCH TABLETA DEV ============
                // (va ANTES de los botones comer/beber: sus circulos quedan debajo del panel y no deben dispararse a ciegas)
                // Todo toque que cae dentro de la tableta (cabecera con el boton X, pestanas y
                // contenido) se consume aqui. La logica vive en GameLogicsDev.devTouchDown().
                if (devTabletOpen && devMode && dev.devTouchDown(x, y, p)) return true;
                if (eatBtnId < 0 && comestibleEnMano() >= 0 && inCircle(x, y, eatBtnCx, eatBtnCy, eatBtnR)) {
                    eatBtnId = p; comer(); return true;
                }
                if (tabletBtnId < 0 && inv.hotItem == Inventory.TABLETA_DEV && dev.tabletBtnActive()
                        && inCircle(x, y, tabletBtnCx, tabletBtnCy, tabletBtnR)) {
                    tabletBtnId = p; dev.devToggleTablet(); return true;
                }
                if (drinkBtnId < 0 && inv.hotItem == Inventory.CANTIMPLORA && cantimploraMl > 0
                        && inCircle(x, y, drinkBtnCx, drinkBtnCy, drinkBtnR)) {
                    drinkBtnId = p; beber(); return true;
                }
                // Boton UI (ocultar/mostrar), siempre activo
                if (devMode && x >= devHideBtnX && x <= devHideBtnX + devHideBtnW
                        && y >= devHideBtnY && y <= devHideBtnY + devHideBtnH) {
                    hideUi = !hideUi;
                    return true;
                }
                if (hideUi) return true;
                if (paused) {
                    if (inRect(x, y, resumeX, resumeY, resumeW, resumeH)) paused = false;
                    else if (inRect(x, y, exitX, exitY, exitW, exitH)) saveAndExit();
                    return true;
                }
                if (pauseId < 0 && inRect(x, y, pauseX, pauseY, pauseW, pauseH)) {
                    pauseId = p; paused = true; releaseAll();
                    return true;
                }
                // Botones contextuales del carro: solo aparecen apuntando a uno armado (o teniendolo agarrado).
                {
                    boolean ctx = grabbedCart != null
                                  || (aimCart != null && aimCart.state == Carts.BUILT && aimCartT < REACH + 0.6f);
                    if (ctx && cartGrabBtnId < 0 && inCircle(x, y, cartGrabCx, cartGrabCy, cartGrabR)) {
                        cartGrabBtnId = p; grabOrReleaseCart(); return true;
                    }
                    if (ctx && grabbedCart == null && cartTakeBtnId < 0
                        && aimCart != null && !aimCart.cargo.isEmpty()
                        && inCircle(x, y, cartTakeCx, cartTakeCy, cartTakeR)) {
                        cartTakeBtnId = p; takeFromCart(aimCart); return true;
                    }
                }
                if (bagBtnId < 0 && inCircle(x, y, bagCx, bagCy, bagR)) {
                    bagBtnId = p; toggleBag(); return true;
                }
                if (nbBtnId < 0 && inCircle(x, y, nbCx, nbCy, nbBtnR)) {
                    nbBtnId = p; toggleNotebook(); return true;
                }
                if (mapBtnId < 0 && inCircle(x, y, mapBtnCx, mapBtnCy, mapBtnR)) {
                    mapBtnId = p; toggleMap(); return true;
                }
                // Hotbar: tap en un slot cambia la herramienta equipada (o vuelve a manos si era la activa).
                if (!bagOpen && nbMode == NB_NONE) {
                    for (int i = 0; i < inv.hotbar.length; i++) {
                        float hbx = hbX + i * (hbSlotSize + hbGap);
                        if (x >= hbx && x <= hbx + hbSlotSize && y >= hbY && y <= hbY + hbSlotSize) {
                            inv.hotSel = (inv.hotSel == i) ? -1 : i;
                            inv.refreshHotItem();
                            int id = inv.hotItem;
                            say(id < 0 ? "Manos libres" : Inventory.name(id) + " equipado");
                            return true;
                        }
                    }
                }
                if (bagOpen) { bagTap(sx, sy); return true; }
                if (nbMode == NB_PAGE) { notebookTouch(x, y); return true; }
                if (nbMode == NB_PLACE) {
                    if (inCircle(x, y, upCx, upCy, upR)) { upId = p; uprightGhost = !uprightGhost; return true; }
                    if (placeTouch(x, y, p)) return true;
                    // Con un tronco en brazos, el unico gesto valido es el boton OK (arriba).
                    // Tocar la pantalla (fuera de los botones) NO hace nada: sin esto, sacar un
                    // tronco del carro y rozar la pantalla lo volvia a meter.
                }
                if (aimFire != null && aimFire.state == Campfires.LIT && aimFireT < REACH + 0.6f
                        && inv.hotItem == Inventory.BROCHETA_CRUDA
                        && cookBtnId < 0 && inCircle(x, y, cookBtnCx, cookBtnCy, cookBtnR)) {
                    cookBtnId = p;
                    plantBrocheta(aimFire);
                    return true;
                }
                if (eatBtnId < 0 && comestibleEnMano() >= 0 && inCircle(x, y, eatBtnCx, eatBtnCy, eatBtnR)) {
                    eatBtnId = p; comer(); return true;
                }
                if (drinkBtnId < 0 && inv.hotItem == Inventory.CANTIMPLORA && cantimploraMl > 0 && inCircle(x, y, drinkBtnCx, drinkBtnCy, drinkBtnR)) {
                    drinkBtnId = p; beber(); return true;
                }
                if (aimRecolector != null && aimRecolector.state == Recolectores.BUILT && aimRecolectorT < REACH + 0.5f
                        && inv.hotItem == Inventory.CANTIMPLORA && inCircle(x, y, asarBtnCx, asarBtnCy, asarBtnR)) {
                    asarBtnId = p; recolectar(); return true;
                }
                if (aimCocina != null && aimCocina.state == Cocinas.BUILT && aimCocinaT < REACH + 0.6f
                        && (inv.hotItem == Inventory.MEAT_SMALL || inv.hotItem == Inventory.MEAT_BIG || inv.hotItem == Inventory.ANCA_RANA)
                        && asarBtnId < 0 && inCircle(x, y, asarBtnCx, asarBtnCy, asarBtnR)) {
                    asarBtnId = p;
                    interactCocina(aimCocina);
                    return true;
                }
                if (carriedAla != null && alaReleaseId < 0 && inCircle(x, y, alaRelCx, alaRelCy, alaRelR)) {
                    alaReleaseId = p; dropAla(true); return true;
                }
                if (alaFlying && alaUpId < 0 && inCircle(x, y, alaUpCx, alaUpCy, alaUpR)) {
                    alaUpId = p; return true;
                }
                if (alaFlying && alaDownId < 0 && inCircle(x, y, alaDownCx, alaDownCy, alaDownR)) {
                    alaDownId = p; return true;
                }
                if (alaFlying) {
                    if (dragId < 0) { dragId = p; dragLx = x; dragLy = y; tapX0 = x; tapY0 = y; tapT0 = System.currentTimeMillis(); tapMoved = false; }
                    return true;
                }
                if (devMode && devFlying && flyUpId < 0 && inCircle(x, y, flyUpCx, flyUpCy, flyUpR)) {
                    flyUpId = p; return true;
                }
                if (devMode && devFlying && flyDownId < 0 && inCircle(x, y, flyDownCx, flyDownCy, flyDownR)) {
                    flyDownId = p; return true;
                }
                if (jumpId < 0 && inCircle(x, y, jumpCx, jumpCy, jumpR)) {
                    jumpId = p;
                    if (devMode) {
                        long now = System.currentTimeMillis();
                        if (now - devLastJumpTap < 350) {
                            devFlying = !devFlying;
                            vy = 0f;
                            if (devFlying) pOnGround = false;
                            say(devFlying ? "Vuelo ON" : "Vuelo OFF");
                        }
                        devLastJumpTap = now;
                    }
                    tryJump(); return true;
                }
                if (sprintId < 0 && inCircle(x, y, sprintCx, sprintCy, sprintR)) {
                    sprintId = p; sprint = true; return true;
                }
                if (dpadId < 0 && inCircle(x, y, dpadCx, dpadCy, dpadR)) {
                    dpadId = p; updateDpad(x, y); return true;
                }
                if (dragId < 0) {
                    dragId = p; dragLx = x; dragLy = y;
                    tapX0 = x; tapY0 = y; tapT0 = System.currentTimeMillis(); tapMoved = false;
                    // Arco: solo si hay flechas. Marca espera; el long press (200 ms sin mover)
                    // es lo que arranca la carga de verdad.
                    if (inv.tool == Inventory.ARCO && inv.count[Inventory.ARCO] > 0
                            && inv.count[Inventory.FLECHA] > 0) {
                        arcoTouchId = p; arcoCharge = 0f;
                        arcoPressT0 = System.currentTimeMillis();
                        arcoEsperando = true; arcoTensando = false;
                    }
                }
                return true;
            }
            @Override public boolean touchUp(int sx, int sy, int p, int b) {
                float x = sx, y = Gdx.graphics.getHeight() - sy;
                if (p == devTiempoDrag) { devTiempoDrag = -1; return true; }
                if (p == devVientoDrag) { devVientoDrag = -1; return true; }
                if (p == dpadId) { dpadId = -1; fwd = 0; side = 0; }
                if (p == dragId) {
                    dragId = -1;
                    boolean eraArco = (p == arcoTouchId);
                    boolean eraEspera = arcoEsperando;
                    arcoTouchId = -1; arcoEsperando = false;
                    // Si el arco estaba tensado, dispara AUNQUE el dedo se haya movido
                    // (el long press ya paso, el movimiento solo giraba la camara).
                    if (eraArco && arcoTensando) {
                        if (arcoCharge > 0.12f) dispararFlecha();
                        arcoTensando = false; arcoCharge = 0f;
                        return true;
                    }
                    arcoTensando = false; arcoCharge = 0f;
                    // Si era solo espera (tap rapido antes del long press), cae al doHit() normal.
                    if (!tapMoved && !paused && !bagOpen && nbMode == NB_NONE && System.currentTimeMillis() - tapT0 < 350) {
                        if (mapOpen) markWithMap();
                        else doHit();
                    }
                }
                if (p == jumpId) jumpId = -1;
                if (p == flyUpId) flyUpId = -1;
                if (p == flyDownId) flyDownId = -1;
                if (p == alaUpId) alaUpId = -1;
                if (p == alaDownId) alaDownId = -1;
                if (p == alaReleaseId) alaReleaseId = -1;
                if (p == sprintId) { sprintId = -1; sprint = false; }
                if (p == pauseId) pauseId = -1;
                if (p == bagBtnId) bagBtnId = -1;
                if (p == nbBtnId) nbBtnId = -1;
                if (p == mapBtnId) mapBtnId = -1;
                if (p == toolBtnId) toolBtnId = -1;
                if (p == rotLId) rotLId = -1;
                if (p == rotRId) rotRId = -1;
                if (p == upId) upId = -1;
                if (p == cartGrabBtnId) cartGrabBtnId = -1;
                if (p == cartTakeBtnId) cartTakeBtnId = -1;
                if (p == cookBtnId) cookBtnId = -1;
                if (p == asarBtnId) asarBtnId = -1;
                if (p == eatBtnId) eatBtnId = -1;
                if (p == tabletBtnId) tabletBtnId = -1;
                // Tableta dev: el boton se activa al SOLTAR sobre el mismo widget y solo si el dedo no arrastro.
                // (devPressUp va antes de limpiar devScrollMoved)
                if (p == dev.pressPtr) dev.devPressUp(x, y);
                if (p == dev.mapDragPtr) dev.mapDragPtr = -1;
                if (p == devScrollPtr) {
                    devScrollPtr = -1;
                    devScrollMoved = false;
                }
                if (p == devTiempoDrag) devTiempoDrag = -1;
                if (p == devVientoDrag) devVientoDrag = -1;

                if (p == drinkBtnId) drinkBtnId = -1;
                return true;
            }
            @Override public boolean touchDragged(int sx, int sy, int p) {
                if (intro != null && intro.activa) return true;
                float x = sx, y = Gdx.graphics.getHeight() - sy;
                if (p == dev.mapDragPtr && devTabletOpen && devMode) { dev.devMapSet(x, y); return true; }
                if (p == devScrollPtr && devTabletOpen && devMode) {
                    float dy = y - devScrollStartY;
                    if (Math.abs(dy) > 16f) devScrollMoved = true;
                    float nuevoOff = devScrollStartOff + dy;
                    float m = devScrollMax[devTab];
                    if (nuevoOff < 0f) nuevoOff = 0f;
                    if (nuevoOff > m) nuevoOff = m;
                    devScroll[devTab] = nuevoOff;
                    return true;
                }
                if (p == devTiempoDrag) {
                    tod = MathUtils.clamp((x - devTiempoBarX) / devTiempoBarW, 0f, 1f);
                    return true;
                } else if (p == devVientoDrag) {
                    devVientoIntensity = MathUtils.clamp((x - devVientoBarX) / devVientoBarW, 0f, 1f);
                    return true;
                } else if (p == dpadId) {
                    updateDpad(x, y);
                } else if (p == dragId) {
                    float dxm = Math.abs(x - tapX0);
                    float dym = Math.abs(y - tapY0);
                    // Antes del long press: NI UN PIXEL. Cualquier movimiento cancela la espera
                    // y deja que la camara gire normalmente.
                    if (arcoEsperando && (dxm > 1f || dym > 1f)) {
                        arcoEsperando = false;
                        arcoTouchId = -1;
                    }
                    if (dxm + dym > 40f) {
                        tapMoved = true;
                        // Con el arco ya tensado, mover el dedo NO cancela la carga:
                        // se puede girar la camara y soltar dispara (estilo Minecraft).
                    }
                    if (alaFlying) {
                        lookYaw   -= (x - dragLx) * 0.005f;
                        lookPitch += (y - dragLy) * 0.005f;
                        if (lookYaw   >  1.2f) lookYaw   =  1.2f;
                        if (lookYaw   < -1.2f) lookYaw   = -1.2f;
                        if (lookPitch >  0.9f) lookPitch =  0.9f;
                        if (lookPitch < -0.9f) lookPitch = -0.9f;
                    } else {
                        yaw   -= (x - dragLx) * 0.005f;
                        pitch += (y - dragLy) * 0.005f;
                    }
                    pitch = MathUtils.clamp(pitch, -1.5f, 1.5f);
                    dragLx = x; dragLy = y;
                }
                return true;
            }
        });
    }

    void layoutUi() { dev.layoutUi(); }

    boolean inRect(float x, float y, float rx, float ry, float rw, float rh) { return dev.inRect(x, y, rx, ry, rw, rh); }
    boolean inCircle(float x, float y, float cx, float cy, float r) { return dev.inCircle(x, y, cx, cy, r); }

    void updateDpad(float x, float y) { dev.updateDpad(x, y); }
    void releaseAll() { dev.releaseAll(); }
    Mesh newDynMesh(int maxVerts) { return dev.newDynMesh(maxVerts); }

    /** Altura plana del trapo para la posicion actual (mismo muestreo que BagModel). */
    float bagFlatY() { return dev.bagFlatY(); }

    void toggleBag() { dev.toggleBag(); }

    void say(String m) { dev.say(m); }
    Texture msgIcon; int msgCount = -1;

    /** Reproduce un sonido en la posicion del mundo (wx,wy,wz), con atenuacion, pan y eco.
     *  baseVol y basePitch son los valores del sonido a 0 metros. */
    void playSoundAt(Sound s, float wx, float wy, float wz, float baseVol, float basePitch) { dev.playSoundAt(s, wx, wy, wz, baseVol, basePitch); }

    /** Cuanto esta encerrado el jugador (0 = campo abierto, 1 = caja cerrada).
     *  Muestrea 6 direcciones a 2-6 bloques; cachea 0.35 s. */
    float enclosure() { return dev.enclosure(); }

    void toggleNotebook() { dev.toggleNotebook(); }

    void toggleMap() { dev.toggleMap(); }

    /** Con el mapa abierto, un tap marca (o desmarca). El tipo se elige segun lo que apuntes. */
    void markWithMap() { dev.markWithMap(); }

    void notebookTouch(float x, float y) { dev.notebookTouch(x, y); }

    boolean placeTouch(float x, float y, int p) { return dev.placeTouch(x, y, p); }

    /** Cancelar: fogata y refugio no se colocan; un tronco que cargabas se suelta delante tuyo. */
    void cancelPlace() { dev.cancelPlace(); }

    /** Donde cae un tronco soltado: delante del jugador. Respeta kind y orientacion actual. */
    float[] dropPose() { return dev.dropPose(); }

    void confirmPlace() { dev.confirmPlace(); }

    /** Fantasma del recolector: mismo criterio laxo que el refugio. Terreno razonablemente
     *  parejo, sin bloques solidos a la altura del cuerpo. Nunca exige plano perfecto. */
    void recGhost(boolean hit, float hx, float hz, float hy) { dev.recGhost(hit, hx, hz, hy); }

    /** Fantasma de la cocina: solo valido si hay una fogata debajo (iman a 1.2m). */
    void cocinaGhost(boolean hit, float hx, float hz, float hy) { dev.cocinaGhost(hit, hx, hz, hy); }

    /** El fantasma va donde apunta la mirilla (sobre el terreno); rojo si no se puede. */
    void updateGhost(float vp) { dev.updateGhost(vp); }

    /** El fantasma pisa una fogata o un refugio (se mide a la huella del tronco, no a su centro). */
    static final float FIRE_H = 0.6f;                          // alto aproximado de una fogata (para choques verticales)

    boolean ghostHitsBuilds(float x, float z, float yaw, float rad, float len, boolean upright, float yLo, float yHi) { return dev.ghostHitsBuilds(x, z, yaw, rad, len, upright, yLo, yHi); }

    /**
     * Fantasma del tronco. ghostRot = lo que gira el jugador; ghostYaw = rumbo final (se alinea con troncos
     * vecinos); ghostY = altura del eje (sobre el terreno bajo toda la huella, o encima de los troncos que pisa).
     * Valido si: hay donde apuntar, no se mete en otro tronco, no pisa fogata/refugio/arbol/roca, no queda
     * pegado al jugador y, si apoya en el terreno, el desnivel bajo la huella no deja un lado en el aire.
     */
    String ghostWhy = "";
    void why(String m) { dev.why(m); }

    void updateLogGhost(boolean hit) { dev.updateLogGhost(hit); }

    /** Clava una brocheta cruda al lado de la fogata encendida, en un angulo al azar. */
    void plantBrocheta(Campfires.Fire f) { dev.plantBrocheta(f); }

    /** Toque sobre un slot de la hotbar (mientras la mochila esta abierta).
     *  - Doble tap: vacia el slot.
     *  - Con un item seleccionado (bagSel): lo asigna al slot.
     *  - Sin seleccion: equipa el slot. */
    void handleHotbarTap(int i) { dev.handleHotbarTap(i); }

    /** Toque sobre un recolector. Muestra siempre un mensaje, aunque no deposite,
     *  para que el jugador sepa que el tap llego. */
    void interactRecolector(Recolectores.Rec r) { dev.interactRecolector(r); }

    /** Toque sobre una cocina:
     *   SITE  -> dejar materiales
     *   BUILT -> si la fogata esta apagada, encenderla con antorcha; si esta encendida, meterle palos. */
    void interactCocina(Cocinas.Cocina c) { dev.interactCocina(c); }

    /** Boton "asar carne": consume 1 MEAT_SMALL o MEAT_BIG y la pone sobre la plancha. */
    void asarCarne(Cocinas.Cocina c) { dev.asarCarne(c); }

    /** Toque sobre una fogata: dejar una pieza, encenderla, o meterle combustible.
     *  Si la fogata tiene una cocina encima, redirige a la cocina (que comparte el calor). */
    void interactFire(Campfires.Fire f) { dev.interactFire(f); }

    /** Toque sobre un refugio: dejar una pieza (en obra) o dormir (terminado). */
    void interactShelter(Shelters.Shelter sh) { dev.interactShelter(sh); }

    /** Toque sobre un ala delta: en obra -> depositar; armada -> agarrar. */
    void interactAla(Aladelta.Glider g) { dev.interactAla(g); }

    /** Suelta el ala: la deja caer al suelo si drop=true, o la vuelve a dejar donde esta parado si drop=false. */
    void dropAla(boolean drop) { dev.dropAla(drop); }

    /** Toque sobre un carro:
     *   - sitio: deja una pieza (palos, despues piedras);
     *   - armado, con un tronco en brazos: guarda el tronco;
     *   - armado, con las manos libres: lo AGARRA (o lo suelta si ya lo llevaba).
     */
    void interactCart(Carts.Cart c) { dev.interactCart(c); }

    /** Boton "Agarrar / Soltar": toggle del carro que estas apuntando (o del que ya tenes). */
    void grabOrReleaseCart() { dev.grabOrReleaseCart(); }

    /** Boton "Sacar": te llevas el ultimo tronco del carro a los brazos. */
    void takeFromCart(Carts.Cart c) { dev.takeFromCart(c); }

    /** Mientras esta agarrado, el carro va delante del jugador y mira para donde el. */
    void updateGrabbedCart() { dev.updateGrabbedCart(); }

    /** El jugador suelta cualquier carro que este llevando. */
    void releaseCart() { dev.releaseCart(); }

    static float clamp01(float x) { return x < 0 ? 0 : (x > 1 ? 1 : x); }

    /** Avanza las variables globales del clima y deriva rainIntensity + raining.
     *  Llueve solo si temperatura, humedad y humedad del aire superan sus umbrales. */
    /** Cada 0.5s muestrea el entorno del jugador: techo arriba, arboles y vegetacion
     *  alrededor. Ajusta volumen y pitch objetivo del loop de viento segun el bioma. */
    void updateWindEnv(float dt) { dev.updateWindEnv(dt); }

    void updateWeather(float dt) { dev.updateWeather(dt); }

    /** Si pasaron 5s desde el ultimo toque, el progreso empieza a bajar. */
    void updateMiningDecay(float dt) { dev.updateMiningDecay(dt); }

    /** Reconstruye el chunk del bloque roto y, si toca el borde, el vecino de ese lado. */
    void rebuildAround(int wx, int wz) { dev.rebuildAround(wx, wz); }

    void updateStats(float dt) { dev.updateStats(dt); }

    public int comestibleEnMano() { return dev.comestibleEnMano(); }

    float kcalDe(int id) { return dev.kcalDe(id); }

    /** Daño por impacto/calda fuerte. Umbral 12.5 m/s. Por cada m/s extra: 40 de daño, 2 s de lentitud. */
    void aplicarDanioPorVelocidad(float v) { dev.aplicarDanioPorVelocidad(v); }

    /** Aplica daño al jugador. fromX/fromZ = posicion de la fuente (para saber de donde vino el golpe). */
    void recibirDanio(float dmg, float fromX, float fromZ) { dev.recibirDanio(dmg, fromX, fromZ); }

    void comer() { dev.comer(); }

    void beber() { dev.beber(); }

    void recolectar() { dev.recolectar(); }

    void startSleep() { dev.startSleep(); }

    /** Avanza el fundido: al quedar todo negro se pasa la noche, se guarda y amanece. */
    void updateSleep(float dt) { dev.updateSleep(dt); }

    void drawSleep() { dev.drawSleep(); }

    // ------------------------------------------------------------------ guardado
    /** Migracion unica: si existe umbratum_save.dat (save viejo), lo pasa a slot 1. */
    void migrarSaveViejo() { dev.migrarSaveViejo(); }

    SaveGame.Data readSave() { return dev.readSave(); }

    void applySave(SaveGame.Data d) {
        playerPos.set(d.px, d.py, d.pz);
        yaw = d.yaw; pitch = MathUtils.clamp(d.pitch, -1.5f, 1.5f);
        tod = d.tod - (float) Math.floor(d.tod);
        playTime = d.playTime;
        for (int i = 0; i < Inventory.N && i < d.inv.length; i++) inv.count[i] = d.inv[i];
        inv.torchLit = d.torchLit && inv.count[Inventory.TORCH] > 0;
        if (d.tool == -2) inv.tool = inv.hasKnife() ? Inventory.KNIFE : -1;     // partida vieja: el cuchillo iba siempre en la mano
        else inv.tool = inv.hasTool(d.tool) ? d.tool : -1;
        for (float[] l : d.logs) {
            int kind = (int) l[4];
            boolean upright = l[5] >= 0.75f;
            boolean fixed = (l[5] - (upright ? 1f : 0f)) >= 0.25f;
            logs.add(l[0], l[1], l[2], l[3], Logs.radOf(kind), Logs.lenOf(kind), upright, kind, fixed);
        }
        for (float[] f : d.fires) {
            Campfires.Fire fr = fires.add(f[0], f[1], f[2], f[3]);
            fr.state = (int) f[4]; fr.sticks = (int) f[5]; fr.stones = (int) f[6]; fr.pop = 0f;
            if (fr.state == Campfires.LIT) fr.fuel = Campfires.MAX_FUEL;
        }
        for (float[] b : d.brochetas) {
            Brochetas.Brocheta br = brochetas.add(b[0], b[1], b[2], b[3], (int) b[6]);
            br.state = (int) b[4]; br.cookT = b[5];
            if (b.length >= 8) br.enCocina = b[7] > 0.5f;
        }
        for (float[] c : d.cocinas) {
            int fi = (int) c[7];
            Campfires.Fire f = (fi >= 0 && fi < fires.list.size()) ? fires.list.get(fi) : null;
            Cocinas.Cocina co = cocinas.add(c[0], c[1], c[2], c[3], f);
            co.state = (int) c[4]; co.laminas = (int) c[5]; co.stones = (int) c[6]; co.pop = 0f;
            if (f != null) f.cocinada = true;
        }
        kcal = d.kcal; agua = d.agua; vida = d.vida; cantimploraMl = d.cantimploraMl;
        for (float[] r : d.recolectores) {
            Recolectores.Rec rr = recolectores.add(r[0], r[1], r[2]);
            rr.state = (int) r[3]; rr.caparazones = (int) r[4]; rr.palosLargos = (int) r[5]; rr.ml = (int) r[6]; rr.pop = 0f;
        }
        for (float[] e : d.estructuras) {
            int k = (int) e[4];
            if (k < 0 || k >= Estructuras.KINDS) continue;
            Estructuras.Est es = estructuras.add(e[0], e[1], e[2], e[3], k);
            es.pop = 0f;
            for (int i = 0; i < Estructuras.SLOTS; i++) {
                es.slotKind[i] = (int) e[5 + i * 2];
                es.slotT[i] = e[6 + i * 2];
            }
            es.state = (int) e[13];
            for (int i = 0; i < 3; i++) es.have[i] = (int) e[14 + i];
        }
        for (float[] f : d.shelters) {
            Shelters.Shelter sh = shelters.add(f[0], f[1], f[2], f[3]);
            sh.state = (int) f[4]; sh.sticks = (int) f[5]; sh.stones = (int) f[6]; sh.leaves = (int) f[7]; sh.pop = 0f;
        }
        for (float[] m : d.mapMarks) mapMarks.add(new float[]{ m[0], m[1], m.length >= 3 ? m[2] : 0f });
        for (float[] row : d.carts) {
            Carts.Cart c = carts.add(row[0], row[1], row[2], row[3]);
            c.state = (int) row[4]; c.sticks = (int) row[5]; c.stones = (int) row[6]; c.pop = 0f;
            int n = (int) row[7];
            for (int i = 0; i < n && 8 + i < row.length; i++) c.cargo.add((int) row[8 + i]);
        }
        for (float[] a : d.aladeltas) {
            Aladelta.Glider g = aladelta.add(a[0], a[1], a[2], a[3]);
            g.state = (int) a[4]; g.sticks = (int) a[5]; g.leaves = (int) a[6]; g.pop = 0f;
        }
        // v14: reenganchar el ala equipada
        if (d.carriedAlaIdx >= 0 && d.carriedAlaIdx < aladelta.list.size()) {
            carriedAla = aladelta.list.get(d.carriedAlaIdx);
            carriedAla.grabbed = true;
        }
        // el mundo 2D se restaura cuando se crea el WorldAI, no ahora (worldAI todavia es null)
        pendingWorldAISnapshot = d.worldAIBlob;
        mushrooms.restore(d.mushrooms, logs.list, d.soak);
        water.restore(d.waterKeys, d.waterVals);
    }

    SaveGame.Data capture() {
        SaveGame.Data d = new SaveGame.Data();
        d.seed = worldSeed;
        d.cavesDug = cavesDugInWorld;
        d.px = playerPos.x; d.py = playerPos.y; d.pz = playerPos.z;
        d.yaw = yaw; d.pitch = pitch; d.tod = tod; d.playTime = playTime;
        d.inv = inv.count.clone();
        d.torchLit = inv.torchLit;
        d.tool = inv.tool;
        for (Logs.Log l : logs.list)
            d.logs.add(new float[]{l.x, l.y, l.z, l.yaw, l.kind, uprightFlag(l.upright, l.fixed)});
        if (carryingKind >= 0) {
            float[] pz = dropPose();
            d.logs.add(new float[]{pz[0], pz[1], pz[2], pz[3], carryingKind, uprightFlag(uprightGhost, false)});
        }
        for (Campfires.Fire f : fires.list) {
            if (nativoSync.isTribal(f)) continue;      // las de las tribus las reconstruye el WorldAI
            d.fires.add(new float[]{f.x, f.y, f.z, f.rot, f.state, f.sticks, f.stones});
        }
        for (Brochetas.Brocheta b : brochetas.list)
            d.brochetas.add(new float[]{b.x, b.y, b.z, b.rot, b.state, b.cookT, b.kind, b.enCocina ? 1f : 0f});
        for (Cocinas.Cocina c : cocinas.list) {
            int fi = nativoSync.saveFireIndex(c.fire);
            d.cocinas.add(new float[]{c.x, c.y, c.z, c.rot, c.state, c.laminas, c.stones, fi});
        }
        for (Shelters.Shelter sh : shelters.list) {
            if (nativoSync.isTribal(sh)) continue;
            d.shelters.add(new float[]{sh.x, sh.y, sh.z, sh.rot, sh.state, sh.sticks, sh.stones, sh.leaves});
        }
        for (Carts.Cart c : carts.list) {
            float[] row = new float[8 + Carts.MAX_CARGO];
            row[0] = c.x; row[1] = c.y; row[2] = c.z; row[3] = c.rot;
            row[4] = c.state; row[5] = c.sticks; row[6] = c.stones;
            row[7] = c.cargo.size();
            for (int i = 0; i < c.cargo.size() && i < Carts.MAX_CARGO; i++) row[8 + i] = c.cargo.get(i);
            d.carts.add(row);
        }
        for (Aladelta.Glider g : aladelta.list)
            d.aladeltas.add(new float[]{ g.x, g.y, g.z, g.rot, g.state, g.sticks, g.leaves });
        // v14: indice del ala que el jugador tiene puesta en la cabeza
        if (carriedAla != null) {
            int idx = aladelta.list.indexOf(carriedAla);
            d.carriedAlaIdx = idx;
        }
        d.kcal = kcal; d.agua = agua; d.vida = vida;
        d.cantimploraMl = cantimploraMl;
        for (Recolectores.Rec r : recolectores.list)
            d.recolectores.add(new float[]{ r.x, r.y, r.z, r.state, r.caparazones, r.palosLargos, r.ml });
        for (Estructuras.Est e : estructuras.list) {
            float[] f = new float[17];
            f[0] = e.x; f[1] = e.y; f[2] = e.z; f[3] = e.rot; f[4] = e.kind;
            for (int i = 0; i < Estructuras.SLOTS; i++) { f[5 + i * 2] = e.slotKind[i]; f[6 + i * 2] = e.slotT[i]; }
            f[13] = e.state;
            for (int i = 0; i < 3; i++) f[14 + i] = e.have[i];
            d.estructuras.add(f);
        }
        // Mushrooms y mapMarks usan listas administradas por el render: rapidas, se hacen aca.
        d.soak = mushrooms.soak;
        d.mushrooms = mushrooms.export(logs.list);
        for (float[] m : mapMarks) d.mapMarks.add(new float[]{ m[0], m[1], m.length >= 3 ? m[2] : 0f });
        // Los maps concurrentes del mundo 3D (overrides/broken/planted/heat), el agua y el
        // snapshot del mundo 2D se serializan en saveData(), que corre en el hilo saver.
        return d;
    }

    /** Guarda la partida. sync = true escribe ahora (pausa, salir); false lo escribe el hilo de fondo. */
    void saveNow(boolean sync) {
        if (state != State.PLAYING || world == null) return;
        final SaveGame.Data d;
        try { d = capture(); }                     // copia del estado (rapida); lo caro va a otro hilo
        catch (Throwable t) { Gdx.app.error("save", "no se pudo armar la partida", t); return; }
        final WorldAI aiRef = worldAI;             // solo asignaciones, no tocan nada
        final World wRef = world;
        // Usa el thumbnail cacheado si existe, sino captura ahora.
        final byte[] thumb = (thumbCache != null) ? thumbCache : captureThumbBytes();
        final byte[] deco  = capsulas.export();
        final byte[] deco2 = buildDeco2();
        if (sync) saveData(d, aiRef, wRef, thumb, deco, deco2);
        else saver.submit(() -> saveData(d, aiRef, wRef, thumb, deco, deco2));
    }

    /** Blob compuesto: [len][capsulasSum][len][escombros]. El len es un int big-endian. */
    byte[] buildDeco2() {
        try {
            byte[] a = capsulasSum.export();
            byte[] b = escombrosMet.export();
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream o = new java.io.DataOutputStream(bo);
            if (a != null && a.length > 0) { o.writeInt(a.length); o.write(a); }
            if (b != null && b.length > 0) { o.writeInt(b.length); o.write(b); }
            o.flush();
            return bo.toByteArray();
        } catch (Throwable t) { return new byte[0]; }
    }

    /** Captura el framebuffer actual en un PNG chico (256x160). Debe llamarse desde el hilo GL. */
    byte[] captureThumbBytes() {
        try {
            int w = Gdx.graphics.getBackBufferWidth();
            int h = Gdx.graphics.getBackBufferHeight();
            if (w <= 0 || h <= 0) return null;
            com.badlogic.gdx.graphics.Pixmap pm =
                com.badlogic.gdx.graphics.Pixmap.createFromFrameBuffer(0, 0, w, h);
            com.badlogic.gdx.graphics.Pixmap raw =
                new com.badlogic.gdx.graphics.Pixmap(256, 160, com.badlogic.gdx.graphics.Pixmap.Format.RGBA8888);
            raw.setBlending(com.badlogic.gdx.graphics.Pixmap.Blending.None);
            raw.drawPixmap(pm, 0, 0, w, h, 0, 0, 256, 160);
            // OpenGL devuelve el framebuffer con el origen abajo: hacemos el flip vertical
            // copiando fila por fila al reves en otro pixmap.
            com.badlogic.gdx.graphics.Pixmap sm =
                new com.badlogic.gdx.graphics.Pixmap(256, 160, com.badlogic.gdx.graphics.Pixmap.Format.RGBA8888);
            sm.setBlending(com.badlogic.gdx.graphics.Pixmap.Blending.None);
            for (int yy = 0; yy < 160; yy++) {
                sm.drawPixmap(raw, 0, yy, 256, 1, 0, 159 - yy, 256, 1);
            }
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream(32 * 1024);
            com.badlogic.gdx.graphics.PixmapIO.writePNG(
                new com.badlogic.gdx.files.FileHandle(new java.io.File("/dev/null")) {
                    @Override public java.io.OutputStream write(boolean append) {
                        return bo;
                    }
                }, sm);
            pm.dispose(); raw.dispose(); sm.dispose();
            return bo.toByteArray();
        } catch (Throwable t) {
            return null;
        }
    }

    /** Corre SIEMPRE en el hilo saver (o en pause() de Android, que ya no renderiza).
     *  Toda la serializacion pesada vive aca: el blob del mundo 2D y el encode binario. */
    void saveData(SaveGame.Data d, WorldAI aiRef, World wRef, byte[] thumb, byte[] deco) {
        saveData(d, aiRef, wRef, thumb, deco, null);
    }

    void saveData(SaveGame.Data d, WorldAI aiRef, World wRef, byte[] thumb, byte[] deco, byte[] deco2) {
        try {
            // mundo 3D: maps concurrentes, con lock propio. Corre en saver, no en render.
            if (wRef != null) {
                java.util.Map<Long, float[]> br = wRef.exportBroken();
                d.brokenKeys = new long[br.size()];
                d.brokenVals = new float[br.size()][];
                int i = 0;
                for (java.util.Map.Entry<Long, float[]> e : br.entrySet()) {
                    d.brokenKeys[i] = e.getKey(); d.brokenVals[i] = e.getValue(); i++;
                }
                java.util.Map<Long, float[]> pl = wRef.exportPlanted();
                d.plantedKeys = new long[pl.size()];
                d.plantedVals = new float[pl.size()][];
                int pi = 0;
                for (java.util.Map.Entry<Long, float[]> e : pl.entrySet()) {
                    d.plantedKeys[pi] = e.getKey(); d.plantedVals[pi] = e.getValue(); pi++;
                }
                d.pending = wRef.exportPending();
                d.heat = wRef.exportHeat();
                java.util.Map<Long, byte[]> ov = wRef.exportOverrides();
                d.overrideKeys = new long[ov.size()];
                d.overrideVals = new byte[ov.size()][];
                int j = 0;
                for (java.util.Map.Entry<Long, byte[]> e : ov.entrySet()) {
                    d.overrideKeys[j] = e.getKey(); d.overrideVals[j] = e.getValue(); j++;
                }
            }
            // agua: misma idea, hash concurrente.
            d.waterKeys = water.exportKeys();
            d.waterVals = water.exportVals();
            // mundo 2D: snapshot binario, bajo lock del WorldAI (pausa el tick de la IA, no el render).
            if (aiRef != null) d.worldAIBlob = aiRef.exportSnapshot();
            // encode + IO: siempre en saver.
            writeSave(SaveGame.encode(d), thumb, deco, deco2);
        } catch (Throwable t) { Gdx.app.error("save", "no se pudo codificar la partida", t); }
    }

    /** Guarda en el hilo de guardado y recien despues cierra, sin congelar la pantalla. */
    void saveAndExit() {
        exiting = true;
        if (state != State.PLAYING || world == null) { Gdx.app.exit(); return; }
        final SaveGame.Data d;
        try { d = capture(); }
        catch (Throwable t) { Gdx.app.error("save", "no se pudo armar la partida", t); Gdx.app.exit(); return; }
        final WorldAI aiRef = worldAI;
        final World wRef = world;
        // Thumbnail cacheado, NO glReadPixels en el hilo GL. Si no hay cache, sale sin PNG.
        final byte[] thumb = thumbCache;
        final byte[] deco  = capsulas.export();
        final byte[] deco2 = buildDeco2();
        // Guardar en el saver, pero NO esperar: salir del juego YA.
        saver.submit(() -> saveData(d, aiRef, wRef, thumb, deco, deco2));
        Gdx.app.exit();
    }

    /** Escribe a un temporal y lo renombra: si se corta a la mitad queda la partida anterior intacta. */
    /** Rota los slots y escribe el nuevo save en slot 1. El thumbnail va en PNG aparte. */
    void writeSave(byte[] data, byte[] thumb, byte[] deco) { writeSave(data, thumb, deco, null); }

    void writeSave(byte[] data, byte[] thumb, byte[] deco, byte[] deco2) {
        synchronized (saveLock) {
            try {
                java.io.File base = new java.io.File(Gdx.files.getLocalStoragePath());
                // el selector de partidas elige el slot: no hay rotacion, se sobrescribe el activo
                java.io.File dst = SaveManager.datFile(base, saveSlot);
                java.io.File tmp = new java.io.File(dst.getPath() + ".tmp");
                java.io.FileOutputStream out = new java.io.FileOutputStream(tmp);
                try { out.write(data); out.getFD().sync(); } finally { out.close(); }
                if (!tmp.renameTo(dst)) {
                    dst.delete();
                    if (!tmp.renameTo(dst)) throw new java.io.IOException("no se pudo renombrar el guardado");
                }
                if (thumb != null && thumb.length > 0) {
                    java.io.File pdst = SaveManager.pngFile(base, saveSlot);
                    java.io.FileOutputStream pout = new java.io.FileOutputStream(pdst);
                    try { pout.write(thumb); pout.getFD().sync(); } finally { pout.close(); }
                }
                if (deco != null && deco.length > 0) {
                    java.io.File ddst = SaveManager.decoFile(base, saveSlot);
                    java.io.FileOutputStream dout = new java.io.FileOutputStream(ddst);
                    try { dout.write(deco); dout.getFD().sync(); } finally { dout.close(); }
                }
                if (deco2 != null && deco2.length > 0) {
                    java.io.File ddst2 = SaveManager.deco2File(base, saveSlot);
                    java.io.FileOutputStream dout2 = new java.io.FileOutputStream(ddst2);
                    try { dout2.write(deco2); dout2.getFD().sync(); } finally { dout2.close(); }
                }
            } catch (Throwable t) {
                Gdx.app.error("save", "no se pudo guardar", t);
            }
        }
    }


    /** Escribe una linea al log. Corre SOLO en el hilo `saver`. */
    void writeRenderDiag(float sim, float prep, float draw, float ui, int fps) {
        try {
            java.io.File dir = GameActivity.logDir;
            if (dir == null) return;
            dir.mkdirs();
            java.io.File f = new java.io.File(dir, "render_diag.txt");
            boolean truncate = diagFirstWrite;
            diagFirstWrite = false;
            java.io.FileWriter fw = new java.io.FileWriter(f, !truncate);
            try {
                fw.write(String.format(java.util.Locale.US,
                    "%d sim=%.2f prep=%.2f draw=%.2f ui=%.2f fps=%d\n",
                    System.currentTimeMillis(), sim, prep, draw, ui, fps));
            } finally { fw.close(); }
        } catch (Throwable ignored) {}
    }

    @Override
    public void pause() { if (!exiting) saveNow(true); }   // ciclo de vida de Android: tiene que ser sincrono

    /** Al volver de la pantalla de ajustes (o de cualquier otra Activity), recarga
     *  settings.txt y aplica los cambios que se pueden cambiar en vivo. */
    @Override
    public void resume() {
        Settings.load();
        int rd = Math.max(2, Math.min(MAX_RADIUS, Settings.renderDistance));
        if (rd != RADIUS) {
            RADIUS = rd;
            streamMore = true;      // dispara re-streaming del proximo frame
            streamT = 999f;
        }
    }

    @Override
    public void dispose() {
        // frenar el WorldAI primero: su thread es daemon del proceso Android, que NO
        // muere cuando se destruye la Activity. Sin esto, cada recreate dejaba un
        // WorldAI zombie corriendo la simulacion completa al 100% de un core.
        if (worldAI != null) { worldAI.stop(); worldAI = null; }
        saver.shutdown();
        for (Texture t : new Texture[]{ uiBookBg, uiPageFogata, uiPageRefugio, uiPageCarro, uiPageAladelta,
                uiBtnClose, uiBtnArrowL, uiBtnArrowR, uiBtnPlace,
                uiIconStick, uiIconStone, uiIconLeaf, uiIconBigLeaf, uiIconLamina, uiPageRecolector,
                uiIconCaparazon, uiIconTela, uiIconCantimplora,
                uiHbSlot, uiHbSlotSel,
                uiToolKnife, uiToolAxe, uiToolPickaxe, uiToolHammer, uiToolPala, uiToolLanza, uiToolHands,
                uiBtnPause, uiBtnBag, uiBtnBook, uiBtnMap, uiBtnDpad, uiBtnJump, uiBtnSprint, iconPlay, iconDoorOut, hudReqKnife, hudReqAxe, hudReqPickaxe, hudReqHammer, hudReqPala, hudReqLanza, hudReqHands })
            if (t != null) t.dispose();
        for (Texture t : uiPageTex) if (t != null) t.dispose();
        for (Texture t : uiItem) if (t != null) t.dispose();
        for (Texture t : uiBuild) if (t != null) t.dispose();
        if (uiPix != null) uiPix.dispose();
        if (uiDot != null) uiDot.dispose();
        for (Texture t : uiCatTex) if (t != null) t.dispose();
        for (Texture t : new Texture[]{ uiIconLongStick, uiIconFibers, uiIconFlint, uiIconTorch }) if (t != null) t.dispose();
        if (mapMesh != null) mapMesh.dispose();
        if (rainLoopId >= 0 && sRainLoop != null) sRainLoop.stop(rainLoopId);
        if (fireLoopId >= 0 && sFireLoop != null) sFireLoop.stop(fireLoopId);
        for (Sound so : new Sound[]{ sStepGrass, sStepWood, sStepStone, sChopTree, sCutLog,
                sMineStone, sBreakStone, sBreakBush, sBreakRock, sSlimeHit, sSlimeJump,
                sPlaceWood, sPlaceBar, sFireLoop, sRainLoop, sTreeFall, sCroak, sDrink, sEat, sFillWater, sTurtleHit, sTurtleDeath,
                sHitDirt, sHitStone, sHitBush, sHitHand, sThrowSpear,
                sSpearImpact, sWindLoop, sHowl, sBite, sBoom, sReentry,
                sAlarm, sCabinHum, sHullCreak, sImpact, sDoorKnock, sDoorClang, sBookOpen, sBookClose, sPageFlip, sUiClick, sCraftOk })
            if (so != null) so.dispose();
        super.dispose();
    }

    /** Toque con la mochila abierta. Tap en un monton -> lo lleva al plato. Tap en el plato -> devuelve. Tap en la rueda -> craftea. */
    /** Cambia la seleccion de la mochila y sincroniza la mano visual. */
    void setBagSel(int id) {
        bagSel = id;
        hands.pickUp(id, bag);
        if (id >= 0) say(Inventory.name(id) + " en mano");
        else say("Soltado");
    }

    /** Toque con la mochila abierta. Flujo nuevo:
     *   - tap en un monton o herramienta -> la agarra (bagSel)
     *   - tap en el mismo -> la suelta
     *   - tap en otro monton -> cambia la seleccion
     *   - tap en el plato -> la pone al plato
     *   - tap en la hotbar -> la asigna a ese slot */
    void bagTap(int sx, int sy) {
        if (bagT < 0.6f) return;
        float xb = sx, yb = Gdx.graphics.getHeight() - sy;
        // hotbar
        for (int i = 0; i < inv.hotbar.length; i++) {
            float hbx = hbX + i * (hbSlotSize + hbGap);
            if (xb >= hbx && xb <= hbx + hbSlotSize && yb >= hbY && yb <= hbY + hbSlotSize) {
                handleHotbarTap(i);
                return;
            }
        }
        // rueda de craftear
        if (plateMatchesRecipe && hands.phase == BagHands.IDLE
                && inCircle(xb, yb, craftBtnCx, craftBtnCy, craftBtnR)) {
            if (!bag.plateItems.isEmpty()) {
                int result = inv.applyPlateCraft(bag.plateItems);
                if (result >= 0) {
                    bag.plateItems.clear();
                    hands.startCraftAnimation();
                    swing = 1f; bagPulse = 1f;
                    say(toolName(result) + " creado");
                }
            }
            return;
        }
        // raycast al paño
        com.badlogic.gdx.math.collision.Ray r = cam.getPickRay(sx, sy);
        int id = -1, toolHit = -1;
        boolean hitPlate = false;
        if (r.direction.y < -1e-3f) {
            float t = (-PlayerModel.EYE_HEIGHT - r.origin.y) / r.direction.y;
            float hx = r.origin.x + r.direction.x * t, hz = r.origin.z + r.direction.z * t;
            float u = -hx * MathUtils.cos(yaw) + hz * MathUtils.sin(yaw);
            float v =  hx * MathUtils.sin(yaw) + hz * MathUtils.cos(yaw);
            float du = u - BagModel.PLATE_UV[0], dv = v - BagModel.PLATE_UV[1];
            if (du * du + dv * dv < BagModel.PLATE_R * BagModel.PLATE_R * 1.2f) hitPlate = true;
            if (!hitPlate) {
                id = bag.pick(u, v, inv);
                if (id < 0) toolHit = bag.pickTool(u, v, inv);
            }
        }
        // plato
        if (hitPlate) {
            if (bagSel >= 0 && inv.count[bagSel] > 0) {
                if (bag.plateItems.size() >= 6) { say("El plato esta lleno"); return; }
                bag.plateLocal(plateLocal);
                hands.depositToPlate(bagSel, bag, plateLocal);
                bagSel = -1;
                return;
            }
            if (!bag.plateItems.isEmpty()) { returnPlateToInv(); say("Plato vaciado"); }
            return;
        }
        // monton o herramienta: agarra / suelta / cambia
        int picked = (id >= 0) ? id : toolHit;
        if (picked >= 0) {
            if (bagSel == picked) setBagSel(-1);
            else                   setBagSel(picked);
            return;
        }
        // toque en el paño vacio: suelta lo que tengas
        if (bagSel >= 0) setBagSel(-1);
    }

    /** Devuelve al inventario todo lo que hay en el plato. */
    void returnPlateToInv() {
        for (int id : bag.plateItems) inv.count[id]++;
        bag.plateItems.clear();
    }

    /** Chequea si el plato completa una receta. Llamado cada frame. */
    void updatePlateMatch() {
        plateMatchesRecipe = false;
        if (bag.plateItems.isEmpty()) return;
        int n = bag.plateItems.size();
        int[] ids = new int[n];
        for (int i = 0; i < n; i++) ids[i] = bag.plateItems.get(i);
        plateMatchesRecipe = inv.craftPlate(ids, n) >= 0;
    }

    /** Empaqueta (upright, fixed) en un solo float para no cambiar el layout del save. */
    static float uprightFlag(boolean upright, boolean fixed) {
        return (upright ? 1f : 0f) + (fixed ? 0.5f : 0f);
    }

    static String toolName(int id) {
        switch (id) {
            case Inventory.KNIFE: return "Cuchillo";
            case Inventory.AXE: return "Hacha";
            case Inventory.PICKAXE: return "Pico";
            case Inventory.HAMMER: return "Martillo";
            case Inventory.PALA: return "Pala";
            case Inventory.LANZA: return "Lanza";
            default: return "Manos";
        }
    }

    /** Botón de la pantalla: siguiente herramienta que tengas. */
    void cycleTool() {
        inv.cycleTool();
        say(toolName(inv.tool) + " equipado");
    }

    void findTarget(float vp) {
        float cp = MathUtils.cos(vp);
        float dx = MathUtils.sin(yaw) * cp, dy = MathUtils.sin(vp), dz = MathUtils.cos(yaw) * cp;
        aimProp = world.raycastProp(playerPos.x, playerPos.y, playerPos.z, dx, dy, dz, REACH);
        aimSlime = slimes.raycast(playerPos.x, playerPos.y, playerPos.z, dx, dy, dz, REACH + 0.3f);
        aimSlimeT = aimSlime != null ? slimes.hitT : 1e9f;
        aimFire = fires.raycast(playerPos.x, playerPos.y, playerPos.z, dx, dy, dz, REACH);
        aimFireT = aimFire != null ? fires.hitT : 1e9f;
        aimCocina = cocinas.raycast(playerPos.x, playerPos.y, playerPos.z, dx, dy, dz, REACH + 0.4f);
        aimCocinaT = aimCocina != null ? cocinas.hitT : 1e9f;
        aimBrocheta = brochetas.raycast(playerPos.x, playerPos.y, playerPos.z, dx, dy, dz, REACH + 0.2f);
        aimBrochetaT = aimBrocheta != null ? brochetas.hitT : 1e9f;
        aimShelter = shelters.raycast(playerPos.x, playerPos.y, playerPos.z, dx, dy, dz, REACH + 0.3f);
        aimShelterT = aimShelter != null ? shelters.hitT : 1e9f;
        aimCart = carts.raycast(playerPos.x, playerPos.y, playerPos.z, dx, dy, dz, REACH + 0.4f);
        aimCartT = aimCart != null ? carts.hitT : 1e9f;
        aimAla = aladelta.raycast(playerPos.x, playerPos.y, playerPos.z, dx, dy, dz, REACH + 0.6f);
        aimAlaT = aimAla != null ? aladelta.hitT : 1e9f;
        aimLobo = lobos.raycast(playerPos.x, playerPos.y, playerPos.z, dx, dy, dz, REACH + 0.5f);
        aimLoboT = 1e9f;
        if (aimLobo != null) {
            float ldx = World.wrapD(aimLobo.x - playerPos.x);
            float ldy = aimLobo.y + 0.45f - playerPos.y;
            float ldz = World.wrapD(aimLobo.z - playerPos.z);
            aimLoboT = (float) Math.sqrt(ldx*ldx + ldy*ldy + ldz*ldz);
        }
        aimNativo = nativos.raycast(playerPos.x, playerPos.y, playerPos.z, dx, dy, dz, REACH + 0.5f);
        aimNativoT = 1e9f;
        if (aimNativo != null) {
            float ndx = World.wrapD(aimNativo.x - playerPos.x);
            float ndy = aimNativo.y + 0.95f - playerPos.y;
            float ndz = World.wrapD(aimNativo.z - playerPos.z);
            aimNativoT = (float) Math.sqrt(ndx*ndx + ndy*ndy + ndz*ndz);
        }
        aimDeer = deer.raycast(playerPos.x, playerPos.y, playerPos.z, dx, dy, dz, REACH + 0.5f);
        aimDeerT = 1e9f;
        if (aimDeer != null) {
            float ddx = World.wrapD(aimDeer.x - playerPos.x);
            float ddy = aimDeer.y + 0.7f - playerPos.y;
            float ddz = World.wrapD(aimDeer.z - playerPos.z);
            aimDeerT = (float) Math.sqrt(ddx*ddx + ddy*ddy + ddz*ddz);
        }
        aimCritter = critters.raycast(playerPos.x, playerPos.y, playerPos.z, dx, dy, dz, REACH + 0.2f);
        aimFrog = frogs.raycast(playerPos.x, playerPos.y, playerPos.z, dx, dy, dz, REACH + 0.2f);
        aimTortuga = tortugas.raycast(playerPos.x, playerPos.y, playerPos.z, dx, dy, dz, REACH + 0.2f);
        aimRecolector = recolectores.raycast(playerPos.x, playerPos.y, playerPos.z, dx, dy, dz, REACH + 1.2f);
        aimRecolectorT = aimRecolector != null ? recolectores.hitT : 1e9f;
        aimEstructura = estructuras.raycast(playerPos.x, playerPos.y, playerPos.z, dx, dy, dz, REACH + 1.2f);
        aimEstructuraT = aimEstructura != null ? estructuras.hitT : 1e9f;
        aimCapsula = capsulasSum.raycast(playerPos.x, playerPos.y, playerPos.z, dx, dy, dz, REACH + 0.5f);
        aimCapsulaT = 1e9f;
        if (aimCapsula != null) {
            float cdx = World.wrapD(aimCapsula.x - playerPos.x);
            float cdy = aimCapsula.y + 0.55f - playerPos.y;
            float cdz = World.wrapD(aimCapsula.z - playerPos.z);
            aimCapsulaT = (float) Math.sqrt(cdx * cdx + cdy * cdy + cdz * cdz);
        }
        aimCritterT = 1e9f;
        if (aimCritter != null) {
            float cdx = World.wrapD(aimCritter.x - playerPos.x);
            float cdy = aimCritter.y - playerPos.y;
            float cdz = World.wrapD(aimCritter.z - playerPos.z);
            aimCritterT = (float) Math.sqrt(cdx*cdx + cdy*cdy + cdz*cdz);
        }
        aimTree = world.raycastTree(playerPos.x, playerPos.y, playerPos.z, dx, dy, dz, REACH + 0.4f);
        aimLog = logs.raycast(playerPos.x, playerPos.y, playerPos.z, dx, dy, dz, REACH + 0.3f, groundTerr);
        aimLogT = aimLog != null ? logs.hitT : INF;
        aimBlock = world.raycastBlock(playerPos.x, playerPos.y, playerPos.z, dx, dy, dz, REACH + 0.3f);
        updateMapAim();
    }

    void updateMapAim() {
        mapAimIdx = -1;
        if (!mapOpen || mapMarks.isEmpty()) return;
        float ax, az;
        if (aimTree != null && aimTree.dist < REACH + 2f) { ax = aimTree.x; az = aimTree.z; }
        else if (aimProp != null && aimProp.dist < REACH + 2f) {
            float cp = MathUtils.cos(lastVp);
            ax = playerPos.x + MathUtils.sin(yaw) * cp * aimProp.dist;
            az = playerPos.z + MathUtils.cos(yaw) * cp * aimProp.dist;
        } else return;
        float bd = 16f;
        for (int i = 0; i < mapMarks.size(); i++) {
            float[] m = mapMarks.get(i);
            float ddx = World.wrapD(m[0] - ax), ddz = World.wrapD(m[1] - az);
            float d2 = ddx * ddx + ddz * ddz;
            if (d2 < bd) { bd = d2; mapAimIdx = i; }
        }
    }

    /** Un toque con pico sobre un bloque suma progreso. Si cambia de bloque, resetea. */
void tapBlock(World.BlockHit h) {
        if (h == null || h.block == World.BEDROCK) return;
        boolean isStone = h.block == World.STONE || World.isRamp(h.block);
        boolean isDirt  = h.block == World.DIRT || h.block == World.GRASS;
        float bx = h.wx + 0.5f, by = h.y + 0.5f, bz = h.wz + 0.5f;
        if (isStone) {
            if (inv.tool != Inventory.PICKAXE) {
                playSoundAt(sHitHand, bx, by, bz, 0.5f, 1.0f);
                say(inv.count[Inventory.PICKAXE] > 0 ? "Equipa el pico para minar" : "Necesitas un pico para minar");
                return;
            }
            playSoundAt(sHitStone, bx, by, bz, 0.55f, 0.95f + (rng.nextFloat() - 0.5f) * 0.1f);
        } else if (isDirt) {
            if (inv.tool != Inventory.PALA) {
                playSoundAt(sHitHand, bx, by, bz, 0.5f, 1.0f);
                say(inv.count[Inventory.PALA] > 0 ? "Equipa la pala para excavar" : "Necesitas una pala para excavar tierra");
                return;
            }
            playSoundAt(sHitDirt, bx, by, bz, 0.6f, 0.95f + (rng.nextFloat() - 0.5f) * 0.1f);
        } else {
            say("Eso no se puede excavar");
            return;
        }
        if (miningHit == null || miningHit.wx != h.wx || miningHit.y != h.y || miningHit.wz != h.wz) {
            miningHit = h;
            miningT = 0f;
        }
        miningT += PROGRESS_PER_TAP;
        if (devMode) miningT = 1000f;   // dev: un toque rompe el bloque
        timeSinceLastTap = 0f;
        swing = 1f;
        {
            float[] bc2 = World.blockColor(h.block);
            debris.spawnAstillas(h.wx + 0.5f, h.y + 0.5f, h.wz + 0.5f, bc2[0], bc2[1], bc2[2], 4);
        }
        float hardness = isDirt ? DIRT_HARDNESS : STONE_HARDNESS;
        if (miningT >= hardness) {
            float[] bc = World.blockColor(h.block);
            world.breakBlock(h.wx, h.y, h.wz);
            romperPropsSobreBloque(h.wx, h.y, h.wz);
            debris.spawn(h.wx, h.y, h.wz, bc[0], bc[1], bc[2], groundTerr);
            Sound snd = isDirt ? sBreakBush : sBreakStone;
            playSoundAt(snd, bx, by, bz, 0.85f, 0.95f + (rng.nextFloat() - 0.5f) * 0.1f);
            rebuildAround(h.wx, h.wz);
            miningHit = null; miningT = 0f;
        }
    }

    /** Rompe todos los props apoyados sobre el bloque (wx,y,wz). Arboles caen como talados. */
    void romperPropsSobreBloque(int wx, int y, int wz) {
        if (world == null) return;
        java.util.ArrayList<World.PropHit> props = world.propsSobreBloque(wx, y, wz);
        for (World.PropHit h : props) {
            if (h.type == World.PROP_TREE) {
                World.TreeHit t = world.armarTreeHit(h.ciRaw, h.cjRaw);
                if (t == null) continue;
                float ddx = World.wrapD(t.x - playerPos.x);
                float ddz = World.wrapD(t.z - playerPos.z);
                float dl = (float) Math.sqrt(ddx * ddx + ddz * ddz);
                if (dl < 1e-3f) { ddx = 1f; ddz = 0f; dl = 1f; }
                ddx /= dl; ddz /= dl;
                if (trees.requested.add(t.key())) requestTreeMesh(t);
                trees.queueFall(t, ddx, ddz, spawnLogs(t, ddx, ddz));
                playSoundAt(sTreeFall, t.x, t.baseY + 1f, t.z, 0.6f, 0.95f);
                world.breakProp(t, (float) playTime);
                rebuildChunk(t.chunkX, t.chunkZ);
                aimTree = null;
            } else {
                // Arbusto, helecho, hongo silvestre, roca chica: se rompe y listo.
                world.breakProp(h, (float) playTime);
                rebuildChunk(h.chunkX, h.chunkZ);
            }
        }
    }

    void doHit() {
        if (state != State.PLAYING || world == null || paused || bagOpen || mapOpen || nbMode != NB_NONE || sleepPhase != 0) return;
        if (inv.tool == Inventory.LANZA && inv.count[Inventory.LANZA] > 0) {
            throwLanza();
            return;
        }
        if (inv.tool == Inventory.MANIPULADOR && inv.count[Inventory.MANIPULADOR] > 0) {
            usarManipulador();
            return;
        }
        findTarget(lastVp);                                   // objetivo fresco justo al golpear
        // Slime adherido a la cabeza: cada tap le pega. Al 4to, vuela.
        if (slimeAdherido != null) {
            swing = 1f;
            boolean soltado = slimes.golpearAdherido(slimeAdherido);
            playSoundAt(sSlimeHit, playerPos.x, playerPos.y, playerPos.z, 0.7f, 1.0f);
            if (soltado) {
                float dx = MathUtils.sin(yaw);
                float dz = MathUtils.cos(yaw);
                slimes.soltar(slimeAdherido, dx, dz);
                slimes.list.add(slimeAdherido);
                slimeAdherido = null;
                say("Slime fuera");
            }
            return;
        }
        // capsula de suministro: tap para abrirla, o golpear con el pico para romperla
        if (aimCapsula != null && aimCapsulaT < REACH + 0.5f) {
            if (inv.tool == Inventory.PICKAXE && inv.count[Inventory.PICKAXE] > 0) {
                // golpe con pico -> daña, y al romperla suelta chatarra
                boolean rota = capsulasSum.damage(aimCapsula, 8f);
                swing = 1f;
                playSoundAt(sMineStone, aimCapsula.x, aimCapsula.y + 0.5f, aimCapsula.z,
                            0.7f, 0.9f + (rng.nextFloat() - 0.5f) * 0.15f);
                {
                    float[] bc = new float[]{ 0.55f, 0.57f, 0.62f };
                    debris.spawnAstillas(aimCapsula.x, aimCapsula.y + 0.6f, aimCapsula.z, bc[0], bc[1], bc[2], 5);
                }
                if (rota) {
                    int met = 2 + rng.nextInt(3);
                    int ele = 1 + rng.nextInt(2);
                    inv.count[Inventory.METAL] += met;
                    inv.count[Inventory.ELECTRONICA] += ele;
                    bagPulse = 1f;
                    say("+" + met + " metal, +" + ele + " electronica");
                    aimCapsula = null;
                }
            } else if (!aimCapsula.looted) {
                if (capsulasSum.triggerOpen(aimCapsula)) {
                    playSoundAt(sPlaceBar, aimCapsula.x, aimCapsula.y + 0.5f, aimCapsula.z, 0.7f, 1.6f);
                    swing = 1f;
                    say("Abriendo capsula");
                }
            }
            return;
        }
        // recolector: tap contextual con distancia generosa, siempre antes que el resto
        if (aimRecolector != null && aimRecolectorT < REACH + 1.2f) {
            interactRecolector(aimRecolector);
            return;
        }
        if (aimEstructura != null && aimEstructuraT < REACH + 1.2f) {     // secadero de carne
            dev.interactEstructura(aimEstructura);
            return;
        }

        swing = 1f; aimFlash = 1f;
        final int tool = inv.tool;
        final boolean sharp = tool == Inventory.KNIFE || tool == Inventory.AXE;    // con filo: daña slimes y corta más rápido

        // lo más cercano sobre la mirilla
        float dSh = aimShelter != null ? aimShelterT : INF;
        float dCa = aimCart != null ? aimCartT : INF;
        float dFi = aimFire != null ? aimFireT : INF;
        float dLg = aimLog != null ? aimLogT : INF;
        float dSl = aimSlime != null ? aimSlimeT : INF;
        float dTr = aimTree != null ? aimTree.dist : INF;
        float dPr = aimProp != null ? aimProp.dist : INF;
        float dBl = aimBlock != null ? aimBlock.dist : INF;
        float dCr = aimCritter != null ? aimCritterT : INF;
        float dBr = aimBrocheta != null ? aimBrochetaT : INF;
        float dCo = aimCocina != null ? aimCocinaT : INF;
        float m = Math.min(Math.min(Math.min(Math.min(dSh, dCa), Math.min(dFi, dLg)), Math.min(dSl, dTr)),
                           Math.min(Math.min(Math.min(Math.min(dPr, dBl), dCr), dBr), dCo));
        if (m >= INF) return;

        float dNa = aimNativo != null ? aimNativoT : INF;
        float dLo = aimLobo != null ? aimLoboT : INF;
        float dDe = aimDeer != null ? aimDeerT : INF;
        float dAl = aimAla != null ? aimAlaT : INF;
        if (dDe < m && dDe < dAl && dDe < dLo) {
            hitDeer(aimDeer, tool);
            return;
        }
        if (dNa < m && dNa < dAl && dNa < dLo && dNa < dDe) {
            hitNativo(aimNativo, tool);
            return;
        }
        if (dLo < m && dLo < dAl) {
            hitLobo(aimLobo, tool);
            return;
        }
        if (dAl < m) {
            interactAla(aimAla);
            return;
        }
        if (aimTortuga != null) {
            swing = 1f;
            if (aimTortuga.dead) {
                if (aimTortuga.harvestLeft <= 0) { aimTortuga = null; return; }
                if (inv.tool != Inventory.KNIFE && inv.tool != Inventory.AXE) {
                    say("Necesitas cuchillo o hacha para despiezar");
                    aimTortuga = null;
                    return;
                }
                // 4 golpes: paso 0,1,2 -> SMALL (3). paso 3 -> CAPARAZON. Total 3 small + 1 caparazon.
                int paso = 4 - aimTortuga.harvestLeft;
                aimTortuga.harvestLeft--;
                if (paso == 3) {
                    inv.add(Inventory.CAPARAZON_TORTUGA, 1);
                    say("Caparazon de tortuga");
                } else {
                    inv.add(Inventory.MEAT_SMALL, 1);
                    say("Carne de tortuga");
                }
                bagPulse = 1f;
                playSoundAt(sHitHand, aimTortuga.x, aimTortuga.y + 0.2f, aimTortuga.z, 0.55f, 1.1f);
                if (aimTortuga.harvestLeft <= 0) say("Cadaver despiezado");
                aimTortuga = null;
                return;
            }
            if (inv.tool != Inventory.KNIFE && inv.tool != Inventory.AXE) {
                playSoundAt(sHitHand, aimTortuga.x, aimTortuga.y + 0.2f, aimTortuga.z, 0.4f, 1.0f);
                say("Necesitas cuchillo o hacha");
                aimTortuga = null;
                return;
            }
            float ddx = World.wrapD(aimTortuga.x - playerPos.x);
            float ddz = World.wrapD(aimTortuga.z - playerPos.z);
            float dl = (float) Math.sqrt(ddx*ddx + ddz*ddz);
            if (dl < 0.01f) dl = 1f;
            boolean murio = tortugas.damage(aimTortuga, 3f, ddx/dl, ddz/dl);
            playSoundAt(sHitHand, aimTortuga.x, aimTortuga.y + 0.2f, aimTortuga.z, 0.5f, 0.85f + (rng.nextFloat()-0.5f)*0.1f);
            if (murio) say("Tortuga muerta. Segui pegando para despiezarla");
            aimTortuga = null;
            return;
        }
        if (aimFrog != null) {
            boolean murio = frogs.damage(aimFrog, 1f);
            swing = 1f;
            playSoundAt(sHitHand, aimFrog.x, aimFrog.y + 0.2f, aimFrog.z, 0.5f, 1.30f + (rng.nextFloat() - 0.5f) * 0.1f);
            if (murio) {
                inv.add(Inventory.ANCA_RANA, 1);
                bagPulse = 1f;
                say("Anca de rana");
            }
            aimFrog = null;
            return;
        }
        if (dCr == m) {
            int tipo = aimCritter.type;
            critters.killType(aimCritter);
            playSoundAt(sHitHand, playerPos.x + MathUtils.sin(yaw)*1.2f, playerPos.y - 0.6f,
                        playerPos.z + MathUtils.cos(yaw)*1.2f, 0.4f, 1.4f);
            if (tipo == Critters.LIZARD) { inv.add(Inventory.LIZARD_MEAT, 1); bagPulse = 1f; }
            aimCritter = null;
            return;
        }
        if (dBl == m) { tapBlock(aimBlock); return; }
        if (dCa == m) { interactCart(aimCart); return; }
        if (dCo == m) { interactCocina(aimCocina); return; }
        if (dBr == m) {
            int id = (aimBrocheta.state == Brochetas.STATE_RAW) ? Inventory.BROCHETA_CRUDA
                    : (aimBrocheta.state == Brochetas.STATE_COOKED) ? Inventory.BROCHETA_COCIDA
                    : Inventory.BROCHETA_QUEMADA;
            inv.add(id, 1);
            brochetas.removeAt(aimBrocheta);
            bagPulse = 1f;
            aimBrocheta = null;
            return;
        }
        if (dSh == m) { interactShelter(aimShelter); return; }
        if (dFi == m) { interactFire(aimFire); return; }
        if (dLg == m) {
            Logs.Log l = aimLog;
            if (inv.tool == Inventory.HAMMER) {
                l.fixed = !l.fixed;
                say(l.fixed ? "Tronco fijado" : "Tronco suelto");
                return;
            }
            if (l.fixed) { say("Esta fijado. Usa un martillo"); return; }
            if (inv.tool == Inventory.AXE) cutLog(l);
            else pickUpLog(l);
            return;
        }

        if (dSl == m) {
            Slimes.Slime s = aimSlime;
            float dx = World.wrapD(s.x - playerPos.x), dz = World.wrapD(s.z - playerPos.z);
            float l = (float) Math.sqrt(dx * dx + dz * dz);
            if (l < 1e-4f) l = 1f;
            dx /= l; dz /= l;
            playSoundAt(sSlimeHit, s.x, s.y + 0.4f, s.z, 0.7f, 0.95f + (rng.nextFloat() - 0.5f) * 0.1f);
            if (!sharp) slimes.bump(s, dx, dz);          // sin filo no le hacés nada
            else if (slimes.damage(s, 1f, dx, dz)) {
                inv.add(Inventory.SLIME, 1 + rng.nextInt(2));
                bagPulse = 1f;
                aimSlime = null;
            }
            return;
        }
        if (dTr == m) { chopTree(aimTree); return; }

        World.PropHit h = aimProp;
        if (h.type == World.PROP_ROCK && h.big) { hitBigRock(h); return; }
        long key = h.key();
        float power = sharp ? 2f : 1f;
        float need = (h.type == World.PROP_BUSH || h.type == World.PROP_VEG || h.type == World.PROP_SAPLING) ? 2f : 3f;
        // astillas del prop golpeado
        {
            float cpA = MathUtils.cos(lastVp);
            float ax = playerPos.x + MathUtils.sin(yaw) * cpA * h.dist;
            float ay = playerPos.y + MathUtils.sin(lastVp) * h.dist;
            float az = playerPos.z + MathUtils.cos(yaw) * cpA * h.dist;
            float cr2 = h.type == World.PROP_ROCK ? 0.45f : 0.20f;
            float cg2 = h.type == World.PROP_ROCK ? 0.45f : 0.55f;
            float cb2 = h.type == World.PROP_ROCK ? 0.48f : 0.18f;
            debris.spawnAstillas(ax, ay, az, cr2, cg2, cb2, 4);
            if (h.type == World.PROP_ROCK) {
                if (inv.tool == Inventory.PICKAXE)
                    playSoundAt(sHitStone, ax, ay, az, 0.55f, 0.95f);
                else
                    playSoundAt(sHitHand, ax, ay, az, 0.5f, 1.0f);
            } else {
                playSoundAt(sHitBush, ax, ay, az, 0.55f, 0.95f + (rng.nextFloat() - 0.5f) * 0.1f);
            }
        }
        if (key == hitKey && hitTimer > 0f) hitCount += power; else hitCount = power;
        hitKey = key; hitTimer = 1.5f;
        if (hitCount >= need) {
            world.breakProp(h, (float) playTime);
            float cpP = MathUtils.cos(lastVp);
            float bxP = playerPos.x + MathUtils.sin(yaw) * cpP * h.dist;
            float byP = playerPos.y + MathUtils.sin(lastVp) * h.dist;
            float bzP = playerPos.z + MathUtils.cos(yaw) * cpP * h.dist;
            playSoundAt(sBreakBush, bxP, byP, bzP, 0.75f, 0.95f + (rng.nextFloat() - 0.5f) * 0.1f);
            if (h.type == World.PROP_BUSH) {
                inv.add(Inventory.LEAF, 2 + rng.nextInt(3));
                if (h.berries) inv.add(Inventory.BERRY, 1 + rng.nextInt(3));
            } else if (h.type == World.PROP_VEG || h.type == World.PROP_SAPLING) {
                // la cantidad crece con el tamano de la planta (las chicas dan al menos 1)
                if (h.kind == World.VEG_SAPLING) {
                    inv.add(Inventory.STICK, vegDrop(1, 2, h.size));
                    inv.add(Inventory.LEAF, vegDrop(2, 3, h.size));
                } else if (h.kind == World.VEG_BROADLEAF) {
                    inv.add(Inventory.BIG_LEAF, vegDrop(2, 3, h.size));
                } else {
                    inv.add(Inventory.BIG_LEAF, vegDrop(1, 3, h.size));
                }
            } else {
                inv.add(Inventory.STONE, 1 + (rng.nextFloat() < 0.35f ? 1 : 0));
            }
            // spawn de bichitos: cucaracha de rocas chicas, catarina de arbolitos
            float cpS = MathUtils.cos(lastVp);
            float bxS = playerPos.x + MathUtils.sin(yaw) * cpS * h.dist;
            float byS = playerPos.y + MathUtils.sin(lastVp) * h.dist;
            float bzS = playerPos.z + MathUtils.cos(yaw) * cpS * h.dist;
            if (h.type == World.PROP_ROCK && !h.big)
                critters.spawnRoach(bxS, byS - 0.05f, bzS, playerPos.x, playerPos.z);
            if (h.type == World.PROP_SAPLING)
                critters.spawnLadybug(bxS, byS + 0.4f, bzS);
            if (h.type == World.PROP_VEG && h.kind == World.VEG_SAPLING)
                critters.spawnLadybug(bxS, byS + 0.4f, bzS);
            bagPulse = 1f;
            hitCount = 0f; hitKey = -1;
            aimProp = null;
            rebuildChunk(h.chunkX, h.chunkZ);
        }
    }

    /** Cantidad que suelta una planta: (min..min+extra-1) * tamano relativo (0.25..1), redondeado y de al menos 1. */
    int vegDrop(int min, int extra, float size) {
        return Math.max(1, Math.round((min + rng.nextInt(extra)) * size));
    }

    /** Roca grande: solo con el pico equipado; los golpes se acumulan hasta que se rompe (con sus satélites). */
    void hitBigRock(World.PropHit h) {
        float cpB2 = MathUtils.cos(lastVp);
        float bxB2 = playerPos.x + MathUtils.sin(yaw) * cpB2 * h.dist;
        float byB2 = playerPos.y + MathUtils.sin(lastVp) * h.dist - 0.05f;
        float bzB2 = playerPos.z + MathUtils.cos(yaw) * cpB2 * h.dist;
        if (inv.tool != Inventory.PICKAXE) {
            float cpHR = MathUtils.cos(lastVp);
            float rxH = playerPos.x + MathUtils.sin(yaw) * cpHR * h.dist;
            float ryH = playerPos.y + MathUtils.sin(lastVp) * h.dist;
            float rzH = playerPos.z + MathUtils.cos(yaw) * cpHR * h.dist;
            playSoundAt(sHitHand, rxH, ryH, rzH, 0.5f, 1.0f);
            say(inv.count[Inventory.PICKAXE] > 0 ? "Equipa el pico para romperla" : "Necesitas un pico para romper esa roca");
            return;
        }
        float cpR = MathUtils.cos(lastVp);
        float rxR = playerPos.x + MathUtils.sin(yaw) * cpR * h.dist;
        float ryR = playerPos.y + MathUtils.sin(lastVp) * h.dist;
        float rzR = playerPos.z + MathUtils.cos(yaw) * cpR * h.dist;
        playSoundAt(sMineStone, rxR, ryR, rzR, 0.75f, 0.95f + (rng.nextFloat() - 0.5f) * 0.1f);
        debris.spawnAstillas(rxR, ryR, rzR, 0.45f, 0.45f, 0.48f, 5);
        long key = h.key();
        Integer c = propHits.get(key);
        int n = (c == null ? 0 : c) + 1;
        if (n < h.need) { propHits.put(key, n); return; }
        propHits.remove(key);
        world.breakProp(h, (float) playTime);
        critters.spawnCentipede(bxB2, byB2, bzB2, playerPos.x, playerPos.z);
        float cpB = MathUtils.cos(lastVp);
        float bxB = playerPos.x + MathUtils.sin(yaw) * cpB * h.dist;
        float byB = playerPos.y + MathUtils.sin(lastVp) * h.dist;
        float bzB = playerPos.z + MathUtils.cos(yaw) * cpB * h.dist;
        playSoundAt(sBreakRock, bxB, byB, bzB, 0.9f, 0.95f + (rng.nextFloat() - 0.5f) * 0.1f);
        int drop = h.rocks >= 2 ? 3 + rng.nextInt(3) : (h.need >= 9 ? 3 + rng.nextInt(2) : 2 + rng.nextInt(2));
        inv.add(Inventory.STONE, drop);
        String extra = "";
        if (rng.nextFloat() < 0.10f) { inv.add(Inventory.LAMINA_PIEDRA, 1); extra = " +1 lamina"; }
        bagPulse = 1f;
        aimProp = null;
        say("+" + drop + " piedras" + extra);
        rebuildChunk(h.chunkX, h.chunkZ);
    }

    /** Arroja la lanza equipada: sale del inventario y vuela como proyectil. */
    /** Manipulador de materia: pick up (bloque -> flotando) o place (flotando -> bloque). */
    void usarManipulador() {
        findTarget(lastVp);
        if (manipFase == 2) {
            // PLACE
            if (aimBlock == null) { say("Apunta a un bloque"); return; }
            int wx = aimBlock.wx + aimBlock.nx;
            int wy = aimBlock.y + aimBlock.ny;
            int wz = aimBlock.wz + aimBlock.nz;
            if (wy < 1 || wy > 254) { say("No se puede ahi"); return; }
            if (world.blockAt(wx, wy, wz) != 0) { say("Ya hay un bloque ahi"); return; }
            world.setOverridePublico(wx, wy, wz, (byte) manipBloque);
            rebuildAround(wx, wz);
            manipBloque = -1;
            manipFase = 3;
            manipAnimT = 0f;
            swing = 1f;
            playSoundAt(sPlaceBar, aimBlock.wx + 0.5f, aimBlock.y + 0.5f, aimBlock.wz + 0.5f, 0.7f, 1.0f);
            return;
        }
        // PICKUP
        if (aimBlock == null || aimBlock.block == World.BEDROCK || aimBlock.block == 0) { say("Apunta a un bloque"); return; }
        manipBloque = aimBlock.block;
        manipOrigenX = aimBlock.wx;
        manipOrigenY = aimBlock.y;
        manipOrigenZ = aimBlock.wz;
        world.breakBlock(manipOrigenX, manipOrigenY, manipOrigenZ);
        rebuildAround(manipOrigenX, manipOrigenZ);
        manipFase = 1;
        manipAnimT = 0f;
        swing = 1f;
        playSoundAt(sMineStone, manipOrigenX + 0.5f, manipOrigenY + 0.5f, manipOrigenZ + 0.5f, 0.6f, 1.2f);
    }

    /** Dispara una flecha desde la posicion del ojo, con velocidad proporcional a la carga. */
    void dispararFlecha() {
        if (inv.count[Inventory.FLECHA] <= 0) return;
        if (inv.count[Inventory.ARCO] <= 0) return;
        float cp = MathUtils.cos(lastVp);
        float dx = MathUtils.sin(yaw) * cp;
        float dy = MathUtils.sin(lastVp);
        float dz = MathUtils.cos(yaw) * cp;
        float vel = com.lexus.umbratum.models.weapons.FlechaProjectil.VEL_MIN
                  + (com.lexus.umbratum.models.weapons.FlechaProjectil.VEL_MAX
                     - com.lexus.umbratum.models.weapons.FlechaProjectil.VEL_MIN) * arcoCharge;
        float x = playerPos.x + dx * 0.7f;
        float y = playerPos.y + dy * 0.7f - 0.05f;
        float z = playerPos.z + dz * 0.7f;
        flechas.throwArrow(x, y, z, dx, dy, dz, vel);
        inv.count[Inventory.FLECHA]--;
        if (inv.count[Inventory.FLECHA] <= 0) inv.refreshHotItem();
        playSoundAt(sThrowSpear, x, y, z, 0.6f, 1.35f + (rng.nextFloat() - 0.5f) * 0.1f);
        swing = 1f; bagPulse = 1f;
    }

    void throwLanza() {
        float cp = MathUtils.cos(lastVp);
        float dx = MathUtils.sin(yaw) * cp, dy = MathUtils.sin(lastVp), dz = MathUtils.cos(yaw) * cp;
        float x = playerPos.x + dx * 0.9f;
        float y = playerPos.y + dy * 0.9f - 0.15f;
        float z = playerPos.z + dz * 0.9f;
        lanzas.throwSpear(x, y, z, dx, dy, dz);
        playSoundAt(sThrowSpear, x, y, z, 0.65f, 1.0f + (rng.nextFloat() - 0.5f) * 0.08f);
        inv.count[Inventory.LANZA]--;
        if (inv.count[Inventory.LANZA] <= 0) inv.tool = -1;
        swing = 1f; bagPulse = 1f;
        say("Lanza arrojada");
    }

    /** Hachazo a un árbol: marca el tronco del lado desde donde pegás; al último golpe cae, alejándose de vos. */
    void chopTree(World.TreeHit t) {
        // Tocón: se rompe con hacha (maderas) o con pala (desentierra).
        if (t.stump) {
            if (inv.tool == Inventory.AXE) {
                world.breakStump(t.ri, t.rj, (float) playTime, t.chunkX, t.chunkZ);
                inv.add(Inventory.STICK, 1 + rng.nextInt(2));
                bagPulse = 1f;
                swing = 1f;
                playSoundAt(sCutLog, t.x, t.baseY + 0.3f, t.z, 0.7f, 1.0f);
                rebuildChunk(t.chunkX, t.chunkZ);
                aimTree = null;
                say("Tocon partido");
                return;
            }
            if (inv.tool == Inventory.PALA) {
                world.breakStump(t.ri, t.rj, (float) playTime, t.chunkX, t.chunkZ);
                // La pala desentierra el tocon: sale un tronco medio tirado al lado, sin drops.
                float ox = World.wrapP(t.x + MathUtils.sin(yaw) * 0.8f);
                float oz = World.wrapP(t.z + MathUtils.cos(yaw) * 0.8f);
                logs.gref = playerPos.y - PHY_EYE;
                logs.capTop = playerPos.y - PHY_EYE + 0.55f;
                float ly = logs.supportY(ox, oz, yaw, Logs.KIND_HALF, false, groundTerr, logs.list);
                logs.gref = Float.NaN; logs.capTop = Float.POSITIVE_INFINITY;
                logs.add(ox, ly, oz, yaw, Logs.KIND_HALF);
                swing = 1f;
                playSoundAt(sHitDirt, t.x, t.baseY + 0.3f, t.z, 0.7f, 1.0f);
                rebuildChunk(t.chunkX, t.chunkZ);
                aimTree = null;
                say("Tocon desenterrado");
                return;
            }
            playSoundAt(sHitHand, t.x, t.baseY + 0.3f, t.z, 0.4f, 1.0f);
            say("Necesitas hacha o pala");
            aimTree = null;
            return;
        }
        if (inv.tool != Inventory.AXE) {
            playSoundAt(sHitHand, t.x, t.baseY + 1.2f, t.z, 0.5f, 1.0f);
            say(inv.count[Inventory.AXE] > 0 ? "Equipa el hacha para talar" : "Necesitas un hacha para talar");
            return;
        }
        long key = t.key();
        if (trees.requested.add(key)) requestTreeMesh(t);       // la malla se arma de fondo mientras lo golpeás
        Integer c = propHits.get(key);
        int n = (c == null ? 0 : c) + 1;
        float ang = (float) Math.atan2(World.wrapD(playerPos.x - t.x), World.wrapD(playerPos.z - t.z));
        trees.mark(key, t, ang, t.hitY);
        // el hachazo suena en TODOS los golpes, no solo en el ultimo
        float chopPitch = 0.88f + (rng.nextFloat() - 0.5f) * 0.14f;
        playSoundAt(sChopTree, t.x, t.baseY + 1.5f, t.z, 0.8f, chopPitch);
        debris.spawnAstillas(t.x, t.hitY, t.z, 0.55f, 0.36f, 0.20f, 5);
        if (n < t.need) { propHits.put(key, n); return; }
        propHits.remove(key);
        trees.unmark(key);
        float dx = World.wrapD(t.x - playerPos.x), dz = World.wrapD(t.z - playerPos.z);
        float l = (float) Math.sqrt(dx * dx + dz * dz);
        if (l < 1e-3f) { dx = MathUtils.sin(yaw); dz = MathUtils.cos(yaw); l = 1f; }
        dx /= l; dz /= l;
        trees.queueFall(t, dx, dz, spawnLogs(t, dx, dz));
        playSoundAt(sTreeFall, t.x, t.baseY + 1f, t.z, 0.55f, 0.95f + (rng.nextFloat() - 0.5f) * 0.1f);
        world.breakProp(t, (float) playTime);                    // el árbol sale del mundo; queda el tocón
        rebuildChunk(t.chunkX, t.chunkZ);
        aimTree = null;
        say("Cae el arbol");
    }

    /** Troncos del árbol, en fila hacia donde cae. Quedan ocultos hasta que Trees empieza la caída. */
    ArrayList<Logs.Log> spawnLogs(World.TreeHit t, float dx, float dz) {
        float len = t.pine ? t.H * 0.80f
                  : t.species == World.SP_BIRCH ? t.H * 0.75f      // abedul: tronco largo y recto
                  : t.species == World.SP_WILLOW ? t.H * 0.40f     // sauce: tronco corto, se abre enseguida
                  : t.H * 0.60f;
        float step = Logs.LEN + 0.6f;                            // separados: si no, Logs los apilaría punta con punta
        int n = Math.max(2, Math.round(len / step));
        float yl = (float) Math.atan2(dx, dz);
        ArrayList<Logs.Log> out = new ArrayList<Logs.Log>();
        for (int i = 0; i < n; i++) {
            float sd = 0.6f + step * i + Logs.LEN * 0.5f;
            float x = World.wrapP(t.x + dx * sd), z = World.wrapP(t.z + dz * sd);
            Logs.Log lg = logs.add(x, logs.supportY(x, z, yl, groundTerr, logs.list), z, yl);
            lg.delay = Trees.HIDDEN;
            out.add(lg);
        }
        return out;
    }

    void requestTreeMesh(final World.TreeHit t) {
        final long key = t.key();
        final int ci = t.ci, cj = t.cj;
        // prio 0: la malla de la caída es urgente, el jugador acaba de pegar el último hachazo y espera
        // ver el árbol caer YA. Sin esto, la tarea queda en la cola normal detras de todos los chunks
        // pendientes de streaming y la animación arranca segundos despues.
        worker.submit(new PrioRunnable(0, () -> {
            float[] m;
            try { m = world.buildTreeMesh(ci, cj); } catch (Throwable e) { m = new float[0]; }   // sin malla: cae sin animación
            trees.meshes.put(key, m);
        }));
    }

    /** Levantar un tronco: pasa a tus brazos y aparece el fantasma de colocación (✓, ✗, ←O→). */
    void pickUpLog(Logs.Log l) {
        if (l.fixed) { say("Esta fijado. Usa un martillo"); return; }
        releaseCart();
        logs.remove(l);                                          // los sueltos que estaban encima caen por gravedad
        carryingKind = l.kind;
        uprightGhost = l.upright;
        nbMode = NB_PLACE; placeKind = 2; ghostRot = l.upright ? 0f : yaw + 1.5708f; rotLId = rotRId = -1;
        aimLog = null;
        say("Apunta donde quieras el tronco");
    }

    /** Estás parado cerca de un extremo del tronco => corte longitudinal (rajar).
     *  Al costado => transversal (acortar). Tronco parado: segun la mirada (arriba/abajo). */
    boolean isLongitudinalCut(Logs.Log l) {
        if (l.upright) return Math.abs(MathUtils.sin(pitch)) > 0.5f;
        float ax = MathUtils.sin(l.yaw), az = MathUtils.cos(l.yaw);
        float relx = World.wrapD(playerPos.x - l.x);
        float relz = World.wrapD(playerPos.z - l.z);
        float along = relx * ax + relz * az;
        return Math.abs(along) > l.len * 0.32f;
    }

    /** Hachazo a un tronco puesto: transversal (acortar) o longitudinal (rajar), segun donde estes. */
    void cutLog(Logs.Log l) {
        boolean longitudinal = isLongitudinalCut(l);
        playSoundAt(sCutLog, l.x, l.y, l.z, 0.7f, 0.95f + (rng.nextFloat() - 0.5f) * 0.1f);
        debris.spawnAstillas(l.x, l.y, l.z, 0.55f, 0.36f, 0.20f, 4);
        boolean ok = longitudinal ? logs.cutLongitudinal(l, groundTerr) : logs.cutTransversal(l, groundTerr);
        if (!ok) { say("Ya no se puede cortar mas"); return; }
        say(longitudinal ? "Tronco rajado al medio" : "Tronco acortado");
    }

    /** Reconstruye todos los chunks cargados (cambio de clima, por ejemplo). */
    void rebuildAllLoaded() {
        for (int i = 0; i < MAX_CHUNKS; i++) {
            if (meshLoaded[i]) rebuildChunk(meshCx[i], meshCz[i], 1);
        }
    }

    /** Reconstruye un chunk ya cargado (prop roto o regenerado). processUploads lo reemplaza. */
    void rebuildChunk(final int cx, final int cz) { rebuildChunk(cx, cz, 0); }

    /** prio 0 = urgente (accion del jugador: salta la cola de streaming); prio 1 = en segundo plano (clima, rebrote). */
    void rebuildChunk(final int cx, final int cz, int prio) {
        worker.submit(new PrioRunnable(prio, () -> {
            float[] d = world.buildChunk(cx, cz);
            readyData.add(d);
            readyMeta.add(new long[]{cx, cz});
        }));
    }

    /** Red de seguridad: si el jugador se cayo al vacio (por debajo del bedrock / chunk sin cargar)
     *  o quedo TAPADO entre dos bloques (uno a la altura de los pies, otro a la de la cabeza), lo
     *  saca a la superficie superior mas cercana de su columna. Idempotente: no hace nada si esta bien. */
    /** Sincroniza los ciervos materializados con el WorldAI. */
    void syncWithWorldAI() {
        if (worldAI == null) return;
        // Limpieza de entradas huerfanas: un slime/tortuga que salio de la lista 3D por otro camino
        // (muerto a golpes, culling por distancia, disuelto) quedaba en activeX para siempre, asi que el
        // WorldAI lo dejaba congelado (active=true) y nunca se volvia a materializar.
        {
            java.util.Iterator<java.util.Map.Entry<Integer, Slimes.Slime>> pS = activeSlimes.entrySet().iterator();
            while (pS.hasNext()) {
                java.util.Map.Entry<Integer, Slimes.Slime> en = pS.next();
                Slimes.Slime sl = en.getValue();
                if (sl == slimeAdherido || slimes.list.contains(sl)) continue;
                if (sl.hp <= 0f) worldAI.kill(en.getKey());
                else { worldAI.writeBack(en.getKey(), sl.x, sl.z, sl.yaw); worldAI.setActive(en.getKey(), false); }
                pS.remove();
            }
            java.util.Iterator<java.util.Map.Entry<Integer, Tortugas.T>> pT = activeTortugas.entrySet().iterator();
            while (pT.hasNext()) {
                java.util.Map.Entry<Integer, Tortugas.T> en = pT.next();
                Tortugas.T t = en.getValue();
                if (tortugas.list.contains(t)) continue;
                if (t.dead || t.hp <= 0f) worldAI.kill(en.getKey());
                else { worldAI.writeBack(en.getKey(), t.x, t.z, t.yaw); worldAI.setActive(en.getKey(), false); }
                pT.remove();
            }
        }
        worldAI.setFocus(playerPos.x, playerPos.z);
        int n = worldAI.copyNear(playerPos.x, playerPos.z, RADIUS + 1, deerVisData, deerVisIds);
        java.util.HashSet<Integer> nearDeerIds = new java.util.HashSet<Integer>();
        java.util.HashSet<Integer> nearLoboIds = new java.util.HashSet<Integer>();
        java.util.HashSet<Integer> nearMedusaIds = new java.util.HashSet<Integer>();
        java.util.HashSet<Integer> nearSlimeIds = new java.util.HashSet<Integer>();
        java.util.HashSet<Integer> nearTortugaIds = new java.util.HashSet<Integer>();
        java.util.HashSet<Integer> nearNativoIds = new java.util.HashSet<Integer>();
        int stride = WorldAI.VIS_STRIDE;
        for (int i = 0; i < n; i++) {
            int id = deerVisIds[i];
            int off = i * stride;
            float ex = deerVisData[off];
            float ez = deerVisData[off + 1];
            float eyaw = deerVisData[off + 2];
            int esex = (int) deerVisData[off + 3];
            float emat = deerVisData[off + 4];
            int espec = (int) deerVisData[off + 5];
            float eH = deerVisData[off + 6];
            if (espec == WorldAI.SP_DEER) {
                nearDeerIds.add(id);
                Deer.D dd = activeDeer.get(id);
                if (dd != null) dd.maturity = emat;
                if (!activeDeer.containsKey(id)) {
                    if (deer.list.size() >= Deer.MAX) continue;
                    float sy = groundTerr.at(ex, ez, eH);
                    if (groundTop.at(ex, ez, eH) > sy + com.lexus.umbratum.entitys.Pisada.SALTO_MAX) continue;   // adentro de un arbol/roca: no nace ahi
                    Deer.D d = deer.spawn(ex, sy, ez);
                    if (d == null) continue;
                    d.yaw = eyaw;
                    d.male = (esex == WorldAI.SEX_M);
                    d.maturity = emat;
                    activeDeer.put(id, d);
                    worldAI.setActive(id, true);
                }
            } else if (espec == WorldAI.SP_WOLF) {
                nearLoboIds.add(id);
                Lobos.L ll = activeLobos.get(id);
                if (ll != null) ll.maturity = emat;
                if (!activeLobos.containsKey(id)) {
                    if (lobos.list.size() >= Lobos.MAX) continue;
                    float sy = groundTerr.at(ex, ez, eH);
                    if (groundTop.at(ex, ez, eH) > sy + com.lexus.umbratum.entitys.Pisada.SALTO_MAX) continue;   // adentro de un arbol/roca: no nace ahi
                    Lobos.L l = lobos.spawn(ex, sy, ez);
                    if (l == null) continue;
                    l.yaw = eyaw;
                    l.male = (esex == WorldAI.SEX_M);
                    l.maturity = emat;
                    activeLobos.put(id, l);
                    worldAI.setActive(id, true);
                }
            } else if (espec == WorldAI.SP_MEDUSA) {
                nearMedusaIds.add(id);
                if (!medusas.tieneId(id)) {
                    medusas.add(id, ex, eH, ez, eyaw);
                    worldAI.setActive(id, true);
                }
            } else if (espec == WorldAI.SP_SLIME) {
                nearSlimeIds.add(id);
                if (!activeSlimes.containsKey(id)) {
                    if (slimes.list.size() >= Slimes.MAX) continue;
                    float sy = groundTerr.at(ex, ez, eH);
                    if (groundTop.at(ex, ez, eH) > sy + com.lexus.umbratum.entitys.Pisada.SALTO_MAX) continue;   // adentro de un arbol/roca: no nace ahi
                    boolean gig = (esex == 1);
                    Slimes.Slime sl = slimes.addFromWorldAI(id, ex, sy, ez, eyaw, gig);
                    if (sl == null) continue;
                    activeSlimes.put(id, sl);
                    worldAI.setActive(id, true);
                }
            } else if (espec == WorldAI.SP_NATIVO) {
                nearNativoIds.add(id);
                nativoSync.visible(id, deerVisData, off);
            } else if (espec == WorldAI.SP_TORTUGA) {
                nearTortugaIds.add(id);
                if (!activeTortugas.containsKey(id)) {
                    if (tortugas.list.size() >= Tortugas.MAX) continue;
                    float sy = groundTerr.at(ex, ez, eH);
                    if (groundTop.at(ex, ez, eH) > sy + com.lexus.umbratum.entitys.Pisada.SALTO_MAX) continue;   // adentro de un arbol/roca: no nace ahi
                    Tortugas.T t = tortugas.addFromWorldAI(id, ex, sy, ez, eyaw);
                    if (t == null) continue;
                    activeTortugas.put(id, t);
                    worldAI.setActive(id, true);
                }
            }
        }
        // Nativos: desmaterializar, avisar muertes, y reflejar construcciones/acopios de las tribus
        nativoSync.cleanup(nearNativoIds);
        nativoSync.syncStructs();
        // Desmaterializar ciervos
        java.util.Iterator<java.util.Map.Entry<Integer, Deer.D>> it = activeDeer.entrySet().iterator();
        while (it.hasNext()) {
            java.util.Map.Entry<Integer, Deer.D> en = it.next();
            int id = en.getKey();
            if (nearDeerIds.contains(id)) continue;
            Deer.D d = en.getValue();
            deer.list.remove(d);
            worldAI.writeBack(id, d.x, d.z, d.yaw);
            worldAI.setActive(id, false);
            it.remove();
        }
        for (java.util.Map.Entry<Integer, Deer.D> en : activeDeer.entrySet()) {
            worldAI.writeBack(en.getKey(), en.getValue().x, en.getValue().z, en.getValue().yaw);
        }
        // Desmaterializar lobos
        java.util.Iterator<java.util.Map.Entry<Integer, Lobos.L>> itL = activeLobos.entrySet().iterator();
        while (itL.hasNext()) {
            java.util.Map.Entry<Integer, Lobos.L> en = itL.next();
            int id = en.getKey();
            if (nearLoboIds.contains(id)) continue;
            Lobos.L l = en.getValue();
            lobos.list.remove(l);
            worldAI.writeBack(id, l.x, l.z, l.yaw);
            worldAI.setActive(id, false);
            itL.remove();
        }
        for (java.util.Map.Entry<Integer, Lobos.L> en : activeLobos.entrySet()) {
            worldAI.writeBack(en.getKey(), en.getValue().x, en.getValue().z, en.getValue().yaw);
        }
        // Desmaterializar slimes
        java.util.Iterator<java.util.Map.Entry<Integer, Slimes.Slime>> itS = activeSlimes.entrySet().iterator();
        while (itS.hasNext()) {
            java.util.Map.Entry<Integer, Slimes.Slime> en = itS.next();
            int id = en.getKey();
            if (nearSlimeIds.contains(id)) continue;
            Slimes.Slime sl = en.getValue();
            slimes.list.remove(sl);
            worldAI.writeBack(id, sl.x, sl.z, sl.yaw);
            worldAI.setActive(id, false);
            itS.remove();
        }
        for (java.util.Map.Entry<Integer, Slimes.Slime> en : activeSlimes.entrySet()) {
            worldAI.writeBack(en.getKey(), en.getValue().x, en.getValue().z, en.getValue().yaw);
        }
        // Desmaterializar tortugas
        java.util.Iterator<java.util.Map.Entry<Integer, Tortugas.T>> itT = activeTortugas.entrySet().iterator();
        while (itT.hasNext()) {
            java.util.Map.Entry<Integer, Tortugas.T> en = itT.next();
            int id = en.getKey();
            if (nearTortugaIds.contains(id)) continue;
            Tortugas.T t = en.getValue();
            tortugas.list.remove(t);
            worldAI.writeBack(id, t.x, t.z, t.yaw);
            worldAI.setActive(id, false);
            itT.remove();
        }
        for (java.util.Map.Entry<Integer, Tortugas.T> en : activeTortugas.entrySet()) {
            worldAI.writeBack(en.getKey(), en.getValue().x, en.getValue().z, en.getValue().yaw);
        }
        // Desmaterializar medusas
        for (int i = medusas.list.size() - 1; i >= 0; i--) {
            Medusas.M m = medusas.list.get(i);
            if (nearMedusaIds.contains(m.id)) continue;
            if (m.estado == Medusas.FUSIONANDO || m.estado == Medusas.GIGANTE) continue;
            if (medusas.absorbidos.contains(m.id)) continue;
            medusas.list.remove(i);
            worldAI.setActive(m.id, false);
        }
        for (Medusas.M m : medusas.list) {
            if (m.estado == Medusas.NORMAL) worldAI.writeBack(m.id, m.x, m.z, m.yaw);
        }
    }


    void rescueIfTrapped() {
        if (world == null) return;
        float feetY = playerPos.y - PHY_EYE;
        int wx = (int) Math.floor(playerPos.x) & World.WORLD_MASK;
        int wz = (int) Math.floor(playerPos.z) & World.WORLD_MASK;
        // 1) Cai al vacio (o al bedrock, o el chunk no esta cargado y no hay piso).
        if (feetY < 0.5f) { teleportToSurface(wx, wz, "Cai al vacio"); return; }
        // 2) Atrapado entre dos bloques: solido justo bajo los pies y solido justo sobre la cabeza.
        //    El hueco del cuerpo (1.8 m) queda comprimido: el jugador no puede caminar ni saltar.
        int yFeet = (int) Math.floor(feetY - 0.15f);
        int yHead = (int) Math.floor(playerPos.y + 0.2f);
        if (yFeet > 0 && world.blockAt(wx, yFeet, wz) != 0 && world.blockAt(wx, yHead, wz) != 0) {
            // Busca el primer hueco de 2 bloques libres hacia arriba en la misma columna.
            for (int y = yHead + 1; y < 254; y++) {
                if (world.blockAt(wx, y, wz) == 0 && world.blockAt(wx, y + 1, wz) == 0) {
                    playerPos.y = y + 1 + PHY_EYE;   // apoyado sobre el bloque de abajo del hueco
                    vy = 0f;
                    pOnGround = false;
                    say("Rescatado");
                    return;
                }
            }
            teleportToSurface(wx, wz, "Atrapado");   // no hay hueco arriba: al cielo de la columna
        }
    }

    /** Deja al jugador parado sobre la superficie solida mas alta de su columna (con prop si lo hay). */
    void teleportToSurface(int wx, int wz, String motivo) {
        float surf = topSurfaceAt(wx + 0.5f, wz + 0.5f);
        if (Float.isNaN(surf) || surf < 0f) surf = world.effectiveHeight(wx, wz) + 1f;
        playerPos.x = wx + 0.5f;
        playerPos.z = wz + 0.5f;
        playerPos.y = surf + PHY_EYE;
        vy = 0f; hvx = 0f; hvz = 0f;
        pOnGround = false;
        say("Rescatado: " + motivo);
    }

    void tryJump() {
        if (world == null || pbody == null) return;
        float feetY = playerPos.y - PHY_EYE;
        int jwx = (int)Math.floor(playerPos.x), jwz = (int)Math.floor(playerPos.z);
        float wY = water.surfaceY(jwx, jwz, world);
        if (!Float.isNaN(wY) && feetY < wY) return;   // no saltar bajo el agua
        pbody.x = playerPos.x; pbody.z = playerPos.z; pbody.feet = feetY; pbody.vy = vy; pbody.grounded = pOnGround;
        if (pbody.jump()) {
            vy = pbody.vy;
            pOnGround = false;
            jumpCd = 0.5f;
            if (sprint && (fwd != 0 || side != 0)) {      // salto corriendo: impulso extra hacia adelante, como en Minecraft
                float ix = MathUtils.sin(yaw) * fwd - MathUtils.cos(yaw) * side;
                float iz = MathUtils.cos(yaw) * fwd + MathUtils.sin(yaw) * side;
                float il = (float)Math.sqrt(ix * ix + iz * iz);
                if (il > 0.001f) { hvx += ix / il * 3.0f; hvz += iz / il * 3.0f; }
            }
        }
    }

    PlayerBody pbody;

    /** Solids para PlayerBody: troncos/tablones (Logs) + cajas de los carros armados. */
    final PlayerBody.Solids worldSolids = new PlayerBody.Solids() {
        @Override public void gather(float x, float z, float r) { logs.gather(x, z, r); }
        @Override public float supportTop(float px, float pz, float feet, float tol, float headY) {
            float a = logs.supportTop(px, pz, feet, tol, headY);
            float b = carts.supportTop(px, pz, feet, tol, headY);
            float cc = capsulas.supportTop(px, pz, feet, tol, headY);
            float f1 = fires.supportTop(px, pz, feet, tol, headY);
            float f2 = shelters.supportTop(px, pz, feet, tol, headY);
            float f3 = cocinas.supportTop(px, pz, feet, tol, headY);
            float f4 = recolectores.supportTop(px, pz, feet, tol, headY);
            float f5 = estructuras.supportTop(px, pz, feet, tol, headY);
            float mx = Math.max(a, Math.max(b, cc));
            return Math.max(Math.max(mx, f5), Math.max(f1, Math.max(f2, Math.max(f3, f4))));
        }
        @Override public float blockExcess(float px, float pz, float r, float feet, float tol, float headY) {
            float e = logs.blockExcess(px, pz, r, feet, tol, headY);
            float ce = carts.blockExcess(px, pz, r, feet, tol, headY);
            float cape = capsulas.blockExcess(px, pz, r, feet, tol, headY);
            float f1 = fires.blockExcess(px, pz, r, feet, tol, headY);
            float f2 = shelters.blockExcess(px, pz, r, feet, tol, headY);
            float f3 = cocinas.blockExcess(px, pz, r, feet, tol, headY);
            float f4 = recolectores.blockExcess(px, pz, r, feet, tol, headY);
            float f5 = estructuras.blockExcess(px, pz, r, feet, tol, headY);
            float mx = Math.max(e, Math.max(ce, cape));
            return Math.max(Math.max(mx, f5), Math.max(f1, Math.max(f2, Math.max(f3, f4))));
        }
        @Override public float ceilingAt(float px, float pz, float headOld, float headNew) {
            return logs.ceilingAt(px, pz, headOld, headNew);
        }
    };

    /** Mundo para las lanzas: bloques voxel (con rampas), troncos/tablones/postes y props. */
    final Lanzas.Collider spearWorld = new Lanzas.Collider() {
        @Override public boolean solidAt(float x, float y, float z) {
            if (world == null) return false;
            x = World.wrapP(x); z = World.wrapP(z);
            if (y < 0f) return true;
            if (blockSolidAt(x, y, z)) return true;
            if (logs.solidAt(x, y, z)) return true;
            float p = world.propSurface(x, z);
            return p >= 0f && y <= p;
        }
        @Override public float segment(float x0, float y0, float z0, float x1, float y1, float z1) {
            float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
            float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            int n = Math.max(1, (int) Math.ceil(len / 0.07f));
            if (solidAt(x0, y0, z0)) return 0f;
            float prev = 0f;
            for (int i = 1; i <= n; i++) {
                float t = (float) i / n;
                if (solidAt(x0 + dx * t, y0 + dy * t, z0 + dz * t)) {
                    float lo = prev, hi = t;                      // afina: ultimo punto libre
                    for (int k = 0; k < 6; k++) {
                        float m = 0.5f * (lo + hi);
                        if (solidAt(x0 + dx * m, y0 + dy * m, z0 + dz * m)) hi = m; else lo = m;
                    }
                    return lo;
                }
                prev = t;
            }
            return -1f;
        }
    };

    // ===== Caja de colision del jugador (0.6 x 1.8), muestreada en 9 puntos de la huella =====
    private float wrapW(float v) {
        float r = v % WORLD_SIZE;
        return r < 0 ? r + WORLD_SIZE : r;
    }

    /** Cara inferior del bloque solido mas bajo que la cabeza (centro + anillo de radio PHY_R) toca al subir de
     *  headOld a headNew. +infinito si no hay. Las rampas no cuentan (son superficie). */
    float blockCeilingAt(float px, float pz, float headOld, float headNew) { return PlayerBody.blockCeiling(world, px, pz, headOld, headNew); }

    // Superficie sólida en (px,pz): terreno + props (árboles y rocas) + troncos tirados.
    // Los troncos son tan altos que bloquean siempre; las rocas bajas se pisan/saltan.
    public float topSurfaceAt(float px, float pz) { return topSurfaceAt(px, pz, Float.NaN); }

    public float topSurfaceAt(float px, float pz, float feetY) {
        float t = terrainSurfaceAt(px, pz, feetY);
        float p = propSurfaceFor(px, pz, feetY);
        float lg = logs.surfaceAt(px, pz, feetY);                       // troncos tirados: los bajos se pisan, los apilados bloquean
        if (lg > p) p = lg;
        return p > t ? p : t;
    }

    /** Como topSurfaceAt pero para decidir si un PASO horizontal se puede dar: los troncos bloquean con su cara
     *  superior completa (no con su perfil curvo) y se suben de un paso solo si son bajos (tablones al ras del
     *  piso); un tronco entero apoyado en el piso o apilado se sube saltando. */
    /** true si el cilindro del cuerpo (radio PHY_R, pies a feetY, cabeza hasta headY) no toca ningun bloque solido.
     *  Solo mira de STEP_TOL para arriba (lo de abajo es suelo y lo resuelve el apoyo de la capsula). Las RAMPAS
     *  no son bloques solidos: son superficie. (Antes contaban como pared y por eso no se podia subirlas.) */
    boolean bodyFits(float px, float pz, float feetY, float headY) { return world == null || PlayerBody.bodyFits(world, px, pz, feetY, headY); }

    float moveSurfaceAt(float px, float pz, float feetY) {
        float t = terrainSurfaceAt(px, pz, feetY);
        float p = propSurfaceFor(px, pz, feetY);
        float lg = logs.blockAt(px, pz, feetY);
        if (lg >= 0f) lg += LOG_STEP_EXTRA;
        if (lg > p) p = lg;
        return p > t ? p : t;
    }

    /** Los props (arboles, rocas) estan apoyados en la superficie NATURAL. Si los pies estan bien por debajo
     *  (cueva, tunel, pozo hondo) no cuentan: si no, un arbol 5 bloques arriba bloquearia el tunel. */
    float propSurfaceFor(float px, float pz, float feetY) { return PlayerBody.propSurface(world, px, pz, feetY); }

    /** true si (px,py,pz) esta dentro de un bloque solido. Las rampas cuentan solo bajo su superficie inclinada. */
    boolean blockSolidAt(float px, float py, float pz) {
        if (world == null) return false;
        if (py < 0f) return true;
        if (py >= 255f) return false;
        int wx = (int)Math.floor(px) & World.WORLD_MASK, wz = (int)Math.floor(pz) & World.WORLD_MASK;
        int wy = (int)Math.floor(py);
        int b = world.blockAt(wx, wy, wz);
        if (b == 0) return false;
        if (!World.isRamp(b)) return true;
        return py <= terrainSurfaceAt(px, pz, wy - STEP_TOL + 0.01f);     // maxY = wy: la superficie de esta rampa
    }

    /** true si algun bloque solido (no rampa) ocupa la columna de (px,pz) entre las alturas y0 e y1. */
    boolean blocksIn(float px, float pz, float y0, float y1) {
        if (world == null) return false;
        int wx = (int)Math.floor(px) & World.WORLD_MASK, wz = (int)Math.floor(pz) & World.WORLD_MASK;
        int ya = (int)Math.floor(y0 + 0.02f), yb = (int)Math.floor(y1 - 0.02f);
        for (int y = ya; y <= yb; y++) {
            int b = world.blockAt(wx, y, wz);
            if (b != 0 && !World.isRamp(b)) return true;
        }
        return false;
    }

    /** Superficie MAS ALTA de la columna (sin pies: feetY = NaN). Para consultas de un entorno a ras del cielo. */
    float terrainSurfaceAt(float px, float pz) { return terrainSurfaceAt(px, pz, Float.NaN); }

    /** Superficie del terreno VOXEL en (px,pz) relativa a la altura de los pies: el bloque mas alto cuya cara
     *  superior esta a lo sumo STEP_TOL sobre los pies. Lo que queda mas arriba (techo de un tunel, pared alta)
     *  NO es suelo: las paredes las frena bodyFits y el techo la cabeza. feetY = NaN -> la mas alta de la columna. */
    float terrainSurfaceAt(float px, float pz, float feetY) { return PlayerBody.terrainSurface(world, px, pz, feetY); }
    /** Grietas progresivas sobre la cara visible del bloque minado.
     *  Elige la cara segun la normal (nx,ny,nz) del raycast, y dibuja hasta
     *  MAX_CRACKS segmentos en zigzag. Solo aparecen los primeros (prog * MAX_CRACKS).
     *  Quads con normal (0,0,0) = emisivos (el shader no los ilumina, quedan negro puro). */
    void emitCracks(MeshBuf mb, int wx, int wy, int wz,
                    int nx, int ny, int nz,
                    float px, float py, float pz, float prog) {
        // Elige los dos ejes tangentes a la cara, y ASEGURA que u x v apunte
        // en la direccion de la normal n. Sin esto, las caras con normal en Y
        // (arriba/abajo) tienen el winding invertido y el back-face culling las
        // descarta al mirarlas desde arriba/abajo.
        float ux, uy, uz, vx, vy, vz;
        if (nx != 0) {
            ux = 0; uy = 1; uz = 0;
            vx = 0; vy = 0; vz = 1;
            if (nx < 0) { float t; t=ux; ux=vx; vx=t; t=uy; uy=vy; vy=t; t=uz; uz=vz; vz=t; }
        } else if (ny != 0) {
            ux = 1; uy = 0; uz = 0;
            vx = 0; vy = 0; vz = 1;
            if (ny > 0) { float t; t=ux; ux=vx; vx=t; t=uy; uy=vy; vy=t; t=uz; uz=vz; vz=t; }
        } else {
            ux = 1; uy = 0; uz = 0;
            vx = 0; vy = 1; vz = 0;
            if (nz < 0) { float t; t=ux; ux=vx; vx=t; t=uy; uy=vy; vy=t; t=uz; uz=vz; vz=t; }
        }
        // Centro del bloque, un pelo afuera de la cara para evitar z-fighting
        float off = 0.006f;
        float cx = wx + 0.5f + nx * (0.5f + off);
        float cy = wy + 0.5f + ny * (0.5f + off);
        float cz = wz + 0.5f + nz * (0.5f + off);
        // Pasar a coords relativas al ojo
        float bx = cx - px, by = cy - py, bz = cz - pz;

        final int MAX = 9;
        // con el primer toque ya aparece 1 grieta
        int n = 1 + (int) (prog * (MAX - 1));
        if (n > MAX) n = MAX;

        // RNG deterministico por bloque (mismo patron siempre, no parpadea)
        long seed = ((long)wx * 73856093L) ^ ((long)wy * 19349663L) ^ ((long)wz * 83492791L);
        java.util.Random rng = new java.util.Random(seed);

        final float thin = 0.028f;   // semiancho de cada grieta
        final float dark = 0.06f;    // casi negro

        for (int i = 0; i < n; i++) {
            // Punto de arranque dentro de la cara
            float su = (rng.nextFloat() - 0.5f) * 0.78f;
            float sv = (rng.nextFloat() - 0.5f) * 0.78f;
            // Direccion principal random
            double ang = rng.nextDouble() * Math.PI * 2.0;
            float du = (float) Math.cos(ang);
            float dv = (float) Math.sin(ang);
            // Largo: crece con prog, entre 0.25 y 0.75 de la cara
            float len = 0.25f + 0.5f * prog * (0.5f + rng.nextFloat() * 0.5f);
            // Zigzag: 3 segmentos cortos con desvio perpendicular
            int steps = 3;
            float su_cur = su, sv_cur = sv;
            float perp_u = -dv, perp_v = du;
            float lastZig = (rng.nextFloat() - 0.5f) * 0.10f;
            for (int k = 0; k < steps; k++) {
                // Segmento: de (su_cur, sv_cur) hacia adelante con zigzag
                float seg = len / steps;
                float zig = (k == 0) ? lastZig : (rng.nextFloat() - 0.5f) * 0.12f;
                float nu = su_cur + du * seg + perp_u * zig;
                float nv = sv_cur + dv * seg + perp_v * zig;
                // Quad del segmento
                float p1u = su_cur + perp_u * thin, p1v = sv_cur + perp_v * thin;
                float p2u = su_cur - perp_u * thin, p2v = sv_cur - perp_v * thin;
                float p3u = nu - perp_u * thin, p3v = nv - perp_v * thin;
                float p4u = nu + perp_u * thin, p4v = nv + perp_v * thin;
                // a mundo
                float ax = bx + (ux * p1u + vx * p1v);
                float ay = by + (uy * p1u + vy * p1v);
                float az = bz + (uz * p1u + vz * p1v);
                float bx2 = bx + (ux * p2u + vx * p2v);
                float by2 = by + (uy * p2u + vy * p2v);
                float bz2 = bz + (uz * p2u + vz * p2v);
                float cx2 = bx + (ux * p3u + vx * p3v);
                float cy2 = by + (uy * p3u + vy * p3v);
                float cz2 = bz + (uz * p3u + vz * p3v);
                float dx2 = bx + (ux * p4u + vx * p4v);
                float dy2 = by + (uy * p4u + vy * p4v);
                float dz2 = bz + (uz * p4u + vz * p4v);
                // Normal emisiva (0,0,0)
                mb.tri(ax, ay, az, bx2, by2, bz2, cx2, cy2, cz2,
                       0, 0, 0, dark, dark, dark, true);
                mb.tri(ax, ay, az, cx2, cy2, cz2, dx2, dy2, dz2,
                       0, 0, 0, dark, dark, dark, true);
                su_cur = nu; sv_cur = nv;
            }
        }
    }

    void processUploads(int max) {
        int uploaded = 0;
        while (uploaded < max) {
            float[] data = readyData.poll();
            long[] meta = readyMeta.poll();
            if (data == null || meta == null) {
                if (data != null) readyData.add(data);
                if (meta != null) readyMeta.add(meta);
                break;
            }
            int cx = (int)meta[0], cz = (int)meta[1];
            int slot = -1;
            boolean replace = false;
            Integer have = slotOf.get(k(cx, cz));
            if (have != null) { slot = have; replace = true; }
            if (slot < 0)
                for (int i = 0; i < MAX_CHUNKS; i++) if (!meshLoaded[i]) { slot = i; break; }
            if (slot < 0) { readyData.add(data); readyMeta.add(meta); break; }
            if (replace && meshes[slot] != null) { meshes[slot].dispose(); meshes[slot] = null; }
            if (data.length > 0) {
                Mesh m = new Mesh(true, data.length / World.VERT_FLOATS, 0,
                    new VertexAttribute(VertexAttributes.Usage.Position, 3, "a_position"),
                    new VertexAttribute(VertexAttributes.Usage.ColorUnpacked, 4, "a_color"),
                    new VertexAttribute(VertexAttributes.Usage.Normal, 3, "a_normal"));
                m.setVertices(data);
                meshes[slot] = m;
            } else {
                meshes[slot] = null;
            }
            meshCx[slot] = cx; meshCz[slot] = cz; meshLoaded[slot] = true;
            slotOf.put(k(cx, cz), slot);
            rmPending(cx, cz);
            uploaded++;
        }
    }

    @Override
    public void render() {
        if (state == State.LOADING) { renderLoading(); return; }
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.05f);
        boolean cinematic = (intro != null && intro.activa);
        boolean full = !cinematic && !paused && !bagOpen && nbMode != NB_PAGE && sleepPhase == 0;
        long t0 = System.nanoTime();
        simulate(dt, full);
        long t1 = System.nanoTime();
        if (world != null) prepareMeshes();
        long t2 = System.nanoTime();
        renderer.render(this);
        long t3 = System.nanoTime();
        // hideUi (dev): solo se dibuja el boton para volver a mostrarla.
        // La hitbox sigue activa aunque el icono este atenuado.
        if (hideUi) {
            drawHideUiOnly();
        } else if (!cinematic) {
            renderer.controls(this);
            drawNotebookUi();
            drawBagCraftUi();
            drawSleep();
            if (devMode) drawDevHud();
            if (paused) drawPauseOverlay();
        }
        drawIntroOverlay();
        long t4 = System.nanoTime();
        msSim  += ((t1 - t0) / 1e6f - msSim)  * 0.05f;
        msPrep += ((t2 - t1) / 1e6f - msPrep) * 0.05f;
        msDraw += ((t3 - t2) / 1e6f - msDraw) * 0.05f;
        msUi   += ((t4 - t3) / 1e6f - msUi)   * 0.05f;
        // DIAG: copia 4 floats a volatile + submit al saver. Cero IO/format/alloc aca.
        if (diagMode) {
            diagSim = msSim; diagPrep = msPrep; diagDraw = msDraw; diagUi = msUi;
            diagFps = Gdx.graphics.getFramesPerSecond();
            diagAccum += dt;
            if (diagAccum >= 2f && !diagWriting) {
                diagAccum = 0f;
                diagWriting = true;
                final float _s = diagSim, _p = diagPrep, _d = diagDraw, _u = diagUi;
                final int _f = diagFps;
                saver.submit(() -> { writeRenderDiag(_s, _p, _d, _u, _f); diagWriting = false; });
            }
        }
    }

    /** El jugador golpea al lobo. Si esta vivo: daña. Si esta muerto: despieza (da carne). */
    void hitLobo(Lobos.L l, int tool) {
        if (l == null) return;
        swing = 1f; aimFlash = 1f;
        if (l.dead) {
            if (l.harvestLeft <= 0) { aimLobo = null; return; }
            if (tool != Inventory.KNIFE && tool != Inventory.AXE) {
                say("Necesitas cuchillo o hacha para despiezar");
                aimLobo = null;
                return;
            }
            // 4 golpes: paso 0,3 -> BIG (2). paso 1,2 -> SMALL (2).
            int paso = 4 - l.harvestLeft;
            l.harvestLeft--;
            if (paso == 0 || paso == 3) {
                inv.add(Inventory.MEAT_BIG, 1);
                say("Trozo de carne");
            } else {
                inv.add(Inventory.MEAT_SMALL, 1);
                say("Pedacito de carne");
            }
            bagPulse = 1f;
            playSoundAt(sHitHand, l.x, l.y + 0.3f, l.z, 0.55f, 1.1f + (rng.nextFloat() - 0.5f) * 0.1f);
            if (l.harvestLeft <= 0) say("Cadaver despiezado");
            aimLobo = null;
            return;
        }
        if (tool != Inventory.KNIFE && tool != Inventory.AXE) {
            playSoundAt(sHitHand, l.x, l.y + 0.5f, l.z, 0.4f, 1.0f);
            say("Necesitas cuchillo o hacha");
            aimLobo = null;
            return;
        }
        float dmg = 3f;
        float dx = World.wrapD(l.x - playerPos.x);
        float dz = World.wrapD(l.z - playerPos.z);
        float len = (float) Math.sqrt(dx*dx + dz*dz);
        if (len < 1e-4f) len = 1f;
        dx /= len; dz /= len;
        boolean wasFirst = lobos.playerKillCount == 0;
        boolean died = lobos.damage(l, dmg, dx, dz);
        playSoundAt(sHitHand, l.x, l.y + 0.5f, l.z, 0.7f, 0.85f + (rng.nextFloat() - 0.5f) * 0.1f);
        if (died) {
            lobos.playerKillCount++;
            bagPulse = 1f;
            say("Lobo abatido. Golpealo para despiezarlo");
            if (wasFirst) say("Los lobos ya te temen");
        }
        aimLobo = null;
    }


    /** El jugador golpea a un nativo. Necesita filo (cuchillo/hacha). Al muerto no se le saca nada. */
    void hitNativo(Nativos.N nv, int tool) {
        if (nv == null) return;
        swing = 1f; aimFlash = 1f;
        if (nv.dead) { aimNativo = null; return; }
        if (tool != Inventory.KNIFE && tool != Inventory.AXE) {
            playSoundAt(sHitHand, nv.x, nv.y + 0.8f, nv.z, 0.4f, 1.0f);
            say("Necesitas cuchillo o hacha");
            aimNativo = null;
            return;
        }
        float dx = World.wrapD(nv.x - playerPos.x), dz = World.wrapD(nv.z - playerPos.z);
        float len = (float) Math.sqrt(dx*dx + dz*dz);
        if (len < 1e-4f) len = 1f;
        dx /= len; dz /= len;
        boolean died = nativos.damage(nv, 3f, dx, dz);
        playSoundAt(sHitHand, nv.x, nv.y + 0.8f, nv.z, 0.7f, 0.8f + (rng.nextFloat() - 0.5f) * 0.1f);
        if (died) say("Un nativo cayo");
        aimNativo = null;
    }

    /** El jugador golpea al ciervo. Vivo: daña. Muerto: despieza. */
    void hitDeer(Deer.D d, int tool) {
        if (d == null) return;
        swing = 1f; aimFlash = 1f;
        if (d.dead) {
            if (d.harvestLeft <= 0) { aimDeer = null; return; }
            if (tool != Inventory.KNIFE && tool != Inventory.AXE) {
                say("Necesitas cuchillo o hacha para despiezar");
                aimDeer = null;
                return;
            }
            // 5 golpes: paso 0,2,4 -> BIG (3). paso 1,3 -> SMALL (2).
            int paso = 5 - d.harvestLeft;
            d.harvestLeft--;
            if (paso % 2 == 0) {
                inv.add(Inventory.MEAT_BIG, 1);
                say("Trozo de carne");
            } else {
                inv.add(Inventory.MEAT_SMALL, 1);
                say("Pedacito de carne");
            }
            bagPulse = 1f;
            playSoundAt(sHitHand, d.x, d.y + 0.3f, d.z, 0.55f, 1.1f + (rng.nextFloat() - 0.5f) * 0.1f);
            if (d.harvestLeft <= 0) say("Cadaver despiezado");
            aimDeer = null;
            return;
        }
        if (tool != Inventory.KNIFE && tool != Inventory.AXE) {
            playSoundAt(sHitHand, d.x, d.y + 0.5f, d.z, 0.4f, 1.0f);
            say("Necesitas cuchillo o hacha");
            aimDeer = null;
            return;
        }
        float dmg = 3f;
        float dx = World.wrapD(d.x - playerPos.x);
        float dz = World.wrapD(d.z - playerPos.z);
        float len = (float) Math.sqrt(dx*dx + dz*dz);
        if (len < 1e-4f) len = 1f;
        dx /= len; dz /= len;
        boolean died = Deer.damage(d, dmg, dx, dz);
        playSoundAt(sHitHand, d.x, d.y + 0.6f, d.z, 0.6f, 0.9f + (rng.nextFloat() - 0.5f) * 0.1f);
        if (died) {
            bagPulse = 1f;
            say("Ciervo abatido. Golpealo para despiezarlo");
        }
        aimDeer = null;
    }


    /** Dev: plataforma de piedra 64x64 x 1 debajo del jugador. Lo teleporta arriba. */
    void buildTestPlatform() { dev.buildTestPlatform(); }

    /** Dev: spawnea la entidad idx a 3 bloques adelante del jugador, sobre la superficie. */
    void spawnDevEntity(int idx) { dev.spawnDevEntity(idx); }

    /** Dev: TP a una cueva especifica usando su info {cx, fondoY, cz, vertical}. */
    void teleportDevToCave(float[] info) { dev.teleportDevToCave(info); }

    /** Dev: TP a (wx, wz). Si el punto esta dentro de una cueva, va al fondo de la cueva.
     *  Sino, a la superficie. */
    void teleportDevTo(float wx, float wz) { dev.teleportDevTo(wx, wz); }

    /** HUD del modo developer: minimapa con ciervos + contadores arriba a la derecha. */
    /** HUD dev rediseñado: sidebar izquierdo (7 tabs) + panel derecho + minimapa arriba-derecha. */
    /** HUD dev: minimapa arriba-derecha + sidebar izquierda + panel de contenido, pegados y centrados. */
    void drawDevHud() { dev.drawDevHud(); }

    /** Fila de contenido: x del panel + y con scroll, clipeando contra el panel. */
    float devRowTop() { return devPanelY - 42f; }
    /** Offset Y actual del tab activo. */
    float devScrollY() { return devScroll[devTab]; }
    void setScrollMax(float m) { dev.setScrollMax(m); }

    /** Pinta una fila alternada dentro del panel (o la saltea si esta fuera). */

    /** Tab 0: entidades spawneables. */
    void drawTabEntidades() { dev.drawTabEntidades(); }

    /** Tab 1: cuevas. */
    void drawTabCuevas() { dev.drawTabCuevas(); }

    /** Tab 2: Tiempo. */
    void drawTabTiempo() { dev.drawTabTiempo(); }

    /** Tab 3: builds. */
    void drawTabBuilds() { dev.drawTabBuilds(); }

    /** Tab 4: IA. */
    void drawTabIA() { dev.drawTabIA(); }

    /** Tab 5: Eventos. */
    void drawTabEventos() { dev.drawTabEventos(); }

    /** Tab 7: Actions. Botones de test de sobrecarga. */
    static final String[] DEV_ACTIONS = {
        "TALAR TODO EL MUNDO",
        "Talar robles (mundo)", "Talar pinos (mundo)", "Talar abedules (mundo)", "Talar sauces (mundo)",
        "ROMPER TODAS LAS PROPS (mundo)",
        "Romper arbustos (mundo)", "Romper rocas (mundo)", "Romper vegetacion (mundo)", "Romper hongos (mundo)",
        "MATAR TODAS LAS ENTIDADES (mundo)",
        "Matar ciervos (mundo)", "Matar lobos (mundo)", "Matar slimes (mundo)",
        "Matar critters (mundo)", "Matar ranas (mundo)", "Matar tortugas (mundo)",
    };
    void drawTabActions() { dev.drawTabActions(); }

    /** Ejecuta la accion del boton idx del tab Actions. */
    void devActionsExecute(int idx) { dev.devActionsExecute(idx); }

    /** Tala TODOS los arboles del MUNDO (o de una especie). El scan corre en el worker
     *  (~1M celdas); el spawn de logs y el rebuild de chunks vuelven al main via postRunnable. */
    void devFellAllTrees(int speciesFilter) { dev.devFellAllTrees(speciesFilter); }

    /** Rompe TODAS las props del MUNDO (o de un tipo). Scan en worker; rebuild en main. */
    void devBreakAllProps(int typeFilter) { dev.devBreakAllProps(typeFilter); }

    /** Mata TODAS las entidades del MUNDO (o de un tipo). Toca las listas del main Y el WorldAI. */
    void devKillAllEntities(int filter) { dev.devKillAllEntities(filter); }

    /** Tab 6: Debug info, cortado por lineas visibles. */
    void drawTabDebug() { dev.drawTabDebug(); }

    String devDebugString() { return dev.devDebugString(); }

    /** Dispatcher del click en el panel dev: ejecuta la accion. Retorna true si consumio el toque. */

    /** Click corto en zona de lista del panel (sin drag previo): selecciona fila. */

    /** Dev: spawnea una capsula de suministros justo debajo del jugador, con crater,
     *  escombros y rebuild de los chunks afectados. */
    void testSpawnCapsulaSuministro() { dev.testSpawnCapsulaSuministro(); }

    int chunkCount() { return dev.chunkCount(); }
    int totalVerts() { return dev.totalVerts(); }
    String currentBiomeName() { return isMeadow((int)playerPos.x, (int)playerPos.z) ? "pradera" : "bosque"; }
    boolean isMeadow(int x, int z) { return world != null && world.isMeadow(x, z); }
    boolean inCaveAtPlayer() { return dev.inCaveAtPlayer(); }


    /** Actualiza RAM / CPU / VRAM cada 1 s (llamado desde simulate cuando devMode esta activo). */
    void devUpdateStats(float dt) { dev.devUpdateStats(dt); }

    private boolean cullFlagsSet = false;

    /** Marca los buffers dinamicos (entidades y props) que se culean en CPU. Corre una sola vez. */
    private void setupCullFlags() {
        cullFlagsSet = true;
        shelters.mb.cull = true;     tortugas.mb.cull = true;     recolectores.mb.cull = true;     estructuras.mb.cull = true;
        frogs.mb.cull = true;        capsulas.mb.cull = true;     capsulasSum.mb.cull = true;
        escombrosMet.mb.cull = true; cocinas.mb.cull = true;      mushrooms.mb.cull = true;
        logs.mb.cull = true;         trees.mb.cull = true;        critters.mb.cull = true;
        deer.mb.cull = true;         lobos.mb.cull = true;        nativos.mb.cull = true;
        carts.mb.cull = true;
    }

    /** CPU del dibujo: arma los buffers de vertices de las entidades dinamicas. El renderer solo sube y dibuja. */
    void prepareMeshes() {
        float px = playerPos.x, py = playerPos.y, pz = playerPos.z;
        if (!cullFlagsSet) setupCullFlags();
        MeshBuf.beginCull(cam.frustum, CURVE_K);   // cam.update() ya corrio en simulate()

        frSlimes = !slimes.list.isEmpty();
        if (frSlimes) slimes.build(px, py, pz);

        boolean ghostOn = nbMode == NB_PLACE && placeKind == 0;
        boolean ghostShelter = nbMode == NB_PLACE && placeKind == 1;
        frShelters = !shelters.list.isEmpty() || ghostShelter;
        if (frShelters) shelters.build(px, py, pz, groundTerr, gameTime, ghostShelter, ghostX, ghostY, ghostZ, ghostRot, ghostOk);

        frIntro = (intro != null && intro.activa);
        if (frIntro) intro.build(this, gameTime);

        frCapsulas = !capsulas.isEmpty();
        if (frCapsulas) capsulas.build(px, py, pz, gameTime);

        frCapsulasSum = !capsulasSum.isEmpty();
        if (frCapsulasSum) capsulasSum.build(px, py, pz, gameTime);

        frDestellos = !destellos.isEmpty();
        if (frDestellos) destellos.build(px, py, pz, gameTime);

        frEscombrosMet = !escombrosMet.isEmpty();
        if (frEscombrosMet) escombrosMet.build(px, py, pz);

        frSlimeHead = (slimeAdherido != null);
        if (frSlimeHead) {
            slimeHeadBuf.clear();
            slimes.buildHeadForHud(slimeHeadBuf, gameTime);
        }

        frManip = (manipFase != 0);
        if (frManip) buildManipBuffer(px, py, pz);

        frMedusas = !medusas.isEmpty();
        if (frMedusas) medusas.build(px, py, pz, gameTime);

        frFrogs = !frogs.isEmpty();
        if (frFrogs) frogs.build(px, py, pz);
        frTortugas = !tortugas.isEmpty();
        if (frTortugas) tortugas.build(px, py, pz);
        boolean ghostRec = nbMode == NB_PLACE && placeKind == 6;
        frRecolectores = !recolectores.list.isEmpty() || ghostRec;
        if (frRecolectores) recolectores.build(px, py, pz, gameTime, ghostRec, ghostX, ghostY, ghostZ, ghostOk);
        boolean ghostEst = nbMode == NB_PLACE && placeKind == 7;
        frEstructuras = !estructuras.list.isEmpty() || ghostEst;
        if (frEstructuras) estructuras.build(px, py, pz, gameTime, ghostEst, placeRecipe - com.lexus.umbratum.logica.jugador.Recetas.ESTRUCT_BASE,
                                             ghostX, ghostY, ghostZ, ghostRot, ghostOk);

        frFires = !fires.list.isEmpty() || ghostOn;
        if (frFires) fires.build(px, py, pz, groundTerr, gameTime, ghostOn, ghostX, ghostY, ghostZ, ghostRot, ghostOk);

        boolean ghostCocina = nbMode == NB_PLACE && placeKind == 5;
        frCocinas = !cocinas.list.isEmpty() || ghostCocina;
        if (frCocinas) cocinas.build(px, py, pz, groundTerr, gameTime, ghostCocina, ghostX, ghostY, ghostZ, ghostRot, ghostOk);

        frBrochetas = !brochetas.list.isEmpty();
        if (frBrochetas) brochetas.build(px, py, pz, gameTime);

        frMush = !mushrooms.list.isEmpty();
        if (frMush) mushrooms.build(px, py, pz);

        boolean ghostCart = nbMode == NB_PLACE && placeKind == 3;
        frCarts = !carts.list.isEmpty() || ghostCart;
        if (frCarts) carts.build(px, py, pz, groundTerr, gameTime, ghostCart, ghostX, ghostY, ghostZ, ghostRot, ghostOk);

        boolean ghostLog = nbMode == NB_PLACE && placeKind == 2;
        boolean cutMarkOn = nbMode == NB_NONE && inv.tool == Inventory.AXE && aimLog != null;
        frLogs = !logs.list.isEmpty() || ghostLog || cutMarkOn;
        if (frLogs) {
            boolean cutLong = cutMarkOn && isLongitudinalCut(aimLog);
            int gk = carryingKind < 0 ? Logs.KIND_FULL : carryingKind;
            logs.build(px, py, pz, ghostLog, ghostX, ghostY, ghostZ, ghostYaw,
                       Logs.radOf(gk), Logs.lenOf(gk), uprightGhost, Logs.isPlank(gk), ghostOk, gameTime);
            if (cutMarkOn) {
                float cp2 = MathUtils.cos(pitch);
                float rdx = MathUtils.sin(yaw) * cp2, rdy = MathUtils.sin(pitch), rdz = MathUtils.cos(yaw) * cp2;
                logs.buildCutMark(logs.mb, aimLog, px + rdx * aimLogT, py + rdy * aimLogT, pz + rdz * aimLogT, cutLong, gameTime);
            }
        }

        frTrees = trees.active();
        if (frTrees) trees.build(px, py, pz);

        frLanzas = !lanzas.list.isEmpty();
        if (frLanzas) lanzas.build(px, py, pz);
        frFlechasProj = !flechas.list.isEmpty();
        if (frFlechasProj) flechas.build(px, py, pz);

        frDebris = !debris.isEmpty();
        if (frDebris) debris.build(px, py, pz);

        frWind = !wind.isEmpty();
        if (frWind) wind.build(px, py, pz, smooth(0.05f, 0.35f, dayAmt));

        float[] wm = waterPending.getAndSet(null);
        if (wm != null) waterReady = wm;
        frWater = waterReady != null && waterReady.length > 0;

        frBag = bagT > 0.02f;
        if (frBag) bag.update(inv, bagGround.set(groundTerr, playerPos.y - PHY_EYE), px, py, pz, yaw, gameTime, bagSel, bagSel, -1, hands.flashId, hands.flashT);

        frMap = mapT > 0.02f;
        if (frMap) {
            mapBuf.clear();
            mapModel.begin(px, py, pz);
            mapModel.draw(mapT, yaw, px, pz, mapMarks, mapAimIdx,
                          body.rightHandPos[0], body.rightHandPos[1], body.rightHandPos[2]);
        }

        frCloudVis = smooth(0.05f, 0.35f, dayAmt);
        frClouds = Settings.clouds && frCloudVis > 0.01f;
        if (intro != null && intro.activa && intro.espacio()) frClouds = false;
        frCloudsDirty = frClouds && clouds.update(px, pz, wind.cloudX, wind.cloudZ, rainIntensity);

        frOverlay = false;
        if (miningHit != null && miningT > 0.05f) {
            float hardness = (miningHit.block == World.DIRT || miningHit.block == World.GRASS)
                             ? DIRT_HARDNESS : STONE_HARDNESS;
            float prog = MathUtils.clamp(miningT / hardness, 0f, 1f);
            float pulse = 0.5f + 0.5f * (float) Math.sin(gameTime * 12f);
            blockOverlayBuf.clear();
            // 1) Cubo fantasma: marca QUE bloque estas minando.
            float s = 0.512f + 0.008f * prog;
            blockOverlayBuf.box(miningHit.wx + 0.5f - px, miningHit.y + 0.5f - py, miningHit.wz + 0.5f - pz,
                                s, s, s, 0f, 0.9f, 0.35f + 0.25f * pulse, 0.10f, true);
            // 2) Grietas progresivas sobre la cara visible.
            emitCracks(blockOverlayBuf, miningHit.wx, miningHit.y, miningHit.wz,
                       miningHit.nx, miningHit.ny, miningHit.nz,
                       px, py, pz, prog);
            frOverlay = blockOverlayBuf.n > 0;
            frOverlayAlpha = 0.35f + 0.45f * prog;
        }

    
    
        frCritters = !critters.isEmpty();
        if (frCritters) critters.build(px, py, pz);
        frDeer = !deer.isEmpty();
        if (frDeer) deer.build(px, py, pz);
        frLobos = !lobos.isEmpty();
        if (frLobos) lobos.build(px, py, pz);
        frNativos = !nativos.isEmpty();
        if (frNativos) nativos.build(px, py, pz);
        boolean ghostAla = nbMode == NB_PLACE && placeKind == 4;
        frAla = carriedAla != null || !aladelta.list.isEmpty() || ghostAla;
        if (frAla) {
            // cuando esta agarrada, se dibuja sobre el ojo (relativa a la camara) con el yaw del mundo
            aladelta.build(px, py, pz, carriedAla != null, alaFlying, yaw, pitch, alaRollSm);
            if (ghostAla) aladelta.buildGhost(px, py, pz, ghostX, ghostY, ghostZ, ghostRot, ghostOk);
        }
    }


    /** Construye el buffer del bloque flotante + los rayos azules. */
    void buildManipBuffer(float px, float py, float pz) {
        manipBuf.clear();
        float ox = body.rightHandPos[0] + body.rightHandDir[0] * 0.5f;
        float oy = body.rightHandPos[1] + body.rightHandDir[1] * 0.5f;
        float oz = body.rightHandPos[2] + body.rightHandDir[2] * 0.5f;

        float fx = MathUtils.sin(yaw), fz = MathUtils.cos(yaw);
        float tx = px + fx * 1.20f + MathUtils.cos(yaw) * 0.30f;
        float tz = pz + fz * 1.20f - MathUtils.sin(yaw) * 0.30f;
        float ty = py - 0.30f;
        float bx = World.wrapD(tx - px);
        float bz = World.wrapD(tz - pz);
        float by = ty - py;

        float esc;
        if (manipFase == 1) esc = manipAnimT;
        else if (manipFase == 3) esc = 1f - manipAnimT;
        else esc = 1f;

        if (manipBloque >= 0 && esc > 0.02f) {
            // Bloque miniatura AZUL en lugar del bloque real. Solido + capa emisiva encima.
            float h = 0.16f * esc;
            // Solido azul
            manipBuf.box(bx, by, bz, h, h, h, 0f, 0.30f, 0.55f, 0.95f, false);
            // Capa emisiva fina encima (marco luminoso)
            float hh = 0.19f * esc;
            manipBuf.box(bx, by, bz, hh, 0.02f * esc, hh, 0f, 0.55f, 0.85f, 1.00f, true);
            manipBuf.box(bx, by, bz, 0.02f * esc, hh, hh, 0f, 0.55f, 0.85f, 1.00f, true);
            manipBuf.box(bx, by, bz, hh, hh, 0.02f * esc, 0f, 0.55f, 0.85f, 1.00f, true);
        }

        if (esc > 0.05f) {
            float alpha = (manipFase == 1) ? manipAnimT : (manipFase == 3 ? 1f - manipAnimT : 1f);
            float pulse = 0.75f + 0.25f * (float) Math.sin(gameTime * 18f);
            float rA = 0.30f * alpha * pulse;
            float gA = 0.80f * alpha * pulse;
            float bA = 1.00f * alpha * pulse;

            float dx = bx - ox, dy = by - oy, dz = bz - oz;
            float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len > 0.01f) {
                float ux = dx / len, uy = dy / len, uz = dz / len;
                float grosor = 0.014f * alpha;
                float[] e1 = perpendicular(ux, uy, uz);
                float s1x = e1[0], s1y = e1[1], s1z = e1[2];
                float s2x = uy * s1z - uz * s1y;
                float s2y = uz * s1x - ux * s1z;
                float s2z = ux * s1y - uy * s1x;
                for (int k = 0; k < 4; k++) {
                    float a1x, a1y, a1z, a2x, a2y, a2z;
                    if (k == 0)      { a1x = s1x; a1y = s1y; a1z = s1z; a2x = s2x; a2y = s2y; a2z = s2z; }
                    else if (k == 1) { a1x = s1x; a1y = s1y; a1z = s1z; a2x = -s2x; a2y = -s2y; a2z = -s2z; }
                    else if (k == 2) { a1x = -s1x; a1y = -s1y; a1z = -s1z; a2x = s2x; a2y = s2y; a2z = s2z; }
                    else             { a1x = -s1x; a1y = -s1y; a1z = -s1z; a2x = -s2x; a2y = -s2y; a2z = -s2z; }
                    float p1x = ox + a1x * grosor, p1y = oy + a1y * grosor, p1z = oz + a1z * grosor;
                    float p2x = bx + a1x * grosor, p2y = by + a1y * grosor, p2z = bz + a1z * grosor;
                    float p3x = bx + a2x * grosor, p3y = by + a2y * grosor, p3z = bz + a2z * grosor;
                    float p4x = ox + a2x * grosor, p4y = oy + a2y * grosor, p4z = oz + a2z * grosor;
                    manipBuf.quad(p1x, p1y, p1z, p2x, p2y, p2z, p3x, p3y, p3z, p4x, p4y, p4z,
                                  0f, 0f, 0f, rA, gA, bA, true);
                }
            }
        }
    }

    private static float[] perpendicular(float x, float y, float z) {
        float ax = 0, ay = 1, az = 0;
        if (Math.abs(y) > 0.9f) { ax = 1; ay = 0; az = 0; }
        float cx = y * az - z * ay;
        float cy = z * ax - x * az;
        float cz = x * ay - y * ax;
        float cl = (float) Math.sqrt(cx * cx + cy * cy + cz * cz);
        if (cl < 1e-5f) { cx = 1; cy = 0; cz = 0; cl = 1; }
        return new float[]{ cx / cl, cy / cl, cz / cl };
    }

    /** Sonidos de la cinematica de inicio: zumbido de la nave, alarma, crujidos, impacto y puerta. */
    void introSounds() {
        if (intro == null || !intro.activa) { stopIntroLoops(); return; }
        final float t = intro.t;
        // zumbido de sistemas mientras estamos en la cabina
        if (t < IntroCinematic.T_BLACK1 && sCabinHum != null) {
            float vh = 0.55f * (1f - smooth(IntroCinematic.T_ALARM, IntroCinematic.T_BLACK1, t));
            if (humLoopId < 0) humLoopId = sCabinHum.loop(vh);
            if (humLoopId >= 0) sCabinHum.setVolume(humLoopId, vh);
        } else if (humLoopId >= 0 && sCabinHum != null) { sCabinHum.stop(humLoopId); humLoopId = -1; }
        // alarma roja: el volumen sigue a la intensidad de la alarma
        if (intro.alarmK > 0.02f && sAlarm != null) {
            float va = 0.85f * intro.alarmK;
            if (alarmLoopId < 0) alarmLoopId = sAlarm.loop(va);
            if (alarmLoopId >= 0) sAlarm.setVolume(alarmLoopId, va);
        } else if (alarmLoopId >= 0 && sAlarm != null) { sAlarm.stop(alarmLoopId); alarmLoopId = -1; }
        // crujidos del casco en los sacudones de la cabina
        if ((introSnd & 1) == 0 && t >= IntroCinematic.T_CABIN + 0.55f) { introSnd |= 1; if (sHullCreak != null) sHullCreak.play(0.55f, 1.0f, -0.2f); }
        if ((introSnd & 2) == 0 && t >= IntroCinematic.T_CABIN + 1.65f) { introSnd |= 2; if (sHullCreak != null) sHullCreak.play(0.65f, 0.85f, 0.2f); }
        if ((introSnd & 4) == 0 && t >= IntroCinematic.T_ALARM + 0.2f) { introSnd |= 4; if (sHullCreak != null) sHullCreak.play(0.8f, 0.75f, 0f); }
        // impacto contra el suelo
        if ((introSnd & 8) == 0 && t >= IntroCinematic.T_FALL) {
            introSnd |= 8;
            if (sImpact != null) sImpact.play(1.0f, 1.0f, 0f);
            if (sBoom != null) sBoom.play(0.8f, 0.8f, 0f);
        }
        // metal que se asienta tras el golpe
        if ((introSnd & 16) == 0 && t >= IntroCinematic.T_BLACK2 + 0.7f) { introSnd |= 16; if (sHullCreak != null) sHullCreak.play(0.45f, 0.7f, 0f); }
        // golpes desde afuera y puerta que sale despedida
        if ((introSnd & 32) == 0 && t >= IntroCinematic.T_SETTLE - 0.5f) { introSnd |= 32; if (sDoorKnock != null) sDoorKnock.play(0.9f, 1.0f, 0f); }
        if ((introSnd & 64) == 0 && t >= IntroCinematic.T_SETTLE + (IntroCinematic.T_KNOCK - IntroCinematic.T_SETTLE) * 0.42f + DOOR_CLANG_DELAY) {
            introSnd |= 64;
            if (sDoorClang != null) sDoorClang.play(1.0f, 1.0f, 0.15f);
        }
    }

    void stopIntroLoops() {
        if (alarmLoopId >= 0 && sAlarm != null) { sAlarm.stop(alarmLoopId); alarmLoopId = -1; }
        if (humLoopId >= 0 && sCabinHum != null) { sCabinHum.stop(humLoopId); humLoopId = -1; }
    }

    void initCapsulasHooks() {
        destellos.onBoom = (x, y, z) -> {
            if (sBoom != null) {
                float dx = World.wrapD(x - playerPos.x), dz = World.wrapD(z - playerPos.z);
                float d = (float) Math.sqrt(dx * dx + dz * dz);
                playSoundAt(sBoom, x, y, z, 1.0f, 1.0f - Math.min(0.35f, d / 400f));
            }
        };
        destellos.onLoot = (x, z, kind, n) -> {
            // 1) crater: baja el terreno en parabolico y limpia los props
            world.digCrater(x, z, 6.5f, 3);
            // 2) escombros metalicos alrededor del borde del crater
            escombrosMet.spawnAround(x, z, 4.5f, 10f, 6 + (int)(Math.random() * 4f), groundTerr);
            // 3) capsula en el centro, apoyada en el fondo del crater
            float sy = topSurfaceAt(x, z, Float.NaN);
            if (Float.isNaN(sy)) sy = 1f;
            float yaw = (float) (Math.random() * 6.2831853);
            capsulasSum.add(x, sy, z, yaw, kind, n);
            // 4) si los chunks afectados ya estan cargados, rebuildearlos
            rebuildAround((int) Math.floor(x), (int) Math.floor(z));
        };
        medusas.onFusionCompleta = id -> {
            if (worldAI != null) worldAI.marcarGigante(id);
        };
        capsulasSum.onLoot = (x, y, z, kind, n) -> {
            if (kind == CapsulasSuministro.LOOT_LATAS) {
                inv.count[Inventory.LATA] += n;
            } else if (kind == CapsulasSuministro.LOOT_BARRITAS) {
                inv.count[Inventory.BARRITA] += n;
            } else if (kind == CapsulasSuministro.LOOT_MANIPULADOR) {
                if (inv.count[Inventory.MANIPULADOR] == 0) {
                    inv.count[Inventory.MANIPULADOR] = 1;
                    say("Manipulador de materia obtenido");
                }
            } else {
                int nl = (n + 1) / 2, nb = n / 2;
                if (nl > 0) inv.count[Inventory.LATA] += nl;
                if (nb > 0) inv.count[Inventory.BARRITA] += nb;
            }
            bagPulse = 1f;
        };
    }

    void renderLoading() { dev.renderLoading(); }

    /** Toda la simulacion: input, fisica, IA, colisiones, animaciones, clima. */
    void simulate(float dtRaw, boolean full) {
        updateLighting();
        if (intro != null && intro.activa && intro.espacio()) {
            // en el espacio: todo negro de fondo, sin luz del mundo. La intro se dibuja con luz plana
            // (u_flatLight=1 en el shader), asi que las constantes de luz no afectan a la cabina.
            sunCol.set(0f, 0f, 0f);
            skyAmb.set(0f, 0f, 0f);
            groundAmb.set(0f, 0f, 0f);
            fogCol.set(0.008f, 0.010f, 0.018f);
            fogStart = 30f;
            fogEnd = 120f;
        }
        inv.refreshHotItem();
        if (world == null) return;
        // Capturar thumbnail UNA sola vez, en el primer frame del mundo ya renderizado.
        // El jugador ya esta en el mundo; el freeze de 100-300 ms cae sobre el primer frame.
        if (thumbPendiente) {
            thumbPendiente = false;
            try {
                byte[] t = captureThumbBytes();
                if (t != null && t.length > 0) thumbCache = t;
            } catch (Throwable ignored) {}
        }
        if (!paused) {   // animaciones que siguen aunque el mundo esté congelado (mochila abierta)
            gameTime = (gameTime + dtRaw) % 1000f;
            bagT += MathUtils.clamp((bagOpen ? 1f : 0f) - bagT, -dtRaw * 3.2f, dtRaw * 3.2f);
            if (bagOpen || bagT > 0.001f) hands.update(dtRaw, inv, bag);
            else if (hands.phase != BagHands.IDLE || hands.carryR >= 0 || hands.carryL >= 0) hands.reset();
            nbT += MathUtils.clamp((nbMode == NB_PAGE ? 1f : 0f) - nbT, -dtRaw * 2.4f, dtRaw * 2.4f);
            nbFlip = Math.max(0f, nbFlip - dtRaw * 4.5f);
            mapT += MathUtils.clamp((mapOpen ? 1f : 0f) - mapT, -dtRaw * 3f, dtRaw * 3f);
            fires.update(dtRaw);
            // capsulas de suministros: timer de aparicion + update + destello
            if (intro == null || !intro.activa) {
                nextCapsuleT -= dtRaw;
                if (nextCapsuleT <= 0f) {
                    nextCapsuleT = 90f + (float)(Math.random() * 120f);
                    if (capsulasSum.list.size() < CapsulasSuministro.MAX) {
                        destellos.jugadorTieneManipulador = (inv.count[Inventory.MANIPULADOR] > 0);
                        destellos.trigger(playerPos.x, playerPos.z);
                    }
                }
                capsulasSum.update(dtRaw, playerPos.x, playerPos.y, playerPos.z);
                destellos.update(dtRaw, playerPos.x, playerPos.z);
                escombrosMet.update(dtRaw);
                medusas.update(dtRaw, playerPos.x, playerPos.y, playerPos.z, gameTime);
                // Animacion del manipulador
                if (manipFase == 1) {
                    manipAnimT += dtRaw * 5f;
                    if (manipAnimT >= 1f) { manipAnimT = 1f; manipFase = 2; }
                } else if (manipFase == 3) {
                    manipAnimT += dtRaw * 5f;
                    if (manipAnimT >= 1f) { manipAnimT = 0f; manipFase = 0; }
                }
            }
            cocinas.update(dtRaw);
            brochetas.update(dtRaw);
            shelters.update(dtRaw);
            carts.update(dtRaw, groundTerr);
            aladelta.update(dtRaw);
            logs.update(dtRaw);
            trees.update(dtRaw);
            carryT += MathUtils.clamp((carryingKind >= 0 ? 1f : 0f) - carryT, -dtRaw * 3f, dtRaw * 3f);
            if (hands.depositedId >= 0) {                    // la mano acaba de dejar algo en el plato
                int id = hands.depositedId;
                if (inv.count[id] > 0) inv.count[id]--;
                bag.plateItems.add(id);
                hands.depositedId = -1;
            }
            if (inv.lastCrafted >= 0) {                      // se acaba de craftear una herramienta
                say(toolName(inv.lastCrafted) + " creado y equipado");
                inv.lastCrafted = -1; bagPulse = 1f;
            }
            updatePlateMatch();
            updateWeather(dtRaw);
            updateWindEnv(dtRaw);
            rain.update(dtRaw, rainIntensity, wind.dirX, wind.dirZ, wind.intensity);
            // loop de lluvia (volumen segun intensidad)
            if (rainIntensity > 0.05f) {
                if (rainLoopId < 0 && sRainLoop != null) rainLoopId = sRainLoop.loop(0f);
                if (rainLoopId >= 0) {
                    sRainLoop.setVolume(rainLoopId, Math.min(0.55f, rainIntensity * 0.55f));
                    sRainLoop.setPitch(rainLoopId, 0.92f + rainIntensity * 0.18f);
                }
            } else if (rainLoopId >= 0 && sRainLoop != null) {
                sRainLoop.stop(rainLoopId); rainLoopId = -1;
            }
            // loop de viento: volumen y pitch segun bioma + intensidad
            {
                float tgtVol   = wind.intensity * 0.30f;
                float tgtPitch = 1.0f;

                // Arboles -> hueco: mas volumen, pitch un poco mas bajo
                tgtVol   *= (1f + windTreeAmt * 0.9f);
                tgtPitch -= windTreeAmt * 0.20f;

                // Vegetacion baja -> silbido: pitch mas alto, volumen leve
                tgtPitch += windVegAmt * 0.50f;
                tgtVol   *= (0.85f + windVegAmt * 0.25f);

                // Planicie limpia -> apenas audible
                if (windTreeAmt < 0.05f && windVegAmt < 0.15f) tgtVol *= 0.20f;

                // Bajo tierra -> apagar segun cobertura y profundidad del techo
                tgtVol   *= (1f - windCeilAmt * 0.98f);
                tgtPitch -= windCeilAmt * 0.25f;

                // Cinematica: silencio en cabina (espacio), ventarron en reingreso
                if (intro != null && intro.activa) {
                    if (intro.enCabina()) { tgtVol = 0f; }
                    else if (intro.enCaida()) { tgtVol = 0.55f; tgtPitch = 1.55f; }
                }
                // Clamp y suavizado
                if (tgtVol < 0f) tgtVol = 0f;
                if (tgtVol > 0.55f) tgtVol = 0.55f;
                if (tgtPitch < 0.5f) tgtPitch = 0.5f;
                if (tgtPitch > 1.7f) tgtPitch = 1.7f;

                float k = Math.min(1f, dtRaw * 1.5f);
                windVolSm   += (tgtVol   - windVolSm)   * k;
                windPitchSm += (tgtPitch - windPitchSm) * k;

                if (Settings.wind && windVolSm > 0.01f && sWindLoop != null) {
                    if (windLoopId < 0) windLoopId = sWindLoop.loop(windVolSm);
                    if (windLoopId >= 0) {
                        sWindLoop.setVolume(windLoopId, windVolSm);
                        sWindLoop.setPitch(windLoopId, windPitchSm);
                    }
                } else if (windLoopId >= 0 && sWindLoop != null) {
                    sWindLoop.stop(windLoopId); windLoopId = -1;
                }
            }
            // loop de fogata cercana
            Campfires.Fire nfLf = fires.nearestLit(playerPos.x, playerPos.z, FIRE_RADIUS + 2f);
            float fireVol = 0f;
            if (nfLf != null) {
                float fdx = World.wrapD(nfLf.x - playerPos.x), fdz = World.wrapD(nfLf.z - playerPos.z);
                float fd_ = (float) Math.sqrt(fdx * fdx + fdz * fdz);
                fireVol = Math.max(0f, 1f - fd_ / (FIRE_RADIUS + 2f));
                fireVol = fireVol * fireVol * 0.6f;
            }
            if (fireVol > 0.03f) {
                if (fireLoopId < 0 && sFireLoop != null) fireLoopId = sFireLoop.loop(fireVol);
                if (fireLoopId >= 0) sFireLoop.setVolume(fireLoopId, fireVol);
            } else if (fireLoopId >= 0 && sFireLoop != null) {
                sFireLoop.stop(fireLoopId); fireLoopId = -1;
            }
            // loop de reingreso atmosferico: plasma + ventarron, solo durante la caida
            {
                boolean caida = (intro != null && intro.activa && intro.enCaida());
                if (caida && sReentry != null) {
                    if (reentryLoopId < 0) reentryLoopId = sReentry.loop(0.85f);
                    if (reentryLoopId >= 0) {
                        float heatK = intro.heat;
                        sReentry.setVolume(reentryLoopId, 0.75f + 0.25f * heatK);
                        sReentry.setPitch(reentryLoopId, 0.95f + 0.15f * heatK);
                    }
                } else if (reentryLoopId >= 0 && sReentry != null) {
                    sReentry.stop(reentryLoopId); reentryLoopId = -1;
                }
            }
            // reproductor de ecos pendientes
            for (int i = pendingSounds.size() - 1; i >= 0; i--) {
                PendingSound ps = pendingSounds.get(i);
                ps.delay -= dtRaw;
                if (ps.delay <= 0f) {
                    ps.s.play(ps.volume, ps.pitch, ps.pan);
                    pendingSounds.remove(i);
                }
            }
            enclosureTimer -= dtRaw;
            updateSleep(dtRaw);
            msgT = Math.max(0f, msgT - dtRaw);
            bagPulse = Math.max(0f, bagPulse - dtRaw * 1.5f);
            dmgFlash = Math.max(0f, dmgFlash - dtRaw * 1.5f);
            if (danioSlowT > 0f) danioSlowT = Math.max(0f, danioSlowT - dtRaw);
            // Slime adherido: daño continuo cada 1.5 s (disuelve al jugador).
            if (slimeAdherido != null) {
                slimeAdherido.digestT -= dtRaw;   // reuso digestT como timer de daño
                if (slimeAdherido.digestT <= 0f) {
                    slimeAdherido.digestT = 1.5f;
                    recibirDanio(40f, slimeAdherido.x, slimeAdherido.z);
                    playSoundAt(sBite, playerPos.x, playerPos.y, playerPos.z, 0.6f, 1.4f);
                }
            }
            // Duración del swing según el arma: el hacha es pesada, el cuchillo ligero.
            float swingRate = inv.tool == Inventory.AXE ? 1.8f
                            : inv.tool == Inventory.HAMMER ? 2.2f
                            : inv.tool == Inventory.PICKAXE ? 2.5f
                            : 2.8f;                          // cuchillo o manos
            swing = Math.max(0f, swing - dtRaw * swingRate);
            aimFlash = Math.max(0f, aimFlash - dtRaw * 4f);
        }

        if (full) {
            float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.05f);
            tod += dt / DAY_SECONDS;
            if (tod >= 1f) tod -= 1f;
            playTime += dt;
            autosaveT += dt;
            if (autosaveT >= AUTOSAVE_EVERY) { autosaveT = 0f; saveNow(false); }
            hitTimer -= dt;
            logs.updatePhysics(dt, groundTerr);
            debris.update(dt, groundTerr);
            float pSpd = (float)Math.sqrt(hvx*hvx + hvz*hvz);
            if (!devAiPaused) {
                critters.update(dt, playerPos.x, playerPos.y, playerPos.z, groundTop, world, dayAmt < 0.35f, rainIntensity > 0.3f);
                // ranas: aparecen despues de 2 min de lluvia fuerte sostenida.
                // cuando para la lluvia fuerte, cuentan 1 min y se van solas (sin dropear nada).
                if (rainIntensity > 0.5f) {
                    rainAccumT += dt;
                    rainDryT = 0f;
                    if (rainAccumT >= 120f) {
                        frogSpawnT -= dt;
                        if (frogSpawnT <= 0f) {
                            frogSpawnT = 3f + rng.nextFloat() * 5f;
                            if (frogs.list.size() < Frogs.MAX) {
                                float aF = rng.nextFloat() * 6.2832f;
                                float dF = 6f + rng.nextFloat() * 12f;
                                float sxF = World.wrapP(playerPos.x + (float) Math.cos(aF) * dF);
                                float szF = World.wrapP(playerPos.z + (float) Math.sin(aF) * dF);
                                float syF = terrainSurfaceAt(sxF, szF, playerPos.y - PHY_EYE);
                                if (!Float.isNaN(syF)) frogs.spawn(sxF, syF, szF);
                            }
                        }
                    }
                } else if (rainAccumT > 0f) {
                    rainDryT += dt;
                    if (rainDryT >= 60f) {
                        // si hay mas de 10 ranas, mueren 5 al azar; si hay 10 o menos no se
                        // cumple la condicion y no se mueren solas.
                        if (frogs.list.size() > 10) {
                            for (int k = 0; k < 5 && !frogs.list.isEmpty(); k++) {
                                frogs.list.remove(rng.nextInt(frogs.list.size()));
                            }
                        }
                        rainDryT = 0f;
                    }
                }
                if (!devAiPaused) frogs.update(dt, playerPos.x, playerPos.y, playerPos.z, groundTop, world, critters, dayAmt < 0.35f);
            if (!devAiPaused) tortugas.update(dt, playerPos.x, playerPos.y, playerPos.z, groundTop, world);
            recolectores.update(dt, rainIntensity, groundTerr);
            estructuras.update(dt);
            updateStats(dt);
                deer.update(dt, playerPos.x, playerPos.y, playerPos.z, pSpd, groundTop, world);
                // El lobo recibe: si el jugador tiene arma, hacia donde mira, si es de noche,
                // y la lista de ciervos materializados (para elegir presa).
                boolean playerArmed = inv.tool >= 0 && Inventory.isTool(inv.tool);
                boolean isNight = dayAmt < 0.35f;
                // Reconstruir el entorno del jugador (fogatas + construcciones cercanas)
                lobosEnv.fireCount = 0;
                for (Campfires.Fire f : fires.list) {
                    if (f.state != Campfires.LIT) continue;
                    if (lobosEnv.fireCount >= lobosEnv.fireX.length) break;
                    lobosEnv.fireX[lobosEnv.fireCount] = f.x;
                    lobosEnv.fireZ[lobosEnv.fireCount] = f.z;
                    lobosEnv.fireCount++;
                }
                lobosEnv.buildCount = 0;
                for (Shelters.Shelter sh : shelters.list) {
                    if (lobosEnv.buildCount >= lobosEnv.buildX.length) break;
                    lobosEnv.buildX[lobosEnv.buildCount] = sh.x;
                    lobosEnv.buildZ[lobosEnv.buildCount] = sh.z;
                    lobosEnv.buildCount++;
                }
                for (Carts.Cart c : carts.list) {
                    if (lobosEnv.buildCount >= lobosEnv.buildX.length) break;
                    lobosEnv.buildX[lobosEnv.buildCount] = c.x;
                    lobosEnv.buildZ[lobosEnv.buildCount] = c.z;
                    lobosEnv.buildCount++;
                }
                lobos.update(dt, playerPos.x, playerPos.y, playerPos.z, pSpd,
                             playerArmed, yaw, isNight, groundTop, world, deer, lobosEnv);
                nativos.update(dt, playerPos.x, playerPos.y, playerPos.z, pSpd,
                             playerArmed, yaw, isNight, groundTop, world, nativosEnv);
            }
            if (worldAI != null) {
                worldAISyncT -= dt;
                if (worldAISyncT <= 0f) { worldAISyncT = 1.0f; syncWithWorldAI(); }
            }
            // lagartijas de ambiente: cada 5s, chance en piedritas cerca
            {
                ambientLizT -= dt;
                if (ambientLizT <= 0f) {
                    ambientLizT = 5f;
                    if (critters.list.size() < 24 && rng.nextFloat() < 0.35f) {
                        for (int k = 0; k < 6; k++) {
                            float a = rng.nextFloat() * 6.2832f;
                            float d = 12f + rng.nextFloat() * 12f;
                            float sx = World.wrapP(playerPos.x + (float)Math.cos(a) * d);
                            float sz = World.wrapP(playerPos.z + (float)Math.sin(a) * d);
                            float ps = world.propSurface(sx, sz);
                            float gr = world.effectiveHeight((int)Math.floor(sx), (int)Math.floor(sz)) + 1f;
                            if (ps > gr + 0.3f && ps < gr + 1.2f) {
                                critters.spawnLizard(sx, ps + 0.02f, sz);
                                break;
                            }
                        }
                    }
                }
            }
            critters.checkStomp(playerPos.x, playerPos.y, playerPos.z);
            wind.update(dt, playerPos.x, playerPos.y, playerPos.z, cam.direction.x, cam.direction.z, groundTop);
            // override del modo dev: forzar direccion e intensidad
            if (devMode && devVientoOn) {
                float dx, dz;
                switch (devVientoDir) {
                    case 0: dx = 0f; dz = -1f; break;   // N
                    case 1: dx = 0f; dz =  1f; break;   // S
                    case 2: dx = 1f; dz =  0f; break;   // E
                    default: dx = -1f; dz = 0f; break;  // O
                }
                wind.forced = true;
                wind.forcedDirX = dx; wind.forcedDirZ = dz;
                wind.forcedIntensity = devVientoIntensity;
            } else {
                wind.forced = false;
            }
            logSndT -= dt;
            if (logs.impact > 1.5f && logSndT <= 0f && sPlaceWood != null) {      // caida o choque de un tronco
                logSndT = 0.15f;
                playSoundAt(sPlaceWood, logs.impactX, logs.impactY, logs.impactZ,
                            Math.min(0.9f, 0.12f + logs.impact * 0.07f), 0.70f + rng.nextFloat() * 0.12f);
            }
            updateMiningDecay(dt);
            updateGrabbedCart();

            // ---- Lectura del acelerometro (roll izq/der) ----
            if (carriedAla != null || alaFlying) {
                float ay = Gdx.input.getAccelerometerY();
                alaRoll = MathUtils.clamp(ay / 9.0f, -1f, 1f);      // -1 izquierda .. +1 derecha
            } else alaRoll = 0f;

            // ---- Despegue: SOLO en el aire ----
            // No despegamos corriendo por el llano ni bajando una cuesta: eso es caminar.
            // Despegamos SOLO cuando estamos en el aire (saltando o cayendo) y la velocidad
            // relativa al aire supera el umbral. Asi el ala no "engancha" mientras corres.
            if (carriedAla != null && !alaFlying && !pOnGround && vy < 1f) {
                float windX = wind.dirX * wind.intensity * 8f;
                float windZ = wind.dirZ * wind.intensity * 8f;
                float avx = hvx - windX;
                float avz = hvz - windZ;
                float aSpeed = (float) Math.sqrt(avx * avx + vy * vy + avz * avz);
                if (aSpeed > 4.0f) {
                    alaFlying = true;
                    alaFlightT = 0f;
                    alaSpeed = aSpeed;
                    alaStalled = false;
                    pitch = Math.max(pitch, 0.10f);
                    say("Despegaste! " + (int) aSpeed + " m/s");
                }
            }

            if (devMode) {                    // modo dev: 10+ de cada recurso plano, siempre
                for (int id : DEV_INF_RES) if (inv.count[id] < DEV_INF_QTY) inv.count[id] = DEV_INF_QTY;
                devUpdateStats(dt);
                if (devTabletOpen && devTab == 6) {
                    devThreadsNextT -= dt;
                    if (devThreadsNextT <= 0f) {
                        devThreadsNextT = 1f;
                        saver.submit(() -> { devThreadsPub = devThreadMon.run(); });
                    }
                }
            }
            int pwx = (int)Math.floor(playerPos.x), pwz = (int)Math.floor(playerPos.z);
            float wYpre = water.surfaceY(pwx, pwz, world);
            boolean inWaterPre = !Float.isNaN(wYpre) && (playerPos.y - 1.7f) < wYpre;
            float wMul = inWaterPre ? 0.55f : 1f;
            float fxDir = MathUtils.sin(yaw), fzDir = MathUtils.cos(yaw);
            float rx = -MathUtils.cos(yaw), rz = MathUtils.sin(yaw);
            if (grabbedCart != null) sprint = false;                 // con el carro en las manos no se corre
            float inX = fxDir * fwd + rx * side, inZ = fzDir * fwd + rz * side;
            float inL = (float)Math.sqrt(inX * inX + inZ * inZ);
            if (inL > 1f) { inX /= inL; inZ /= inL; }
            float topSpeed = (sprint ? PHY_SPRINT : PHY_WALK) * wMul;
            if (danioSlowT > 0f) topSpeed *= 0.5f;   // lentitud tras impacto fuerte
            if (grabbedCart != null) topSpeed *= 0.65f;              // y ademas camina mas lento
            if (pOnGround || inWaterPre) {
                // suelo / agua: respuesta casi inmediata (friccion alta)
                float kk = Math.min(1f, dt * 22f);
                hvx += (inX * topSpeed - hvx) * kk;
                hvz += (inZ * topSpeed - hvz) * kk;
            } else {
                // en el aire: se conserva la inercia (0.91/tick) y el control es debil (0.02 b/tick^2, x1.3 corriendo)
                float fr = (float)Math.pow(0.91, dt * 20.0);
                hvx *= fr; hvz *= fr;
                float acc = 8f * (sprint ? 1.3f : 1f) * dt;
                hvx += inX * acc; hvz += inZ * acc;
            }
            float mvx = hvx * dt;
            float mvz = hvz * dt;

            boolean moving = (fwd != 0 || side != 0) && vy == 0f;
            float moveTarget = moving ? (sprint ? 1.5f : 1.0f) : 0f;
            moveAmt += (moveTarget - moveAmt) * Math.min(1f, dt * 10f);
            float prevPhase = walkPhase;
            walkPhase = (walkPhase + dt * moveAmt * 12f) % MathUtils.PI2;
            if (moving && moveAmt > 0.3f) {
                // cada media vuelta de fase = un paso
                float stepLen = MathUtils.PI2 / 2f;
                stepAccum += (walkPhase >= prevPhase) ? (walkPhase - prevPhase) : (walkPhase + MathUtils.PI2 - prevPhase);
                while (stepAccum >= stepLen) {
                    stepAccum -= stepLen;
                    Sound stepSnd = sStepGrass;
                    float stFeet = playerPos.y - 1.7f;
                    float lgSurf = logs.surfaceAt(playerPos.x, playerPos.z, stFeet);
                    float surfSt = topSurfaceAt(playerPos.x, playerPos.z, stFeet);
                    if (lgSurf >= 0f && Math.abs(surfSt - lgSurf) < 0.05f) {
                        stepSnd = sStepWood;                        // pisas un tronco
                    } else {
                        int bwx = (int) Math.floor(playerPos.x), bwz = (int) Math.floor(playerPos.z);
                        int bBlk = world.blockAt(bwx, (int) Math.floor(surfSt - 0.5f), bwz);
                        if (bBlk == World.STONE) stepSnd = sStepStone;
                        else stepSnd = sStepGrass;
                    }
                    float stepVol = sprint ? 0.55f : 0.35f;
                    if (stepSnd == sStepWood) stepVol *= 1.55f;      // la madera suena mas bajo por su espectro
                    playSoundAt(stepSnd, playerPos.x, playerPos.y - 1.7f, playerPos.z,
                                stepVol, 0.95f + (rng.nextFloat() - 0.5f) * 0.1f);
                }
            } else stepAccum = 0f;

            float feetY = playerPos.y - PHY_EYE;
            // empujon: cuando el jugador se mueve y esta pegado a un tronco por encima de los pies
            if (moving) {
                logs.push(playerPos.x, playerPos.z, mvx, mvz, dt, feetY);
                carts.push(playerPos.x, playerPos.z, mvx, mvz, dt, feetY);
            }
            // Cuerpo del jugador (PlayerBody): un solo modelo de apoyo/bloqueo para terreno, rampas, props y madera.
            if (pbody == null || pbody.world != world) pbody = new PlayerBody(world, worldSolids);
            pbody.x = playerPos.x; pbody.z = playerPos.z; pbody.feet = feetY;
            pbody.vy = vy; pbody.hvx = hvx; pbody.hvz = hvz; pbody.grounded = pOnGround;
            pbody.unstick();                                  // algo cayo encima / bloque nuevo: sale hacia arriba
            pbody.walk(dt, mvx, mvz);                         // subpasos, escalones, rampas, deslizar por paredes
            playerPos.x = pbody.x; playerPos.z = pbody.z; playerPos.y = pbody.feet + PHY_EYE;
            pOnGround = pbody.grounded;

            // el mundo da la vuelta: la posición siempre queda en [0, WORLD_SIZE)
            if (playerPos.x >= WORLD_SIZE) playerPos.x -= WORLD_SIZE;
            else if (playerPos.x < 0) playerPos.x += WORLD_SIZE;
            if (playerPos.z >= WORLD_SIZE) playerPos.z -= WORLD_SIZE;
            else if (playerPos.z < 0) playerPos.z += WORLD_SIZE;

            float terrHere = terrainSurfaceAt(playerPos.x, playerPos.z, playerPos.y - PHY_EYE);
            float wY = water.surfaceY(pwx, pwz, world);
            boolean inWater = !Float.isNaN(wY) && (playerPos.y - 1.7f) < wY;
            underwater = !Float.isNaN(wY) && playerPos.y < wY;
            if (underwater) air -= dt / 30f; else air += dt / 6f;
            air = MathUtils.clamp(air, 0f, 1f);

            if (inWater) {
                // nadar: flotar con la cabeza afuera del charco
                float targetEye = wY + 0.5f;
                float diff = targetEye - playerPos.y;
                vy += diff * 8f * dt;
                if (jumpId >= 0) vy += 24f * dt;
                vy *= (1f - Math.min(0.9f, 5f * dt));
                pOnGround = false;
                float nyy2 = playerPos.y + vy * dt;
                float minY = terrHere + 1.7f;
                if (nyy2 < minY) { nyy2 = minY; vy = 0; }
                playerPos.y = nyy2;
            } else if (alaFlying) {
                // ============ VUELO SIMPLE DEL ALA DELTA ============
                // El ala avanza sola a velocidad FIJA respecto al aire. El viento se suma
                // aparte (te empuja). Sin stall, sin alpha, sin perdida. Es un planeador
                // magico pero divertido.
                float pitchRate = 1.8f;
                if (alaUpId >= 0)   pitch = MathUtils.clamp(pitch + pitchRate * dt, -1.0f, 1.0f);
                if (alaDownId >= 0) pitch = MathUtils.clamp(pitch - pitchRate * dt, -1.0f, 1.0f);
                alaRollSm += (alaRoll - alaRollSm) * Math.min(1f, dt * 4f);
                yaw -= alaRollSm * 1.8f * dt;

                final float V_CRUISE = 14f;           // velocidad de crucero del ala
                final float V_MAX    = 20f;           // tope en picada
                final float V_STALL  = 5.0f;          // por debajo de esto, si subis forzado -> perdida
                final float V_RECOVER = 8.0f;         // velocidad para recuperar el vuelo (histeresis)

                float airVx, airVy, airVz;

                if (!alaStalled) {
                    // === MODO DIRECCIONAL ===
                    // El cruise SOLO empuja cuando volas horizontal o picando. Subiendo,
                    // el cruise no ayuda: la gravedad proyectada gana y el ala se frena.
                    // Sin esto el cruise cancelaba la gravedad y podias subir sin limite.
                    float cruiseFactor = 1f - Math.min(1f, Math.abs(pitch) * 1.5f);
                    if (cruiseFactor < 0f) cruiseFactor = 0f;
                    alaSpeed += (V_CRUISE - alaSpeed) * Math.min(1f, dt * 0.28f) * cruiseFactor;
                    // Gravedad proyectada asimetrica: subir cuesta mas, picar gana menos.
                    // Antes era simetrica a 0.55.
                    float gravK = (pitch > 0f) ? 0.75f : 0.30f;
                    alaSpeed -= MathUtils.sin(pitch) * 9.8f * gravK * dt;
                    if (alaSpeed > V_MAX) alaSpeed = V_MAX;
                    if (alaSpeed < 0.5f) alaSpeed = 0.5f;

                    float cpF = MathUtils.cos(pitch);
                    airVx = MathUtils.sin(yaw) * cpF * alaSpeed;
                    airVz = MathUtils.cos(yaw) * cpF * alaSpeed;
                    airVy = MathUtils.sin(pitch) * alaSpeed;

                    // --- ENTRADA EN PERDIDA ---
                    // Entrás si estas lento Y subiendo forzado. Con pitch > 0.15 y alaSpeed < 5,
                    // el ala no puede generar sustentacion suficiente y cae.
                    if (alaSpeed < V_STALL && pitch > 0.15f) {
                        alaStalled = true;
                        alaStallVx = airVx;
                        alaStallVy = airVy;
                        alaStallVz = airVz;
                        say("Perdida!");
                    }
                } else {
                    // === MODO STALL: el ala no vuela, el aire te frena y la gravedad te tira ===
                    // El pitch no genera sustentacion. La velocidad sigue la direccion previa
                    // pero la gravedad la curva hacia abajo. El drag frena el avance.
                    alaStallVy -= 9.8f * dt;                     // gravedad real
                    float drag = Math.min(0.5f, 0.15f * dt);
                    alaStallVx *= (1f - drag);
                    alaStallVz *= (1f - drag);
                    alaStallVy *= (1f - drag * 0.5f);            // el eje Y no frena tanto

                    airVx = alaStallVx;
                    airVy = alaStallVy;
                    airVz = alaStallVz;

                    // --- RECUPERACION ---
                    // Cuando la gravedad ya te dio suficiente velocidad, el ala engancha de
                    // nuevo. Al salir, se recoloca la direccion segun la velocidad actual
                    // (que va a estar apuntando para abajo) y el jugador puede tirar de la
                    // nariz para remontar.
                    float mag = (float) Math.sqrt(airVx*airVx + airVy*airVy + airVz*airVz);
                    if (mag > V_RECOVER) {
                        alaStalled = false;
                        alaSpeed = mag;
                        // Direccion efectiva = la velocidad de salida
                        yaw = (float) Math.atan2(airVx, airVz);
                        float horiz = (float) Math.sqrt(airVx*airVx + airVz*airVz);
                        pitch = MathUtils.clamp((float) Math.atan2(airVy, Math.max(horiz, 0.01f)), -1.0f, 1.0f);
                        say("Recuperado");
                    }
                }

                float windX = wind.dirX * wind.intensity * 8f;
                float windZ = wind.dirZ * wind.intensity * 8f;

                // Asignacion absoluta (no acumulativa): ningun otro bloque puede borrar esto.
                float fVx = airVx + windX;
                float fVz = airVz + windZ;
                float fVy = airVy;

                pbody.x = playerPos.x; pbody.z = playerPos.z; pbody.feet = playerPos.y - PHY_EYE;
                pbody.vy = 0f; pbody.hvx = 0f; pbody.hvz = 0f; pbody.grounded = false;
                pbody.walk(dt, fVx * dt, fVz * dt);
                playerPos.x = pbody.x; playerPos.z = pbody.z;
                float nyA = playerPos.y + fVy * dt;
                if (nyA < PHY_EYE) { nyA = PHY_EYE; fVy = 0f; }
                if (nyA > 400f) { nyA = 400f; fVy = 0f; }
                playerPos.y = nyA;
                hvx = fVx; hvz = fVz; vy = fVy;
                pOnGround = false;
                underwater = false;

                alaVelAntesDeChocar = (float) Math.sqrt(fVx * fVx + fVy * fVy + fVz * fVz);
                float gY = topSurfaceAt(playerPos.x, playerPos.z, playerPos.y - PHY_EYE);
                if (!Float.isNaN(gY) && playerPos.y - PHY_EYE <= gY + 0.15f) {
                    alaFlying = false;
                    // Daño por impacto del ala contra el terreno.
                    aplicarDanioPorVelocidad(alaVelAntesDeChocar);
                    pOnGround = true;
                    hvx *= 0.3f; hvz *= 0.3f; vy = 0f;
                    alaUpId = alaDownId = alaReleaseId = -1;
                    alaFlightT = 0f;
                    alaSpeed = 0f;
                    alaStalled = false;
                    pitch = 0f;
                    say("Tocaste el piso. Corre o salta para volver a despegar.");
                }
            } else if (devMode && devFlying) {
                // Modo developer: vuelo libre. Botones UP / DOWN. Sin gravedad.
                float flySp = 9f;
                float vv = 0f;
                if (flyUpId >= 0) vv += flySp;
                if (flyDownId >= 0) vv -= flySp;
                float nyy = playerPos.y + vv * dt;
                if (nyy < 1.7f) nyy = 1.7f;
                if (nyy > 400f) nyy = 400f;
                playerPos.y = nyy;
                vy = 0f;
                pOnGround = false;
            } else {
                jumpCd -= dt;
                if (jumpId >= 0 && pOnGround && jumpCd <= 0f) tryJump();   // mantener el boton = saltos seguidos
                // gravedad / aterrizaje / golpe de cabeza (parabola exacta: el apice del salto es PHY_JUMP_H)
                pbody.x = playerPos.x; pbody.z = playerPos.z; pbody.feet = playerPos.y - PHY_EYE;
                pbody.vy = vy; pbody.grounded = pOnGround;
                boolean pOnGroundAntes = pOnGround;
                float vyAntes = vy;
                pbody.fall(dt);
                playerPos.y = pbody.feet + PHY_EYE; vy = pbody.vy; pOnGround = pbody.grounded;
                // Al aterrizar (antes estaba en el aire, ahora en el piso): daño por caida.
                if (!pOnGroundAntes && pOnGround && vyAntes < 0f) {
                    aplicarDanioPorVelocidad(-vyAntes);
                }
            }
            rescueIfTrapped();

            if (!devAiPaused) slimes.update(dt, playerPos.x, playerPos.z, playerPos.y - PHY_EYE, groundTop, groundTerr, tortugas);
            // agua: automata + malla corren en el WORKER, no en el hilo de render.
            // el hilo de GL solo sube el buffer y dibuja (ver prepareMeshes / GameRenderer).
            waterTickAcc += dt;
            if (waterTickAcc >= Water.TICK) {
                final float wStep = waterTickAcc; waterTickAcc = 0f;
                final float wRain = rainIntensity;
                final float wPx = playerPos.x, wPy = playerPos.y, wPz = playerPos.z;
                final World wRef = world;
                worker.submit(new PrioRunnable(1, () -> {
                    water.tick(wStep, wRain, wRef, wPx, wPz);
                    waterPending.set(water.buildMesh(wPx, wPy, wPz, wRef));
                }));
            }
            lanzas.update(dt, spearWorld, slimes, deer, lobos, nativos);
            int gotL = lanzas.tryPickup(playerPos.x, playerPos.y, playerPos.z);
            flechas.update(dt, spearWorld, slimes, deer, lobos, nativos);
            int gotF = flechas.tryPickup(playerPos.x, playerPos.y, playerPos.z);
            if (gotF > 0) { inv.count[Inventory.FLECHA] += gotF; bagPulse = 1f; }
            // Long press: 200 ms sin arrastrar y el arco empieza a tensarse.
            if (arcoEsperando && dragId == arcoTouchId && !tapMoved
                    && System.currentTimeMillis() - arcoPressT0 >= 200L) {
                arcoEsperando = false;
                arcoTensando = true;
                arcoCharge = 0f;
            }
            // Carga del arco: sube mientras el jugador mantiene pulsado. Se cancela si deja
            // de tener el arco equipado o se queda sin flechas.
            if (arcoTensando) {
                if (inv.tool != Inventory.ARCO || inv.count[Inventory.FLECHA] <= 0) {
                    arcoTensando = false; arcoCharge = 0f; arcoTouchId = -1; arcoEsperando = false;
                } else {
                    arcoCharge = Math.min(1f, arcoCharge + dt * 1.2f);
                }
            }
            if (gotL > 0) { inv.count[Inventory.LANZA] += gotL; bagPulse = 1f;
                            say("+" + gotL + (gotL == 1 ? " lanza" : " lanzas")); }
            mushrooms.update(dt, playerPos.x, playerPos.y, playerPos.z, rainIntensity, world, logs, fires, plantFilter);
            world.visit(playerPos.x, playerPos.z, dt);           // mapa de calor: donde pasas el tiempo casi no brotan plantas
            regrowTimer += dt;
            if (regrowTimer >= 5f) {
                regrowTimer = 0f;
                for (int[] c : world.growthTick((float) playTime, playerPos.x, playerPos.z, plantFilter))
                    if (hasLoaded(c[0], c[1])) rebuildChunk(c[0], c[1], 1);
            }

            // streaming de chunks: solo al cambiar de chunk, cada 0.25 s, o mientras quede cola por encolar
            int pcx = (int)Math.floor(playerPos.x / World.CSX);
            int pcz = (int)Math.floor(playerPos.z / World.CSZ);
            streamT += dt;
            if (pcx != streamPcx || pcz != streamPcz || streamT >= 0.25f || streamMore) {
                streamPcx = pcx; streamPcz = pcz; streamT = 0f;

                for (int i = 0; i < MAX_CHUNKS; i++) {
                    if (!meshLoaded[i]) continue;
                    int dx = deltaC(meshCx[i], pcx), dz = deltaC(meshCz[i], pcz);
                    if (dx < -RADIUS || dx > RADIUS || dz < -RADIUS || dz > RADIUS) {
                        if (meshes[i] != null) { meshes[i].dispose(); meshes[i] = null; }
                        meshLoaded[i] = false;
                        slotOf.remove(k(meshCx[i], meshCz[i]));
                    }
                }

                int queued = 0;
                for (int dz = -RADIUS; dz <= RADIUS && queued < 8; dz++)
                for (int dx = -RADIUS; dx <= RADIUS && queued < 8; dx++) {
                    int cx = wrapC(pcx + dx), cz = wrapC(pcz + dz);
                    if (isPending(cx, cz) || hasLoaded(cx, cz)) continue;
                    submitChunk(cx, cz);
                    queued++;
                }
                streamMore = queued >= 8;
            }
        }

        processUploads(full ? 4 : 0);

        // ---- cinematica de intro ----
        if (intro != null && intro.activa) {
            intro.update(dtRaw, this);
            intro.aplicar(this);
            introSounds();
            if (intro.terminada) { intro = null; }
        }
        if (intro == null) stopIntroLoops();
        cam.position.set(0, 0, 0);   // el shader trabaja relativo a la cámara (u_origin)
        // con la mochila abierta la cámara baja sola hacia el suelo (pitch real intacto)
        float vp = pitch + (BAG_PITCH - pitch) * smooth(0f, 1f, bagT);
        vp += (NB_PITCH - vp) * smooth(0f, 1f, nbT);       // la libreta baja la mirada
        // El mapa no fuerza el pitch: se puede mirar arriba/abajo con el mapa abierto.
        float cp = MathUtils.cos(vp);
        if (!alaFlying) {
            float lk = Math.min(1f, Gdx.graphics.getDeltaTime() * 6f);
            lookYaw   += (0f - lookYaw)   * lk;
            lookPitch += (0f - lookPitch) * lk;
            if (Math.abs(lookYaw)   < 0.002f) lookYaw   = 0f;
            if (Math.abs(lookPitch) < 0.002f) lookPitch = 0f;
        }
        float camYaw   = yaw + lookYaw;
        float camPitch = vp  + lookPitch;
        if (camPitch >  1.4f) camPitch =  1.4f;
        if (camPitch < -1.4f) camPitch = -1.4f;
        float cpLook = MathUtils.cos(camPitch);
        cam.direction.set(MathUtils.sin(camYaw)*cpLook, MathUtils.sin(camPitch), MathUtils.cos(camYaw)*cpLook);
        cam.up.set(0, 1, 0);
        cam.update();

        if (full) {
            lastVp = vp;
            if ((aimTick++ % 3) == 0) findTarget(vp);      // 9 raycasts: cada 3 frames; doHit() lo fuerza al tocar
            if (nbMode == NB_PLACE) {
                float dtR = Math.min(Gdx.graphics.getDeltaTime(), 0.05f);
                ghostRot += ((rotRId >= 0 ? 1f : 0f) - (rotLId >= 0 ? 1f : 0f)) * 2.6f * dtR;
                updateGhost(vp);
            }
        } else if (bagOpen || nbMode == NB_PAGE) { aimProp = null; aimSlime = null; aimFire = null; aimShelter = null; aimTree = null; aimLog = null; }

        if (bagOpen && !Float.isNaN(bagPreY)) {
            float fY = bagFlatY();
            float target = fY + 1.6f;
            playerPos.y += (target - playerPos.y) * Math.min(1f, Gdx.graphics.getDeltaTime() * 5f);
            if (pbody != null) { pbody.feet = playerPos.y - PHY_EYE; pbody.vy = 0f; }
        }

        body.setMap(smooth(0f, 1f, mapT));
        body.setNotebook(smooth(0f, 1f, nbT));
        body.setBagHands(smooth(0f, 1f, bagT), hands.rPos, hands.lPos, hands.carryR, hands.carryL);
        body.setCarryLog(smooth(0f, 1f, carryT), carryingKind < 0 ? Logs.KIND_FULL : carryingKind);
        int renderTool = mapT > 0.5f ? -1 : inv.tool;
        int renderHeld = -1;
        if (renderTool < 0 && inv.hotItem >= 0 && !Inventory.isTool(inv.hotItem)) {
            renderHeld = inv.hotItem;
        }
        float alaTgt = (carriedAla != null || alaFlying) ? 1f : 0f;
        alaGrabT += (alaTgt - alaGrabT) * Math.min(1f, Gdx.graphics.getDeltaTime() * 8f);
        if (alaGrabT < 0.01f) alaGrabT = 0f;
        {
            float hbRight = hbX + hbW;
            eatBtnCx = hbRight + 80f;
            eatBtnCy = hbY + hbSlotSize * 0.5f;
            tabletBtnCx = eatBtnCx;
            tabletBtnCy = eatBtnCy + 110f;   // abajo del de comer/beber
            // beber va ARRIBA de comer (misma X, Y mas alto en pantalla)
            drinkBtnCx = eatBtnCx;
            drinkBtnCy = eatBtnCy + 110f;
            if (aimRecolector != null && aimRecolector.state == Recolectores.BUILT && aimRecolectorT < REACH + 0.5f) {
                hudScr.set(World.wrapD(aimRecolector.x - playerPos.x), aimRecolector.y + 1.4f - playerPos.y,
                           World.wrapD(aimRecolector.z - playerPos.z));
                cam.project(hudScr);
                asarBtnCx = hudScr.x; asarBtnCy = hudScr.y;
            }
        }
        body.setAlaGrabbed(alaGrabT, ALA_BAR_R, ALA_BAR_L);
        // posicion del boton "cocinar" proyectada sobre la fogata encendida apuntada
        if (aimFire != null && aimFire.state == Campfires.LIT && aimFireT < REACH + 0.6f
                && inv.hotItem == Inventory.BROCHETA_CRUDA) {
            cookScr.set(World.wrapD(aimFire.x - playerPos.x), aimFire.y + 1.25f - playerPos.y,
                        World.wrapD(aimFire.z - playerPos.z));
            cam.project(cookScr);
            cookBtnCx = cookScr.x; cookBtnCy = cookScr.y;
        }
        if (aimCocina != null && aimCocina.state == Cocinas.BUILT && aimCocinaT < REACH + 0.6f
                && (inv.hotItem == Inventory.MEAT_SMALL || inv.hotItem == Inventory.MEAT_BIG || inv.hotItem == Inventory.ANCA_RANA)) {
            cookScr.set(World.wrapD(aimCocina.x - playerPos.x), aimCocina.y + 1.35f - playerPos.y,
                        World.wrapD(aimCocina.z - playerPos.z));
            cam.project(cookScr);
            asarBtnCx = cookScr.x; asarBtnCy = cookScr.y;
        }
        body.setArcoCharge(arcoCharge);
        body.setHeldItem(renderHeld);
        body.update(yaw, vp, walkPhase, moveAmt, vy == 0f, gameTime, swing, renderTool, inv.torchState());

        // luz: solo hay antorcha si está encendida; con la mochila abierta y sin llama, un
        // resplandor tenue para poder ver los montones de noche
        boolean lit = inv.torchState() == 2;
        fTorchK = lit ? 1f - 0.85f * dayAmt : 0f;
        if (arcoCharge > 0.001f) fTorchK = 0f;   // el arco ocupa las dos manos, apago la luz
        fTpx = body.torchPos[0]; fTpy = body.torchPos[1]; fTpz = body.torchPos[2];
        if (lit && bagT > 0.02f) {
            float bk = smooth(0f, 1f, bagT);
            bag.slotLocal(Inventory.TORCH, tmpSlot);
            float sY = MathUtils.sin(yaw), cY = MathUtils.cos(yaw);
            float wx = -tmpSlot[0] * cY + tmpSlot[2] * sY, wz = tmpSlot[0] * sY + tmpSlot[2] * cY;
            fTpx += (wx - fTpx) * bk; fTpy += (tmpSlot[1] + 0.12f - fTpy) * bk; fTpz += (wz - fTpz) * bk;
        }
        if (!lit && bagT > 0.05f) {
            fTorchK = 0.55f * bagT * (1f - 0.8f * dayAmt);
            fTpx = 0f; fTpy = -0.9f; fTpz = 0.7f;
        }


    
        // luces de fogata: las MAX_FIRE_LIGHTS encendidas mas cercanas. Antes solo se pasaba UNA
        // (la mas cercana), asi que dos fogatas a 10 bloques: solo una iluminaba. Ahora se suman.
        int nFires = 0;
        for (int i = 0; i < MAX_FIRE_LIGHTS; i++) { fireLightK[i] = 0f; fireLightPos[i*3+1] = 100000f; }
        final float maxD2 = (FIRE_RADIUS * 2f) * (FIRE_RADIUS * 2f);
        for (Campfires.Fire f : fires.list) {
            if (f.state != Campfires.LIT) continue;
            float dx = World.wrapD(f.x - playerPos.x);
            float dy = f.y + 0.5f - playerPos.y;
            float dz = World.wrapD(f.z - playerPos.z);
            float d2 = dx * dx + dz * dz;
            if (d2 > maxD2) continue;
            float k = 1f - 0.85f * dayAmt;
            if (f.cocinada) k *= 0.45f;
            if (nFires < MAX_FIRE_LIGHTS) {
                fireLightPos[nFires * 3] = dx;
                fireLightPos[nFires * 3 + 1] = dy;
                fireLightPos[nFires * 3 + 2] = dz;
                fireLightK[nFires] = k;
                nFires++;
            } else {
                // sustituir la mas lejana de las N que ya tengo
                int worst = 0;
                float worstD2 = fireLightPos[0]*fireLightPos[0] + fireLightPos[2]*fireLightPos[2];
                for (int i = 1; i < MAX_FIRE_LIGHTS; i++) {
                    float wx2 = fireLightPos[i*3], wz2 = fireLightPos[i*3+2];
                    float d2i = wx2*wx2 + wz2*wz2;
                    if (d2i > worstD2) { worstD2 = d2i; worst = i; }
                }
                if (d2 < worstD2) {
                    fireLightPos[worst * 3] = dx;
                    fireLightPos[worst * 3 + 1] = dy;
                    fireLightPos[worst * 3 + 2] = dz;
                    fireLightK[worst] = k;
                }
            }
        }
}

    /** Solo dibujado: shaders, uniforms, meshes, particulas. */


    /** Ícono de una herramienta (o una mano abierta si no hay ninguna) dentro del botón. */
    void drawToolIcon(float cx, float cy, int id) {
        if (id == Inventory.AXE) {
            shapes.setColor(0.55f, 0.37f, 0.20f, 0.98f);
            shapes.rectLine(cx - 24f, cy - 28f, cx + 14f, cy + 24f, 9f);
            shapes.setColor(0.30f, 0.32f, 0.38f, 0.98f);
            shapes.triangle(cx + 4f, cy + 26f, cx + 30f, cy + 20f, cx + 22f, cy - 2f);
            shapes.setColor(0.72f, 0.74f, 0.80f, 0.98f);
            shapes.rectLine(cx + 30f, cy + 20f, cx + 22f, cy - 2f, 4f);
        } else if (id == Inventory.PICKAXE) {
            shapes.setColor(0.55f, 0.37f, 0.20f, 0.98f);
            shapes.rectLine(cx - 18f, cy - 28f, cx + 4f, cy + 22f, 9f);
            shapes.setColor(0.50f, 0.50f, 0.54f, 0.98f);
            shapes.rectLine(cx - 28f, cy + 14f, cx + 32f, cy + 22f, 10f);
            shapes.setColor(0.72f, 0.74f, 0.80f, 0.98f);
            shapes.triangle(cx - 32f, cy + 13f, cx - 22f, cy + 20f, cx - 28f, cy + 4f);
            shapes.triangle(cx + 36f, cy + 22f, cx + 26f, cy + 29f, cx + 32f, cy + 12f);
        } else if (id == Inventory.HAMMER) {
            shapes.setColor(0.55f, 0.37f, 0.20f, 0.98f);
            shapes.rectLine(cx - 18f, cy - 28f, cx + 14f, cy + 22f, 9f);
            shapes.setColor(0.50f, 0.50f, 0.54f, 0.98f);
            shapes.rect(cx + 6f, cy + 6f, 26f, 20f);
        } else if (id == Inventory.KNIFE) {
            shapes.setColor(0.55f, 0.37f, 0.20f, 0.98f);
            shapes.rectLine(cx - 22f, cy - 22f, cx - 6f, cy - 6f, 10f);
            shapes.setColor(0.78f, 0.80f, 0.86f, 0.98f);
            shapes.triangle(cx - 8f, cy - 12f, cx - 12f, cy - 4f, cx + 26f, cy + 26f);
        } else if (id == Inventory.PALA) {
            shapes.setColor(0.55f, 0.37f, 0.20f, 0.98f);
            shapes.rectLine(cx - 24f, cy - 28f, cx + 10f, cy + 20f, 9f);
            shapes.setColor(0.55f, 0.55f, 0.58f, 0.98f);
            shapes.rect(cx + 2f, cy + 8f, 30f, 22f);
        } else if (id == Inventory.LANZA) {
            shapes.setColor(0.55f, 0.37f, 0.20f, 0.98f);
            shapes.rectLine(cx - 28f, cy - 30f, cx + 24f, cy + 24f, 7f);
            shapes.setColor(0.60f, 0.62f, 0.68f, 0.98f);
            shapes.triangle(cx + 18f, cy + 18f, cx + 34f, cy + 34f, cx + 24f, cy + 14f);
        } else {
            shapes.setColor(0.80f, 0.80f, 0.86f, 0.9f);              // manos libres
            shapes.circle(cx, cy, 20f);
            shapes.setColor(0.20f, 0.24f, 0.28f, 0.95f);
            shapes.circle(cx, cy, 12f);
        }
    }

    /** Texto bajo la mirilla para troncos, árboles y rocas grandes (lo más cercano de los tres). */
        /** Herramienta correcta para el objetivo de la mira, sin importar lo que tengas.
     *  Devuelve Inventory.KNIFE/AXE/PICKAXE/HAMMER/PALA/LANZA o -1 si no aplica. */
    public int targetCorrectTool() {
        float dLg = aimLog != null ? aimLogT : INF;
        float dTr = aimTree != null ? aimTree.dist : INF;
        float dPr = (aimProp != null && aimProp.big) ? aimProp.dist : INF;
        float dBl = aimBlock != null ? aimBlock.dist : INF;
        float m = Math.min(Math.min(dLg, dTr), Math.min(dPr, dBl));
        if (m >= INF) return -1;
        if (dBl == m) {
            if (aimBlock.block == World.BEDROCK) return -1;
            boolean isStone = aimBlock.block == World.STONE || World.isRamp(aimBlock.block);
            boolean isDirt  = aimBlock.block == World.DIRT || aimBlock.block == World.GRASS;
            if (isStone) return Inventory.PICKAXE;
            if (isDirt)  return Inventory.PALA;
            return -1;
        }
        if (dLg == m) {
            if (aimLog.fixed) return Inventory.HAMMER;
            return Inventory.AXE;
        }
        if (dTr == m) {
            if (aimTree != null && aimTree.stump) return Inventory.AXE;   // pala tambien vale
            return Inventory.AXE;
        }
        return Inventory.PICKAXE;
    }

    /** Herramienta que hace falta para el objetivo, o -1 si el jugador ya la tiene o no aplica. */
    int targetHintTool() {
        int req = targetCorrectTool();
        if (req < 0) return -1;
        return inv.tool == req ? -1 : req;
    }

    // ------------------------------------------------------------------ libreta: UI
    void txt(String str, float x, float yTop, float width, float scale, float r, float g, float b, float a, boolean shadow) {
        font.getData().setScale(scale);
        if (shadow) {
            font.setColor(0f, 0f, 0f, a * 0.85f);
            if (width > 0f) font.draw(batch, str, x + 2f, yTop - 2f, width, Align.center, false);
            else font.draw(batch, str, x + 2f, yTop - 2f);
        }
        font.setColor(r, g, b, a);
        if (width > 0f) font.draw(batch, str, x, yTop, width, Align.center, false);
        else font.draw(batch, str, x, yTop);
    }

    /** Dibuja icono + "N/M" al lado. Coords en pantalla (esquina inferior izq). */
    /** Indicador de un requisito: icono GRANDE arriba, contador debajo. (cx, cy) = centro. */
    void iconRow(Texture ico, int have, int need, float cx, float cy) { iconRowS(ico, have, need, cx, cy, 130f); }

    /** Icono grande con su barra de cantidad debajo (sin texto). hs = tamaño del icono. */
    void iconRowS(Texture ico, int have, int need, float cx, float cy, float hs) {
        if (ico == null) return;
        batch.setColor(1f, 1f, 1f, 1f);
        batch.draw(ico, cx - hs * 0.5f, cy - hs * 0.5f, hs, hs);
        drawBar(cx, cy - hs * 0.5f - 8f, hs * 0.95f, have, need, 1f);
    }

    /** Icono de un item del inventario (todos tienen uno). */
    Texture iconFor(int id) {
        return id >= 0 && id < uiItem.length ? uiItem[id] : hudReqStick;
    }

    /** Barra segmentada de cantidad: un tramo por unidad necesaria; cuanto mas llena, mas roja. Sin numeros ni texto. */
    void drawBar(float cx, float topY, float width, int have, int need, float alpha) {
        if (need <= 0) return;
        final int segs = Math.min(need, 8);
        final float fill = Math.min(1f, (float) Math.max(have, 0) / need);
        final float gap = 5f, hgt = 20f;
        final float segW = (width - gap * (segs - 1)) / segs;
        final float x0 = cx - width * 0.5f;
        batch.setColor(0.12f, 0.07f, 0.04f, 0.78f * alpha);
        batch.draw(uiPix, x0 - 5f, topY - hgt - 5f, width + 10f, hgt + 10f);
        final float r = 1.00f + (0.86f - 1.00f) * fill, gg = 0.80f + (0.10f - 0.80f) * fill, bb = 0.30f + (0.08f - 0.30f) * fill;
        for (int i = 0; i < segs; i++) {
            float sx = x0 + i * (segW + gap);
            float f = MathUtils.clamp(fill * segs - i, 0f, 1f);          // cuanto de este tramo esta lleno
            batch.setColor(0.30f, 0.20f, 0.14f, 0.85f * alpha);
            batch.draw(uiPix, sx, topY - hgt, segW, hgt);
            if (f > 0f) {
                batch.setColor(r, gg, bb, alpha);
                batch.draw(uiPix, sx, topY - hgt, segW * f, hgt);
            }
        }
        batch.setColor(1f, 1f, 1f, 1f);
    }

    /** Puntitos de paginacion: n puntos, el actual resaltado. */
    void drawDots(float cx, float cy, int n, int cur, float alpha) {
        final float sp = 30f;
        for (int i = 0; i < n; i++) {
            float x = cx + (i - (n - 1) * 0.5f) * sp;
            boolean on = i == cur;
            float s = on ? 22f : 14f;
            if (on) batch.setColor(0.62f, 0.14f, 0.10f, alpha); else batch.setColor(0.45f, 0.32f, 0.22f, 0.6f * alpha);
            batch.draw(uiDot, x - s * 0.5f, cy - s * 0.5f, s, s);
        }
        batch.setColor(1f, 1f, 1f, 1f);
    }

    void drawX(float cx, float cy, float s, float wd) {
        shapes.rectLine(cx - s, cy - s, cx + s, cy + s, wd);
        shapes.rectLine(cx - s, cy + s, cx + s, cy - s, wd);
    }

    void drawNotebookUi() {
        float w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        boolean page = nbMode == NB_PAGE && nbT > 0.15f;      // el libro empieza a abrirse antes de mostrar el contenido
        float a = smooth(0.7f, 1f, nbT);
        boolean place = nbMode == NB_PLACE;
        boolean hud = msgT > 0f || (aimFire != null && nbMode == NB_NONE && aimFire.state != Campfires.LIT)
                   || (aimShelter != null && nbMode == NB_NONE)
                   || (nbMode == NB_NONE && targetHintTool() >= 0);
        if (!page && !place && !hud) return;

        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        batch.setProjectionMatrix(uiMatrix);
        batch.begin();
        batch.setColor(1f, 1f, 1f, a);
        float skx = pnX + 60f, sky = pnY + 130f, skw = pnW * 0.42f, skh = pnH - 260f;
        float rx0 = pnX + pnW * 0.54f, ry1 = pnY + pnH * 0.62f, ry2 = pnY + pnH * 0.46f;
        if (page) {
            final float bx = pnX - 12f, bw = pnW + 24f, by = pnY - 12f, bh = pnH + 24f;
            final float openE = smooth(0.15f, 0.75f, nbT);
            final float ab = smooth(0.15f, 0.45f, nbT);
            final float scB = 0.55f + 0.45f * openE;
            final float dw = bw * scB, dh = bh * scB;
            batch.setColor(1f, 1f, 1f, ab);
            batch.draw(uiBookBg, bx + (bw - dw) * 0.5f, by + (bh - dh) * 0.5f - (1f - openE) * 40f, dw, dh);
            batch.setColor(1f, 1f, 1f, a);
            final int cat = Recetas.catOf(nbPage);
            for (int c = 0; c < 5; c++) {                       // pestañas de categoria
                float tcx = tabCx0 + tabDx * c;
                float rr = tabR * (c == cat ? 1.18f : 0.86f);
                batch.setColor(1f, 1f, 1f, a * (c == cat ? 1f : 0.55f));
                batch.draw(uiCatTex[c], tcx - rr, tabCy - rr, rr * 2f, rr * 2f);
            }
            batch.setColor(1f, 1f, 1f, a);
            float fw = artS * (1f - 0.92f * nbFlip * nbFlip);   // hoja que se da vuelta al cambiar de receta
            batch.draw(uiPageTex[nbPage], lpX + lpW * 0.5f - fw * 0.5f, artY, fw, artS);
            batch.draw(uiBtnPlace, plX, plY, plW, plH);
            batch.draw(uiBtnArrowL, pgPrevCx - pgR, pgCy - pgR, pgR * 2, pgR * 2);
            batch.draw(uiBtnArrowR, pgNextCx - pgR, pgCy - pgR, pgR * 2, pgR * 2);
            batch.draw(uiBtnClose, closeCx - closeR, closeCy - closeR, closeR * 2, closeR * 2);
        }
        batch.setColor(1f, 1f, 1f, 1f);
        batch.end();

        shapes.setProjectionMatrix(uiMatrix);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        if (place) {
            // cancelar
            shapes.setColor(0.70f, 0.25f, 0.25f, 0.92f);
            shapes.circle(cnCx, cnCy, cnR);
            shapes.setColor(1f, 1f, 1f, 1f);
            drawX(cnCx, cnCy, 20f, 9f);
            // confirmar (apagado si no se puede)
            shapes.setColor(0.25f, 0.65f, 0.32f, ghostOk ? 0.95f : 0.40f);
            shapes.circle(okCx, okCy, okR);
            shapes.setColor(1f, 1f, 1f, ghostOk ? 1f : 0.5f);
            shapes.rectLine(okCx - 26f, okCy, okCx - 8f, okCy - 20f, 10f);
            shapes.rectLine(okCx - 8f, okCy - 20f, okCx + 28f, okCy + 22f, 10f);
            // rotar: <- O ->
            shapes.setColor(0.18f, 0.20f, 0.26f, rotLId >= 0 ? 0.98f : 0.80f);
            shapes.circle(rlCx, rlCy, rotR);
            shapes.setColor(0.18f, 0.20f, 0.26f, rotRId >= 0 ? 0.98f : 0.80f);
            shapes.circle(rrCx, rrCy, rotR);
            shapes.setColor(0.92f, 0.92f, 0.96f, 1f);
            shapes.triangle(rlCx - 24f, rlCy, rlCx + 12f, rlCy + 22f, rlCx + 12f, rlCy - 22f);
            shapes.triangle(rrCx + 24f, rrCy, rrCx - 12f, rrCy + 22f, rrCx - 12f, rrCy - 22f);
            shapes.setColor(0.18f, 0.20f, 0.26f, 0.85f);
            shapes.circle(rotCx, rotCy, dialR + 6f);
            shapes.setColor(0.45f, 0.50f, 0.60f, 0.95f);
            shapes.circle(rotCx, rotCy, dialR);
            shapes.setColor(0.18f, 0.20f, 0.26f, 0.95f);
            shapes.circle(rotCx, rotCy, dialR - 6f);
            float mx = MathUtils.sin(yaw - ghostRot), my = MathUtils.cos(ghostRot - yaw);   // hacia dónde mira la fogata, en pantalla
            shapes.setColor(1f, 0.85f, 0.45f, 1f);
            shapes.rectLine(rotCx, rotCy, rotCx + mx * (dialR - 4f), rotCy + my * (dialR - 4f), 5f);
            if (placeKind == 2) {                    // boton parado/acostado
                shapes.setColor(0.20f, 0.24f, 0.30f, upId >= 0 ? 0.98f : 0.85f);
                shapes.circle(upCx, upCy, upR);
                if (uprightGhost) {
                    shapes.setColor(0.95f, 0.85f, 0.55f, 1f);
                    shapes.rect(upCx - 10f, upCy - 26f, 20f, 52f);
                } else {
                    shapes.setColor(0.95f, 0.85f, 0.55f, 1f);
                    shapes.rect(upCx - 26f, upCy - 10f, 52f, 20f);
                }
            }
        }
        shapes.end();

        batch.setProjectionMatrix(uiMatrix);
        batch.begin();
        if (page) {
            final float by2 = pnY - 12f, bh2 = pnH + 24f;
            final int cat2 = Recetas.catOf(nbPage);
            final int[][] rq = Recetas.req(nbPage);
            final float cyR = by2 + bh2 * 0.60f;
            final float step = Math.min(rpW * 0.33f, 150f);
            final float hsR = Math.min(step * 0.92f, 130f);
            for (int i = 0; i < rq.length; i++) {
                float cxR = rpX + rpW * 0.5f + (i - (rq.length - 1) * 0.5f) * step;
                iconRowS(iconFor(rq[i][0]), inv.count[rq[i][0]], rq[i][1], cxR, cyR, hsR);
            }
            drawDots((pgPrevCx + pgNextCx) * 0.5f, pgCy, Recetas.CAT_RECETAS[cat2].length, Recetas.idxInCat(nbPage), a);
        }
        if (msgT > 0f) {
            float alpha = Math.min(1f, msgT * 1.5f);
            if (msgIcon != null) {
                float hs = 96f;
                float hx = w * 0.5f - hs * 0.5f, hy = h - 220f;
                batch.setColor(1f, 1f, 1f, alpha);
                batch.draw(msgIcon, hx, hy, hs, hs);
                if (msgCount >= 0) {
                    font.getData().setScale(2.4f);
                    font.setColor(1f, 1f, 1f, alpha);
                    font.draw(batch, String.valueOf(msgCount), hx + hs + 8f, hy + hs * 0.6f);
                }
                batch.setColor(1f, 1f, 1f, 1f);
            }
            // sin icono -> no se muestra nada (juego internacional)
        }
        // Panel de construccion: se muestra el MAS CERCANO entre fogata/refugio/carro/ala en obra.
        if (nbMode == NB_NONE) {
            float dFireH = (aimFire != null && aimFire.state != Campfires.LIT) ? aimFireT : INF;
            float dShelH = (aimShelter != null && aimShelter.state == Shelters.SITE) ? aimShelterT : INF;
            float dCartH = (aimCart != null && aimCart.state == Carts.SITE) ? aimCartT : INF;
            float dAlaH  = (aimAla  != null && aimAla.state  == Aladelta.SITE) ? aimAlaT  : INF;
            float dMin = Math.min(Math.min(dFireH, dShelH), Math.min(dCartH, dAlaH));
            if (dMin < REACH + 0.6f) {
                float baseY = h * 0.5f - 130f;
                if (dFireH == dMin) {
                    float baseX = w * 0.5f - 130f;
                    iconRow(hudReqStick, aimFire.sticks, Campfires.STICKS, baseX, baseY);
                    iconRow(hudReqStone, aimFire.stones, Campfires.STONES, baseX + 110f, baseY);
                } else if (dShelH == dMin) {
                    float baseX = w * 0.5f - 200f;
                    iconRow(hudReqStick, aimShelter.sticks, Shelters.STICKS, baseX, baseY);
                    iconRow(hudReqStone, aimShelter.stones, Shelters.STONES, baseX + 110f, baseY);
                    iconRow(hudReqLeaf,  aimShelter.leaves, Shelters.LEAVES, baseX + 220f, baseY);
                } else if (dCartH == dMin) {
                    float baseX = w * 0.5f - 130f;
                    iconRow(hudReqStick, aimCart.sticks, Carts.STICKS, baseX, baseY);
                    iconRow(hudReqStone, aimCart.stones, Carts.STONES, baseX + 110f, baseY);
                } else {
                    float baseX = w * 0.5f - 130f;
                    iconRow(hudReqStick, aimAla.sticks, Aladelta.STICKS, baseX, baseY);
                    iconRow(hudReqLeaf,  aimAla.leaves, Aladelta.LEAVES, baseX + 110f, baseY);
                }
            }
        }

        batch.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }


    // ------------------------------------------------------------------ mochila: lista de recetas + ruedita de craftear
    final Vector3 plateScr = new Vector3();

    public static float[] itemColor(int id) {
        switch (id) {
            case Inventory.STICK:      return new float[]{0.55f, 0.37f, 0.20f};
            case Inventory.STONE:      return new float[]{0.55f, 0.56f, 0.60f};
            case Inventory.SLIME:      return new float[]{0.35f, 0.80f, 0.40f};
            case Inventory.BERRY:      return new float[]{0.75f, 0.20f, 0.35f};
            case Inventory.FLINT:      return new float[]{0.25f, 0.28f, 0.35f};
            case Inventory.LEAF:       return new float[]{0.30f, 0.65f, 0.25f};
            case Inventory.BIG_LEAF:   return new float[]{0.14f, 0.50f, 0.20f};
            case Inventory.LONG_STICK: return new float[]{0.70f, 0.50f, 0.25f};
            case Inventory.FIBERS:     return new float[]{0.60f, 0.75f, 0.35f};
            case Inventory.CLOTH:      return new float[]{0.90f, 0.85f, 0.75f};
            case Inventory.MARKER:     return new float[]{0.95f, 0.45f, 0.20f};
            case Inventory.LIZARD_MEAT:return new float[]{0.62f, 0.28f, 0.18f};
            case Inventory.MEAT_SMALL: return new float[]{0.68f, 0.22f, 0.18f};
            case Inventory.MEAT_BIG:   return new float[]{0.72f, 0.24f, 0.20f};
            case Inventory.BROCHETA_CRUDA:   return new float[]{0.78f, 0.30f, 0.24f};
            case Inventory.BROCHETA_COCIDA:  return new float[]{0.55f, 0.32f, 0.15f};
            case Inventory.BROCHETA_QUEMADA: return new float[]{0.15f, 0.12f, 0.10f};
            case Inventory.LAMINA_PIEDRA:    return new float[]{0.60f, 0.61f, 0.64f};
            case Inventory.ANCA_RANA:        return new float[]{0.86f, 0.72f, 0.58f};
            case Inventory.CAPARAZON_TORTUGA: return new float[]{0.34f, 0.42f, 0.24f};
            case Inventory.TELA_IMPERMEABLE:  return new float[]{0.78f, 0.72f, 0.55f};
            case Inventory.CANTIMPLORA:       return new float[]{0.42f, 0.38f, 0.32f};
            case Inventory.MEAT_SMALL_COOKED: return new float[]{0.58f, 0.34f, 0.20f};
            case Inventory.MEAT_BIG_COOKED:   return new float[]{0.62f, 0.36f, 0.22f};
            case Inventory.ANCA_RANA_COCIDA:  return new float[]{0.72f, 0.50f, 0.32f};
            case Inventory.PALA:       return new float[]{0.55f, 0.55f, 0.58f};
            case Inventory.LANZA:      return new float[]{0.60f, 0.55f, 0.40f};
            case Inventory.TORCH:      return new float[]{0.95f, 0.65f, 0.15f};
            case Inventory.LATA:        return new float[]{0.72f, 0.74f, 0.78f};
            case Inventory.BARRITA:     return new float[]{0.55f, 0.35f, 0.18f};
            case Inventory.METAL:       return new float[]{0.62f, 0.65f, 0.70f};
            case Inventory.ELECTRONICA: return new float[]{0.18f, 0.42f, 0.22f};
            case Inventory.MANIPULADOR: return new float[]{0.30f, 0.32f, 0.36f};
            case Inventory.ARCO:        return new float[]{0.42f, 0.28f, 0.14f};
            case Inventory.FLECHA:      return new float[]{0.55f, 0.42f, 0.22f};
            default:                   return new float[]{0.70f, 0.70f, 0.75f};
        }
    }

    /** true si todos los items del plato estan en la receta r (como multiconjunto). */
    boolean plateFitsRecipe(int[] r) {
        int rn = r.length - 1;
        boolean[] used = new boolean[rn];
        for (int id : bag.plateItems) {
            boolean found = false;
            for (int i = 0; i < rn; i++) if (!used[i] && r[i] == id) { used[i] = true; found = true; break; }
            if (!found) return false;
        }
        return true;
    }

    /** Icono de un item (sin texto), centrado en (cx,cy), radio aprox r. Requiere shapes.begin(Filled). */
    void drawItemIcon(float cx, float cy, float r, int id, float a) {
        float[] c = itemColor(id);
        switch (id) {
            case Inventory.STICK:
                shapes.setColor(c[0], c[1], c[2], a);
                shapes.rectLine(cx - r * 0.8f, cy - r * 0.8f, cx + r * 0.8f, cy + r * 0.8f, r * 0.38f);
                break;
            case Inventory.LONG_STICK:
                shapes.setColor(c[0], c[1], c[2], a);
                shapes.rectLine(cx - r * 1.05f, cy - r * 0.95f, cx + r * 1.05f, cy + r * 0.95f, r * 0.38f);
                shapes.setColor(0.45f, 0.30f, 0.15f, a);
                shapes.rectLine(cx - r * 0.2f, cy - r * 0.2f, cx + r * 0.2f, cy + r * 0.2f, r * 0.45f);
                break;
            case Inventory.STONE:
                shapes.setColor(c[0], c[1], c[2], a);
                shapes.circle(cx, cy, r * 0.85f);
                shapes.setColor(c[0] * 0.7f, c[1] * 0.7f, c[2] * 0.7f, a);
                shapes.circle(cx + r * 0.25f, cy - r * 0.2f, r * 0.35f);
                break;
            case Inventory.SLIME:
                shapes.setColor(c[0], c[1], c[2], a);
                shapes.circle(cx, cy, r * 0.9f);
                shapes.setColor(0.75f, 1f, 0.75f, a);
                shapes.circle(cx - r * 0.3f, cy + r * 0.3f, r * 0.25f);
                break;
            case Inventory.BERRY:
                shapes.setColor(c[0], c[1], c[2], a);
                shapes.circle(cx - r * 0.3f, cy - r * 0.2f, r * 0.5f);
                shapes.circle(cx + r * 0.35f, cy - r * 0.1f, r * 0.45f);
                shapes.setColor(0.25f, 0.6f, 0.25f, a);
                shapes.triangle(cx - r * 0.1f, cy + r * 0.25f, cx + r * 0.1f, cy + r * 0.85f, cx + r * 0.5f, cy + r * 0.45f);
                break;
            case Inventory.FLINT:
                shapes.setColor(c[0], c[1], c[2], a);
                shapes.triangle(cx - r * 0.8f, cy - r * 0.7f, cx + r * 0.8f, cy - r * 0.5f, cx, cy + r * 0.9f);
                shapes.setColor(0.7f, 0.75f, 0.85f, a);
                shapes.rectLine(cx, cy + r * 0.9f, cx + r * 0.8f, cy - r * 0.5f, r * 0.14f);
                break;
            case Inventory.TORCH:
                shapes.setColor(0.55f, 0.37f, 0.20f, a);
                shapes.rectLine(cx - r * 0.5f, cy - r * 0.9f, cx + r * 0.1f, cy + r * 0.2f, r * 0.34f);
                shapes.setColor(1f, 0.6f, 0.1f, a);
                shapes.circle(cx + r * 0.2f, cy + r * 0.5f, r * 0.5f);
                shapes.setColor(1f, 0.9f, 0.4f, a);
                shapes.circle(cx + r * 0.2f, cy + r * 0.45f, r * 0.25f);
                break;
            case Inventory.KNIFE:
                shapes.setColor(0.78f, 0.80f, 0.86f, a);
                shapes.triangle(cx - r * 0.1f, cy + r * 0.95f, cx + r * 0.3f, cy - r * 0.1f, cx - r * 0.35f, cy - r * 0.1f);
                shapes.setColor(0.45f, 0.30f, 0.15f, a);
                shapes.rectLine(cx, cy - r * 0.1f, cx, cy - r * 0.9f, r * 0.34f);
                break;
            case Inventory.LEAF:
                shapes.setColor(c[0], c[1], c[2], a);
                shapes.triangle(cx - r * 0.9f, cy - r * 0.6f, cx + r * 0.2f, cy + r * 0.9f, cx + r * 0.9f, cy - r * 0.1f);
                shapes.triangle(cx - r * 0.9f, cy - r * 0.6f, cx + r * 0.9f, cy - r * 0.1f, cx - r * 0.1f, cy - r * 0.9f);
                shapes.setColor(0.15f, 0.40f, 0.15f, a);
                shapes.rectLine(cx - r * 0.8f, cy - r * 0.7f, cx + r * 0.5f, cy + r * 0.3f, r * 0.12f);
                break;
            case Inventory.BIG_LEAF:
                shapes.setColor(c[0], c[1], c[2], a);
                shapes.triangle(cx - r * 1.0f, cy - r * 0.8f, cx - r * 0.1f, cy + r * 1.0f, cx + r * 1.0f, cy + r * 0.2f);
                shapes.triangle(cx - r * 1.0f, cy - r * 0.8f, cx + r * 1.0f, cy + r * 0.2f, cx + r * 0.2f, cy - r * 1.0f);
                shapes.setColor(0.07f, 0.30f, 0.10f, a);
                shapes.rectLine(cx - r * 0.9f, cy - r * 0.9f, cx + r * 0.8f, cy + r * 0.5f, r * 0.14f);
                shapes.rectLine(cx - r * 0.2f, cy - r * 0.2f, cx - r * 0.5f, cy + r * 0.45f, r * 0.08f);
                shapes.rectLine(cx + r * 0.1f, cy + r * 0.05f, cx + r * 0.45f, cy - r * 0.35f, r * 0.08f);
                break;
            case Inventory.AXE:
                shapes.setColor(0.55f, 0.37f, 0.20f, a);
                shapes.rectLine(cx - r * 0.6f, cy - r * 0.9f, cx + r * 0.3f, cy + r * 0.7f, r * 0.3f);
                shapes.setColor(0.60f, 0.62f, 0.70f, a);
                shapes.triangle(cx + r * 0.1f, cy + r * 0.9f, cx + r * 0.95f, cy + r * 0.6f, cx + r * 0.55f, cy - r * 0.1f);
                break;
            case Inventory.PICKAXE:
                shapes.setColor(0.55f, 0.37f, 0.20f, a);
                shapes.rectLine(cx - r * 0.5f, cy - r * 0.9f, cx + r * 0.1f, cy + r * 0.6f, r * 0.3f);
                shapes.setColor(0.60f, 0.62f, 0.70f, a);
                shapes.rectLine(cx - r * 0.8f, cy + r * 0.3f, cx + r * 0.9f, cy + r * 0.7f, r * 0.3f);
                break;
            case Inventory.HAMMER:
                shapes.setColor(0.55f, 0.37f, 0.20f, a);
                shapes.rectLine(cx - r * 0.5f, cy - r * 0.9f, cx + r * 0.2f, cy + r * 0.5f, r * 0.3f);
                shapes.setColor(0.60f, 0.62f, 0.70f, a);
                shapes.rectLine(cx - r * 0.3f, cy + r * 0.85f, cx + r * 0.8f, cy + r * 0.35f, r * 0.6f);
                break;
            case Inventory.FIBERS:
                shapes.setColor(c[0], c[1], c[2], a);
                shapes.rectLine(cx - r * 0.8f, cy - r * 0.5f, cx + r * 0.8f, cy - r * 0.4f, r * 0.2f);
                shapes.rectLine(cx - r * 0.8f, cy,           cx + r * 0.8f, cy + r * 0.1f, r * 0.2f);
                shapes.rectLine(cx - r * 0.8f, cy + r * 0.5f, cx + r * 0.8f, cy + r * 0.4f, r * 0.2f);
                break;
            case Inventory.CLOTH:
                shapes.setColor(c[0], c[1], c[2], a);
                shapes.rect(cx - r * 0.8f, cy - r * 0.7f, r * 1.6f, r * 1.4f);
                shapes.setColor(0.75f, 0.70f, 0.60f, a);
                shapes.rectLine(cx - r * 0.8f, cy, cx + r * 0.8f, cy, r * 0.12f);
                break;
            case Inventory.LIZARD_MEAT:
                shapes.setColor(0.62f, 0.28f, 0.18f, a);
                shapes.circle(cx, cy, r * 0.85f);
                shapes.setColor(0.42f, 0.16f, 0.10f, a);
                shapes.circle(cx - r * 0.3f, cy - r * 0.15f, r * 0.20f);
                break;
            case Inventory.MEAT_SMALL:
                // pedacito chico: 2 circulos pegados
                shapes.setColor(0.68f, 0.22f, 0.18f, a);
                shapes.circle(cx - r * 0.15f, cy, r * 0.45f);
                shapes.circle(cx + r * 0.25f, cy - r * 0.1f, r * 0.35f);
                shapes.setColor(0.42f, 0.10f, 0.08f, a);
                shapes.circle(cx + r * 0.1f, cy + r * 0.15f, r * 0.15f);
                break;
            case Inventory.MEAT_BIG:
                // trozo: masa mas grande con un hueso
                shapes.setColor(0.72f, 0.24f, 0.20f, a);
                shapes.circle(cx, cy, r * 0.9f);
                shapes.setColor(0.55f, 0.14f, 0.12f, a);
                shapes.circle(cx + r * 0.15f, cy + r * 0.15f, r * 0.35f);
                // hueso blanco asomando
                shapes.setColor(0.92f, 0.90f, 0.82f, a);
                shapes.rectLine(cx - r * 0.2f, cy - r * 0.1f, cx + r * 0.6f, cy - r * 0.55f, r * 0.18f);
                shapes.circle(cx - r * 0.2f, cy - r * 0.1f, r * 0.14f);
                break;
            case Inventory.BROCHETA_CRUDA:
            case Inventory.BROCHETA_COCIDA:
            case Inventory.BROCHETA_QUEMADA: {
                float br, bg, bb;
                if      (id == Inventory.BROCHETA_COCIDA)  { br = 0.55f; bg = 0.32f; bb = 0.15f; }
                else if (id == Inventory.BROCHETA_QUEMADA) { br = 0.15f; bg = 0.12f; bb = 0.10f; }
                else                                       { br = 0.78f; bg = 0.30f; bb = 0.24f; }
                shapes.setColor(0.55f, 0.37f, 0.20f, a);
                shapes.rectLine(cx - r * 0.75f, cy - r * 0.75f, cx + r * 0.75f, cy + r * 0.75f, r * 0.16f);
                shapes.setColor(br, bg, bb, a);
                shapes.rect(cx - r * 0.38f, cy - r * 0.38f, r * 0.76f, r * 0.76f);
                break;
            }
            case Inventory.LAMINA_PIEDRA:
                shapes.setColor(0.50f, 0.50f, 0.53f, a);
                shapes.rect(cx - r * 0.90f, cy - r * 0.28f, r * 1.80f, r * 0.55f);
                shapes.setColor(0.70f, 0.71f, 0.74f, a);
                shapes.rect(cx - r * 0.90f, cy - r * 0.28f, r * 1.80f, r * 0.12f);
                break;
            case Inventory.ANCA_RANA:
                shapes.setColor(0.88f, 0.74f, 0.60f, a);
                shapes.circle(cx, cy, r * 0.75f);
                shapes.setColor(0.62f, 0.48f, 0.36f, a);
                shapes.circle(cx - r * 0.15f, cy + r * 0.15f, r * 0.30f);
                shapes.setColor(0.94f, 0.92f, 0.86f, a);
                shapes.rectLine(cx - r * 0.75f, cy, cx - r * 0.35f, cy, r * 0.14f);
                shapes.circle(cx - r * 0.80f, cy, r * 0.12f);
                shapes.setColor(0.55f, 0.55f, 0.32f, a);
                shapes.triangle(cx + r * 0.55f, cy - r * 0.15f, cx + r * 0.95f, cy - r * 0.55f, cx + r * 0.95f, cy + r * 0.20f);
                break;
            case Inventory.CAPARAZON_TORTUGA:
                shapes.setColor(0.34f, 0.42f, 0.24f, a);
                shapes.circle(cx, cy, r * 0.85f);
                shapes.setColor(0.55f, 0.48f, 0.30f, a);
                shapes.circle(cx, cy, r * 0.60f);
                shapes.setColor(0.34f, 0.42f, 0.24f, a);
                shapes.circle(cx, cy, r * 0.35f);
                break;
            case Inventory.TELA_IMPERMEABLE:
                shapes.setColor(0.78f, 0.72f, 0.55f, a);
                shapes.rect(cx - r * 0.80f, cy - r * 0.55f, r * 1.60f, r * 1.10f);
                shapes.setColor(0.55f, 0.50f, 0.36f, a);
                shapes.rectLine(cx - r * 0.80f, cy, cx + r * 0.80f, cy, r * 0.12f);
                break;
            case Inventory.CANTIMPLORA:
                shapes.setColor(0.42f, 0.38f, 0.32f, a);
                shapes.circle(cx, cy + r * 0.10f, r * 0.70f);
                shapes.setColor(0.30f, 0.55f, 0.85f, a);
                shapes.rect(cx - r * 0.30f, cy + r * 0.10f, r * 0.60f, r * 0.30f);
                shapes.setColor(0.55f, 0.50f, 0.42f, a);
                shapes.rect(cx - r * 0.20f, cy + r * 0.75f, r * 0.40f, r * 0.20f);
                break;
            case Inventory.MEAT_SMALL_COOKED:
                shapes.setColor(0.58f, 0.34f, 0.20f, a);
                shapes.circle(cx, cy, r * 0.80f);
                shapes.setColor(0.34f, 0.18f, 0.10f, a);
                shapes.circle(cx + r * 0.15f, cy + r * 0.15f, r * 0.30f);
                break;
            case Inventory.MEAT_BIG_COOKED:
                shapes.setColor(0.62f, 0.36f, 0.22f, a);
                shapes.circle(cx, cy, r * 0.95f);
                shapes.setColor(0.38f, 0.20f, 0.12f, a);
                shapes.circle(cx + r * 0.15f, cy + r * 0.15f, r * 0.35f);
                break;
            case Inventory.ANCA_RANA_COCIDA:
                shapes.setColor(0.72f, 0.50f, 0.32f, a);
                shapes.circle(cx, cy, r * 0.80f);
                shapes.setColor(0.44f, 0.26f, 0.14f, a);
                shapes.circle(cx - r * 0.15f, cy + r * 0.15f, r * 0.30f);
                break;
            case Inventory.MARKER:
                shapes.setColor(0.55f, 0.37f, 0.20f, a);
                shapes.rectLine(cx - r * 0.4f, cy - r * 0.9f, cx - r * 0.4f, cy + r * 0.9f, r * 0.26f);
                shapes.setColor(c[0], c[1], c[2], a);
                shapes.triangle(cx - r * 0.3f, cy + r * 0.9f, cx + r * 0.9f, cy + r * 0.4f, cx - r * 0.3f, cy - r * 0.1f);
                break;
            case Inventory.PALA:
                shapes.setColor(0.55f, 0.37f, 0.20f, a);
                shapes.rectLine(cx - r * 0.6f, cy - r * 0.9f, cx + r * 0.4f, cy + r * 0.6f, r * 0.26f);
                shapes.setColor(c[0], c[1], c[2], a);
                shapes.rect(cx + r * 0.2f, cy + r * 0.35f, r * 0.7f, r * 0.55f);
                break;
            case Inventory.LANZA:
                shapes.setColor(0.55f, 0.37f, 0.20f, a);
                shapes.rectLine(cx - r * 1.0f, cy - r * 0.8f, cx + r * 0.5f, cy + r * 0.5f, r * 0.20f);
                shapes.setColor(c[0], c[1], c[2], a);
                shapes.triangle(cx + r * 0.3f, cy + r * 0.3f, cx + r * 1.0f, cy + r * 0.9f, cx + r * 0.5f, cy + r * 0.1f);
                break;
            default:
                shapes.setColor(c[0], c[1], c[2], a);
                shapes.circle(cx, cy, r * 0.8f);
        }
    }

    void drawBagCraftUi() {
        if (!bagOpen || bagT < 0.6f || paused) return;
        float w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        float a = smooth(0.6f, 1f, bagT);

        // ruedita: justo debajo del plato (proyectado a pantalla)
        float c = MathUtils.cos(yaw), sn = MathUtils.sin(yaw);
        float pu = BagModel.PLATE_UV[0], pv = BagModel.PLATE_UV[1];
        plateScr.set(-pu * c + pv * sn, -PlayerModel.EYE_HEIGHT, pu * sn + pv * c);
        cam.project(plateScr);
        if (plateScr.z > 0f && plateScr.z < 1f) {
            craftBtnCx = MathUtils.clamp(plateScr.x, craftBtnR + 10f, w - craftBtnR - 10f);
            craftBtnCy = Math.max(craftBtnR + 10f, plateScr.y - 110f);
        }

        // recetas que contienen lo que hay en el plato
        int plateN = bag.plateItems.size();
        int rowsN = 0;
        int[] rows = new int[PLATE_RECIPES_MAX];
        boolean exactExists = false;
        for (int i = 0; plateN > 0 && i < Inventory.PLATE_RECIPES.length; i++) {
            int[] r = Inventory.PLATE_RECIPES[i];
            if (!plateFitsRecipe(r)) continue;
            if (r.length - 1 == plateN) exactExists = true;
            if (rowsN < rows.length) rows[rowsN++] = i;
        }
        boolean blocked = exactExists && !plateMatchesRecipe;     // la receta existe pero no se puede (ya la tenes, falta cuchillo...)

        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(uiMatrix);
        shapes.begin(ShapeRenderer.ShapeType.Filled);

        float lx = 30f, rowH = 58f, step = 50f, ir = 19f, lw = step * 5f + 20f;
        float ly = h - 200f;                                           // debajo de los botones de pausa/mapa
        if (rowsN > 0) {
            shapes.setColor(0f, 0f, 0f, 0.45f * a);
            shapes.rect(lx - 10f, ly - rowsN * rowH - 10f, lw + 20f, rowsN * rowH + 20f);
            for (int k = 0; k < rowsN; k++) {
                int[] r = Inventory.PLATE_RECIPES[rows[k]];
                boolean exact = (r.length - 1) == plateN;
                float ry = ly - (k + 1) * rowH;
                float cy = ry + rowH * 0.5f;
                if (exact) {
                    if (plateMatchesRecipe) shapes.setColor(0.25f, 0.70f, 0.30f, 0.35f * a);
                    else                    shapes.setColor(0.75f, 0.25f, 0.25f, 0.30f * a);
                    shapes.rect(lx - 4f, ry + 2f, lw + 8f, rowH - 4f);
                }
                float dx = lx + 26f;
                for (int i = 0; i < r.length - 1; i++) {
                    drawItemIcon(dx, cy, ir, r[i], a);
                    dx += step * 0.5f + 12f;
                    if (i < r.length - 2) {                           // signo +
                        shapes.setColor(1f, 1f, 1f, 0.9f * a);
                        shapes.rect(dx - 7f, cy - 2f, 14f, 4f); shapes.rect(dx - 2f, cy - 7f, 4f, 14f);
                    } else {                                          // signo =
                        shapes.setColor(1f, 1f, 1f, 0.9f * a);
                        shapes.rect(dx - 8f, cy + 2f, 16f, 4f); shapes.rect(dx - 8f, cy - 6f, 16f, 4f);
                    }
                    dx += step * 0.5f + 12f;
                }
                drawItemIcon(dx, cy, ir * 1.15f, r[r.length - 1], a);
            }
        }

        if (plateMatchesRecipe || blocked) {
            boolean ready = plateMatchesRecipe && hands.phase == BagHands.IDLE;
            float pulse = 0.5f + 0.5f * MathUtils.sin(gameTime * 6f);
            float k = ready ? 1f : 0.5f;
            shapes.setColor(0.10f, 0.10f, 0.12f, 0.75f * a);
            shapes.circle(craftBtnCx, craftBtnCy, craftBtnR + 6f);
            if (blocked) shapes.setColor(0.45f, 0.30f, 0.30f, 0.95f * a);
            else         shapes.setColor(0.25f * k + 0.1f * pulse, 0.72f * k, 0.35f * k, 0.95f * a);
            shapes.circle(craftBtnCx, craftBtnCy, craftBtnR);
            if (blocked) {                                           // X: no se puede craftear
                shapes.setColor(0.95f, 0.85f, 0.85f, a);
                drawX(craftBtnCx, craftBtnCy, 20f, 8f);
            } else {                                                 // engranaje
                shapes.setColor(0.95f, 0.98f, 0.92f, a);
                for (int i = 0; i < 8; i++) {
                    float ang = i * MathUtils.PI2 / 8f + gameTime * (ready ? 0.8f : 0f);
                    float ca = MathUtils.cos(ang), sa = MathUtils.sin(ang);
                    shapes.rectLine(craftBtnCx + ca * 18f, craftBtnCy + sa * 18f, craftBtnCx + ca * 28f, craftBtnCy + sa * 28f, 8f);
                }
                shapes.circle(craftBtnCx, craftBtnCy, 20f);
                shapes.setColor(0.25f * k, 0.72f * k, 0.35f * k, a);
                shapes.circle(craftBtnCx, craftBtnCy, 9f);
            }
        }
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batch.setProjectionMatrix(uiMatrix);
        batch.begin();
        float cy2 = MathUtils.cos(yaw), sy2 = MathUtils.sin(yaw);
        float trapo = bag.flatY - playerPos.y + 0.25f;
        for (int id = 0; id < Inventory.N; id++) {
            if (BagModel.SLOT[id] == null || inv.count[id] <= 3) continue;
            float u = BagModel.SLOT[id][0], v = BagModel.SLOT[id][1];
            bagLabelScr.set(-cy2 * u + sy2 * v, trapo, sy2 * u + cy2 * v);
            cam.project(bagLabelScr);
            if (bagLabelScr.z < 0f || bagLabelScr.z > 1f) continue;
            font.getData().setScale(1.6f);
            font.setColor(0f, 0f, 0f, 0.85f);
            font.draw(batch, String.valueOf(inv.count[id]), bagLabelScr.x + 14f, bagLabelScr.y + 2f);
            font.setColor(1f, 1f, 1f, 1f);
            font.draw(batch, String.valueOf(inv.count[id]), bagLabelScr.x + 12f, bagLabelScr.y + 4f);
        }
        batch.end();
    }
    static final int PLATE_RECIPES_MAX = 8;

    /** Overlays de la intro (alarma roja, flash blanco, fundidos). */
    void drawIntroOverlay() {
        // Flash rojo de daño (funciona incluso sin intro)
        if (dmgFlash > 0.01f) {
            float w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
            Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
            Gdx.gl.glDisable(GL20.GL_CULL_FACE);
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            shapes.setProjectionMatrix(uiMatrix);
            shapes.begin(ShapeRenderer.ShapeType.Filled);
            shapes.setColor(0.75f, 0.05f, 0.05f, dmgFlash * 0.45f);
            shapes.rect(0, 0, w, h);
            shapes.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }
        if (intro == null) return;
        float w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(uiMatrix);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        // alarma roja: tinte que pulsa
        if (intro.alarmK > 0.01f) {
            float p = 0.5f + 0.5f * (float) Math.sin(gameTime * 14f);
            float a = intro.alarmK * (0.10f + 0.35f * p);
            shapes.setColor(1f, 0.10f, 0.10f, a);
            shapes.rect(0, 0, w, h);
        }
        // fundido a negro
        if (intro.fade > 0.001f) {
            shapes.setColor(0f, 0f, 0f, Math.min(1f, intro.fade));
            shapes.rect(0, 0, w, h);
        }
        // flash blanco
        if (intro.flash > 0.001f) {
            shapes.setColor(1f, 1f, 1f, Math.min(1f, intro.flash));
            shapes.rect(0, 0, w, h);
        }
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    /** Con la UI oculta: solo el circulo tenue para volver a mostrarla.
     *  El circulo esta en la misma posicion del boton del HUD dev, asi el
     *  tap sigue cayendo dentro de la hitbox. */
    void drawHideUiOnly() {
        float w = Gdx.graphics.getWidth();
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(uiMatrix);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        // circulo tenue, alpha bajo para no arruinar la toma
        shapes.setColor(1f, 1f, 1f, 0.18f);
        float cx = devHideBtnX + devHideBtnW * 0.5f;
        float cy = devHideBtnY + devHideBtnH * 0.5f;
        float r = Math.min(devHideBtnW, devHideBtnH) * 0.40f;
        shapes.circle(cx, cy, r);
        shapes.setColor(0f, 0f, 0f, 0.28f);
        shapes.circle(cx, cy, r * 0.45f);
        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    void drawPauseOverlay() {
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        shapes.setProjectionMatrix(uiMatrix);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0f, 0f, 0f, 0.6f);
        shapes.rect(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        shapes.setColor(0.2f, 0.5f, 0.7f, 0.95f);
        shapes.rect(resumeX, resumeY, resumeW, resumeH);
        shapes.setColor(0.7f, 0.3f, 0.3f, 0.95f);
        shapes.rect(exitX, exitY, exitW, exitH);
        shapes.end();

        batch.setProjectionMatrix(uiMatrix);
        batch.begin();
        batch.setColor(1f, 1f, 1f, 1f);
        float playS = resumeH * 0.72f;
        batch.draw(iconPlay, resumeX + (resumeW - playS) * 0.5f,
                   resumeY + (resumeH - playS) * 0.5f, playS, playS);
        float doorS = exitH * 0.72f;
        batch.draw(iconDoorOut, exitX + (exitW - doorS) * 0.5f,
                   exitY + (exitH - doorS) * 0.5f, doorS, doorS);
        batch.end();
    }


}
