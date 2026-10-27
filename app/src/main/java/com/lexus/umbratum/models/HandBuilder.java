package com.lexus.umbratum.models;
import com.lexus.umbratum.*;


public interface HandBuilder {
    float[] WOOD = {0.36f, 0.23f, 0.12f, 1f};
    float[] CHAR = {0.10f, 0.07f, 0.05f, 1f};
    float[] F0 = {1.00f, 0.26f, 0.03f, 1f};   
    float[] F1 = {1.00f, 0.58f, 0.10f, 1f};   
    float[] F2 = {1.00f, 0.93f, 0.55f, 1f};   
    float[] ROCK = {0.50f, 0.50f, 0.52f, 1f};
    float[] GOO = {0.30f, 0.78f, 0.34f, 1f};
    float[] BERRY_C = {0.78f, 0.12f, 0.14f, 1f};
    float[] FLINT_C = {0.20f, 0.21f, 0.26f, 1f};
    float[] LEAF_C = {0.20f, 0.55f, 0.18f, 1f};
    float[] STEEL = {0.62f, 0.64f, 0.70f, 1f};  

    void limb(float ax, float ay, float az, float bx, float by, float bz,
              float hx, float hy, float hz,
              float w0, float d0, float w1, float d1,
              float[] c0, float[] c1, boolean emissive);
}
