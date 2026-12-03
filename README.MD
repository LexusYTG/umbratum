<div align="center">

# 🌑 UMBRATUM

### Sobrevive. Construye. Observa un mundo que sigue vivo cuando no lo miras.

![Plataforma](https://img.shields.io/badge/plataforma-Android-3DDC84?logo=android&logoColor=white)
![Motor](https://img.shields.io/badge/motor-libGDX-E74C3C)
![Lenguaje](https://img.shields.io/badge/c%C3%B3digo-Java%20%2B%20C-007396?logo=openjdk&logoColor=white)
![Gráficos](https://img.shields.io/badge/gr%C3%A1ficos-OpenGL%20ES%203.0-5586A4)
![Licencia](https://img.shields.io/badge/licencia-GPL--3.0-blue)
![Género](https://img.shields.io/badge/g%C3%A9nero-supervivencia%20en%20primera%20persona-444)

</div>

---

## ¿Qué es Umbratum?

**Umbratum** es un juego de **supervivencia en primera persona para Android**, ambientado en un mundo abierto y voxelizado que se genera de forma procedural. Todo empieza con una caída: una alarma suena en la cabina, la cápsula atraviesa el cielo y se estrella contra un territorio desconocido. A partir de ahí, estás solo con tus manos, tu hambre y tu sed.

No hay tutoriales que te lleven de la mano ni una barra de misiones. Hay un mundo con clima, ciclo de día y noche, fauna que caza y huye, tribus que construyen sus propias hogueras y chozas, y restos tecnológicos que caen del cielo. Lo que hagas con eso depende de ti.

> Todo se genera por código: el terreno, los árboles, las criaturas, las armas y hasta cada modelo 3D del juego. No hay modelos externos; la estética de bloques y formas simples es el resultado de geometría escrita a mano.

## ¿Qué busca?

Umbratum apunta a una experiencia de supervivencia **táctil, pausada y creíble**:

- **Un mundo que existe por sí mismo.** Los animales nacen, se reproducen, cazan, migran, envejecen y mueren, incluso lejos de ti. Las tribus recolectan, construyen y cazan con su propio "cerebro".
- **Progresión por manos y materiales.** Nada se desbloquea con puntos de experiencia: avanzas porque aprendes a combinar lo que encuentras.
- **Supervivencia con consecuencias.** Cada acción gasta energía. El agua se cosecha de la lluvia, la comida se cocina o se echa a perder, y una caída desde mucho alto duele de verdad.
- **Pensado para móvil desde cero.** Controles táctiles, ajustes de rendimiento, guardado automático y un renderizador propio con OpenGL ES 3.0.

---

## 🎮 Mecánicas básicas

### Hambre, sed y vida

Tres barras gobiernan tu supervivencia:

| Estadística | Máximo | Cómo se comporta |
|---|---|---|
| 🍖 **Calorías** | 2000 kcal | Bajan con el tiempo; el doble al correr y casi el doble al golpear. |
| 💧 **Agua** | 2000 ml | Baja igual que las calorías. Se repone con la cantimplora. |
| ❤️ **Vida** | 5000 | Se regenera sola mientras tengas más de la mitad de comida **y** agua. |

Si calorías o agua caen por debajo del 20 %, empiezas a perder vida, y el daño crece conforme ambas se acercan a cero. Si estás completamente satisfecho, tu cuerpo gasta la mitad. Las caídas fuertes (por encima de ~12,5 m/s) causan daño y te dejan lento unos segundos.

### Ciclo de día, noche y clima

- Un día completo dura **20 minutos reales**.
- **Dormir** solo es posible de noche; al despertar amanece, la partida se guarda y las amenazas cercanas se despejan.
- El clima se simula con tres variables (temperatura, humedad y humedad del aire). **Solo llueve cuando las tres superan su umbral**, y la lluvia llega y se va de forma gradual.
- La lluvia no es solo ambiente: **llena tus recolectores de agua** y **hace brotar hongos** por el bosque.

### Exploración y recolección

- Rompe arbustos para obtener palos, recoge bayas, extrae piedras de rocas pequeñas y arranca hojas grandes para techar.
- Tala árboles (robles, pinos, abedules y sauces) con el hacha: el tronco cae alejándose de ti y deja un tocón que se puede desenterrar con la pala.
- Los árboles jóvenes **crecen con los días** y los recursos **reaparecen** pasado un tiempo, así que el entorno se recupera.
- Excava tierra con la pala, rompe piedra con el pico y marca puntos importantes en el **mapa** con la marca.

### Crafteo en la mochila

La mochila funciona como una mesa de combinación: colocas ingredientes sobre una placa y, si la combinación existe, obtienes el objeto. Algunos ejemplos reales del juego:

| Ingredientes | Resultado |
|---|---|
| Palo + Piedra | Cuchillo |
| Piedra + Piedra | Pedernal |
| Limo + Palo | Antorcha |
| Pedernal + Antorcha + Antorcha | Antorcha encendida |
| Limo + Pedernal + Palo | Hacha |
| Limo + 2 Pedernales + Palo | Pico |
| Limo + 2 Palos + Piedra | Martillo |
| Palo Largo + Limo + Piedra | Pala |
| Palo Largo + Pedernal + Limo | Lanza |
| Fibras + 3 Limos + Palo Largo | Arco |
| Pedernal + Fibras + Limo + Palo | Flecha |
| Palo + 3 pedacitos de carne | Brocheta cruda |
| Tela + Limo | Tela impermeable |
| 3 Telas impermeables + Limo | Cantimplora |

### Herramientas y armas

- **Cuchillo, hacha, pico, martillo y pala**, cada una con su función en el mundo.
- **Lanza**: se puede arrojar.
- **Arco y flechas**: la velocidad del disparo depende de cuánto cargues el arco.
- **Manipulador de materia**: una herramienta no fabricable que **levanta un bloque del terreno y lo coloca donde quieras**. Solo se consigue en cápsulas de suministro.

### Comer y cocinar

La comida cruda sirve, pero la cocinada rinde mucho más. Un trozo grande de carne, por ejemplo, pasa de 250 a **500 kcal** al cocinarse, y una brocheta cruda de 200 a **400 kcal**. Pero cuidado: **todo lo que se deja demasiado tiempo al fuego se quema** y pierde casi todo su valor.

| Alimento | Crudo | Cocinado |
|---|---|---|
| Pedacito de carne | 90 | 180 |
| Trozo de carne | 250 | 500 |
| Anca de rana | 100 | 200 |
| Brocheta | 200 | 400 (quemada: 100) |
| Baya | 50 | — |
| Carne de lagarto | 60 | — |
| Lata / Barrita (suministros) | 350 / 400 | — |

---

## 🏕️ Construcción: el libro de construcciones

Un libro dentro del juego reúne todas las estructuras que puedes levantar, organizadas por categoría. Las colocas con una previsualización que se pone **cian cuando el lugar es válido** y **roja cuando no lo es**.

| Categoría | Estructura | Materiales |
|---|---|---|
| 🔥 **Fuego** | Fogata | 6 palos, 5 piedras |
| | Cocina (plancha de piedra) | 2 láminas de piedra, 6 piedras |
| | Farol | 1 palo largo, 3 piedras, 1 antorcha |
| 🛖 **Refugio** | Refugio | 9 palos, 4 piedras, 12 hojas grandes |
| | Mesa | 4 palos largos, 2 fibras |
| | Banco | 2 palos largos, 4 palos |
| 🌧️ **Provisiones** | Recolector de agua | 1 caparazón de tortuga, 4 palos largos |
| | Secadero | 3 palos largos, 3 fibras |
| 🛡️ **Defensa** | Valla | 4 palos largos, 2 fibras |
| | Estacas | 3 palos largos, 2 pedernales |
| 🚀 **Transporte** | Carro | 6 palos, 4 piedras |
| | Ala delta | 6 palos, 6 hojas grandes |

Detalles que hacen la diferencia:

- **Fogatas** con tres estados (sitio, construida, encendida). Aguantan hasta 10 minutos de combustible: un palo aporta 30 s y un tronco 180 s.
- **Recolector de agua**: capta lluvia (hasta 1000 ml) y lo vuelcas en tu cantimplora (hasta 2000 ml).
- **Carro**: transporta hasta 16 unidades de carga.
- **Ala delta**: te permite planear por el mundo; si chocas a mucha velocidad, recibes daño.
- **Troncos y tablones libres**: puedes apilar y encajar troncos (enteros, mitades y cuartos) y tablones para levantar tus propias estructuras a mano.

---

## 🌍 El mundo

- **4096 × 4096 bloques**, generado de forma procedural a partir de una semilla.
- Un **mapa envolvente**: si caminas lo suficiente en una dirección, vuelves por el otro lado.
- Una **gran montaña central** de 110 bloques de altura, con **cuevas** horizontales y verticales repartidas por el terreno.
- **Cuatro especies de árboles**, vegetación de sotobosque, rocas, arbustos con y sin bayas, agua animada, nubes, viento y lluvia.
- **Hongos de cuatro tipos** (blanco, negro, amarillo y gris) que aparecen tras la lluvia, crecen según la humedad acumulada y se marchitan si hay una fogata cerca.

### Cápsulas de suministro y restos metálicos

Cada cierto tiempo, un **destello** anuncia que algo cae cerca de ti. Se trata de **cápsulas de suministro** que dejan un cráter al impactar. Pueden contener latas, barritas, un contenido mixto o, con suerte, el **Manipulador de materia**. También puedes **romperlas con el pico** para obtener metal y electrónica. Por el terreno quedan además **escombros metálicos** de la caída.

---

## 🐾 Un ecosistema que funciona solo

Umbratum no genera animales "de decoración". Existe un sistema llamado **WorldAI** que simula todo el mundo a escala de chunks, incluso lejos de la cámara, y "materializa" cuerpos 3D solo cuando te acercas.

Cada ser tiene edad, esperanza de vida, hambre, energía y salud. Las manadas tienen un alfa, buscan pareja, gestan, mueren de inanición o migran si falta comida.

### Fauna

| Criatura | Rol | Qué obtienes / Cómo se comporta |
|---|---|---|
|  **Ciervos** | Presa | Viven en manadas y huyen. Carne chica y grande. |
|  **Lobos** | Depredador | Cazan en manada. Sus estados incluyen acechar, rodear, cazar, retirarse y descansar. Hay cachorros, machos y hembras. |
|  **Slimes** | Hostil | Persiguen y atacan. Sueltan limo, un material clave del crafteo. Dormir los despeja. |
|  **Tortugas** | Pasivo | Cuatro golpes: tres pedacitos de carne y un caparazón (necesario para el recolector de agua). |
|  **Ranas** | Pasivo | Anca de rana, comestible y cocinable. |
|  **Medusas** | Pasivo | Flotan por el aire. Si **10 se reúnen cerca de ti, se fusionan en una medusa gigante** durante unos segundos. |
|  **Bichos** | Ambiente | Cucarachas, mariquitas, ciempiés, luciérnagas, mariposas y lagartos (que dan carne). |

### Tribus de nativos

Los **nativos** viven en tribus con su propio cacique y se organizan con un trabajo asignado: recolectar palos, piedras, bayas y hojas, talar madera, cazar ciervos, **construir chozas y hogueras**, depositar recursos en un acopio común, comer, descansar, socializar o hacer guardia. Aprovechan los mismos objetos y estructuras que tú.

> Los ecosistemas, las tribus y el estado del mundo se guardan juntos: cuando vuelves a una partida, el mundo sigue donde lo dejaste.

---

## 🕹️ Controles y experiencia de juego

El juego está pensado para pantalla táctil:

- **Joystick virtual** para moverte, y **arrastre** para mirar.
- Botones de **saltar**, **correr**, **mochila**, **libro de construcciones**, **mapa** y **pausa**.
- **Barra rápida** de objetos y herramientas.
- Toque corto para interactuar; **pulsación larga** para marcar el mapa con el marcador.
- Con el arco, mantienes para cargar el disparo.

### Partidas y ajustes

- **3 ranuras de guardado**, cada una con su captura de pantalla.
- **Autoguardado** periódico, al pausar y al dormir.
- Ajustes de rendimiento: **efectos visuales, viento, nubes, bloom, parpadeo de antorchas y distancia de renderizado**, para que corra bien tanto en un móvil modesto como en uno potente.
- Registro automático de errores en `Android/media/com.lexus.umbratum/logs/crash.txt`.

---

## 🧰 Tecnología

| Área | Detalle |
|---|---|
| Plataforma | Android (`com.lexus.umbratum`) |
| Motor | [libGDX](https://libgdx.com/) con OpenGL ES 3.0 |
| Lenguajes | Java (juego) y C (prototipo nativo) |
| Renderizado | Mallas dinámicas propias (`MeshBuf`, `MeshBuilder`), shaders personalizados, bloom, viento, agua y nubes |
| Modelos | 100 % procedurales, generados por código |
| Mundo | Chunks de 16×16, generación por semilla, mapa envolvente |
| IA | `WorldAI`: simulación global de especies, manadas y tribus |
| Guardado | Serialización binaria con ranuras y miniaturas |

### Estructura del código

```
java/com/lexus/umbratum/
├── GameActivity.java          Arranque del juego y registro de fallos
├── MainActivity.java          Menú principal
├── SlotActivity.java          Selección de partidas
├── SettingsActivity.java      Ajustes gráficos
├── entitys/                   Criaturas y WorldAI
│   ├── aggressive/            Lobos, nativos, slimes
│   └── passive/               Ciervos, ranas, tortugas, medusas, bichos
├── logica/                    Reglas del juego
│   ├── GameLogics.java        Bucle principal, entrada, interfaz y estadísticas
│   ├── builds/                Fogatas, cocinas, refugios, recolectores, estructuras
│   ├── capsulas/              Cápsulas de suministro y escombros
│   ├── entorno/               Lluvia y hongos
│   ├── intro/                 Cinemática de caída
│   ├── jugador/               Inventario y recetas
│   └── mundo/                 Mundo, árboles, troncos, guardado
├── models/                    Modelos procedurales (jugador, criaturas, items, armas, props, efectos)
└── renderizado/               Renderizador y shaders

cpp/                           Prototipo nativo en C (renderizado de chunks con GLES 3)
```

---

## 🛠️ Compilar

Este repositorio contiene el código fuente del juego. Para compilarlo necesitas:

1. **Android Studio O EL SDK EN CONSOLA** con el SDK de Android.
2. Un proyecto libGDX con backend Android y soporte para **OpenGL ES 3.0**.
3. Los **assets** del juego (texturas de interfaz en `assets/ui/` y sonidos).

---

## 📄 Licencia

Umbratum es software libre distribuido bajo la **GNU General Public License v3.0 (GPL-3.0)**. Puedes usarlo, estudiarlo, modificarlo y redistribuirlo, siempre que cualquier obra derivada se publique bajo la misma licencia. Consulta el archivo `LICENSE` para ver el texto completo.

---

<div align="center">

**Umbratum** · sobrevive a la caída, aprende del mundo, hazlo tuyo. 🌑

</div>
copyrigth LexusYTG 2026 
