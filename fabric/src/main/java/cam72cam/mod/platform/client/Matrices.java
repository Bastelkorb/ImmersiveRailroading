package cam72cam.mod.platform.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Access to the matrices of Minecraft, which had its own classes for them before 1.19.3 */
public final class Matrices {
    private Matrices() {
    }

    /** Matrices of JOML are given column by column */
    public static Matrix4f toJoml(util.Matrix4 m) {
        return new Matrix4f(
                (float) m.m00, (float) m.m10, (float) m.m20, (float) m.m30,
                (float) m.m01, (float) m.m11, (float) m.m21, (float) m.m31,
                (float) m.m02, (float) m.m12, (float) m.m22, (float) m.m32,
                (float) m.m03, (float) m.m13, (float) m.m23, (float) m.m33
        );
    }

    //? if >=1.19.3 {
    /** What the drawing methods of Minecraft take */
    public static Matrix4f identity() {
        return new Matrix4f();
    }

    public static Matrix4f copy(Matrix4f matrix) {
        return new Matrix4f(matrix);
    }

    private static void set(Matrix4f target, Matrix4f source) {
        target.set(source);
    }

    private static Vector3f copy(Vector3f vector) {
        return new Vector3f(vector);
    }

    private static Vector3f toMinecraft(Vector3f vector) {
        return vector;
    }
    //?} else {
    /*private static final java.nio.FloatBuffer BUFFER = org.lwjgl.BufferUtils.createFloatBuffer(16);

    //? if >=1.15 {
    /^* What the drawing methods of Minecraft take ^/
    public static com.mojang.math.Matrix4f identity() {
        com.mojang.math.Matrix4f matrix = new com.mojang.math.Matrix4f();
        matrix.setIdentity();
        return matrix;
    }
    //?}

    public static Matrix4f copy(com.mojang.math.Matrix4f matrix) {
        matrix.store(BUFFER);
        return new Matrix4f(BUFFER);
    }

    //? if >=1.17 {
    private static void set(com.mojang.math.Matrix4f target, Matrix4f source) {
        source.get(BUFFER);
        target.load(BUFFER);
    }
    //?}

    private static Vector3f copy(com.mojang.math.Vector3f vector) {
        return new Vector3f(vector.x(), vector.y(), vector.z());
    }

    //? if >=1.17 {
    public static com.mojang.math.Matrix3f toMinecraft(org.joml.Matrix3f matrix) {
        matrix.get(BUFFER);
        com.mojang.math.Matrix3f converted = new com.mojang.math.Matrix3f();
        converted.load(BUFFER);
        return converted;
    }
    //?}

    private static com.mojang.math.Vector3f toMinecraft(Vector3f vector) {
        return new com.mojang.math.Vector3f(vector.x, vector.y, vector.z);
    }
    *///?}

    //? if >=1.17 {
    public static Matrix4f modelView() {
        return copy(RenderSystem.getModelViewMatrix());
    }

    public static void setModelView(Matrix4f matrix) {
        set(RenderSystem.getModelViewMatrix(), matrix);
    }

    public static Matrix4f projection() {
        return copy(RenderSystem.getProjectionMatrix());
    }

    public static void setProjection(Matrix4f matrix) {
        set(RenderSystem.getProjectionMatrix(), matrix);
    }

    /** Turns the light of the world */
    public static void setShaderLights(Matrix4f rotation) {
        RenderSystem.setShaderLights(toMinecraft(rotation.transformPosition(copy(Lighting.DIFFUSE_LIGHT_0))),
                                     toMinecraft(rotation.transformPosition(copy(Lighting.DIFFUSE_LIGHT_1))));
    }
    //?}

    //? if >=1.17 && <1.20 {
    /*/^* Some methods of Minecraft start with its own stack, and forget what has been set otherwise ^/
    public static void keepModelView(Runnable draw) {
        PoseStack stack = RenderSystem.getModelViewStack();
        stack.pushPose();
        set(stack.last().pose(), modelView());
        try {
            draw.run();
        } finally {
            stack.popPose();
        }
    }
    *///?}

    public static Matrix4f pose(PoseStack stack) {
        return /*? if >=1.15 {*/copy(stack.last().pose())/*?} else {*//*stack.pose()*//*?}*/;
    }
}
