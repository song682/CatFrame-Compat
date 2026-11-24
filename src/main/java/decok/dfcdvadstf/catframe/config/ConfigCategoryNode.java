package decok.dfcdvadstf.catframe.config;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One category of a config document, identified by its dotted qualified name.
 * <p>
 * Sub categories are stored as flat qualified names ({@code "ai.pathing"})
 * rather than as a tree: the plain text formats render the dots themselves, and
 * a parent category without entries does not have to exist.
 */
public final class ConfigCategoryNode {

    private final String qualifiedName;
    private final Map<String, ConfigValue> entries = new LinkedHashMap<String, ConfigValue>();

    /**
     * Comment rendered above the category block or table, {@code null} while the
     * category was never given one. It carries no entries and therefore does not
     * affect {@link #isEmpty()}.
     */
    private String comment;
    private String languageKey;

    ConfigCategoryNode(String qualifiedName) {
        this.qualifiedName = qualifiedName;
    }

    public String getQualifiedName() {
        return qualifiedName;
    }

    /**
     * @return 注册时解析的分类语言键；未设置时沿用 Forge 的限定名回退
     */
    public String getLanguageKey() {
        return languageKey == null || languageKey.isEmpty() ? qualifiedName : languageKey;
    }

    /**
     * 只设置运行时元数据，不影响分类是否为空或文档是否需要写盘。
     *
     * @param languageKey 分类语言键，{@code null} 表示使用分类限定名
     */
    public void setLanguageKey(String languageKey) {
        this.languageKey = languageKey;
    }

    /**
     * @return last segment of the qualified name
     */
    public String getSimpleName() {
        int split = qualifiedName.lastIndexOf('.');
        return split < 0 ? qualifiedName : qualifiedName.substring(split + 1);
    }

    /**
     * @return category comment, or {@code null} when none was declared
     */
    public String getComment() {
        return comment;
    }

    /**
     * @param comment category comment, lines separated by {@code \n}, {@code null}
     *        to clear it
     */
    public void setComment(String comment) {
        this.comment = comment;
    }

    public boolean hasComment() {
        return comment != null && !comment.isEmpty();
    }

    /**
     * Returns the entry with the given key, creating it when absent.
     *
     * @param key entry name
     * @return entry bound to this category
     */
    public ConfigValue entry(String key) {
        ConfigValue entry = entries.get(key);
        if (entry == null) {
            entry = new ConfigValue(qualifiedName, key);
            entries.put(key, entry);
        }
        return entry;
    }

    /**
     * @param key entry name
     * @return entry or {@code null} when the key was never declared
     */
    public ConfigValue find(String key) {
        return entries.get(key);
    }

    public Collection<ConfigValue> getEntries() {
        return Collections.unmodifiableCollection(entries.values());
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }
}
