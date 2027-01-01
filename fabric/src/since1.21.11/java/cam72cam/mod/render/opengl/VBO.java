package cam72cam.mod.render.opengl;

import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.model.util.VertexBuffer;
import cam72cam.mod.util.With;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class VBO {
    private static final List<VBO> vbos = new ArrayList<>();
    public static void registerClientEvents() {
        // free unused buffers
        ClientEvents.TICK.subscribe(() -> {
            synchronized (vbos) {
                for (VBO vbo : vbos) {
                    if (vbo.vbo != null && System.currentTimeMillis() - vbo.lastUsed > 30 * 1000) {
                        vbo.free();
                    }
                }
            }
        });
        GuiModels.registerClientEvents();
        //? if >=26.3
        /*RenderContext.registerClientEvents();*/
    }

    private final Supplier<VertexBuffer> buffer;
    private final Consumer<RenderState> settings;

    private GpuBuffer vbo = null;
    private int length;
    private long lastUsed;

    private static final ExecutorService pool = new ThreadPoolExecutor(0, Runtime.getRuntime().availableProcessors(),
            5L, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(),
            runnable -> {
                Thread thread = new Thread(runnable);
                thread.setName("UMC-VertexBufferLoader");
                thread.setPriority(Thread.MIN_PRIORITY);
                // Must not keep the game from closing
                thread.setDaemon(true);
                return thread;
            });
    private Future<ByteBuffer> loader = null;

    public VBO(Supplier<VertexBuffer> buffer, Consumer<RenderState> settings) {
        this.buffer = buffer;
        this.settings = settings;

        synchronized (vbos) {
            vbos.add(this);
        }
    }

    /** Brings the vertices into the format which the game uses for its entities. The caller has to free the memory. */
    private static ByteBuffer convert(VertexBuffer source) {
        var format = /*? if >=26.3 {*//*ModelFormats.VERTICES*//*?} else {*/DefaultVertexFormat.NEW_ENTITY/*?}*/;
        int size = format.getVertexSize();
        int count = source.data.length / source.stride;
        ByteBuffer target = MemoryUtil.memCalloc(Math.max(1, Math.multiplyExact(count, size)));
        int position = /*? if >=26.3 {*//*format.getElement("Position").offset()*//*?} else {*/format.getOffset(VertexFormatElement.POSITION)/*?}*/;
        int color = /*? if >=26.3 {*//*format.getElement("Color").offset()*//*?} else {*/format.getOffset(VertexFormatElement.COLOR)/*?}*/;
        int texture = /*? if >=26.3 {*//*format.getElement("UV0").offset()*//*?} else {*/format.getOffset(VertexFormatElement.UV0)/*?}*/;
        int overlay = /*? if >=26.3 {*//*format.getElement("UV1").offset()*//*?} else {*/format.getOffset(VertexFormatElement.UV1)/*?}*/;
        //? if <26.3
        int light = format.getOffset(VertexFormatElement.UV2);
        int normal = /*? if >=26.3 {*//*format.getElement("Normal").offset()*//*?} else {*/format.getOffset(VertexFormatElement.NORMAL)/*?}*/;
        float[] data = source.data;
        for (int i = 0; i < count; i++) {
            int from = i * source.stride;
            int to = i * size;
            for (int j = 0; j < 3; j++) {
                target.putFloat(to + position + j * Float.BYTES, data[from + source.vertexOffset + j]);
            }
            for (int j = 0; j < 4; j++) {
                target.put(to + color + j, (byte) Math.round(Math.clamp(data[from + source.colorOffset + j], 0f, 1f) * 255));
            }
            for (int j = 0; j < 2; j++) {
                target.putFloat(to + texture + j * Float.BYTES, data[from + source.textureOffset + j]);
            }
            target.putInt(to + overlay, OverlayTexture.NO_OVERLAY);
            // The light is not part of the model, see RenderContext
            //? if <26.3
            target.putInt(to + light, RenderContext.FULL_BRIGHT << 16 | RenderContext.FULL_BRIGHT);
            if (source.hasNormals) {
                float x = data[from + source.normalOffset];
                float y = data[from + source.normalOffset + 1];
                float z = data[from + source.normalOffset + 2];
                // They only have 8 bits each
                float scale = 127 / Math.max(1e-6f, (float) Math.sqrt(x * x + y * y + z * z));
                target.put(to + normal, (byte) Math.round(x * scale));
                target.put(to + normal + 1, (byte) Math.round(y * scale));
                target.put(to + normal + 2, (byte) Math.round(z * scale));
            }
        }
        return target;
    }

    private void init() {
        if (loader == null) {
            // Start thread
            loader = pool.submit(() -> {
                VertexBuffer source = buffer.get();
                length = source.data.length / source.stride;
                return convert(source);
            });
        } else if (loader.isDone()) {
            try {
                ByteBuffer data = loader.get();
                vbo = RenderSystem.getDevice().createBuffer(() -> "UMC model", GpuBuffer.USAGE_VERTEX, data);
                MemoryUtil.memFree(data);
            } catch (InterruptedException | ExecutionException e) {
                throw new RuntimeException("Cannot create VBO: ", e);
            }
            loader = null;
        }
    }

    public Binding bind(RenderState state) {
        return bind(state, false);
    }

    public Binding bind(RenderState state, boolean waitForLoad) {
        return new Binding(state, waitForLoad);
    }

    public class Binding implements With {
        private RenderState state;

        public boolean isLoaded() {
            return vbo != null;
        }

        protected Binding(RenderState state, boolean wait) {
            lastUsed = System.currentTimeMillis();
            if (!isLoaded()) {
                init();
            }
            while (wait && !isLoaded()) {
                init();
                try {
                    Thread.sleep(1);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }
            if (isLoaded()) {
                settings.accept(state);
            }
            this.state = state;
        }

        @Override
        public void restore() {
            // Nothing is bound
        }

        protected With push(Consumer<RenderState> mod) {
            RenderState previous = this.state;
            RenderState changed = previous.clone();
            mod.accept(changed);
            this.state = changed;
            return () -> this.state = previous;
        }

        /**
         * Draw the entire VB
         */
        public void draw() {
            draw(0, length);
        }

        /** Draw some of the vertices */
        protected void draw(int first, int count) {
            if (!isLoaded() || count == 0) {
                return;
            }
            if (!GuiModels.collect(state, later -> drawNow(later, first, count))) {
                drawNow(state, first, count);
            }
        }

        private void drawNow(RenderState state, int first, int count) {
            if (isLoaded()) {
                RenderContext.drawModel(state, vbo, first, count);
            }
        }
    }

    /**
     * Clear this VB from standard and GPU memory
     */
    public void free() {
        synchronized (vbos) {
            if (vbo != null) {
                vbo.close();
                vbo = null;
            }
        }
    }
}
