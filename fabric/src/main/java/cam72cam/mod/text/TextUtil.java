package cam72cam.mod.text;


import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;

import java.util.Locale;

/** Client side translation utility */
public class TextUtil {
    //TODO this breaks server side ...
    public static String translate(String name) {
        return translate(name, new Object[0]);
    }

    public static String translate(String name, Object[] objects) {
        return String.format(EnglishTexts.orEnglish(name, Language.getInstance().getOrDefault(name)), objects);
    }

    public static Locale getClientLocal(){
        // Language codes look like en_us
        String[] code = Minecraft.getInstance().getLanguageManager().getSelected()/*? if <1.19.4 {*//*.getCode()*//*?}*/.split("_", 2);
        return code.length == 1 ? Locale.of(code[0]) : Locale.of(code[0], code[1].toUpperCase(Locale.ROOT));
    }
}
