package com.lexus.umbratum.logica.mundo;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.mundo.*;
import com.lexus.umbratum.logica.jugador.*;
import java.util.*;

public interface Ground {
    
    float at(float wx, float wz);
    

    default float at(float wx, float wz, float refY) { return at(wx, wz); }
    
    default boolean solidAt(float wx, float wy, float wz) { return wy <= at(wx, wz); }
}
