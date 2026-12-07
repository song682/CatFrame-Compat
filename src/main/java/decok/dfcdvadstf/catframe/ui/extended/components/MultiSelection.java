package decok.dfcdvadstf.catframe.ui.extended.components;

import decok.dfcdvadstf.catframe.resources.TextureLocation;
import decok.dfcdvadstf.catframe.ui.Text;
import decok.dfcdvadstf.catframe.ui.components.WidgetSprites;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;

/**
 * A selection button with a square marker, suitable for independent
 * multi-selection entries such as todo items.
 */
public class MultiSelection extends SelectionButton {

    private static final ResourceLocation MULTISELECTION_TEXTURE = TextureLocation.set("catframe",
            "gui/widgets_extend/multiselection").build();
    private static final ResourceLocation MULTISELECTION_HIGHLIGHTED_TEXTURE = TextureLocation.set("catframe",
            "gui/widgets_extend/multiselection_highlighted").build();
    private static final ResourceLocation MULTISELECTION_SELECTED_TEXTURE = TextureLocation.set("catframe",
            "gui/widgets_extend/multiselection_selected").build();
    private static final ResourceLocation MULTISELECTION_SELECTED_HIGHLIGHTED_TEXTURE = TextureLocation.set("catframe",
            "gui/widgets_extend/multiselection_selected_highlighted").build();

    private static final WidgetSprites SPRITES = new WidgetSprites(
            MULTISELECTION_SELECTED_TEXTURE,
            MULTISELECTION_TEXTURE,
            MULTISELECTION_SELECTED_HIGHLIGHTED_TEXTURE,
            MULTISELECTION_HIGHLIGHTED_TEXTURE);

    public MultiSelection(int x, int y, int width, int height, Text message,
                          boolean selected, @Nullable OnSelectionChanged onSelectionChanged) {
        super(x, y, width, height, message, selected, onSelectionChanged);
    }

    public MultiSelection(int x, int y, int width, int height, Text message,
                          @Nullable OnSelectionChanged onSelectionChanged) {
        this(x, y, width, height, message, false, onSelectionChanged);
    }

    @Override
    protected WidgetSprites getSprites() {
        return SPRITES;
    }
}
