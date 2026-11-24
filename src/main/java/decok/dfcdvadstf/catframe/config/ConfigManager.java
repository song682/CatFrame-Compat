package decok.dfcdvadstf.catframe.config;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.launchwrapper.Launch;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import decok.dfcdvadstf.catframe.config.format.ConfigFormat;
import decok.dfcdvadstf.catframe.config.format.ForgeCfgFormat;
import decok.dfcdvadstf.catframe.config.format.JsonConfigFormat;
import decok.dfcdvadstf.catframe.config.format.PropertiesConfigFormat;
import decok.dfcdvadstf.catframe.config.format.TomlConfigFormat;

/**
 * Entry point of the config system.
 * <p>
 * A config class is a class carrying {@link Configure}; every config entry is a
 * {@code static}, non-{@code final} field carrying {@link ConfigEntry}, which picks
 * the kind through exactly one of {@link ConfigEntry.Boolean},
 * {@link ConfigEntry.Int}, {@link ConfigEntry.Long}, {@link ConfigEntry.Double},
 * {@link ConfigEntry.Text}, {@link ConfigEntry.StringList}, {@link ConfigEntry.IntList},
 * {@link ConfigEntry.LongList}, {@link ConfigEntry.FloatList} or
 * {@link ConfigEntry.DoubleList} and optionally adds
 * {@link ConfigEntry.Comment}, {@link ConfigEntry.Name},
 * {@link ConfigEntry.Category} or {@link ConfigEntry.Ignore}. Registration reflects
 * over those fields, resolves each value from the backing file and assigns it back.
 * <p>
 * Typical usage, from {@code FMLPreInitializationEvent}:
 *
 * <pre>
 * ConfigManager.init(event.getModConfigurationDirectory());
 * ConfigManager.register(CompatConfig.class);
 * </pre>
 *
 * Registration loads the file immediately, applies the values and writes the file
 * back when it is missing, incomplete or unparsable. No discovery is attempted:
 * the jar of this mod ships {@code TweakClass}/{@code FMLCorePlugin} manifest
 * entries, which makes FML skip it during mod discovery, so {@code ASMDataTable}
 * based scanning would work in development but silently miss the classes in
 * production.
 */
public final class ConfigManager {

    private static final Logger LOGGER = LogManager.getLogger("CatFrameCompat|Config");

    private static final Map<String, IConfigScope> SCOPES = new LinkedHashMap<String, IConfigScope>();
    private static final Map<Class<?>, String> KEYS = new LinkedHashMap<Class<?>, String>();

    private static final boolean PRINT_KEYS = Boolean.getBoolean("gtnhlib.printkeys");
    private static final boolean DUMP_KEYS = Boolean.getBoolean("gtnhlib.dumpkeys");

    private static File configDirectory;

    private ConfigManager() {
    }

    /**
     * Sets the directory config files are created in. Must be called before the
     * first {@link #register(Class)}.
     *
     * @param directory directory, usually {@code event.getModConfigurationDirectory()}
     */
    public static void init(File directory) {
        if (directory == null) {
            throw new ConfigException("Config directory must not be null");
        }
        configDirectory = directory;
    }

