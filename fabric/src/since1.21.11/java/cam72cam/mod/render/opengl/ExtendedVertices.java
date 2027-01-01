package cam72cam.mod.render.opengl;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.opengl.GlBuffer;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import org.lwjgl.opengl.GL33C;

import java.util.List;

/**
 * Shader packs read more from each vertex than the game does, and Iris changes the format of the pipelines for them.
 * Our models are only stored once and without any of it, so here the additional values become the same for all vertices.
 * This is also where the shaders of others find the light, see {@link RenderContext} for our own.
 */
public final class ExtendedVertices {
    /** The model that is being drawn, and the light on it */
    private static GpuBuffer model;
    private static int blockLight;
    private static int skyLight;

    private static int array = -1;

    private ExtendedVertices() {
    }

    static boolean isExtended(VertexFormat format) {
        return format != DefaultVertexFormat.NEW_ENTITY;
    }

    static void begin(GpuBuffer vertices, int block, int sky) {
        model = vertices;
        blockLight = block;
        skyLight = sky;
    }

    static void end() {
        model = null;
    }

    /** Instead of what the game does for its own buffers. Returns false if it should do that. */
    public static boolean bind(VertexFormat format, GlBuffer buffer) {
        if (buffer == null || buffer != model || !isExtended(format)) {
            return false;
        }
        if (array == -1) {
            array = GlStateManager._glGenVertexArrays();
        }
        GlStateManager._glBindVertexArray(array);
        GlStateManager._glBindBuffer(GL33C.GL_ARRAY_BUFFER, buffer.handle);

        VertexFormat stored = DefaultVertexFormat.NEW_ENTITY;
        int stride = stored.getVertexSize();
        List<VertexFormatElement> elements = format.getElements();
        List<String> names = format.getElementAttributeNames();
        for (int i = 0; i < elements.size(); i++) {
            VertexFormatElement element = elements.get(i);
            if (element != VertexFormatElement.UV2 && stored.contains(element)) {
                int offset = stored.getOffset(element);
                int type = com.mojang.blaze3d.opengl.GlConst.toGl(element.type());
                //? if >=26.1 {
                /*boolean normalized = element.normalized();
                *///?} else
                boolean normalized = element.usage() == VertexFormatElement.Usage.COLOR || element.usage() == VertexFormatElement.Usage.NORMAL;
                GL33C.glEnableVertexAttribArray(i);
                if (normalized || element.type() == VertexFormatElement.Type.FLOAT) {
                    GL33C.glVertexAttribPointer(i, element.count(), type, normalized, stride, offset);
                } else {
                    GL33C.glVertexAttribIPointer(i, element.count(), type, stride, offset);
                }
                continue;
            }

            GL33C.glDisableVertexAttribArray(i);
            if (element == VertexFormatElement.UV2) {
                GL33C.glVertexAttribI2i(i, blockLight, skyLight);
            } else if ("at_tangent".equals(names.get(i))) {
                GL33C.glVertexAttrib4f(i, 1, 0, 0, 1);
            } else if ("iris_Entity".equals(names.get(i))) {
                int[] ids = IrisSupport.ids();
                GL33C.glVertexAttribI3i(i, ids[0] & 0xFFFF, ids[1] & 0xFFFF, ids[2] & 0xFFFF);
            } else {
                GL33C.glVertexAttrib4f(i, 0, 0, 0, 1);
            }
        }
        return true;
    }
}
