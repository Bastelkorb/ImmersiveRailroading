package cam72cam.mod.render.opengl;

import cam72cam.mod.ModCore;
import cam72cam.mod.gui.helpers.GUIHelpers;
import cam72cam.mod.render.ShaderHelper;
import cam72cam.mod.util.With;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import util.Matrix4;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.*;

import static cam72cam.mod.render.opengl.Texture.NO_TEXTURE;

/** Applies a {@link RenderState} with the fixed pipeline of OpenGL, Minecraft does not use shaders before 1.17 */
public class RenderContext {
    //Lightmap UV coordinate for full bright
    public static final int FULL_BRIGHT = 240;

    private static FloatBuffer fourFloatBuffer;
    private static IntBuffer fourIntBuffer;

    /** Maps of what is drawn at the moment, Iris asks for them */
    public static Texture currentNormals;
    public static Texture currentSpecular;

    public static float lastLightX;
    public static float lastLightY;

    private RenderContext() {
    }

    /** The game leaves out everything that is not at least half opaque while it draws entities, which glass often is */
    public static With blended() {
        int function = GL11.glGetInteger(GL11.GL_ALPHA_TEST_FUNC);
        float reference = GL11.glGetFloat(GL11.GL_ALPHA_TEST_REF);
        GL11.glAlphaFunc(GL11.GL_GREATER, 1 / 255f);
        return () -> GL11.glAlphaFunc(function, reference);
    }

    public static With apply(RenderState state) {
        List<Runnable> restore = new ArrayList<>();
        boolean shaderActive = ShaderHelper.isShaderPackEnabled();
        if (shaderActive) {
            IrisSupport.selectProgram();
        }

        if (state.model_view != null || state.projection != null) {
            //int oldMode = GL11.glGetInteger(GL11.GL_MATRIX_MODE);
            //restore.add(() -> GL11.glMatrixMode(oldMode));
            // Sane default and removes a few % on render overhead
            restore.add(() -> GL11.glMatrixMode(GL11.GL_MODELVIEW));
        }
        if (state.model_view != null) {
            GL11.glPushMatrix();
            multMatrix(state.model_view.copy().transpose());
            restore.add(GL11::glPopMatrix);
        }
        if (state.projection != null) {
            // Since we use the projection matrix so little, we assume that we are always defaulted to MODELVIEW
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glPushMatrix();
            multMatrix(state.projection.copy().transpose());
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            restore.add(() -> {
                GL11.glMatrixMode(GL11.GL_PROJECTION);
                GL11.glPopMatrix();
                GL11.glMatrixMode(GL11.GL_MODELVIEW);
            });
        }

        if (state.texture != null || state.lightmap != null || state.normals != null || state.specular != null) {
            int oldActive = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
            restore.add(() -> GL13.glActiveTexture(oldActive));
        }

        if (state.shader != null) {
            With bound = state.shader.bind();
            restore.add(bound::restore);
        }

        int standardTextureID = GL13.GL_TEXTURE0;
        int lightmapTextureID = Vertices.LIGHTMAP;
        int normalTextureID = Vertices.NORMALS;
        int specularTextureID = GL13.GL_TEXTURE3;

        if (state.lightmap != null) {
            float block = state.lightmap[0];
            float sky = state.lightmap[1];
            boolean vanillaEmissive = block == 1 && sky == 1 && !shaderActive;
            if (vanillaEmissive) {
                state.lighting(false);
                GL13.glActiveTexture(lightmapTextureID);
                boolean oldTexEnabled = GL11.glGetBoolean(GL11.GL_TEXTURE_2D);
                applyBool(GL11.GL_TEXTURE_2D, false);
                restore.add(() -> {
                    GL13.glActiveTexture(lightmapTextureID);
                    applyBool(GL11.GL_TEXTURE_2D, oldTexEnabled);
                });
            } else {
                // Minecraft does not remember the light in these versions
                GL13.glActiveTexture(lightmapTextureID);
                GL11.glGetFloatv(GL11.GL_CURRENT_TEXTURE_COORDS, fourFloats());
                float oldX = fourFloatBuffer.get(0);
                float oldY = fourFloatBuffer.get(1);
                GL13.glMultiTexCoord2f(lightmapTextureID, block * FULL_BRIGHT, sky * FULL_BRIGHT);
                restore.add(() -> GL13.glMultiTexCoord2f(lightmapTextureID, oldX, oldY));
            }
            // Whatever is bound next is meant for this one
            GL13.glActiveTexture(standardTextureID);
        }

        if (state.texture != null) {
            GL13.glActiveTexture(standardTextureID);
            boolean oldTexEnabled = GL11.glGetBoolean(GL11.GL_TEXTURE_2D);

            if (state.texture == NO_TEXTURE) {
                applyBool(GL11.GL_TEXTURE_2D, false);
                restore.add(() -> {
                    GL13.glActiveTexture(standardTextureID);
                    applyBool(GL11.GL_TEXTURE_2D, oldTexEnabled);
                });
            } else {
                applyBool(GL11.GL_TEXTURE_2D, true);

                int oldTex = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, state.texture.getId());
                restore.add(() -> {
                    GL13.glActiveTexture(standardTextureID);
                    applyBool(GL11.GL_TEXTURE_2D, oldTexEnabled);
                    GL11.glBindTexture(GL11.GL_TEXTURE_2D, oldTex);
                });
            }
        }