    /**
     * Loads a config class and binds it to its file.
     * <p>
     * The file is created in the folder named by {@link Configure#path()}, relative to
     * the directory passed to {@link #init(File)}; an empty path puts it directly into
     * that directory.
     *
     * @param configClass class carrying {@link Configure}
     * @throws ConfigException when the class is declared incorrectly or its file cannot be handled
     */
    public static void register(Class<?> configClass) {
        if (configClass == null) {
            throw new ConfigException("Config class must not be null");
        }
        Configure annotation = configClass.getAnnotation(Configure.class);
        if (annotation == null) {
            throw new ConfigException(configClass.getName() + " is missing the @Configure annotation");
        }
        if (configDirectory == null) {
            throw new ConfigException("ConfigManager.init(...) must be called before registering " + configClass.getName());
        }

        String modid = annotation.modid().trim();
        if (modid.isEmpty()) {
            throw new ConfigException("@Configure(modid = ...) must not be empty on " + configClass.getName());
        }
        String name = annotation.name().trim().isEmpty() ? modid : annotation.name().trim();
        String folder = folderOf(annotation.path());
        String key = modid + '|' + annotation.type().name() + '|' + folder + '|' + name;
        File file = fileOf(folder, name, annotation.type());

        if (SCOPES.containsKey(key)) {
            throw new ConfigException("Config file " + file.getAbsolutePath()
                    + " is already registered for mod '" + modid + "'");
        }

        List<Field> fields = configFields(configClass);
        ConfigEntry.LangKeyPattern langPattern = configClass.getAnnotation(ConfigEntry.LangKeyPattern.class);
        String pattern = langPattern == null ? "config.%mod.%cat.%field" : langPattern.pattern();
        if (!pattern.contains("%field")) {
            throw new ConfigException("@ConfigEntry.LangKeyPattern on " + configClass.getName()
                    + " must contain %field, found '" + pattern + "'");
        }

        DocumentConfigScope scope = documentScope(file, annotation.type());
        applyDeclarations(scope, fields);
        applyLanguageKeys(scope.getDocument(), configClass, modid, name, fields, pattern,
                langPattern == null || langPattern.fullyQualified());
        logUndeclared(scope.getDocument(), configClass);
        scope.save();

        SCOPES.put(key, scope);
        KEYS.put(configClass, key);
        reportLanguageKeys(modid, scope.getDocument());

        LOGGER.info("Loaded {} config from {}", configClass.getSimpleName(), file.getAbsolutePath());
    }

    /**
     * @param configClass previously registered config class
     * @return scope bound to that class
     * @throws ConfigException when the class was never registered
     */
    public static IConfigScope getScope(Class<?> configClass) {
        String key = KEYS.get(configClass);
        if (key == null) {
            throw new ConfigException("Config class " + configClass.getName() + " was never registered");
        }
        return SCOPES.get(key);
    }

    /**
     * 提供已有文档中的值、注释及语言键，所有配置格式共用这一元数据入口。
     * 语言键在注册时生成，不依赖配置文件是否需要写盘。
     *
     * @param configClass 已注册的配置类
     * @return 该配置的文档
     * @throws ConfigException 配置类尚未注册时抛出
     */
    public static ConfigDocument getDocument(Class<?> configClass) {
        return ((DocumentConfigScope) getScope(configClass)).getDocument();
    }

    /**
     * @param configClass previously registered config class
     * @return config file of that class
     * @throws ConfigException when the class was never registered
     */
    public static File getFile(Class<?> configClass) {
        String key = KEYS.get(configClass);
        if (key == null) {
            throw new ConfigException("Config class " + configClass.getName() + " was never registered");
        }
        Configure annotation = configClass.getAnnotation(Configure.class);
        String name = annotation.name().trim().isEmpty() ? annotation.modid().trim() : annotation.name().trim();
        return fileOf(folderOf(annotation.path()), name, annotation.type());
    }

    /**
     * Normalizes the folder named by {@link Configure#path()}. The value is written
     * by hand, so both separators and a leading or trailing one are accepted; the
     * empty result means the file sits directly in the config directory.
     *
     * @param path declared folder, relative to the config directory
     * @return folder with {@code '/'} separators and no leading or trailing one
     */
    private static String folderOf(String path) {
        String normalized = path.trim().replace('\\', '/');
        int start = 0;
        int end = normalized.length();
        while (start < end && normalized.charAt(start) == '/') {
            start++;
        }
        while (end > start && normalized.charAt(end - 1) == '/') {
            end--;
        }
        return normalized.substring(start, end);
    }

