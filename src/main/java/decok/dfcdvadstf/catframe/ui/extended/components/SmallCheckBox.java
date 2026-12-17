package decok.dfcdvadstf.catframe.ui.extended.components;

import decok.dfcdvadstf.catframe.ui.Text;

import javax.annotation.Nullable;

public class SmallCheckBox extends AbstractSelectionButton {

    public SmallCheckBox(int x, int y, int width, int height, Text message,
                          boolean selected, @Nullable OnSelectionChanged onSelectionChanged) {
        super(x, y, width, height, message, selected, onSelectionChanged);
    }
}
