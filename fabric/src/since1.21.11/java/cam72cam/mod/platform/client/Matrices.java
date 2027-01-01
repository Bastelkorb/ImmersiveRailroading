package cam72cam.mod.platform.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.joml.Matrix4f;

/** Access to the matrices of Minecraft. The projection is only known to the graphics card. */
public final class Matrices {
    private Matrices() {
    }

    /** What the drawing methods of Minecraft take */
    public static Matrix4f identity() {
        return new Matrix4f();
    }

    public static Matrix4f modelView() {
        return /*? if >=26.3 {*//*RenderSystem.getModelViewMatrixCopy()*//*?} else {*/new Matrix4f(RenderSystem.getModelViewMatrix())/*?}*/;
    }

    public static void setModelView(Matrix4f matrix) {
        RenderSystem.getModelViewStack().set(matrix);
    }

    public static Matrix4f pose(PoseStack stack) {
        return new Matrix4f(stack.last().pose());
    }

    /** Screens are flat */
    public static Matrix4f pose(Matrix3x2fc pose) {
        return new Matrix4f(
                pose.m00(), pose.m01(), 0, 0,
                pose.m10(), pose.m11(), 0, 0,
                0, 0, 1, 0,
                pose.m20(), pose.m21(), 0, 1
        );
    }

    public static Matrix3x2f flat(Matrix4f matrix) {
        return new Matrix3x2f(matrix.m00(), matrix.m01(), matrix.m10(), matrix.m11(), matrix.m30(), matrix.m31());
    }
}