    /**
     * @param folder normalized folder, empty for the config directory itself
     * @param name file name without extension
     * @param type format deciding the extension
     * @return backing file of a config, parent directories are created on write
     */
    private static File fileOf(String folder, String name, ConfigType type) {
        File directory = folder.isEmpty() ? configDirectory : new File(configDirectory, folder);
        return new File(directory, name + "." + type.getExtension());
    }

    /**
     * Writes pending changes of every registered config.
     */
    public static void saveAll() {
        for (IConfigScope scope : SCOPES.values()) {
            scope.save();
        }
    }

    /**
     * Collects the config entries of a class.
     *
     * @param configClass class carrying {@link Configure}
     * @return fields in declaration order, excluding the ones marked {@link ConfigEntry.Ignore}
     */
    private static List<Field> configFields(Class<?> configClass) {
        List<Field> fields = new ArrayList<Field>();
        for (Field field : configClass.getDeclaredFields()) {
            if (field.isSynthetic()) {
                continue;
            }
            boolean ignored = field.isAnnotationPresent(ConfigEntry.Ignore.class);
            if (!Modifier.isStatic(field.getModifiers())) {
                if (ignored) {
                    continue;
                }
                throw new ConfigException("Config field " + describe(field)
                        + " is not static. Config entries must be static fields");
            }
            if (Modifier.isFinal(field.getModifiers())) {
                if (ignored) {
                    continue;
                }
                throw new ConfigException("Config field " + describe(field)
                        + " is final and cannot be assigned. Add @ConfigEntry.Ignore to exclude it");
            }
            if (ignored) {
                continue;
            }
            fields.add(field);
        }
        return fields;
    }

    private static void applyDeclarations(IConfigScope scope, List<Field> fields) {
        Map<String, Field> declared = new LinkedHashMap<String, Field>();
        for (Field field : fields) {
            String category = categoryOf(field);
            String key = entryName(field);
            Field previous = declared.put(category + '\u0000' + key, field);
            if (previous != null) {
                throw new ConfigException("Config fields " + describe(previous) + " and " + describe(field)
                        + " both map to entry '" + key + "' in category '" + category + "'");
            }
            String comment = commentOf(field);
            field.setAccessible(true);
            try {
                field.set(null, resolve(scope, category, key, comment, field));
            } catch (IllegalAccessException e) {
                throw new ConfigException("Could not assign config field " + describe(field), e);
            }
        }
    }

    /**
     * 将语言键写入已有条目和分类节点；隐式父分类只补充内存元数据，不改变值或写盘状态。
     * 字段上的 LangKey 覆盖条目键，类上的 LangKey 覆盖该类的分类键。
     */
    private static void applyLanguageKeys(ConfigDocument document, Class<?> configClass, String modid, String fileName,
            List<Field> fields, String pattern, boolean fullyQualified) {
        ConfigEntry.LangKey categoryOverride = configClass.getAnnotation(ConfigEntry.LangKey.class);
        String categoryPattern = categoryLanguagePattern(pattern);
        Set<String> categories = new LinkedHashSet<String>();
        for (Field field : fields) {
            String category = categoryOf(field);
            String name = entryName(field);
            ConfigCategoryNode node = document.find(category);
            String categoryName = fullyQualified ? node.getQualifiedName() : node.getSimpleName();
            node.find(name).setLanguageKey(languageKey(field.getAnnotation(ConfigEntry.LangKey.class), pattern,
                    modid, fileName, categoryName, name));

            int split = category.indexOf('.');
            while (split >= 0) {
                categories.add(category.substring(0, split));
                split = category.indexOf('.', split + 1);
            }
            categories.add(category);
        }
        for (String category : categories) {
            ConfigCategoryNode node = document.category(category);
            String categoryName = fullyQualified ? node.getQualifiedName() : node.getSimpleName();
            String key = languageKey(categoryOverride, categoryPattern, modid, fileName, categoryName, "");
            // 仅含 %field 的模式无法生成分类键，保留 Forge 的限定名回退。
            node.setLanguageKey(key.isEmpty() ? node.getQualifiedName() : key);
        }
    }

