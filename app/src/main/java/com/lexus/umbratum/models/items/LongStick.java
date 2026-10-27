package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.models.HandBuilder;


public final class LongStick {
    public static void onGround(MeshBuf mb, float x, float y, float z, float ang, float var, float sc) {
        float l = 0.33f * sc;                       
        float v = 0.85f + var * 0.20f;
        ItemKit.rod(mb, x, y, z, ang, l, 0.0132f * sc, 0.0084f * sc, 6, 0.018f * sc, 41, ItemKit.BARK, v);
        ItemKit.cut(mb, x, y, z, ang, -l - 0.0012f, 0.0132f * sc, v);
        ItemKit.cut(mb, x, y, z, ang,  l + 0.0012f, 0.0084f * sc, v);
        for (int i = 0; i < 2; i++) {
            float u = (i == 0 ? -0.15f : 0.132f) * sc;
            float ta = ang + (i == 0 ? 1.0f : -0.9f);
            float px = ItemKit.px(x, ang, u), pz = ItemKit.pz(z, ang, u);
            ItemKit.rod(mb, ItemKit.px(px, ta, 0.018f * sc), y + 0.0072f * sc, ItemKit.pz(pz, ta, 0.018f * sc),
                        ta, 0.018f * sc, 0.0048f * sc, 0.003f * sc, 2, 0f, 47 + i, ItemKit.BARK_D, v);
        }
    }

    public static void inHand(HandBuilder hb, float x, float y, float z) {
        float[] b = ItemKit.BARK, d = ItemKit.BARK_D, c = ItemKit.WOOD_CUT;
        float h = 0.33f;                            
        hb.limb(x, y - h, z, x, y, z, 0, 0, 1, 0.018f, 0.018f, 0.0156f, 0.0156f, b, d, false);
        hb.limb(x, y, z, x, y + h, z, 0, 0, 1, 0.0156f, 0.0156f, 0.0102f, 0.0102f, d, b, false);
        hb.limb(x, y - h - 0.005f, z, x, y - h + 0.001f, z, 0, 0, 1, 0.018f, 0.018f, 0.018f, 0.018f, c, c, false);
        hb.limb(x, y - 0.132f, z, x, y - 0.114f, z, 0, 0, 1, 0.021f, 0.021f, 0.0192f, 0.0192f, d, d, false);
        hb.limb(x, y + 0.156f, z, x, y + 0.174f, z, 0, 0, 1, 0.018f, 0.018f, 0.0156f, 0.0156f, d, d, false);
        hb.limb(x, y + 0.06f, z, x + 0.036f, y + 0.102f, z + 0.006f, 0, 0, 1, 0.0072f, 0.0072f, 0.0036f, 0.0036f, d, b, false);
    }
}
