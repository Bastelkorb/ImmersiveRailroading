package cam72cam.mod.text;

import cam72cam.mod.ModCore;
import cam72cam.mod.platform.Platform;
import cam72cam.mod.resource.Identifier;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** A dedicated server only knows the texts of vanilla. Forge gives it those of the mods in English, Fabric does not. */
class EnglishTexts {
    private static Map<String, String> texts;

    private EnglishTexts() {
    }

    /** @param found What the game knows, which is the key itself if there is no text */
    static String orEnglish(String key, String found) {
        return Platform.isClient() || !found.equals(key) ? found : texts().getOrDefault(key, key);
    }

    private static synchronized Map<String, String> texts() {
        if (texts == null) {
            Map<String, String> loaded = new HashMap<>();
            for (String mod : ModCore.modIDs()) {
                Identifier file = new Identifier(mod, "lang/en_us.lang");
                try {
                    if (file.canLoad()) {
                        for (InputStream stream : file.getResourceStreamAll()) {
                            read(stream, loaded);
                        }
                    }
                } catch (IOException e) {
                    ModCore.catching(e);
                }
            }
            texts = loaded;
        }
        return texts;
    }

    private static void read(InputStream stream, Map<String, String> into) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.trim().split("=", 2);
                if (parts.length == 2 && !parts[0].startsWith("#")) {
                    into.put(parts[0].trim(), parts[1].trim());
                }
            }
        }
    }
}
