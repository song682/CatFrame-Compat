package decok.dfcdvadstf.catframe.ui.extended.components;

import decok.dfcdvadstf.catframe.resources.TextureLocation;
import decok.dfcdvadstf.catframe.ui.GuiGraphicsExtractor;
import decok.dfcdvadstf.catframe.ui.Text;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;

/**
 * A selectable button with a round selection marker and a label.
 */
public class SelectionButton extends AbstractSelectionButton {

    private static final int SPRITE_SIZE = 16;
    private static final int TEXTURE_SIZE = 8;
    private static final int SPACING = 4;

    private static final WidgetSpriteStateResident SPRITES = new WidgetSpriteStateResident(
            texture("selection"),
            texture("selection_selected"),
            texture("selection_highlighted"),
            texture("selection_selected_highlighted"));

    public SelectionButton(int x, int y, int width, int height, Text message,
                           boolean selected, @Nullable OnSelectionChanged onSelectionChanged) {
        super(x, y, width, height, message, selected, onSelectionChanged);
    }

    public SelectionButton(int x, int y, int width, int height, Text message,
                           @Nullable OnSelectionChanged onSelectionChanged) {
        this(x, y, width, height, message, false, onSelectionChanged);
    }

    protected WidgetSpriteStateResident getSprites() {
        return SPRITES;
    }

    @Override
    protected void renderWidget(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        renderSelection(graphics, getSprites(),
                SPRITE_SIZE, SPRITE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE, SPACING);
    }

    protected static ResourceLocation texture(String name) {
        return TextureLocation.set("catframe", "gui/widgets_extend/" + name).build();
    }
}
