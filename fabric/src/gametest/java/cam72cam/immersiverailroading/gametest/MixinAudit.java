package cam72cam.immersiverailroading.gametest;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Applies all mixins of the mod right after the start and ends the game again. Otherwise a mixin that does not fit is
 * only noticed once its target is loaded, and only the first one of them.
 */
public class MixinAudit implements PreLaunchEntrypoint {
    private static final Logger LOGGER = LogManager.getLogger("MixinAudit");

    @Override
    public void onPreLaunch() {
        if (!"mixins".equals(System.getProperty("immersiverailroading.scenario"))) {
            return;
        }
        Set<String> targets = new TreeSet<>();
        try {
            for (String config : new String[]{"fabric", "feat", "fix"}) {
                targets(targets, "mixins." + config + ".universalmodcore.json");
            }
        } catch (IOException e) {
            LOGGER.error("MIXIN configs are not readable", e);
        }
        int failures = targets.isEmpty() ? 1 : 0;
        for (String target : targets) {
            try {
                Class.forName(target.replace('/', '.'), false, MixinAudit.class.getClassLoader());
            } catch (ClassNotFoundException e) {
                if (target.startsWith("net.minecraft")) {
                    failures++;
                    LOGGER.error("MIXIN target {} does not exist", target);
                } else {
                    LOGGER.info("MIXIN target {} is not installed", target);
                }
            } catch (Throwable e) {
                failures++;
                Throwable cause = e;
                while (cause.getCause() != null) {
                    cause = cause.getCause();
                }
                LOGGER.error("MIXIN target {} failed: {}", target, cause.getMessage());
            }
        }
        LOGGER.info("MIXIN audit of {} classes finished with {} failures", targets.size(), failures);
        System.exit(failures);
    }

    private static void targets(Set<String> targets, String config) throws IOException {
        ClassLoader loader = MixinAudit.class.getClassLoader();
        JsonObject json;
        try (InputStream in = loader.getResourceAsStream(config)) {
            if (in == null) {
                // 1.12.2 does not need any fixes
                LOGGER.info("MIXIN config {} does not exist", config);
                return;
            }
            json = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class);
        }
        String folder = json.get("package").getAsString().replace('.', '/') + "/";
        for (String list : new String[]{"mixins", "client"}) {
            for (JsonElement name : json.getAsJsonArray(list)) {
                ClassNode node = new ClassNode();
                try (InputStream in = loader.getResourceAsStream(folder + name.getAsString().replace('.', '/') + ".class")) {
                    new ClassReader(in).accept(node, ClassReader.SKIP_CODE);
                }
                for (AnnotationNode annotation : node.invisibleAnnotations) {
                    if (annotation.desc.endsWith("/Mixin;")) {
                        for (int i = 0; i < annotation.values.size(); i += 2) {
                            if (annotation.values.get(i + 1) instanceof List<?> values) {
                                values.forEach(value -> targets.add(value instanceof Type type ? type.getClassName() : (String) value));
                            }
                        }
                    }
                }
            }
        }
    }
}