    /**
     * 显式键保持原样；占位符一次性展开，避免替换值中的百分号被再次解释。
     * %field 使用解析后的配置名称，包括 Name 覆盖后的名称。
     */
    private static String languageKey(ConfigEntry.LangKey override, String pattern, String modid, String fileName,
            String categoryName, String fieldName) {
        if (override != null && !override.value().trim().isEmpty()) {
            return override.value();
        }
        String[] placeholders = { "%mod", "%file", "%cat", "%field" };
        String[] replacements = { modid, fileName, categoryName, fieldName };
        StringBuilder key = new StringBuilder();
        for (int index = 0; index < pattern.length();) {
            boolean replaced = false;
            for (int i = 0; i < placeholders.length; i++) {
                if (pattern.startsWith(placeholders[i], index)) {
                    key.append(replacements[i]);
                    index += placeholders[i].length();
                    replaced = true;
                    break;
                }
            }
            if (!replaced) {
                key.append(pattern.charAt(index++));
            }
        }
        return key.toString();
    }

    /**
     * 分类模式移除全部 %field 和一个相邻点号，优先移除前方点号。
     * 例如 %mod.%field.%cat 变为 %mod.%cat，%field.%cat 变为 %cat。
     */
    private static String categoryLanguagePattern(String pattern) {
        StringBuilder result = new StringBuilder(pattern);
        int index;
        while ((index = result.indexOf("%field")) >= 0) {
            int end = index + "%field".length();
            if (index > 0 && result.charAt(index - 1) == '.') {
                result.delete(index - 1, end);
            } else if (end < result.length() && result.charAt(end) == '.') {
                result.delete(index, end + 1);
            } else {
                result.delete(index, end);
            }
        }
        return result.toString();
    }

    /**
     * 仅成功注册的配置参与输出；同一模组的多个配置文件累计导出且去重。
     * 导出失败只记录错误，不影响配置值加载。
     */
    private static void reportLanguageKeys(String modid, ConfigDocument document) {
        if (PRINT_KEYS) {
            for (ConfigCategoryNode category : document.getCategories()) {
                LOGGER.info("Lang key for category {}: {}", category.getQualifiedName(), category.getLanguageKey());
                for (ConfigValue entry : category.getEntries()) {
                    LOGGER.info("Lang key for field {} in category {}: {}", entry.getKey(),
                            category.getQualifiedName(), entry.getLanguageKey());
                }
            }
        }
        if (!DUMP_KEYS) {
            return;
        }
        Set<String> lines = new LinkedHashSet<String>();
        for (Class<?> configClass : KEYS.keySet()) {
            if (!modid.equals(configClass.getAnnotation(Configure.class).modid().trim())) {
                continue;
            }
            for (ConfigCategoryNode category : getDocument(configClass).getCategories()) {
                lines.add(category.getLanguageKey() + "=");
                for (ConfigValue entry : category.getEntries()) {
                    lines.add(entry.getLanguageKey() + "=");
                }
            }
        }
        File home = Launch.minecraftHome;
        if (home == null) {
            home = configDirectory.getAbsoluteFile().getParentFile();
        }
        File directory = new File(home == null ? new File(".") : home, "generated-lang-keys");
        File file = new File(directory, modid + ".txt");
        try {
            Files.createDirectories(directory.toPath());
            Files.write(file.toPath(), lines, StandardCharsets.UTF_8);
        } catch (IOException | SecurityException e) {
            LOGGER.error("Failed to dump lang keys for " + modid + " to " + file.getAbsolutePath(), e);
        }
    }

