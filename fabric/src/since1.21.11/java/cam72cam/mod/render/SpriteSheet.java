package cam72cam.mod.render;

import cam72cam.mod.render.opengl.CustomTexture;
import cam72cam.mod.render.opengl.DirectDraw;
import cam72cam.mod.render.opengl.RenderState;
import cam72cam.mod.render.opengl.Texture;
import cam72cam.mod.resource.Identifier;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A custom sprite sheet which can span multiple texture sheets
 */
public class SpriteSheet {
    public final int spriteSize;
    private final Map<Identifier, SpriteInfo> sprites = new HashMap<>();
    private final List<SpriteInfo> unallocated = new ArrayList<>();

    /**
     * sprite width/height in px
     */
    public SpriteSheet(int spriteSize) {
        this.spriteSize = spriteSize;
    }

    /**
     * Create new blank sheet and add slots to unallocated
     */
    private void allocateSheet() {
        int sheetSize = Math.min(1024, RenderSystem.getDevice()./*? if >=26.3 {*//*getDeviceInfo().limits().maxTextureSize()*//*?} else {*/getMaxTextureSize()/*?}*/);
        GpuTextureView sheet = CustomTexture.create("UMC sprites", sheetSize, sheetSize, TextureFormat.RGBA8,
                                                    GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING);
        for (int uPx = 0; uPx < sheetSize; uPx += spriteSize) {
            for (int vPx = 0; vPx < sheetSize; vPx += spriteSize) {
                float u = uPx / (float) sheetSize;
                float uMax = (uPx + spriteSize) / (float) sheetSize;
                float v = vPx / (float) sheetSize;
                float vMax = (vPx + spriteSize) / (float) sheetSize;
                unallocated.add(new SpriteInfo(u, uMax, uPx, v, vMax, vPx, sheet));
            }
        }
    }

    /**
     * Allocate a slot in the sheet and write pixels to it
     *
     * @param pixels with a byte for each of blue, green, red and alpha
     */
    public void setSprite(Identifier id, ByteBuffer pixels) {
        if (!sprites.containsKey(id)) {
            if (unallocated.isEmpty()) {
                allocateSheet();
            }
            sprites.put(id, unallocated.removeFirst());
        }
        SpriteInfo sprite = sprites.get(id);

        ByteBuffer swapped = ByteBuffer.allocateDirect(4 * spriteSize * spriteSize);
        for (int i = 0; i < swapped.capacity(); i += 4) {
            swapped.put(i, pixels.get(i + 2));
            swapped.put(i + 1, pixels.get(i + 1));
            swapped.put(i + 2, pixels.get(i));
            swapped.put(i + 3, pixels.get(i + 3));
        }
        CustomTexture.write(sprite.sheet.texture(), swapped, sprite.uPx, sprite.vPx, spriteSize, spriteSize);
    }

    /**
     * Render the sprite represented by id (skip if unknown)
     */
    public void renderSprite(Identifier id, RenderState state) {
        SpriteInfo sprite = sprites.get(id);
        if (sprite == null) {
            return;
        }
        state.texture(Texture.wrap(sprite.sheet))
                .rotate(180, 1, 0, 0)
                .translate(0, -1, 0);
        DirectDraw buffer = new DirectDraw();
        buffer.vertex(0, 0, 0).color(1, 1, 1, 1).uv(sprite.uMin, sprite.vMin);
        buffer.vertex(0, 1, 0).color(1, 1, 1, 1).uv(sprite.uMin, sprite.vMax);
        buffer.vertex(1, 1, 0).color(1, 1, 1, 1).uv(sprite.uMax, sprite.vMax);
        buffer.vertex(1, 0, 0).color(1, 1, 1, 1).uv(sprite.uMax, sprite.vMin);
        buffer.draw(state);
    }

    /**
     * Remove a sprite from the sheet (does not reduce used GPU memory yet)
     */
    public void freeSprite(Identifier id) {
        unallocated.add(sprites.remove(id));
        // TODO shrink number of sheets?
    }

    private record SpriteInfo(float uMin, float uMax, int uPx, float vMin, float vMax, int vPx, GpuTextureView sheet) {
    }
}
