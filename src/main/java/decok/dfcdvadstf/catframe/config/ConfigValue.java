package decok.dfcdvadstf.catframe.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A single config value: its declared kind, comment, default and the raw value
 * read from the file.
 * <p>
 * The raw value is kept apart from the resolved value so the document can tell
 * "key missing from the file" (fall back to the default) from "key present but
 * unparsable" (fall back to the default and rewrite the file).
 */
public final class ConfigValue {

    private final String key;
    private final String category;

    private ConfigEntryType type;
    private String comment;
    private String languageKey;
    private Object defaultValue;
    private Object value;

    private Object rawValue;
    private boolean presentInFile;

    ConfigValue(String category, String key) {
        this.category = category;
        this.key = key;
    }

    public String getKey() {
        return key;
    }

    public String getCategory() {
        return category;
    }

    public ConfigEntryType getType() {
        return type;
    }

    public String getComment() {
        return comment;
    }

    /**
     * @return 注册时解析的语言键；未设置时沿用 Forge 的条目名称回退
     */
    public String getLanguageKey() {
        return languageKey == null || languageKey.isEmpty() ? key : languageKey;
    }

    /**
     * 只设置运行时元数据，不改变配置值或写盘状态。
     * Forge 配置界面使用此键追加 {@code .tooltip}；翻译缺失时使用 {@link #getComment()}。
     *
     * @param languageKey 条目语言键，{@code null} 表示使用条目名称
     */
    public void setLanguageKey(String languageKey) {
        this.languageKey = languageKey;
    }

    public Object getDefaultValue() {
        return defaultValue;
    }

    public Object getValue() {
        return value;
    }

    /**
     * Records a raw value parsed from the file.
     *
     * @param rawValue parsed value, {@code null} when the key is absent
     */
    public void setRawValue(Object rawValue) {
        this.rawValue = rawValue;
        this.presentInFile = rawValue != null;
    }

    public boolean isPresentInFile() {
        return presentInFile;
    }

    /**
     * Applies the declaration coming from the config class and resolves the value
     * to expose.
     *
     * @param type declared kind
     * @param defaultValue value used when the file has no usable value
     * @param comment entry comment
     * @return {@code true} when the on-disk representation has to be rewritten
     */
    public boolean define(ConfigEntryType type, Object defaultValue, String comment) {
        boolean changed = false;

        if (this.type != type) {
            this.type = type;
            changed = true;
        }
        if (!valuesEqual(this.comment, comment)) {
            this.comment = comment;
            changed = true;
        }

        this.defaultValue = defaultValue;

        Object resolved = coerce(rawValue, type);
        if (resolved == null) {
            resolved = defaultValue;
            // Present but unparsable: the file needs to be repaired.
            if (presentInFile) {
                changed = true;
            }
        }

        if (!valuesEqual(this.value, resolved)) {
            this.value = resolved;
            // A value that came from the file and is unchanged must not mark the
            // document dirty, otherwise every launch rewrites the file.
            if (!presentInFile) {
                changed = true;
            }
        }

        return changed;
    }

    /**
     * Replaces the current value, keeping the declared kind.
     *
     * @param newValue new value
     * @return {@code true} when the value actually changed
     */
    public boolean updateValue(Object newValue) {
        Object coerced = coerce(newValue, type);
        if (coerced == null) {
            throw new ConfigException(
                    "Value for entry '" + key + "' in category '" + category + "' is not a " + type);
        }
        if (valuesEqual(this.value, coerced)) {
            return false;
        }
        this.value = coerced;
        this.presentInFile = true;
        return true;
    }

