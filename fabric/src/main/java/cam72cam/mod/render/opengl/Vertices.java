package cam72cam.mod.render.opengl;

import com.mojang.blaze3d.vertex.*;

/** Hides how the versions of Minecraft fill and draw vertex buffers */
public final class Vertices {
    //? if <1.17 {
    /*/^* Texture units that the fixed pipeline of Minecraft and shader mods use ^/
    static final int LIGHTMAP = org.lwjgl.opengl.GL13./^? if >=1.15 {^/GL_TEXTURE2/^?} else {^//^GL_TEXTURE1^//^?}^/;
    static final int NORMALS = org.lwjgl.opengl.GL13./^? if >=1.15 {^/GL_TEXTURE1/^?} else {^//^GL_TEXTURE2^//^?}^/;

    /^* Minecraft has to know about it, as it leaves out what it thinks is already set ^/
    static void depthTest(boolean enabled) {
        if (enabled) {
            com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
        } else {
            com.mojang.blaze3d.systems.RenderSystem.disableDepthTest();
        }
    }
    *///?}

    private Vertices() {
    }

    public static BufferBuilder begin(Tesselator tesselator, VertexFormat.Mode mode, VertexFormat format) {
        //? if >=1.21 {
        return tesselator.begin(mode, format);
        //?} else {
        /*BufferBuilder builder = tesselator.getBuilder();
        builder.begin(mode, format);
        return builder;
        *///?}
    }

    /** Uses the current shader as it is */
    public static void draw(BufferBuilder builder) {
        //? if >=1.21 {
        MeshData data = builder.build();
        if (data != null) {
            BufferUploader.draw(data);
        }
        //?} else if >=1.19 {
        /*BufferUploader.draw(builder.end());
        *///?} else if >=1.17 {
        /*builder.end();
        BufferUploader._endInternal(builder);
        *///?} else {
        /*builder.end();
        /^? if >=1.15 {^/BufferUploader/^?} else {^//^new BufferUploader()^//^?}^/.end(builder);
        *///?}
    }

    /** Hands the matrices and textures to the current shader first */
    public static void drawWithShader(BufferBuilder builder) {
        //? if >=1.21 {
        MeshData data = builder.build();
        if (data != null) {
            BufferUploader.drawWithShader(data);
        }
        //?} else {
        /*//? if >=1.19 {
        BufferUploader.drawWithShader(builder.end());
        //?} else if >=1.15 {
        /^builder.end();
        BufferUploader.end(builder);
        ^///?} else {
        /^draw(builder);
        ^///?}
        *///?}
    }

    /** @param color RGB, always opaque */
    public static void positionTexColor(/*? if >=1.15 {*/VertexConsumer/*?} else {*//*BufferBuilder*//*?}*/ buffer, double x, double y, double z, float u, float v, int color) {
        positionTexColor(buffer, x, y, z, u, v, (color >> 16 & 255) / 255.0f, (color >> 8 & 255) / 255.0f, (color & 255) / 255.0f, 1);
    }

    public static void positionTexColor(/*? if >=1.15 {*/VertexConsumer/*?} else {*//*BufferBuilder*//*?}*/ buffer, double x, double y, double z, float u, float v, float r, float g, float b, float a) {
        //? if >=1.21 {
        buffer.addVertex((float) x, (float) y, (float) z).setUv(u, v).setColor(r, g, b, a);
        //?} else {
        /*buffer.vertex(x, y, z).uv(u, v).color(r, g, b, a).endVertex();
        *///?}
    }

    public static void positionColor(/*? if >=1.15 {*/VertexConsumer/*?} else {*//*BufferBuilder*//*?}*/ buffer, double x, double y, double z, int r, int g, int b, int a) {
        //? if >=1.21 {
        buffer.addVertex((float) x, (float) y, (float) z).setColor(r, g, b, a);
        //?} else {
        /*buffer.vertex(x, y, z).color(r, g, b, a).endVertex();
        *///?}
    }
}
