package cam72cam.mod.render.opengl;

import cam72cam.mod.util.With;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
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
            function = new BlendFunction(source(factors[0]), destination(factors[1]), source(factors[2]), destination(factors[3]));
        }
        return function;
    }

    /** The game can use a constant color, but has nothing to set it */
    With applyConstant() {
        if (constant == null) {
            return () -> {};
        }
        GL32.glBlendColor(constant[0], constant[1], constant[2], constant[3]);
        return () -> GL32.glBlendColor(0, 0, 0, 0);
    }

    private static SourceFactor source(int factor) {
        return switch (factor) {
            case GL_ZERO -> SourceFactor.ZERO;
            case GL_ONE -> SourceFactor.ONE;
            case GL_SRC_COLOR -> SourceFactor.SRC_COLOR;
            case GL_ONE_MINUS_SRC_COLOR -> SourceFactor.ONE_MINUS_SRC_COLOR;
            case GL_DST_COLOR -> SourceFactor.DST_COLOR;
            case GL_ONE_MINUS_DST_COLOR -> SourceFactor.ONE_MINUS_DST_COLOR;
            case GL_SRC_ALPHA -> SourceFactor.SRC_ALPHA;
            case GL_ONE_MINUS_SRC_ALPHA -> SourceFactor.ONE_MINUS_SRC_ALPHA;
            case GL_DST_ALPHA -> SourceFactor.DST_ALPHA;
            case GL_ONE_MINUS_DST_ALPHA -> SourceFactor.ONE_MINUS_DST_ALPHA;
            case GL_CONSTANT_COLOR -> SourceFactor.CONSTANT_COLOR;
            case GL_ONE_MINUS_CONSTANT_COLOR -> SourceFactor.ONE_MINUS_CONSTANT_COLOR;
            case GL_CONSTANT_ALPHA -> SourceFactor.CONSTANT_ALPHA;
            case GL_ONE_MINUS_CONSTANT_ALPHA -> SourceFactor.ONE_MINUS_CONSTANT_ALPHA;
            default -> throw new IllegalArgumentException("Unknown blend factor " + factor);
        };
    }

    private static DestFactor destination(int factor) {
        return switch (factor) {
            case GL_ZERO -> DestFactor.ZERO;
            case GL_ONE -> DestFactor.ONE;
            case GL_SRC_COLOR -> DestFactor.SRC_COLOR;
            case GL_ONE_MINUS_SRC_COLOR -> DestFactor.ONE_MINUS_SRC_COLOR;
            case GL_DST_COLOR -> DestFactor.DST_COLOR;
            case GL_ONE_MINUS_DST_COLOR -> DestFactor.ONE_MINUS_DST_COLOR;
            case GL_SRC_ALPHA -> DestFactor.SRC_ALPHA;
            case GL_ONE_MINUS_SRC_ALPHA -> DestFactor.ONE_MINUS_SRC_ALPHA;
            case GL_DST_ALPHA -> DestFactor.DST_ALPHA;
            case GL_ONE_MINUS_DST_ALPHA -> DestFactor.ONE_MINUS_DST_ALPHA;
            case GL_CONSTANT_COLOR -> DestFactor.CONSTANT_COLOR;
            case GL_ONE_MINUS_CONSTANT_COLOR -> DestFactor.ONE_MINUS_CONSTANT_COLOR;
            case GL_CONSTANT_ALPHA -> DestFactor.CONSTANT_ALPHA;
            case GL_ONE_MINUS_CONSTANT_ALPHA -> DestFactor.ONE_MINUS_CONSTANT_ALPHA;
            default -> throw new IllegalArgumentException("Unknown blend factor " + factor);
        };
    }
}