    /**
     * Converts a raw value into the requested kind.
     *
     * @param raw raw value
     * @param type target kind
     * @return converted value, or {@code null} when the raw value is missing or
     *         cannot be converted
     */
    public static Object coerce(Object raw, ConfigEntryType type) {
        if (raw == null || type == null) {
            return null;
        }
        try {
            switch (type) {
                case BOOLEAN:
                    if (raw instanceof Boolean) {
                        return raw;
                    }
                    if (raw instanceof String) {
                        String text = ((String) raw).trim();
                        if ("true".equalsIgnoreCase(text)) {
                            return Boolean.TRUE;
                        }
                        if ("false".equalsIgnoreCase(text)) {
                            return Boolean.FALSE;
                        }
                    }
                    return null;
                case INTEGER:
                    if (raw instanceof Number) {
                        return ((Number) raw).intValue();
                    }
                    if (raw instanceof String) {
                        return Integer.parseInt(((String) raw).trim());
                    }
                    return null;
                case LONG:
                    if (raw instanceof Number) {
                        return ((Number) raw).longValue();
                    }
                    if (raw instanceof String) {
                        return Long.parseLong(((String) raw).trim());
                    }
                    return null;
                case DOUBLE:
                    if (raw instanceof Number) {
                        return ((Number) raw).doubleValue();
                    }
                    if (raw instanceof String) {
                        return Double.parseDouble(((String) raw).trim());
                    }
                    return null;
                case STRING:
                    if (raw instanceof Object[]) {
                        return null;
                    }
                    return String.valueOf(raw);
                case STRING_LIST:
                    if (raw instanceof String[]) {
                        return raw;
                    }
                    if (raw instanceof String) {
                        return new String[] { (String) raw };
                    }
                    if (raw instanceof Iterable) {
                        List<String> collected = new ArrayList<String>();
                        for (Object element : (Iterable<?>) raw) {
                            collected.add(element == null ? "" : String.valueOf(element));
                        }
                        return collected.toArray(new String[0]);
                    }
                    return null;
                case INT_LIST:
                    return parseIntList(raw);
                case LONG_LIST:
                    return parseLongList(raw);
                case FLOAT_LIST:
                    return parseFloatList(raw);
                case DOUBLE_LIST:
                    return parseDoubleList(raw);
                default:
                    return null;
            }
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Collects the elements of a list shaped raw value. A scalar is accepted as a
     * single element list, which is how a hand written file may spell a one element
     * array.
     *
     * @param raw raw value
     * @return elements in read order, {@code null} when the raw value is not list shaped
     */
    private static Object[] elementsOf(Object raw) {
        if (raw instanceof Object[]) {
            return (Object[]) raw;
        }
        if (raw instanceof int[]) {
            int[] values = (int[]) raw;
            Object[] boxed = new Object[values.length];
            for (int i = 0; i < values.length; i++) {
                boxed[i] = values[i];
            }
            return boxed;
        }
        if (raw instanceof long[]) {
            long[] values = (long[]) raw;
            Object[] boxed = new Object[values.length];
            for (int i = 0; i < values.length; i++) {
                boxed[i] = values[i];
            }
            return boxed;
        }
        if (raw instanceof float[]) {
            float[] values = (float[]) raw;
            Object[] boxed = new Object[values.length];
            for (int i = 0; i < values.length; i++) {
                boxed[i] = values[i];
            }
            return boxed;
        }
        if (raw instanceof double[]) {
            double[] values = (double[]) raw;
            Object[] boxed = new Object[values.length];
            for (int i = 0; i < values.length; i++) {
                boxed[i] = values[i];
            }
            return boxed;
        }
        if (raw instanceof Iterable) {
            List<Object> collected = new ArrayList<Object>();
            for (Object element : (Iterable<?>) raw) {
                collected.add(element);
            }
            return collected.toArray();
        }
        if (raw instanceof Boolean || raw instanceof Number || raw instanceof String) {
            return new Object[] { raw };
        }
        return null;
    }

    private static int[] parseIntList(Object raw) {
        Object[] elements = elementsOf(raw);
        if (elements == null) {
            return null;
        }
        int[] parsed = new int[elements.length];
        for (int i = 0; i < elements.length; i++) {
            parsed[i] = Integer.parseInt(elementText(elements[i]));
        }
        return parsed;
    }

    private static long[] parseLongList(Object raw) {
        Object[] elements = elementsOf(raw);
        if (elements == null) {
            return null;
        }
        long[] parsed = new long[elements.length];
        for (int i = 0; i < elements.length; i++) {
            parsed[i] = Long.parseLong(elementText(elements[i]));
        }
        return parsed;
    }

    private static float[] parseFloatList(Object raw) {
        Object[] elements = elementsOf(raw);
        if (elements == null) {
            return null;
        }
        float[] parsed = new float[elements.length];
        for (int i = 0; i < elements.length; i++) {
            parsed[i] = Float.parseFloat(elementText(elements[i]));
        }
        return parsed;
    }

    private static double[] parseDoubleList(Object raw) {
        Object[] elements = elementsOf(raw);
        if (elements == null) {
            return null;
        }
        double[] parsed = new double[elements.length];
        for (int i = 0; i < elements.length; i++) {
            parsed[i] = Double.parseDouble(elementText(elements[i]));
        }
        return parsed;
    }

    private static String elementText(Object element) {
        return element == null ? "" : String.valueOf(element).trim();
    }

    /**
     * Converts a list value into the element texts the text based formats store.
     *
     * @param value list value of any declared kind
     * @return element texts, {@code null} when the value is not a list
     */
    public static String[] listToStrings(Object value) {
        Object[] elements = elementsOf(value);
        if (elements == null) {
            return null;
        }
        String[] texts = new String[elements.length];
        for (int i = 0; i < elements.length; i++) {
            texts[i] = elements[i] == null ? "" : String.valueOf(elements[i]);
        }
        return texts;
    }

    /**
     * @param value list value of any declared kind
     * @return elements in read order, {@code null} when the value is not a list
     */
    public static Object[] listElements(Object value) {
        return elementsOf(value);
    }

    /**
     * Compares two config values, treating array values element-wise.
     *
     * @param left first value
     * @param right second value
     * @return {@code true} when both describe the same value
     */
    public static boolean valuesEqual(Object left, Object right) {
        if (left == right) {
            return true;
        }
        if (left == null || right == null) {
            return false;
        }
        if (left instanceof String[] && right instanceof String[]) {
            return Arrays.equals((String[]) left, (String[]) right);
        }
        if (left instanceof String[] || right instanceof String[]) {
            return false;
        }
        if (left instanceof int[] && right instanceof int[]) {
            return Arrays.equals((int[]) left, (int[]) right);
        }
        if (left instanceof long[] && right instanceof long[]) {
            return Arrays.equals((long[]) left, (long[]) right);
        }
        if (left instanceof float[] && right instanceof float[]) {
            return Arrays.equals((float[]) left, (float[]) right);
        }
        if (left instanceof double[] && right instanceof double[]) {
            return Arrays.equals((double[]) left, (double[]) right);
        }
        if (left.getClass().isArray() || right.getClass().isArray()) {
            return false;
        }
        return left.equals(right);
    }
}
