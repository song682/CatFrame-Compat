package decok.dfcdvadstf.catframe.compact.mcpatcher.ctm;

import com.prupe.mcpatcher.ctm.CTMUtils;
import decok.dfcdvadstf.catframe.model.render.IModelRenderExtension;
import decok.dfcdvadstf.catframe.model.render.api.RenderContext;
import decok.dfcdvadstf.catframe.model.render.api.RenderPhase;
import net.minecraft.block.Block;
import net.minecraft.block.BlockPane;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

/**
 * Render extension bridging the MCPF-heritage CTM entry point into the
 * CatFrame pipeline: for every world quad it asks the installed CTM mod
 * ({@link #getBlockIcon}) for a replacement icon and writes
 * it into {@link RenderContext#iconOverride}.
 * <p>
 * The CTM query base is the <b>chain-inherited</b> sprite — {@code ctx.iconOverride}
 * when an earlier extension already wrote one, the baked {@code ctx.quad.icon}
 * otherwise. This makes earlier {@code iconOverride} writers compose with CTM instead
 * of being clobbered by it: the builtin leaves smooth-graphics switch runs at priority
 * {@code -992}, ahead of this bridge's {@code -100}, so a leaf block that also carries
 * CTM configuration is queried with the {@code *_opaque} sprite and the result refines
 * that switch rather than silently reverting it. (Mirrors the baseline rule already used
 * by {@code NaturalExtension}, which likewise reads the inherited sprite for its table
 * lookup and atlas-space math.) The {@link BlockPane} branch is the deliberate exception:
 * it always re-derives its base from the block, see below.
 * <p>
 * Stateless: safe for parallel chunk compilation. The CTM mod's own state
 * (override tables, iterators) lives on its side; CatFrame only supplies the
 * call site that the VMM pipeline would otherwise skip.
 */
public class CTMRenderExtension implements IModelRenderExtension {

    public static final CTMRenderExtension INSTANCE = new CTMRenderExtension();

    @Override
    public void apply(RenderContext ctx) {
        if (ctx.phase != RenderPhase.BLOCK_WORLD) {
            return;
        }
        // Direction-less quads (cross etc.) have no face to query.
        if (ctx.world == null || ctx.block == null || ctx.quad.face == null) {
            return;
        }
        // Effective sprite: chain-inherited override first (e.g. smooth-graphics
        // leaves switching to *_opaque at -992), baked icon otherwise. Using it as the
        // CTM query base composes with earlier writers instead of clobbering them.
        IIcon base = ctx.iconOverride != null ? ctx.iconOverride : ctx.quad.icon;
        if (base == null) {
            return;
        }
        // Pane: mirror GlassPaneRenderer's logic (CTMUtils.getMCPF).
        // GlassPaneRenderer uses block.getIcon(0, meta) as base icon for CTM queries,
        // matching the RenderBlocks pipeline. We replicate this for consistency.
        if (ctx.block instanceof BlockPane) {
            // Use block's side-0 icon as base (matches GlassPaneRenderer.setupIcons L54)
            IIcon paneBase = ctx.block.getIcon(0, ctx.metadata);
            if (paneBase == null) {
                return;
            }
            IIcon ctm = getBlockIcon(paneBase, ctx.block, ctx.world,
                    ctx.x, ctx.y, ctx.z, ctx.quad.face.ordinal());
            if (ctm != null) {
                ctx.iconOverride = ctm;
            }
            return;
        }
        // Non-pane blocks: query CTM with the effective sprite resolved above.
        IIcon ctm = getBlockIcon(base, ctx.block, ctx.world,
                ctx.x, ctx.y, ctx.z, ctx.quad.face.ordinal());
        if (ctm != null && ctm != base) {
            ctx.iconOverride = ctm;
        }
    }

    public static IIcon getBlockIcon(IIcon icon, Block block,
                                     IBlockAccess blockAccess, int i, int j, int k, int face) {
        return CTMUtils.getBlockIcon(icon, block, blockAccess, i, j, k, face);
    }
}
