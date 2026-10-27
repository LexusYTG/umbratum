package com.lexus.umbratum.renderizado;


public final class GameLogicsShaders {
    private GameLogicsShaders() {}

    public static final String VS =
        "#version 300 es\n" +
        "in vec3 a_position;\n" +
        "in vec4 a_color;\n" +
        "in vec3 a_normal;\n" +
        "uniform mat4 u_projView;\n" +
        "uniform vec3 u_origin;\n" +
        "uniform float u_curve;\n" +
        "uniform float u_windT;\n" +
        "uniform float u_windK;\n" +
        "uniform vec2 u_windDir;\n" +
        "out vec4 v_color;\n" +
        "out vec3 v_normal;\n" +
        "out vec3 v_rel;\n" +
        "out float v_glow;\n" +
        "void main(){\n" +
        "  vec3 p = a_position + u_origin;\n" +
        "  v_glow = 0.0;\n" +
        
        "  float al = a_color.a;\n" +
        "  // isGround ahora cubre TODO el rango 1.02-1.09: hongo (1.02-1.03), sauce (1.03-1.04)\n" +
        "  // y follaje de suelo (1.04-1.09). Asi el viento tambien llega a los tags nuevos.\n" +
        "  float isGround = step(1.020, al) * (1.0 - step(1.09, al));\n" +
        "  float isTree   = step(1.09, al) * (1.0 - step(1.14, al));\n" +
        "  float isSauce  = step(1.030, al) * (1.0 - step(1.040, al));\n" +
        "  if (u_windK > 0.0 && isGround + isTree > 0.5) {\n" +
        
        "    float ph = u_windT + a_position.x * 0.35 + a_position.z * 0.27;\n" +
        "    float sway = sin(ph) * 0.6 + sin(ph * 2.0 + 1.3) * 0.4;\n" +
        "    float side = sin(ph * 1.0 + 2.1) * 0.35;\n" +
        "    // ONDA VIAJERA suave: retardo chico para que la punta siga a la\n" +
        "    // base con arrastre suave, sin invertir la fase (eso causaba el codo).\n" +
        "    float hSauceW = clamp((al - 1.030) / 0.010, 0.0, 1.0);\n" +
        "    float retardo = hSauceW * 1.2;\n" +
        "    float latigo = sin(ph - retardo) * 0.55 + sin((ph - retardo) * 2.2 + 0.9) * 0.18;\n" +
        "    sway += latigo * isSauce;\n" +
        "    float hG = clamp((al - 1.05) / 0.03, 0.0, 1.0);\n" +
        "    float hSauce = clamp((al - 1.030) / 0.010, 0.0, 1.0);\n" +
        "    hG = max(hG, isSauce * hSauce);\n" +
        "    v_glow = hG;\n" +
        "    float ampG = (0.015 + 0.17 * smoothstep(0.0, 1.0, u_windK)) * (0.25 + 0.75 * hG) * isGround;\n" +
        "    float ampT = (0.02 * smoothstep(0.25, 0.5, u_windK) + 0.42 * smoothstep(0.45, 0.95, u_windK)) * isTree;\n" +
        "    float flut = sin(ph * 5.0 + a_position.y * 3.0) * 0.12 * smoothstep(0.6, 1.0, u_windK) * isTree;\n" +
        "    float amp = ampG + ampT;\n" +
        "    p.x += u_windDir.x * sway * amp - u_windDir.y * side * amp * 0.5 + flut * u_windDir.x;\n" +
        "    p.z += u_windDir.y * sway * amp + u_windDir.x * side * amp * 0.5 + flut * u_windDir.y;\n" +
        "    p.y += sway * amp * 0.15 * (1.0 - isSauce);\n" +
        "  }\n" +
        "  v_rel = p;\n" +
        "  v_color = a_color;\n" +
        "  v_normal = a_normal;\n" +
        "  p.y -= dot(p.xz, p.xz) * u_curve;\n" +
        "  gl_Position = u_projView * vec4(p, 1.0);\n" +
        "}\n";
        

