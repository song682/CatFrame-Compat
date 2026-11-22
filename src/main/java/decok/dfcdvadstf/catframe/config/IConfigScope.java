package decok.dfcdvadstf.catframe.config;

/**
 * Backend accessor used by {@link ConfigManager} to reach one backing file.
 * <p>
 * The single implementation is {@link DocumentConfigScope}, which works on
 * {@link ConfigDocument} and delegates parsing to the {@link ConfigType} format, so
 * every format shares the same semantics. Every getter takes its category
 * explicitly, because the category is declared once on {@link ConfigEntry.Category}
 * and shared by all fields of that class; the {@code general} level is omitted by
 * the formats when it is the only one in use.
 * <p>
 * Category comments are declared by {@link ConfigEntry.CategoryComment} on a field
 * that also carries {@link ConfigEntry.Category};
 * {@link ConfigEntry.HeadCategory} only prefixes the path and never contributes a
 * comment.
 */
public interface IConfigScope {

    /**
     * Category used when a config class does not override
     * {@link ConfigEntry.Category}.
     */
    String GENERAL = "general";

    /**
     * @param category owning category, dots create sub categories
     * @param key entry name
     * @param defaultValue value used when the file does not provide one
     * @param comment entry comment, written back to the file
     * @return resolved value
     */
    boolean getBoolean(String category, String key, boolean defaultValue, String comment);

    int getInt(String category, String key, int defaultValue, String comment);

    long getLong(String category, String key, long defaultValue, String comment);

    double getDouble(String category, String key, double defaultValue, String comment);

    String getString(String category, String key, String defaultValue, String comment);

    String[] getStringList(String category, String key, String[] defaultValue, String comment);

    int[] getIntList(String category, String key, int[] defaultValue, String comment);

    long[] getLongList(String category, String key, long[] defaultValue, String comment);

    float[] getFloatList(String category, String key, float[] defaultValue, String comment);

    double[] getDoubleList(String category, String key, double[] defaultValue, String comment);

    /**
     * Declares the comment of a category, written above its block or table. The
     * category is created when it does not exist yet, so a comment can be attached
     * before any entry of that category is resolved.
     * <p>
     * Called once per category at registration time from
     * {@link ConfigEntry.CategoryComment}. A category without such a declaration
     * keeps whatever comment the backing file already carries.
     *
     * @param category owning category, dots create sub categories
     * @param comment category comment, lines separated by {@code \n}
     */
    void setCategoryComment(String category, String comment);

    /**
     * Updates an entry and marks the file as changed. Does not write the file, call
     * {@link #save()} for that.
     *
     * @param category owning category
     * @param key entry name
     * @param value new value, must match the declared entry kind
     */
    void set(String category, String key, Object value);

    /**
     * Writes pending changes back to disk.
     */
    void save();
}
