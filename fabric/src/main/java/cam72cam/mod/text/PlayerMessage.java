package cam72cam.mod.text;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A message that can be sent to a player */
public class PlayerMessage {
    private static final Pattern URL = Pattern.compile("https?://\\S+");

    public final Component internal;

    private PlayerMessage(Component component) {
        internal = component;
    }

    /** Untranslated */
    public static PlayerMessage direct(String msg) {
        return new PlayerMessage(Component.literal(msg));
    }

    /** Translated */
    public static PlayerMessage translate(String msg, Object... objects) {
        Object[] stringed = Arrays.stream(objects).map(Object::toString).toArray(Object[]::new);
        return new PlayerMessage(Component.translatable(msg, stringed));
    }

    /** URL Formatted (clickable) */
    public static PlayerMessage url(String url) {
        MutableComponent message = Component.empty();
        Matcher matcher = URL.matcher(url);
        int last = 0;
        while (matcher.find()) {
            String link = matcher.group();
            message.append(url.substring(last, matcher.start()));
            message.append(Component.literal(link).withStyle(style -> style
                    /*? if >=1.17 || <1.16 {*/.withUnderlined(true)/*?} else {*//*.applyFormat(net.minecraft.ChatFormatting.UNDERLINE)*//*?}*/
                    .withColor(ChatFormatting.BLUE)
                    .withClickEvent(/*? if >=1.21.11 {*//*new ClickEvent.OpenUrl(java.net.URI.create(link))*//*?} else {*/new ClickEvent(ClickEvent.Action.OPEN_URL, link)/*?}*/)));
            last = matcher.end();
        }
        return new PlayerMessage(message.append(url.substring(last)));
    }
}
