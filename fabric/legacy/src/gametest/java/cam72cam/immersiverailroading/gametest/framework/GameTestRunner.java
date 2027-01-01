package cam72cam.immersiverailroading.gametest.framework;

import net.legacyfabric.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/** Runs all tests side by side in the world of a server and writes the same report as Fabric API does since 1.17 */
public final class GameTestRunner {
    private static final Logger LOGGER = LogManager.getLogger("GameTestRunner");

    private final List<Test> tests = new ArrayList<>();
    private final CompletableFuture<Integer> result = new CompletableFuture<>();
    private boolean started = false;

    private static final class Test {
        final Method method;
        final GameTestHelper helper;
        Throwable failure;
        boolean done;

        Test(Method method, GameTestHelper helper) {
            this.method = method;
            this.helper = helper;
        }

        String name() {
            return method.getDeclaringClass().getSimpleName().toLowerCase() + "." + method.getName().toLowerCase();
        }

        void run(boolean start) {
            try {
                if (start) {
                    method.invoke(method.getDeclaringClass().getConstructor().newInstance(), helper);
                    done = helper.hasSucceeded();
                } else {
                    done = helper.tick(method.getAnnotation(GameTest.class).timeoutTicks());
                }
            } catch (Throwable e) {
                failure = e instanceof InvocationTargetException && e.getCause() != null ? e.getCause() : e;
                done = true;
                LOGGER.error("GAMETEST {} failed", name(), failure);
            }
        }
    }

    private GameTestRunner() {
    }

    /** @return the number of failed tests, once all of them are finished */
    public static CompletableFuture<Integer> run(MinecraftServer server, ServerWorld level, Class<?>... classes) {
        GameTestRunner runner = new GameTestRunner();
        Set<Class<?>> all = new LinkedHashSet<>(Arrays.asList(classes));
        // As later versions do it
        for (Object test : FabricLoader.getInstance().getEntrypoints("fabric-gametest", Object.class)) {
            all.add(test.getClass());
        }
        for (Class<?> type : all) {
            for (Method method : type.getDeclaredMethods()) {
                if (method.isAnnotationPresent(GameTest.class)) {
                    runner.tests.add(new Test(method, new GameTestHelper(level)));
                }
            }
        }
        // The event of the server comes only once for all the ticks that a slow server catches up with
        ServerTickEvents.END_WORLD_TICK.register(ticked -> {
            if (ticked == level) {
                runner.tick();
            }
        });
        return runner.result;
    }

    private void tick() {
        if (result.isDone()) {
            return;
        }
        for (Test test : tests) {
            if (!test.done) {
                test.run(!started);
            }
        }
        started = true;
        if (tests.stream().allMatch(test -> test.done)) {
            int failures = (int) tests.stream().filter(test -> test.failure != null).count();
            LOGGER.info("GAMETEST {} tests finished, {} failed", tests.size(), failures);
            try {
                report(failures);
            } catch (IOException e) {
                LOGGER.error("GAMETEST report can not be written", e);
            }
            // Without any tests something is wrong with the setup
            result.complete(tests.isEmpty() ? 1 : failures);
        }
    }

    private void report(int failures) throws IOException {
        String file = System.getProperty("fabric-api.gametest.report-file");
        if (file == null) {
            return;
        }
        StringBuilder xml = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<testsuite name=\"gametest\" tests=\"").append(tests.size()).append("\" failures=\"").append(failures).append("\">\n");
        for (Test test : tests) {
            xml.append("  <testcase name=\"").append(test.name()).append("\" classname=\"").append(test.method.getDeclaringClass().getName()).append("\"");
            if (test.failure == null) {
                xml.append("/>\n");
            } else {
                String message = String.valueOf(test.failure.getMessage())
                        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("\n", " ");
                xml.append("><failure message=\"").append(message).append("\"/></testcase>\n");
            }
        }
        Path path = Paths.get(file);
        Files.createDirectories(path.getParent());
        Files.write(path, xml.append("</testsuite>\n").toString().getBytes(StandardCharsets.UTF_8));
    }
}
