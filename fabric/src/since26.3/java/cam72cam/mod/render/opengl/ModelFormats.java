package cam72cam.mod.render.opengl;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import com.mojang.renderpearl.api.vertex.VertexFormatElement;
import org.joml.Matrix3f;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;

/**
 * What the shaders read for models. Everything is found by its name, so shader packs get the values that they want to
 * have for each vertex as well, although ours are the same for a whole model.
 */
final class ModelFormats {
    /** The format of the game for entities without the light */
    static final VertexFormat VERTICES;
    static {
        VertexFormat.Builder builder = VertexFormat.builder(0);
        for (VertexFormatElement element : DefaultVertexFormat.ENTITY.getElements()) {
            if (!element.name().equals("UV2")) {
                builder.addAttribute(element.name(), element.format());
            }
        }
        VERTICES = builder.build();
    }

    /** Once for each draw */
    static final VertexFormat DRAW = VertexFormat.builder(1)
            .addAttribute("UV2", GpuFormat.RG16_SINT)
            // How to turn the normals, and the kind of light
            .addAttribute("NormalX", GpuFormat.RGB32_FLOAT)
            .addAttribute("NormalY", GpuFormat.RGB32_FLOAT)
            .addAttribute("NormalZ", GpuFormat.RGB32_FLOAT)
            .addAttribute("LightKind", GpuFormat.R32_FLOAT)
            // The names of Iris
            .addAttribute("iris_Entity", GpuFormat.RGBA16_UINT)
            .addAttribute("mc_midTexCoord", GpuFormat.RG32_FLOAT)
            .addAttribute("at_tangent", GpuFormat.RGBA8_SNORM)
            .build();

    private ModelFormats() {
    }

    static ByteBuffer write(MemoryStack stack, Matrix3f normals, int block, int sky, float kind) {
        ByteBuffer data = stack.malloc(DRAW.getVertexSize());
        data.putShort((short) block).putShort((short) sky);
        data.putFloat(normals.m00()).putFloat(normals.m01()).putFloat(normals.m02());
        data.putFloat(normals.m10()).putFloat(normals.m11()).putFloat(normals.m12());
        data.putFloat(normals.m20()).putFloat(normals.m21()).putFloat(normals.m22());
        data.putFloat(kind);
        int[] ids = IrisSupport.ids();
        data.putShort((short) ids[0]).putShort((short) ids[1]).putShort((short) ids[2]).putShort((short) 0);
        data.putFloat(0).putFloat(0);
        data.put((byte) 127).put((byte) 0).put((byte) 0).put((byte) 127);
        return data.flip();
    }
}
