package cam72cam.immersiverailroading.script;

import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.StringLib;
import org.luaj.vm2.lib.VarArgFunction;

import java.util.IllegalFormatException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * LuaJ's own <code>string.format</code> ignores the width and precision of floating point numbers, "%.2f" is common in scripts though.
 * These are formatted by Java, everything else is still up to LuaJ.
 */
public class JseStringLib extends StringLib {
    private static final Pattern SPECIFIER = Pattern.compile("%(%|[-+ #0]*\\d*(?:\\.\\d*)?([a-zA-Z]))");

    @Override
    public LuaValue call(LuaValue name, LuaValue env) {
        LuaValue result = super.call(name, env);
        // Also used as the metatable of all strings
        LuaTable string = env.get("string").checktable();
        string.set("format", new Format(string.get("format")));
        return result;
    }

    private static final class Format extends VarArgFunction {
        private final LuaValue original;

        private Format(LuaValue original) {
            this.original = original;
        }

        @Override
        public Varargs invoke(Varargs args) {
            String format = args.checkjstring(1);
            StringBuilder converted = new StringBuilder();
            LuaValue[] values = new LuaValue[args.narg()];
            for (int i = 0; i < values.length; i++) {
                values[i] = args.arg(i + 1);
            }

            int argument = 1;
            Matcher matcher = SPECIFIER.matcher(format);
            while (matcher.find()) {
                String type = matcher.group(2);
                if (type == null) {
                    // %%
                    continue;
                }
                argument++;
                if ("eEfgG".contains(type) && argument <= values.length) {
                    values[argument - 1] = valueOf(formatNumber(matcher.group(), type, args.checkdouble(argument)));
                    matcher.appendReplacement(converted, "%s");
                }
            }
            matcher.appendTail(converted);

            values[0] = valueOf(converted.toString());
            return original.invoke(varargsOf(values));
        }

        private static String formatNumber(String specifier, String type, double value) {
            if (Double.isNaN(value) || Double.isInfinite(value)) {
                return Double.isNaN(value) ? "nan" : value > 0 ? "inf" : "-inf";
            }
            if (type.equalsIgnoreCase("g")) {
                // Java neither removes trailing zeros nor supports the # flag
                return valueOf(value).tojstring();
            }
            try {
                return String.format(Locale.ROOT, specifier, value);
            } catch (IllegalFormatException e) {
                throw new org.luaj.vm2.LuaError("invalid option '" + specifier + "' to 'format'");
            }
        }
    }
}
