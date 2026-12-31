package cam72cam.mod.platform;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

/** Registers objects into one particular game registry */
@FunctionalInterface
public interface Registrar<T> {
    void register(ResourceLocation id, T value);

    static <T> Registrar<T> of(Registry<? super T> registry) {
        return (id, value) -> Registry.register(registry, id, value);
    }
}