    private static Object resolve(IConfigScope scope, String category, String key, String comment, Field field) {
        Class<?> type = field.getType();
        requireSingleKind(field);

        if (type == boolean.class) {
            return scope.getBoolean(category, key, require(field, ConfigEntry.Boolean.class).value(), comment);
        }
        if (type == int.class) {
            ConfigEntry.Int declared = require(field, ConfigEntry.Int.class);
            requireValidRange(field, declared.min(), declared.max());
            requireDefaultInRange(field, declared.value(), declared.min(), declared.max());
            int value = scope.getInt(category, key, declared.value(),
                    withRange(comment, declared.min(), declared.max()));
            int clamped = Math.min(declared.max(), Math.max(declared.min(), value));
            if (clamped != value) {
                reportClamp(scope, category, key, field, value, clamped);
            }
            return clamped;
        }
        if (type == long.class) {
            ConfigEntry.Long declared = require(field, ConfigEntry.Long.class);
            requireValidRange(field, declared.min(), declared.max());
            requireDefaultInRange(field, declared.value(), declared.min(), declared.max());
            long value = scope.getLong(category, key, declared.value(),
                    withRange(comment, declared.min(), declared.max()));
            long clamped = Math.min(declared.max(), Math.max(declared.min(), value));
            if (clamped != value) {
                reportClamp(scope, category, key, field, value, clamped);
            }
            return clamped;
        }
        if (type == double.class) {
            ConfigEntry.Double declared = require(field, ConfigEntry.Double.class);
            requireValidRange(field, declared.min(), declared.max());
            requireDefaultInRange(field, declared.value(), declared.min(), declared.max());
            double value = scope.getDouble(category, key, declared.value(),
                    withRange(comment, declared.min(), declared.max()));
            double clamped = Double.isNaN(value) ? declared.value()
                    : Math.min(declared.max(), Math.max(declared.min(), value));
            if (clamped != value) {
                reportClamp(scope, category, key, field, value, clamped);
            }
            return clamped;
        }
        if (type == String.class) {
            return scope.getString(category, key, require(field, ConfigEntry.Text.class).value(), comment);
        }
        if (type == String[].class) {
            // {@code values} is the candidate set the entry may hold, {@code defaultValues}
            // is what gets written when the file does not provide the entry.
            ConfigEntry.StringList declared = require(field, ConfigEntry.StringList.class);
            requireDefaultsAmongValues(field, declared.defaultValues(), declared.values());
            return scope.getStringList(category, key, declared.defaultValues(), comment);
        }
        if (type == int[].class) {
            ConfigEntry.IntList declared = require(field, ConfigEntry.IntList.class);
            requireDefaultsAmongValues(field, declared.defaultValues(), declared.values());
            return scope.getIntList(category, key, declared.defaultValues(), comment);
        }
        if (type == long[].class) {
            ConfigEntry.LongList declared = require(field, ConfigEntry.LongList.class);
            requireDefaultsAmongValues(field, declared.defaultValues(), declared.values());
            return scope.getLongList(category, key, declared.defaultValues(), comment);
        }
        if (type == float[].class) {
            ConfigEntry.FloatList declared = require(field, ConfigEntry.FloatList.class);
            requireDefaultsAmongValues(field, declared.defaultValues(), declared.values());
            return scope.getFloatList(category, key, declared.defaultValues(), comment);
        }
        if (type == double[].class) {
            ConfigEntry.DoubleList declared = require(field, ConfigEntry.DoubleList.class);
            requireDefaultsAmongValues(field, declared.defaultValues(), declared.values());
            return scope.getDoubleList(category, key, declared.defaultValues(), comment);
        }
        throw new ConfigException("Config field " + describe(field) + " has unsupported type " + type.getName()
                + ". Supported types are boolean, int, long, double, String, String[], int[], long[], float[]"
                + " and double[]");
    }

