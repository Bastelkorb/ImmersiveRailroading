package cam72cam.immersiverailroading;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

public class LanguageTest {
    private static Map<String, String> read(String language) throws IOException {
        Map<String, String> texts = new TreeMap<>();
        try (InputStream file = LanguageTest.class.getResourceAsStream("/assets/immersiverailroading/lang/" + language + ".lang")) {
            BufferedReader reader = new BufferedReader(new InputStreamReader(file, StandardCharsets.UTF_8));
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                int split = line.indexOf('=');
                if (split > 0 && !line.startsWith("#")) {
                    texts.put(line.substring(0, split).trim(), line.substring(split + 1));
                }
            }
        }
        return texts;
    }

    private static List<String> placeholders(String text) {
        List<String> found = new ArrayList<>();
        Matcher matcher = Pattern.compile("%(\\d+\\$)?[sdf]").matcher(text);
        while (matcher.find()) {
            found.add(matcher.group());
        }
        return found;
    }

    @Test
    void germanIsComplete() throws IOException {
        Map<String, String> english = read("en_us");
        Map<String, String> german = read("de_de");
        TreeSet<String> missing = new TreeSet<>(english.keySet());
        missing.removeAll(german.keySet());
        assertTrue(missing.isEmpty(), missing::toString);
        german.forEach((key, text) -> {
            assertFalse(text.contains("\uFFFD"), key);
            if (english.containsKey(key)) {
                assertEquals(placeholders(english.get(key)), placeholders(text), key);
            }
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"en_us", "de_de", "fr_fr", "ja_jp", "ru_ru", "zh_cn", "zh_tw"})
    void messageWithoutALinkExists(String language) throws IOException {
        String text = read(language).get("chat.immersiverailroading:wireless.remotecontrol.nolink");
        assertTrue(text != null && !text.trim().isEmpty());
    }
}
