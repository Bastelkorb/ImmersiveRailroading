package cam72cam.mod.render.opengl;

//? if >=1.17 {
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
//?}

/** The shaders we draw with. Minecraft creates them itself since 1.21.2, and no longer tells the layout of their vertices. */
public final class Shaders {
    //? if >=1.21.4 {
    /*private static final net.minecraft.client.renderer.ShaderProgram UMC_CORE = new net.minecraft.client.renderer.ShaderProgram(
            net.minecraft.resources.ResourceLocation.withDefaultNamespace("core/umc_core"),
            com.mojang.blaze3d.vertex.DefaultVertexFormat.NEW_ENTITY,
            net.minecraft.client.renderer.ShaderDefines.EMPTY
    );
    /^* Position of the light and the tangent (Iris), as looking them up for every draw call would be slow ^/
    private static final java.util.Map<ShaderInstance, int[]> ATTRIBUTES = new java.util.WeakHashMap<>();

    private static ShaderInstance get(net.minecraft.client.renderer.ShaderProgram program) {
        return net.minecraft.client.Minecraft.getInstance().getShaderManager().getProgram(program);
    }

    /^* Modified from rendertype_entity_cutout, see RenderContext ^/
    public static ShaderInstance umcCore() {
        return get(UMC_CORE);
    }

    public static ShaderInstance entityCutout() {
        return get(net.minecraft.client.renderer.CoreShaders.RENDERTYPE_ENTITY_CUTOUT);
    }

    public static ShaderInstance positionTexColor() {
        return get(net.minecraft.client.renderer.CoreShaders.POSITION_TEX_COLOR);
    }

    public static ShaderInstance positionColor() {
        return get(net.minecraft.client.renderer.CoreShaders.POSITION_COLOR);
    }

    public static void use(ShaderInstance shader) {
        RenderSystem.setShader(shader);
    }

    private static int[] attributes(ShaderInstance shader) {
        return ATTRIBUTES.computeIfAbsent(shader, key -> new int[] {find(key, "UV2"), find(key, "at_tangent")});
    }

    private static int find(ShaderInstance shader, String name) {
        int location = org.lwjgl.opengl.GL20.glGetAttribLocation(shader.getProgramId(), name);
        // Iris renames those of the game
        return location != -1 ? location : org.lwjgl.opengl.GL20.glGetAttribLocation(shader.getProgramId(), "iris_" + name);
    }

    /^* @return -1 if this shader has no light ^/
    static int light(ShaderInstance shader) {
        return attributes(shader)[0];
    }

    /^* @return -1 if this shader has none, which is always the case without Iris ^/
    static int tangent(ShaderInstance shader) {
        return attributes(shader)[1];
    }
    *///?} else if >=1.17 {
    /** Modified from rendertype_entity_cutout, see RenderContext */
    public static ShaderInstance umcCore() {
        return RenderContext.UMC_CORE;
    }

    public static ShaderInstance entityCutout() {
        return GameRenderer.getRendertypeEntityCutoutShader();
    }

    public static ShaderInstance positionTexColor() {
        return GameRenderer.getPositionTexColorShader();
    }

    public static ShaderInstance positionColor() {
        return GameRenderer.getPositionColorShader();
    }

    public static void use(ShaderInstance shader) {
        RenderSystem.setShader(() -> shader);
    }
    //?}

    private Shaders() {
    }
}
