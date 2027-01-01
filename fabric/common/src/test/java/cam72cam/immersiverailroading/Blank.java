package cam72cam.immersiverailroading;

import java.lang.reflect.Field;

/** Objects whose constructors need a running game. Everything in them is empty. */
public final class Blank {
    private Blank() {
    }

    public static <T> T of(Class<T> type) {
        try {
            Field unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            unsafe.setAccessible(true);
            return type.cast(((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(type));
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
