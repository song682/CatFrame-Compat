package decok.dfcdvadstf.catframe.config.format;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.tomlj.Toml;
import org.tomlj.TomlArray;
import org.tomlj.TomlParseError;
import org.tomlj.TomlParseResult;
import org.tomlj.TomlTable;

import decok.dfcdvadstf.catframe.config.ConfigCategoryNode;
import decok.dfcdvadstf.catframe.config.ConfigDocument;
import decok.dfcdvadstf.catframe.config.ConfigValue;
import decok.dfcdvadstf.catframe.config.ConfigException;
import decok.dfcdvadstf.catframe.config.IConfigScope;

/**
 * TOML config format.
 * <p>
 * Categories are TOML tables ({@code [ai.pathing]}), entries are {@code key = value}
 * pairs and comments are {@code #} lines written above the entry. When every entry
 * lives in {@code general} no table header is written at all and the pairs sit at
 * the top of the file.
 * <p>
 * Parsing is delegated to TomlJ. Tables, including tables produced by dotted keys
 * and inline tables, are flattened into category names. Arrays containing tables
 * and date/time values are rejected because the config document model has no
 * corresponding entry kind.
 */
public final class TomlConfigFormat implements ConfigFormat {

    @Override
    public void read(File file, ConfigDocument document) throws IOException {
        document.setFileExisted(file.isFile());
        if (!file.isFile()) {
            return;
        }

        TomlParseResult result = Toml.parse(ConfigFiles.read(file));
        if (result.hasErrors()) {
            StringBuilder message = new StringBuilder("Malformed TOML in ")
                    .append(file.getAbsolutePath()).append(':');
            for (TomlParseError error : result.errors()) {
                message.append(ConfigFiles.newline()).append("  ").append(error);
            }
            throw new ConfigException(message.toString());
        }

        for (Map.Entry<List<String>, Object> entry : result.entryPathSet()) {
            List<String> path = entry.getKey();
            if (path.isEmpty()) {
                continue;
            }
            String key = path.get(path.size() - 1);
            String category = path.size() == 1
                    ? IConfigScope.GENERAL
                    : String.join(".", path.subList(0, path.size() - 1));
            document.putRawValue(category, key, convertValue(entry.getValue(), file));
        }
    }

    @Override
    public void write(File file, ConfigDocument document) throws IOException {
        boolean omitGeneral = document.hasOnlyGeneral();
        StringBuilder out = new StringBuilder();

        for (ConfigCategoryNode category : document.getCategories()) {
            if (category.isEmpty()) {
                continue;
            }
            if (!omitGeneral) {
                if (out.length() > 0) {
                    out.append(ConfigFiles.newline());
                }
                out.append('[').append(category.getQualifiedName()).append(']').append(ConfigFiles.newline());
            }
            for (ConfigValue entry : category.getEntries()) {
                appendComment(out, entry.getComment());
                out.append(formatKey(entry.getKey()))
                        .append(" = ")
                        .append(formatValue(entry.getValue()))
                        .append(ConfigFiles.newline());
            }
        }

        ConfigFiles.write(file, out.toString());
    }

    private static Object convertValue(Object value, File file) {
        if (value instanceof TomlArray) {
            List<Object> values = new ArrayList<Object>();
            for (Object element : ((TomlArray) value).toList()) {
                if (element instanceof TomlTable) {
                    throw new ConfigException(
                            "Arrays of TOML tables are not supported in config file " + file.getAbsolutePath());
                }
                values.add(convertValue(element, file));
            }
            return values;
        }
        if (value instanceof TomlTable) {
            throw new ConfigException(
                    "TOML tables must be represented as categories in config file " + file.getAbsolutePath());
        }
        if (value instanceof String || value instanceof Boolean || value instanceof Number) {
            return value;
        }
        throw new ConfigException("Unsupported TOML value type " + value.getClass().getName()
                + " in config file " + file.getAbsolutePath());
    }

    private static void appendComment(StringBuilder out, String comment) {
        if (comment == null || comment.isEmpty()) {
            return;
        }
        for (String line : comment.split("\r?\n")) {
            out.append("# ").append(line).append(ConfigFiles.newline());
        }
    }

    private static String formatKey(String key) {
        boolean bare = !key.isEmpty();
        for (int i = 0; i < key.length() && bare; i++) {
            char c = key.charAt(i);
            bare = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_'
                    || c == '-';
        }
        return bare ? key : '"' + escapeBasic(key) + '"';
    }

    private static String formatValue(Object value) {
        if (value == null) {
            return "\"\"";
        }
        if (value instanceof Boolean) {
            return value.toString();
        }
        if (value instanceof Number) {
            return formatNumber((Number) value);
        }
        Object[] elements = ConfigValue.listElements(value);
        if (elements != null) {
            StringBuilder out = new StringBuilder("[");
            for (int i = 0; i < elements.length; i++) {
                if (i > 0) {
                    out.append(", ");
                }
                out.append(formatElement(elements[i]));
            }
            return out.append(']').toString();
        }
        return '"' + escapeBasic(String.valueOf(value)) + '"';
    }

    /**
     * Keeps the declared element kind visible: numeric lists stay numeric arrays and
     * string lists stay quoted, so a hand edited file reads the way it looks.
     */
    private static String formatElement(Object element) {
        if (element instanceof Number) {
            return formatNumber((Number) element);
        }
        if (element instanceof Boolean) {
            return element.toString();
        }
        return '"' + escapeBasic(element == null ? "" : String.valueOf(element)) + '"';
    }

    private static String formatNumber(Number number) {
        if (number instanceof Double || number instanceof Float) {
            double value = number.doubleValue();
            if (Double.isNaN(value)) {
                return "nan";
            }
            if (Double.isInfinite(value)) {
                return value > 0 ? "inf" : "-inf";
            }
            return Double.toString(value);
        }
        return number.toString();
    }

    private static String escapeBasic(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '\\':
                    out.append("\\\\");
                    break;
                case '"':
                    out.append("\\\"");
                    break;
                case '\n':
                    out.append("\\n");
                    break;
                case '\r':
                    out.append("\\r");
                    break;
                case '\t':
                    out.append("\\t");
                    break;
                default:
                    out.append(c);
                    break;
            }
        }
        return out.toString();
    }
}