        if (shaderActive && !ShaderHelper.isOptiFineEnabled()) {
            // Iris has given the texture units to others, for example to the shadows, and binds the maps itself
            if (state.normals != null || state.specular != null) {
                Texture oldNormals = currentNormals;
                Texture oldSpecular = currentSpecular;
                restore.add(() -> selectMaps(oldNormals, oldSpecular));
                selectMaps(state.normals != null ? state.normals : oldNormals, state.specular != null ? state.specular : oldSpecular);
            }
        } else if (shaderActive) {

            if (state.normals != null) {
                // Normals
                GL13.glActiveTexture(normalTextureID);
                boolean oldNormalEnabled = GL11.glGetBoolean(GL11.GL_TEXTURE_2D);

                if (state.normals == NO_TEXTURE) {
                    applyBool(GL11.GL_TEXTURE_2D, false);
                    restore.add(() -> {
                        GL13.glActiveTexture(normalTextureID);
                        applyBool(GL11.GL_TEXTURE_2D, oldNormalEnabled);
                    });
                } else {
                    applyBool(GL11.GL_TEXTURE_2D, true);

                    int oldNorm = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
                    GL11.glBindTexture(GL11.GL_TEXTURE_2D, state.normals.getId());
                    restore.add(() -> {
                        GL13.glActiveTexture(normalTextureID);
                        applyBool(GL11.GL_TEXTURE_2D, oldNormalEnabled);
                        GL11.glBindTexture(GL11.GL_TEXTURE_2D, oldNorm);
                    });
                }
                GL13.glActiveTexture(standardTextureID);
            }
            if (state.specular != null) {
                // Specular
                GL13.glActiveTexture(specularTextureID);
                boolean oldSpecularEnalbed = GL11.glGetBoolean(GL11.GL_TEXTURE_2D);

                if (state.specular == NO_TEXTURE) {
                    applyBool(GL11.GL_TEXTURE_2D, false);
                    restore.add(() -> {
                        GL13.glActiveTexture(specularTextureID);
                        applyBool(GL11.GL_TEXTURE_2D, oldSpecularEnalbed);
                    });
                } else {
                    applyBool(GL11.GL_TEXTURE_2D, true);

                    int oldSpec = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
                    GL11.glBindTexture(GL11.GL_TEXTURE_2D, state.specular.getId());
                    restore.add(() -> {
                        GL13.glActiveTexture(specularTextureID);
                        applyBool(GL11.GL_TEXTURE_2D, oldSpecularEnalbed);
                        GL11.glBindTexture(GL11.GL_TEXTURE_2D, oldSpec);
                    });
                }
                GL13.glActiveTexture(standardTextureID);

            }
        }


        if (state.color != null) {
            boolean oldColorMaterial = GL11.glGetBoolean(GL11.GL_COLOR_MATERIAL);
            applyBool(GL11.GL_COLOR_MATERIAL, true);

            GL11.glGetFloatv(GL11.GL_CURRENT_COLOR, fourFloats());
            float[] oldColor = new float[] {fourFloatBuffer.get(0), fourFloatBuffer.get(1), fourFloatBuffer.get(2), fourFloatBuffer.get(3)};
            GL11.glColor4f(state.color[0], state.color[1], state.color[2], state.color[3]);
            restore.add(() -> {
                GL11.glColor4f(oldColor[0], oldColor[1], oldColor[2], oldColor[3]);
                applyBool(GL11.GL_COLOR_MATERIAL, oldColorMaterial);
            });
        }

        if (state.lighting != null) {
            boolean oldValue = GL11.glGetBoolean(GL11.GL_LIGHTING);
            applyBool(GL11.GL_LIGHTING, state.lighting);
            restore.add(() -> applyBool(GL11.GL_LIGHTING, oldValue));
        }

        if (state.alpha_test != null) {
            boolean oldValue = GL11.glGetBoolean(GL11.GL_ALPHA_TEST);
            applyBool(GL11.GL_ALPHA_TEST, state.alpha_test);
            restore.add(() -> applyBool(GL11.GL_ALPHA_TEST, oldValue));
        }

        if (state.depth_test != null) {
            boolean oldValue = GL11.glGetBoolean(GL11.GL_DEPTH_TEST);
            applyBool(GL11.GL_DEPTH_TEST, state.depth_test);
            restore.add(() -> applyBool(GL11.GL_DEPTH_TEST, oldValue));
        }

