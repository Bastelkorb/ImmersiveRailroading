package cam72cam.immersiverailroading.script;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Scripts come with resource packs, so they may not get to files and programs of the computer */
public class LuaContextTest {
    private final Globals globals = LuaContext.create(new Object()).getGlobals();

    private LuaValue run(String script) {
        return globals.load(script, "test").call();
    }

    @ParameterizedTest
    @ValueSource(strings = {"os", "require('os')", "package.loaded.os"})
    void onlyTheTimeIsLeftOfOs(String os) {
        for (String name : new String[]{"execute", "remove", "rename", "exit", "getenv", "tmpname", "setlocale"}) {
            assertTrue(run("return " + os + "." + name).isnil(), name);
        }
        assertTrue(run("return " + os + ".time()").toint() > 0);
        assertTrue(run("return " + os + ".date()").isstring());
        assertTrue(run("return " + os + ".clock()").isnumber());
        assertEquals(2, run("return " + os + ".difftime(3, 1)").toint());
    }

    @Test
    void filesCanNotBeRead(@TempDir Path folder) throws IOException {
        Files.write(folder.resolve("secret.lua"), "return 'secret'".getBytes());
        String path = folder.toString().replace('\\', '/');
        for (String name : new String[]{"dofile", "loadfile", "io", "package.loadlib", "package.searchpath"}) {
            assertTrue(run("return " + name).isnil(), name);
        }
        run("package.path = '" + path + "/?.lua'");
        assertThrows(LuaError.class, () -> run("return require('secret')"));
        // Everything that can search for modules is asked directly as well
        run("for i = 1, 10 do local search = package.searchers[i] if search then assert(type(search('secret')) ~= 'function') end end");
    }

    @ParameterizedTest
    @ValueSource(strings = {"io", "luajava", "debug", "coroutine", "org.luaj.vm2.lib.jse.LuajavaLib", "org.luaj.vm2.lib.jse.JseIoLib", "org.luaj.vm2.lib.jse.JseOsLib"})
    void classesAreNoModules(String name) {
        assertThrows(LuaError.class, () -> run("return require('" + name + "')"));
        assertTrue(run("return package.loaded['" + name + "']").isnil());
    }

    @Test
    void ownModulesWork() {
        // The way LuaContext.loadModules provides them
        globals.get("package").get("preload").set("parts/own", globals.load("local name = ... return {name = name, value = 42}", "own", globals));
        assertEquals(42, run("return require('parts/own').value").toint());
        assertEquals("parts/own", run("return require('parts/own').name").tojstring());
        assertTrue(run("return require('parts/own') == require('parts/own')").toboolean());
        assertTrue(run("return require('string') == string and require('table') == table and require('math') == math").toboolean());
        assertEquals(2, run("return load('return 1 + 1')()").toint());
    }
}
