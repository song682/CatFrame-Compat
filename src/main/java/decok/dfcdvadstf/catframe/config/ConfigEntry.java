package decok.dfcdvadstf.catframe.config;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Describes one config entry, placed on a {@code static}, non-{@code final} field
 * of a class carrying {@link Configure}.
 * <p>
 * Exactly one of the type annotations must be present, and it both selects the
 * kind of the entry and carries the default value:
 *
 * <pre>
 * &#64;ConfigEntry.Comment("Enable the ItemPhysic compatibility layer")
 * &#64;ConfigEntry.Boolean(false)
 * public static boolean itemPhysicCompat;
 *
 * &#64;ConfigEntry.Comment("Active UI theme id")
 * &#64;ConfigEntry.Category("ui")
 * &#64;ConfigEntry.Text("catframe:vanilla")
 * public static String activeTheme;
 * </pre>
 *
 * The type annotation and the field type have to agree; {@link ConfigManager}
 * rejects a mismatch instead of silently converting.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface ConfigEntry {

    /**
     * Comment written above the entry. One element per line.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface Comment {

        String[] value();
    }

    /**
     * Category of this entry, using dots for sub categories ({@code "ai.pathing"}).
     * Defaults to {@link IConfigScope#GENERAL}.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface Category {

        String value() default IConfigScope.GENERAL;
    }

    /**
     * Parent category the entry's {@link Category} belongs to, written as a dotted
     * name: {@link Category} {@code "deco"} plus this annotation {@code "debug"}
     * places the entry in {@code debug.deco}.
     * <p>
     * This annotation only prefixes the path. It never carries metadata, so a parent
     * whose comment should appear in the file has to be declared by another field
     * through {@link Category} plus {@link CategoryComment}. When no field declares
     * the parent, the formats still create its block but leave it comment free.
     * <p>
     * Must be used together with {@link Category}; carrying it alone is rejected at
     * registration time, because there would be no category for it to belong to.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface HeadCategory {

        String value();
    }

    /**
     * Comment of the category this entry lives in, not of the entry itself. One
     * element per line, like {@link Comment}.
     * <p>
     * The commented category is the fully resolved path: with {@link Category}
     * {@code "deco"} and {@link HeadCategory} {@code "debug"} this comments
     * {@code debug.deco}, not {@code deco}. Entry comments stay on {@link Comment}.
     * <p>
     * Several fields of one category may repeat the same comment; two different
     * comments for the same category are rejected at registration time. Requires
     * {@link Category} on the same field.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface CategoryComment {

        String[] value();
    }

    /**
     * Overrides the entry name, which defaults to the field name.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface Name {

        String value();
    }

    /**
     * Excludes a field from the config file. The field keeps whatever value it has.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface Ignore {}

    /**
     * Declares a {@code boolean} entry.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface Boolean {

        boolean value();
    }

    /**
     * Declares an {@code int} entry.
     * <p>
     * {@link #min()} and {@link #max()} are optional. A value read from the file
     * outside that range is clamped instead of being accepted, so a hand edited
     * number cannot reach code that assumes a sane bound.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface Int {

        int value();

        int min() default Integer.MIN_VALUE;

        int max() default Integer.MAX_VALUE;
    }

    /**
     * Declares a {@code long} entry.
     * <p>
     * {@link #min()} and {@link #max()} behave like the ones on {@link Int}. They
     * are spelled with a fully qualified {@code java.lang.Long} because the
     * annotation name would otherwise shadow it.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface Long {

        long value();

        long min() default java.lang.Long.MIN_VALUE;

        long max() default java.lang.Long.MAX_VALUE;
    }

    /**
     * Declares a {@code double} entry.
     * <p>
     * {@link #min()} and {@link #max()} behave like the ones on {@link Int}, with
     * {@code NaN} treated as out of range and replaced by {@link #value()}.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface Double {

        double value();

        double min() default -java.lang.Double.MAX_VALUE;

        double max() default java.lang.Double.MAX_VALUE;
    }

    /**
     * Declares a {@code String} entry. Named {@code Text} because an annotation
     * called {@code String} would shadow {@link java.lang.String} inside its own
     * body.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface Text {

        String value();
    }

    /**
     * Declares a {@code String[]} entry.
     * <p>
     * {@link #values()} lists the values the entry is documented to hold; it is not
     * enforced on load. {@link #defaultValues()} is what the entry is written with
     * when the file does not provide it. Both may declare a single element.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface List {

        String[] values();
        String[] defaultValues();
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface DoubleList {

        double[] values();
        double[] defaultValues();
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface IntList {

        int[] values();
        int[] defaultValues();
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface FloatList {

        float[] values();
        float[] defaultValues();
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface LongList {

        long[] values();
        long[] defaultValues();
    }
}
