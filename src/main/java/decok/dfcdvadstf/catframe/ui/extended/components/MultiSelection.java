package decok.dfcdvadstf.catframe.ui.extended.components;

import decok.dfcdvadstf.catframe.ui.Text;

import javax.annotation.Nullable;

/**
 * A selection button with a square marker, suitable for independent
 * multi-selection entries such as todo items.
 */
public class MultiSelection extends SelectionButton {

    private static final WidgetSpriteStateResident SPRITES = new WidgetSpriteStateResident(
            texture("multiselection"),
            texture("multiselection_selected"),
            texture("multiselection_highlighted"),
            texture("multiselection_selected_highlighted"));

    public MultiSelection(int x, int y, int width, int height, Text message,
                          boolean selected, @Nullable OnSelectionChanged onSelectionChanged) {
        super(x, y, width, height, message, selected, onSelectionChanged);
    }

    public MultiSelection(int x, int y, int width, int height, Text message,
                          @Nullable OnSelectionChanged onSelectionChanged) {
        this(x, y, width, height, message, false, onSelectionChanged);
    }

    @Override
    protected WidgetSpriteStateResident getSprites() {
        return SPRITES;
    }
}