    /**
     * Rejects a default outside the declared candidate values at registration time.
     * The two arrays are authored by the mod, not by a user editing the file, so a
     * default the entry never lists is a declaration mistake rather than something
     * to salvage.
     *
     * @param field config field
     * @param defaultValues values written when the file provides none
     * @param values candidate values the entry may hold
     */
    private static void requireDefaultsAmongValues(Field field, Object defaultValues, Object values) {
        Object[] defaults = ConfigValue.listElements(defaultValues);
        Object[] candidates = ConfigValue.listElements(values);
        if (defaults == null || candidates == null) {
            return;
        }
        for (Object defaultValue : defaults) {
            boolean declared = false;
            for (Object candidate : candidates) {
                if (ConfigValue.valuesEqual(defaultValue, candidate)) {
                    declared = true;
                    break;
                }
            }
            if (!declared) {
                throw new ConfigException("Config field " + describe(field) + " declares default " + defaultValue
                        + " which is not one of its values " + java.util.Arrays.toString(candidates));
            }
        }
    }

    private static void requireValidRange(Field field, long min, long max) {
        if (min > max) {
            throw new ConfigException("Config field " + describe(field) + " declares min " + min + " above max " + max);
        }
    }

    private static void requireValidRange(Field field, double min, double max) {
        if (min > max) {
            throw new ConfigException("Config field " + describe(field) + " declares min " + min + " above max " + max);
        }
    }

    /**
     * Rejects a default outside the declared range at registration time. Clamping
     * here would hide the mistake: the value is authored by the mod, not by a user
     * editing the file, so there is nothing to salvage.
     */
    private static void requireDefaultInRange(Field field, long value, long min, long max) {
        if (value < min || value > max) {
            throw new ConfigException("Config field " + describe(field) + " declares default " + value
                    + " outside its range [" + min + ", " + max + "]");
        }
    }

    private static void requireDefaultInRange(Field field, double value, double min, double max) {
        // NaN compares false against every bound, so it has to be rejected separately.
        if (Double.isNaN(value) || value < min || value > max) {
            throw new ConfigException("Config field " + describe(field) + " declares default " + value
                    + " outside its range [" + min + ", " + max + "]");
        }
    }

    /**
     * Rewrites an out of range value to the nearest bound and persists it, so the
     * correction is not recomputed on every launch.
     */
    private static void reportClamp(IConfigScope scope, String category, String key, Field field, Object original,
            Object clamped) {
        LOGGER.warn("Config entry '{}' in category '{}' of {} is out of range, clamped from {} to {}", key, category,
                describe(field), original, clamped);
        scope.set(category, key, clamped);
    }

    /**
     * Appends the {@code Range: [min, max]} line that Forge writes for bounded
     * entries, so the bound is visible in files produced by every format.
     */
    private static String withRange(String comment, int min, int max) {
        if (min == Integer.MIN_VALUE && max == Integer.MAX_VALUE) {
            return comment;
        }
        return appendLine(comment, "Range: [" + min + ", " + max + "]");
    }

    private static String withRange(String comment, long min, long max) {
        if (min == java.lang.Long.MIN_VALUE && max == java.lang.Long.MAX_VALUE) {
            return comment;
        }
        return appendLine(comment, "Range: [" + min + ", " + max + "]");
    }

    private static String withRange(String comment, double min, double max) {
        if (min == -java.lang.Double.MAX_VALUE && max == java.lang.Double.MAX_VALUE) {
            return comment;
        }
        return appendLine(comment, "Range: [" + min + ", " + max + "]");
    }

    private static String appendLine(String text, String line) {
        return text == null || text.isEmpty() ? line : text + '\n' + line;
    }

