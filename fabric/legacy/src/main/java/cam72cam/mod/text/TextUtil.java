package cam72cam.mod.text;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.CommonI18n;

import java.util.Locale;

/** Client side translation utility */
@SuppressWarnings("deprecation")
public class TextUtil {
    public static String translate(String name) {
        return EnglishTexts.orEnglish(name, CommonI18n.translate(name));
    }

    public static String translate(String name, Object... objects) {
        String found = CommonI18n.translate(name);
        String english = EnglishTexts.orEnglish(name, found);
        return english.equals(found) ? CommonI18n.translate(name, objects) : String.format(english, objects);
    }

    public static Locale getClientLocal(){
        String[] parts = MinecraftClient.getInstance().getLanguageManager().getLanguage().getCode().split("_", 2);
        return new Locale(parts[0], parts.length > 1 ? parts[1].toUpperCase(Locale.ROOT) : "");
    }
}
