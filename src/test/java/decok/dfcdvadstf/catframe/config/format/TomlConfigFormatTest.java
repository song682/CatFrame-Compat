package decok.dfcdvadstf.catframe.config.format;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import decok.dfcdvadstf.catframe.config.ConfigDocument;
import decok.dfcdvadstf.catframe.config.ConfigException;
import decok.dfcdvadstf.catframe.config.DocumentConfigScope;

public class TomlConfigFormatTest {

    @Rule
    public final TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void readsFullTomlSyntaxIntoDocument() throws Exception {
        File file = temporaryFolder.newFile("full.toml");
        String toml = "\uFEFF"
                + "title = \"Demo\"\n"
                + "enabled = true\n"
                + "count = 1_000\n"
                + "ratio = 0.5\n"
                + "tags = [\"a\", \"b\"]\n"
                + "numbers = [1, 2, 3]\n"
                + "\"dotted.key\" = \"literal\"\n"
                + "nested.value = 7\n"
                + "[server]\n"
                + "host = \"localhost\"\n"
                + "[server.limits]\n"
                + "max = 10\n";
        Files.write(file.toPath(), toml.getBytes(StandardCharsets.UTF_8));

        DocumentConfigScope scope = read(file);

        assertEquals("Demo", scope.getString("general", "title", "", ""));
        assertTrue(scope.getBoolean("general", "enabled", false, ""));
        assertEquals(1000, scope.getInt("general", "count", 0, ""));
        assertEquals(0.5D, scope.getDouble("general", "ratio", 0.0D, ""), 0.0D);
        assertArrayEquals(new String[] { "a", "b" }, scope.getStringList("general", "tags", new String[0], ""));
        assertArrayEquals(new int[] { 1, 2, 3 }, scope.getIntList("general", "numbers", new int[0], ""));
        assertEquals("literal", scope.getString("general", "dotted.key", "", ""));
        assertEquals(7, scope.getInt("nested", "value", 0, ""));
        assertEquals("localhost", scope.getString("server", "host", "", ""));
        assertEquals(10, scope.getInt("server.limits", "max", 0, ""));
    }

    @Test
    public void readsMultilineStringsAndInlineTables() throws Exception {
        File file = temporaryFolder.newFile("inline.toml");
        String toml = "message = \"\"\"line one\nline two\"\"\"\n"
                + "inline = { host = \"localhost\", port = 8080 }\n";
        Files.write(file.toPath(), toml.getBytes(StandardCharsets.UTF_8));

        DocumentConfigScope scope = read(file);

        assertEquals("line one\nline two", scope.getString("general", "message", "", ""));
        assertEquals("localhost", scope.getString("inline", "host", "", ""));
        assertEquals(8080, scope.getInt("inline", "port", 0, ""));
    }

    @Test
    public void rejectsMalformedToml() throws Exception {
        File file = temporaryFolder.newFile("malformed.toml");
        Files.write(file.toPath(), "broken = [1, 2\n".getBytes(StandardCharsets.UTF_8));

        try {
            read(file);
            fail("Expected malformed TOML to be rejected");
        } catch (ConfigException e) {
            assertTrue(e.getMessage().contains("Malformed TOML"));
            assertTrue(e.getMessage().contains(file.getAbsolutePath()));
        }
    }

    @Test
    public void rejectsArraysOfTables() throws Exception {
        File file = temporaryFolder.newFile("array-of-tables.toml");
        Files.write(file.toPath(), "[[products]]\nname = \"hammer\"\n".getBytes(StandardCharsets.UTF_8));

        try {
            read(file);
            fail("Expected arrays of tables to be rejected");
        } catch (ConfigException e) {
            assertTrue(e.getMessage().contains("Arrays of TOML tables"));
        }
    }

    @Test
    public void roundTripsThroughUnchangedWriter() throws Exception {
        File file = new File(temporaryFolder.getRoot(), "roundtrip.toml");
        TomlConfigFormat format = new TomlConfigFormat();
        ConfigDocument document = new ConfigDocument();
        DocumentConfigScope scope = new DocumentConfigScope(document, format, file);

        scope.getBoolean("general", "enabled", true, "Master switch");
        scope.getInt("general", "count", 3, "Count");
        scope.getStringList("general", "tags", new String[] { "a", "b" }, "Tags");
        scope.getIntList("general", "numbers", new int[] { 1, 2 }, "Numbers");
        scope.getInt("debug", "level", 2, "Debug level");
        scope.save();

        String newline = System.lineSeparator();
        String expected = "[general]" + newline
                + "# Master switch" + newline
                + "enabled = true" + newline
                + "# Count" + newline
                + "count = 3" + newline
                + "# Tags" + newline
                + "tags = [\"a\", \"b\"]" + newline
                + "# Numbers" + newline
                + "numbers = [1, 2]" + newline
                + newline
                + "[debug]" + newline
                + "# Debug level" + newline
                + "level = 2" + newline;
        assertEquals(expected, new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));

        DocumentConfigScope reread = read(file);
        assertTrue(reread.getBoolean("general", "enabled", false, ""));
        assertEquals(3, reread.getInt("general", "count", 0, ""));
        assertArrayEquals(new String[] { "a", "b" }, reread.getStringList("general", "tags", new String[0], ""));
        assertArrayEquals(new int[] { 1, 2 }, reread.getIntList("general", "numbers", new int[0], ""));
        assertEquals(2, reread.getInt("debug", "level", 0, ""));
    }

    private static DocumentConfigScope read(File file) throws Exception {
        TomlConfigFormat format = new TomlConfigFormat();
        ConfigDocument document = new ConfigDocument();
        format.read(file, document);
        return new DocumentConfigScope(document, format, file);
    }
}