    /**
     * Rejects a field that carries no kind annotation or more than one.
     *
     * @param field config field
     */
    private static void requireSingleKind(Field field) {
        int count = 0;
        count += field.isAnnotationPresent(ConfigEntry.Boolean.class) ? 1 : 0;
        count += field.isAnnotationPresent(ConfigEntry.Int.class) ? 1 : 0;
        count += field.isAnnotationPresent(ConfigEntry.Long.class) ? 1 : 0;
        count += field.isAnnotationPresent(ConfigEntry.Double.class) ? 1 : 0;
        count += field.isAnnotationPresent(ConfigEntry.Text.class) ? 1 : 0;
        count += field.isAnnotationPresent(ConfigEntry.StringList.class) ? 1 : 0;
        count += field.isAnnotationPresent(ConfigEntry.IntList.class) ? 1 : 0;
        count += field.isAnnotationPresent(ConfigEntry.LongList.class) ? 1 : 0;
        count += field.isAnnotationPresent(ConfigEntry.FloatList.class) ? 1 : 0;
        count += field.isAnnotationPresent(ConfigEntry.DoubleList.class) ? 1 : 0;
        if (count == 0) {
            throw new ConfigException("Config field " + describe(field) + " is missing a kind annotation. Add"
                    + " exactly one of @ConfigEntry.Boolean, .Int, .Long, .Double, .Text, .StringList, .IntList,"
                    + " .LongList, .FloatList or .DoubleList");
        }
        if (count > 1) {
            throw new ConfigException("Config field " + describe(field) + " carries " + count
                    + " kind annotations, exactly one is allowed. Found a mix of @ConfigEntry.Boolean, .Int, .Long,"
                    + " .Double, .Text, .StringList, .IntList, .LongList, .FloatList and .DoubleList");
        }
    }

    private static <A extends java.lang.annotation.Annotation> A require(Field field, Class<A> annotation) {
        A value = field.getAnnotation(annotation);
        if (value == null) {
            throw new ConfigException("Config field " + describe(field) + " is a "
                    + field.getType().getSimpleName() + " but is not annotated with @ConfigEntry."
                    + annotation.getSimpleName());
        }
        return value;
    }

    private static String categoryOf(Field field) {
        ConfigEntry.Category category = field.getAnnotation(ConfigEntry.Category.class);
        return ConfigDocument.normalize(category == null ? null : category.value());
    }

    private static String entryName(Field field) {
        ConfigEntry.Name name = field.getAnnotation(ConfigEntry.Name.class);
        if (name == null) {
            return field.getName();
        }
        String value = name.value().trim();
        if (value.isEmpty()) {
            throw new ConfigException("Config field " + describe(field) + " has an empty @ConfigEntry.Name");
        }
        return value;
    }

    private static String commentOf(Field field) {
        ConfigEntry.Comment comment = field.getAnnotation(ConfigEntry.Comment.class);
        if (comment == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (String line : comment.value()) {
            if (out.length() > 0) {
                out.append('\n');
            }
            out.append(line);
        }
        return out.toString();
    }

    private static String describe(Field field) {
        return field.getDeclaringClass().getName() + '.' + field.getName();
    }

    private static DocumentConfigScope documentScope(File file, ConfigType type) {
        ConfigFormat format = createFormat(type);
        ConfigDocument document = new ConfigDocument();
        try {
            format.read(file, document);
        } catch (IOException e) {
            throw new ConfigException("Failed to read config file " + file.getAbsolutePath(), e);
        }
        return new DocumentConfigScope(document, format, file);
    }

    /**
     * Reports entries that are in the file but no longer declared by the class. They
     * are removed on the next write, which is what keeps a renamed
     * {@link ConfigEntry.Name} or a deleted field from leaving a permanent orphan
     * behind. The message is a warning rather than debug output because a hand
     * written entry is lost silently otherwise.
     */
    private static void logUndeclared(ConfigDocument document, Class<?> configClass) {
        for (String raw : document.getUndeclaredKeys()) {
            LOGGER.warn("Removing config entry '{}' in category '{}' from the file: {} does not declare it. "
                            + "Keep it by declaring a field for it, or copy the entry out beforehand",
                    ConfigDocument.rawEntryOf(raw), ConfigDocument.rawCategoryOf(raw), configClass.getSimpleName());
        }
    }

    private static ConfigFormat createFormat(ConfigType type) {
        switch (type) {
            case FORGE_CFG:
                return new ForgeCfgFormat();
            case JSON:
                return new JsonConfigFormat();
            case PROPERTIES:
                return new PropertiesConfigFormat();
            case TOML:
                return new TomlConfigFormat();
            default:
                throw new ConfigException("No parser for config type " + type);
        }
    }
}
