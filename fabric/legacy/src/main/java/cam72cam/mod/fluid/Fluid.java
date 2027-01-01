package cam72cam.mod.fluid;

import cam72cam.mod.platform.fluid.FluidType;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Fluid {
    public static final int BUCKET_VOLUME = 1000;
    private static final Map<String, Fluid> registryCache = new HashMap<>();
    public static final Fluid WATER = getFluid("water");
    public static final Fluid LAVA = getFluid("lava");

    // Fluid Name/Ident
    public final String ident;

    // Reference to internal fluid
    public final List<FluidType> internal;

    private Fluid(String ident, FluidType fluid) {
        this.ident = ident;
        this.internal = Collections.singletonList(fluid);
    }

    public static synchronized Fluid getFluid(String type) {
        return registryCache.computeIfAbsent(type, name -> new Fluid(name, FluidType.get(name)));
    }

    public static Fluid getFluid(FluidType fluid) {
        return getFluid(fluid.name);
    }

    public int getDensity() {
        return internal.get(0).density;
    }

    public String toString() {
        return ident + " : " + internal.get(0).toString() + " : " + super.toString();
    }
}
