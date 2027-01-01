package cam72cam.mod.render.opengl;

import cam72cam.mod.Config;
import cam72cam.mod.ModCore;
import cam72cam.mod.event.ClientEvents;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public abstract class CustomTexture implements Texture {
    private final int width;
    private final int height;
    private final int cacheSeconds;

    private static final ExecutorService pool = Executors.newFixedThreadPool(1, runnable -> {
        Thread thread = new Thread(runnable);
        thread.setName("UMC-TextureLoader");
        thread.setPriority(Thread.MIN_PRIORITY);
        // Must not keep the game from closing
        thread.setDaemon(true);
        return thread;
    });
    private Future<ByteBuffer> loader = null;

    private long lastUsed;
    private GpuTextureView view;

    private static final List<CustomTexture> textures = new ArrayList<>();

    public static void registerClientEvents() {
        // free unused textures
        ClientEvents.TICK.subscribe(() -> {
            try {
                synchronized (textures) {
                    for (CustomTexture texture : textures) {
                        if (texture.view != null && System.currentTimeMillis() - texture.lastUsed > texture.cacheSeconds * 1000L && (texture.loader == null || !texture.loader.isDone())) {
                            texture.dealloc();
                        }
                    }
                }
            } catch (Exception ex) {
                ModCore.catching(ex);
            }
        });
    }

    public CustomTexture(int width, int height, int cacheSeconds) {
        synchronized (textures) {
            textures.add(this);
        }
        this.width = width;
        this.height = height;
        this.cacheSeconds = cacheSeconds;
    }

    protected abstract ByteBuffer getData();

    /** An empty image */
    public static GpuTextureView create(String name, int width, int height, TextureFormat format, int usage) {
        GpuTexture texture = RenderSystem.getDevice().createTexture(name, usage, format, width, height, 1, 1);
        return RenderSystem.getDevice().createTextureView(texture);
    }

    /** Writes pixels with a byte for each of red, green, blue and alpha */
    public static void write(GpuTexture texture, ByteBuffer pixels, int x, int y, int width, int height) {
        ByteBuffer source = pixels;
        if (!pixels.isDirect()) {
            source = MemoryUtil.memAlloc(pixels.remaining());
            source.put(pixels.duplicate()).flip();
        }
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, source, /*? if <26.3 {*/NativeImage.Format.RGBA, /*?}*/0, 0, x, y, width, height);
        if (source != pixels) {
            MemoryUtil.memFree(source);
        }
    }

    private void createTexture(ByteBuffer buffer) {
        view = create("UMC texture", width, height, TextureFormat.RGBA8, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING);
        write(view.texture(), buffer, 0, 0, width, height);
    }

    private void threadedLoader() {
        synchronized (textures) {
            if (loader != null) {
                if (loader.isDone()) {
                    try {
                        createTexture(loader.get());
                    } catch (InterruptedException | ExecutionException e) {
                        ModCore.catching(e);
                    }
                    loader = null;
                }
            } else {
                // Start thread
                loader = pool.submit(this::getData);
            }
        }
    }

    private void directLoader() {
        createTexture(getData());
    }

    public Texture synchronous(boolean sync) {
        lastUsed = System.currentTimeMillis();
        if (view == null) {
            if (sync) {
                directLoader();
            } else {
                return this;
            }
        }
        return () -> view;
    }

    public boolean isLoaded() {
        return view != null;
    }

    @Override
    public GpuTextureView getTexView() {
        lastUsed = System.currentTimeMillis();
        if (view == null) {
            if (Config.ThreadedTextureLoading) {
                threadedLoader();
            } else {
                directLoader();
            }
        }
        return view;
    }

    public void dealloc() {
        synchronized (textures) {
            if (this.view != null) {
                this.view.close();
                this.view.texture().close();
                this.view = null;
                this.loader = null;
            }
        }
    }
}
