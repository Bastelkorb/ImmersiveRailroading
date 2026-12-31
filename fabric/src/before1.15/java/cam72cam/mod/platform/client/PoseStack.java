package cam72cam.mod.platform.client;

import org.joml.Matrix4f;

/** Minecraft keeps its matrices in OpenGL before 1.15. What it hands to renderers on top of that is only a position. */
public final class PoseStack {
    private final Matrix4f pose;

    public PoseStack() {
        this(0, 0, 0);
    }

    public PoseStack(double x, double y, double z) {
        this.pose = new Matrix4f().translation((float) x, (float) y, (float) z);
    }

    public Matrix4f pose() {
        return new Matrix4f(pose);
    }
}
