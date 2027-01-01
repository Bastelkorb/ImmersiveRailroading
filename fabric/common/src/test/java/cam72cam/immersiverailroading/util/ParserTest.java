package cam72cam.immersiverailroading.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ParserTest {
    private static DataBlock caml(String text) throws IOException {
        return CAML.parse(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void stockDefinitionsAreRead() throws IOException {
        DataBlock block = caml("""
                name = "Class 38: fast" # a comment

                properties =
                    weight_kg = 62500
                    horsepower = 1540.5
                    lights:
                        x = 1
                    lights:
                        x = 2
                tags: a
                tags: b
                """);
        assertEquals("Class 38: fast", block.getValue("name").asString());
        DataBlock properties = block.getBlock("properties");
        assertEquals(62500, properties.getValue("weight_kg").asInteger());
        assertEquals(1540.5, properties.getValue("horsepower").asDouble(), 1e-9);
        assertEquals(2, properties.getBlocks("lights").size());
        assertEquals(2, properties.getBlocks("lights").get(1).getValue("x").asInteger());
        assertEquals("b", block.getValues("tags").get(1).asString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"a = 1\na = 2\n", "a = 1\n    b = 2\n", "no value\n"})
    void brokenStockDefinitionsAreRefused(String text) {
        assertThrows(CAML.ParseException.class, () -> caml(text));
    }

    @ParameterizedTest
    @ValueSource(strings = {"type:steam", "type:steam || type:diesel && tag:fast", "(type:steam||type:diesel)&&(nametag:Anna)"})
    void filtersOfAugmentsAreRead(String filter) {
        assertNotNull(StockFilterCompiler.compile(filter, true));
    }

    @ParameterizedTest
    @ValueSource(strings = {"steam", "color:red", "type:", "(type:steam", "type:steam)", "type:steam &&", "type:steam (type:diesel)"})
    void brokenFiltersOfAugmentsAreRefused(String filter) {
        assertThrows(IllegalArgumentException.class, () -> StockFilterCompiler.compile(filter, true));
    }

    @Test
    void emptyFilterUsesTheDefault() {
        assertTrue(StockFilterCompiler.compile(" ", true).test(null));
        assertFalse(StockFilterCompiler.compile(null, false).test(null));
    }
}