    public static final String FS =
        "#version 300 es\n" +
        "precision highp float;\n" +
        "in vec4 v_color;\n" +
        "in vec3 v_normal;\n" +
        "in vec3 v_rel;\n" +
        "in float v_glow;\n" +
        "uniform vec3 u_sunDir;\n" +
        "uniform vec3 u_sunCol;\n" +
        "uniform vec3 u_skyAmb;\n" +
        "uniform vec3 u_groundAmb;\n" +
        "uniform vec3 u_fogColor;\n" +
        "uniform vec2 u_fog;\n" +
        "uniform float u_torchR;\n" +
        "uniform float u_torchK;\n" +
        "uniform vec3 u_torchPos;\n" +
        "uniform float u_fireR;\n" +
        "uniform float u_fireK[4];\n" +
        "uniform vec3 u_firePos[4];\n" +
        "uniform float u_time;\n" +
        "uniform float u_bloomK;\n" +
        "uniform float u_flickerK;\n" +
        "uniform float u_noFog;\n" +
        "uniform float u_fogScale;\n" +
        "uniform float u_alphaMul;\n" +
        "uniform float u_nightvision;\n" +
        "uniform float u_flatLight;\n" +
        "uniform float u_floraK;\n" +
        "out vec4 fragColor;\n" +
        "void main(){\n" +
        "  if (u_flatLight > 0.5) {\n    float nl = dot(v_normal, v_normal);\n    if (nl < 1e-4) { fragColor = vec4(v_color.rgb, u_alphaMul * v_color.a); return; }\n    vec3 nn = normalize(v_normal);\n    float k = 0.55 + 0.45 * max(nn.y, 0.0);\n    fragColor = vec4(v_color.rgb * k, u_alphaMul * v_color.a); return;\n  }\n" +
        "  if (dot(v_normal, v_normal) < 1e-4) {\n" +
        "    // emisivo. Si viene del follaje de suelo con v_glow > 0, es flora bioluminiscente:\n" +
        "    // de noche violeta con pulso tipo savia; de dia verde hoja sin emision.\n" +
        "    vec3 e = v_color.rgb;\n" +
        "    // Nervios de hoja (helechos, hojas grandes): violeta de noche, verde de dia.\n" +
        "    if (v_glow > 0.001 && v_color.a > 1.040 && v_color.a < 1.050) {\n" +
        "      float onda = sin(u_time * 0.6 - v_glow * 3.2);\n" +
        "      float respira = 0.55 + 0.45 * onda;\n" +
        "      vec3 violetaNoche = vec3(0.65, 0.35, 1.00) * respira;\n" +
        "      vec3 verdeDia = vec3(0.30, 0.65, 0.28);\n" +
        "      e = mix(violetaNoche, verdeDia, u_floraK);\n" +
        "    }\n" +
        "    // Flores de arbusto: color propio, solo pulso.\n" +
        "    if (v_glow > 0.001 && v_color.a >= 1.050 && v_color.a < 1.09) {\n" +
        "      float onda = sin(u_time * 0.6 - v_glow * 3.2);\n" +
        "      float respira = 0.55 + 0.45 * onda;\n" +
        "      e = e * mix(respira, 1.0, u_floraK);\n" +
        "    }\n" +
        "    // Arbol bioluminiscente (tronco + copa del sauce): brillo tenue constante.\n" +
        "    if (v_color.a > 1.095 && v_color.a < 1.099) {\n" +
        "      float respira = 0.65 + 0.35 * sin(u_time * 0.45);\n" +
        "      vec3 brilloNoche = e * (1.3 + 0.5 * respira) + vec3(0.04, 0.10, 0.14);\n" +
        "      e = mix(brilloNoche, e, u_floraK);\n" +
        "    }\n" +
        "    // Liquen luminoso sobre rocas: verde-cian de noche, color base de dia.\n" +
        "    if (v_color.a > 1.010 && v_color.a < 1.019) {\n" +
        "      float ol = sin(u_time * 0.8);\n" +
        "      float rl = 0.55 + 0.45 * ol;\n" +
        "      vec3 cian = vec3(0.35, 0.90, 0.75) * rl;\n" +
        "      e = mix(cian, e, u_floraK);\n" +
        "    }\n" +
        "    if (v_color.a > 1.020 && v_color.a < 1.030) {\n" +
        "      // hongo bioluminiscente: violeta de noche, color normal de dia.\n" +
        "      float oh = sin(u_time * 1.2);\n" +
        "      float rh = 0.60 + 0.40 * oh;\n" +
        "      vec3 violeta = vec3(0.65, 0.30, 1.00) * rh;\n" +
        "      e = mix(violeta, e, u_floraK);\n" +
        "    }\n" +
        "    if (v_color.a > 1.030 && v_color.a < 1.040) {\n" +
        "      // cortina de sauce: cyan-violeta pulsante de noche, verde normal de dia.\n" +
        "      float os = sin(u_time * 0.5);\n" +
        "      float rs = 0.55 + 0.45 * os;\n" +
        "      vec3 cyan = vec3(0.35, 0.75, 1.00) * rs;\n" +
        "      e = mix(cyan, e, u_floraK);\n" +
        "    }\n" +
        "    vec3 g = 1.0 - exp(-e * (1.0 + u_bloomK * 0.9));\n" +
        "    // niebla para emisivos. Fauna (alpha >= 1.95) tiene fogK=0.10 (casi sin niebla).\n" +
        "    // El resto (hongos, flores, nervios, cortinas de sauce) respeta la niebla al 95%:\n" +
        "    // a fogEnd queda practicamente invisible, no un residuo brillante a 3 chunks.\n" +
        "    float efs = u_fog.x * u_fogScale;\n" +
        "    float efe = u_fog.y * u_fogScale;\n" +
        "    float ef  = u_noFog > 0.5 ? 0.0 : clamp((length(v_rel) - efs) / (efe - efs), 0.0, 1.0);\n" +
        "    float esFauna = step(1.95, v_color.a);\n" +
        "    ef *= (1.0 - esFauna * 0.90);\n" +
        "    float efE = ef * 0.95;\n" +
        "    vec3 gAt = g * (1.0 - 0.85 * ef);\n" +
        "    g = mix(gAt, u_fogColor, efE);\n" +
        "    float aOut = v_color.a - esFauna * 2.0;\n" +
        "    if (aOut > 1.0) aOut = 1.0;\n" +
        "    fragColor = vec4(g, u_alphaMul * aOut);\n" +
        "    return;\n" +
        "  }\n" +
        "  vec3 n = normalize(v_normal);\n" +
        "  vec3 v = -normalize(v_rel);\n" +
        "  vec3 l = u_sunDir;\n" +
        "  float isWater = step(1.14, v_color.a);          // tag de agua: alpha 0.5 (hojas son 0.65)\n" +
        "  // ambiente hemisferico\n" +
        "  vec3 amb = mix(u_groundAmb, u_skyAmb, n.y * 0.5 + 0.5);\n" +
        "  // difusa del sol\n" +
        "  float ndl = max(dot(n, l), 0.0);\n" +
        "  vec3 sun = u_sunCol * ndl;\n" +
        "  // especular Blinn-Phong del sol\n" +
        "  vec3 h = normalize(l + v);\n" +
        "  float ndh = max(dot(n, h), 0.0);\n" +
        "  float spec = pow(ndh, 48.0) * 0.85 * (0.35 + 0.65 * ndl);\n" +
        "  vec3 specCol = u_sunCol * spec + vec3(0.16, 0.18, 0.22) * pow(ndh, 10.0) * 0.5;\n" +
        "  // Fresnel suave: bordes apenas iluminados por el cielo\n" +
        "  float fres = pow(1.0 - max(dot(n, v), 0.0), 3.0) * 0.14;\n" +
        "  vec3 rim = u_skyAmb * fres * 1.6;\n" +
        "  // antorcha: luz puntual cerca del ojo, con parpadeo\n" +
        "  float fl = 1.0 + u_flickerK * (0.07 * sin(u_time * 17.0) + 0.05 * sin(u_time * 29.3 + 1.3));\n" +
        "  vec3 tl = u_torchPos - v_rel;\n" +
        "  float td = max(length(tl), 0.001);\n" +
        "  float att = clamp(1.0 - td / (u_torchR * fl), 0.0, 1.0);\n" +
        "  att *= att;\n" +
        "  float tn = max(dot(n, tl / td), 0.0) * 0.8 + 0.2;\n" +
        "  vec3 torch = vec3(1.0, 0.70, 0.38) * (1.1 * att * tn * fl * u_torchK);\n" +
        "  // fogatas: hasta 4 en simultaneo, se suman\n" +
        "  vec3 fire = vec3(0.0);\n" +
        "  for (int fi = 0; fi < 4; fi++) {\n" +
        "    vec3 fv = u_firePos[fi] - v_rel;\n" +
        "    float fd = max(length(fv), 0.001);\n" +
        "    float fa = clamp(1.0 - fd / (u_fireR * fl), 0.0, 1.0);\n" +
        "    fa *= fa;\n" +
        "    float fn = max(dot(n, fv / fd), 0.0) * 0.8 + 0.2;\n" +
        "    fire += vec3(1.0, 0.62, 0.30) * (1.3 * fa * fn * fl * u_fireK[fi]);\n" +
        "  }\n" +
        "  vec3 light = amb + sun + specCol + rim + torch + fire;\n" +
        "  vec3 c = v_color.rgb * light;\n" +
        "  if (isWater > 0.5) {\n" +
        "    // agua: reflejo de cielo fake + specular duro del sol\n" +
        "    vec3 rv = reflect(-l, n);\n" +
        "    float up = clamp(n.y, 0.0, 1.0);\n" +
        "    float sunSpec = pow(max(dot(rv, v), 0.0), 220.0) * 4.0 * up;\n" +
        "    vec3 sky = mix(u_skyAmb * 0.6, u_fogColor, 0.35);\n" +
        "    c = mix(c, sky * 2.0, 0.35 * up);\n" +
        "    c += u_sunCol * sunSpec;\n" +
        "  }\n" +
        "  // tone map: highlights no se queman a blanco puro\n" +
        "  c = 1.0 - exp(-c * 1.15);\n" +
        "  float fs = u_fog.x * u_fogScale;\n" +
        "  float fe = u_fog.y * u_fogScale;\n" +
        "  float f = u_noFog > 0.5 ? 0.0 : clamp((length(v_rel) - fs) / (fe - fs), 0.0, 1.0);\n" +
        "  c = mix(c, u_fogColor, f);\n" +
        "  if (u_nightvision > 0.5) {\n" +
        "    float lum = dot(c, vec3(0.30, 0.59, 0.11));\n" +
        "    lum = sqrt(max(lum, 0.0));\n" +
        "    c = vec3(lum * 0.16, lum * 0.95, lum * 0.28);\n" +
        "  }\n" +
        "  float aFinal = v_color.a;\n" +
        "  if (aFinal >= 1.0) aFinal = 1.0;\n" +
        "  fragColor = vec4(c, aFinal);\n" +
        "}\n";
}
