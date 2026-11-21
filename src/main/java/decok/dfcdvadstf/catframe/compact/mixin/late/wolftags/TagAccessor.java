package decok.dfcdvadstf.catframe.compact.mixin.late.wolftags;

import club.someoneice.togocup.tags.Tag;
import club.someoneice.togocup.tags.TagsManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

/**
 * Exposes PineappleTags' private static tag pool {@code TagsManager.tags}.
 * <p>
 * The pool is {@code private static final} with no public enumeration method
 * ({@link TagsManager#getTagsFromObjects(Object)} only answers for a single
 * object), so it can only be read through this accessor. The method body is
 * never executed at runtime: Mixin replaces it with a generated static accessor
 * on the target class during application.</p>
 * <p>
 * {@code remap = false} on both the mixin and the accessor: the target is a mod
 * class, whose member names are not obfuscated and therefore not present in the
 * refmap.</p>
 */
@Mixin(value = TagsManager.class, remap = false)
public interface TagAccessor {

    /**
     * Reads the PineappleTags tag pool (tag name to {@link Tag}).
     *
     * @return the live tag pool map, never {@code null} once applied
     */
    @Accessor(value = "tags", remap = false)
    static Map<String, Tag<?>> getTags() {
        throw new AssertionError("Untransformed @Accessor");
    }
}