        if (state.rescale_normal != null) {
            boolean oldValue = GL11.glGetBoolean(GL12.GL_RESCALE_NORMAL);
            applyBool(GL12.GL_RESCALE_NORMAL, state.rescale_normal);
            restore.add(() -> applyBool(GL12.GL_RESCALE_NORMAL, oldValue));
        }

        if (state.cull_face != null) {
            boolean oldValue = GL11.glGetBoolean(GL11.GL_CULL_FACE);
            applyBool(GL11.GL_CULL_FACE, state.cull_face);
            restore.add(() -> applyBool(GL11.GL_CULL_FACE, oldValue));
        }

        if (state.depth_mask != null) {
            boolean oldDepthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
            GL11.glDepthMask(state.depth_mask);
            restore.add(() -> GL11.glDepthMask(oldDepthMask));
        }

        if (state.smooth_shading != null) {
            int oldShading = GL11.glGetInteger(GL11.GL_SHADE_MODEL);
            GL11.glShadeModel(state.smooth_shading ? GL11.GL_SMOOTH : GL11.GL_FLAT);
            restore.add(() -> GL11.glShadeModel(oldShading));
        }

        if (state.scissor_test != null) {
            boolean oldValue = GL11.glGetBoolean(GL11.GL_SCISSOR_TEST);
            applyBool(GL11.GL_SCISSOR_TEST, state.scissor_test);
            if (state.scissor_test && state.scissor_range != null) {
                int scaleFactor = GUIHelpers.getScaleFactor();
                int screenHeight = GUIHelpers.getScreenHeight() * scaleFactor;

                int x = (int) (state.scissor_range.getMinX() * scaleFactor);
                int y = (int) (state.scissor_range.getMinY() * scaleFactor);
                int width = (int) (state.scissor_range.getWidth() * scaleFactor);
                int height = (int) (state.scissor_range.getHeight() * scaleFactor);

                if (fourIntBuffer == null) {
                    //16 ints in case it overflows...
                    fourIntBuffer = BufferUtils.createIntBuffer(16);
                }
                fourIntBuffer.position(0);
                GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, fourIntBuffer);
                int[] oldScissor = new int[]{fourIntBuffer.get(0), fourIntBuffer.get(1), fourIntBuffer.get(2), fourIntBuffer.get(3)};
                restore.add(() -> GL11.glScissor(oldScissor[0], oldScissor[1], oldScissor[2], oldScissor[3]));

                //We set origin point at Top-Left corner but OpenGL takes Bottom-Left corner, so wraps y
                GL11.glScissor(x, screenHeight - y - height, width, height);
            }
            restore.add(() -> applyBool(GL11.GL_SCISSOR_TEST, oldValue));
        }

        if (state.blend != null) {
            restore.add(state.blend.apply());
        }

        Collections.reverse(restore);
        return () -> restore.forEach(Runnable::run);
    }

    private static void selectMaps(Texture normals, Texture specular) {
        currentNormals = normals;
        currentSpecular = specular;
        IrisSupport.mapsChanged();
    }

    private static FloatBuffer fourFloats() {
        if (fourFloatBuffer == null) {
            fourFloatBuffer = BufferUtils.createFloatBuffer(16);
        }
        return fourFloatBuffer;
    }

    private static FloatBuffer fbm = null;
    private static void multMatrix(Matrix4 matrix) {
        if (fbm == null) {
            // Can't static init since class is loaded server side
            fbm = BufferUtils.createFloatBuffer(16);
        }
        fbm.position(0);
        fbm.put(new float[]{
                (float) matrix.m00, (float) matrix.m01, (float) matrix.m02, (float) matrix.m03,
                (float) matrix.m10, (float) matrix.m11, (float) matrix.m12, (float) matrix.m13,
                (float) matrix.m20, (float) matrix.m21, (float) matrix.m22, (float) matrix.m23,
                (float) matrix.m30, (float) matrix.m31, (float) matrix.m32, (float) matrix.m33
        });
        fbm.flip();
        GL11.glMultMatrixf(fbm);
    }

    public static void applyBool(int opt, boolean currState) {
        if (currState) {
            GL11.glEnable(opt);
        } else {
            GL11.glDisable(opt);
        }
    }

    public static void checkError() {
        int err = GL11.glGetError();
        if (err != 0) {
            ModCore.error("We broke something: %s", err);
        }
    }

    public enum Stage {
        BLOCK,

        ENTITY,

        ITEM_SPRITE_TEX,
        ITEM_IN_WORLD,
        ITEM_IN_GUI,

        GUI,

        OVERLAY,      //Mouseover...
        OVERLAY_TEXT, //Name plates...

        NONE
    }
}
