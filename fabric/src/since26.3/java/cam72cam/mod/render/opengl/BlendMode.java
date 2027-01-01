package cam72cam.mod.render.opengl;

import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import org.lwjgl.opengl.GL32;

public class BlendMode {
    public static final int GL_ZERO = GL32.GL_ZERO;
    public static final int GL_ONE = GL32.GL_ONE;
    public static final int GL_SRC_COLOR = GL32.GL_SRC_COLOR;
    public static final int GL_ONE_MINUS_SRC_COLOR = GL32.GL_ONE_MINUS_SRC_COLOR;
    public static final int GL_DST_COLOR = GL32.GL_DST_COLOR;
    public static final int GL_ONE_MINUS_DST_COLOR = GL32.GL_ONE_MINUS_DST_COLOR;
    public static final int GL_SRC_ALPHA = GL32.GL_SRC_ALPHA;
    public static final int GL_ONE_MINUS_SRC_ALPHA = GL32.GL_ONE_MINUS_SRC_ALPHA;
    public static final int GL_DST_ALPHA = GL32.GL_DST_ALPHA;
    public static final int GL_ONE_MINUS_DST_ALPHA = GL32.GL_ONE_MINUS_DST_ALPHA;
    public static final int GL_CONSTANT_COLOR = GL32.GL_CONSTANT_COLOR;
    public static final int GL_ONE_MINUS_CONSTANT_COLOR = GL32.GL_ONE_MINUS_CONSTANT_COLOR;
    public static final int GL_CONSTANT_ALPHA = GL32.GL_CONSTANT_ALPHA;
    public static final int GL_ONE_MINUS_CONSTANT_ALPHA = GL32.GL_ONE_MINUS_CONSTANT_ALPHA;

    public static final BlendMode OPAQUE = new BlendMode();

    /** Servers know the modes as well, but none of the classes of the game */
    private final int[] factors;
    private BlendFunction function;
    private float[] constant;

    private BlendMode() {
        this.factors = null;
    }

    public BlendMode(int srcColor, int dstColor) {
        this(srcColor, dstColor, srcColor, dstColor);
    }

    public BlendMode(int srcColor, int dstColor, int srcAlpha, int dstAlpha) {
        this.factors = new int[]{srcColor, dstColor, srcAlpha, dstAlpha};
    }

    public BlendMode constantColor(float r, float g, float b, float a) {
        constant = new float[]{r, g, b, a};
        return this;
    }

    /** Null if there is nothing to blend */
    BlendFunction function() {
        if (function == null && factors != null) {
            function = new BlendFunction(factor(factors[0], true), factor(factors[1], false),
                                         // The constant has already been applied to what is drawn
                                         factors[2] == GL_CONSTANT_ALPHA ? BlendFactor.ONE : factor(factors[2], true), factor(factors[3], false));
        }
        return function;
    }

    /** The game has nothing to set a constant color, so it becomes a part of what is drawn */
    Vector4fc constant() {
        if (constant == null || factors == null) {
            return new Vector4f(1);
        }
        boolean color = factors[0] == GL_CONSTANT_COLOR;
        return new Vector4f(color ? constant[0] : 1, color ? constant[1] : 1, color ? constant[2] : 1, constant[3]);
    }

    private static BlendFactor factor(int factor, boolean source) {
        return switch (factor) {
            case GL_ZERO -> BlendFactor.ZERO;
            case GL_ONE -> BlendFactor.ONE;
            case GL_SRC_COLOR -> BlendFactor.SRC_COLOR;
            case GL_ONE_MINUS_SRC_COLOR -> BlendFactor.ONE_MINUS_SRC_COLOR;
            case GL_DST_COLOR -> BlendFactor.DST_COLOR;
            case GL_ONE_MINUS_DST_COLOR -> BlendFactor.ONE_MINUS_DST_COLOR;
            case GL_SRC_ALPHA, GL_CONSTANT_ALPHA -> BlendFactor.SRC_ALPHA;
            case GL_ONE_MINUS_SRC_ALPHA, GL_ONE_MINUS_CONSTANT_ALPHA -> BlendFactor.ONE_MINUS_SRC_ALPHA;
            case GL_DST_ALPHA -> BlendFactor.DST_ALPHA;
            case GL_ONE_MINUS_DST_ALPHA -> BlendFactor.ONE_MINUS_DST_ALPHA;
            case GL_CONSTANT_COLOR -> {
                if (source) {
                    yield BlendFactor.ONE;
                }
                throw new IllegalArgumentException("What is already there cannot be blended with a constant color");
            }
            default -> throw new IllegalArgumentException("Unknown blend factor " + factor);
        };
    }
}
