package decok.dfcdvadstf.catframe.ui.extended.components;

import decok.dfcdvadstf.catframe.ui.GuiGraphicsExtractor;
import decok.dfcdvadstf.catframe.ui.Text;
import decok.dfcdvadstf.catframe.ui.components.AbstractButton;
import decok.dfcdvadstf.catframe.ui.components.WidgetSprites;
import decok.dfcdvadstf.catframe.ui.util.TextureStretching;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;

/**
 * Base class for buttons with transient selection state and selection-aware
 * sprites. Subclasses supply their own {@link WidgetSprites} and
 * icon dimensions through {@link #renderSelection}.
 */
public abstract class AbstractSelectionButton extends AbstractButton {

    private boolean selected;
    @Nullable
    private final OnSelectionChanged onSelectionChanged;

    /**
     * Creates a selection button without a message and with an explicit initial
     * state.
     */
    protected AbstractSelectionButton(int x, int y, int width, int height,
                                      boolean selected, @Nullable OnSelectionChanged onSelectionChanged) {
        super(x, y, width, height);
        this.selected = selected;
        this.onSelectionChanged = onSelectionChanged;
    }

    /**
     * Creates an initially unselected selection button without a message.
     */
    protected AbstractSelectionButton(int x, int y, int width, int height,
                                      @Nullable OnSelectionChanged onSelectionChanged) {
        this(x, y, width, height, false, onSelectionChanged);
    }

    /**
     * Creates a selection button with an optional message and an explicit initial
     * state.
     */
    protected AbstractSelectionButton(int x, int y, int width, int height, @Nullable Text message,
                                      boolean selected, @Nullable OnSelectionChanged onSelectionChanged) {
        this(x, y, width, height, selected, onSelectionChanged);
        if (message != null) {
            setMessage(message);
        }
    }

    /**
     * Creates an initially unselected selection button with an optional message.
     */
    protected AbstractSelectionButton(int x, int y, int width, int height, @Nullable Text message,
                                      @Nullable OnSelectionChanged onSelectionChanged) {
        this(x, y, width, height, message, false, onSelectionChanged);
    }

    @Override
    public void onPress() {
        setSelected(!this.selected, true);
    }

    /**
     * Returns whether this button is currently selected.
     */
    public boolean selected() {
        return this.selected;
    }

    /**
     * Sets the selected state programmatically without firing the callback.
     */
    public void setSelected(boolean selected) {
        setSelected(selected, false);
    }

    protected void setSelected(boolean selected, boolean notify) {
        if (this.selected == selected) {
            return;
        }
        this.selected = selected;
        if (notify && this.onSelectionChanged != null) {
            this.onSelectionChanged.onSelectionChanged(this, selected);
        }
    }

    /**
     * Draws the selection icon and its label using the supplied four-state
     * sprite set. The icon is vertically centred and the label is placed to its
     * right.
     */
    protected void renderSelection(GuiGraphicsExtractor graphics,
                                   WidgetSprites sprites,
                                   int spriteWidth, int spriteHeight,
                                   int textureWidth, int textureHeight,
                                   int spacing) {
        ResourceLocation texture = sprites.get(this.selected, this.isHovered || this.focused);
        int spriteX = this.x;
        int spriteY = this.y + (this.height - spriteHeight) / 2;
        TextureStretching.drawStatic(texture, spriteX, spriteY,
                spriteWidth, spriteHeight, textureWidth, textureHeight, this.alpha);

        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        Text message = getMessage();
        String label = message != null ? message.getString() : "";
        int textX = spriteX + spriteWidth + spacing;
        int textY = this.y + (this.height - font.FONT_HEIGHT) / 2;
        int textColor = !this.active ? TEXT_COLOR_DISABLED
                : (this.isHovered || this.focused) ? TEXT_COLOR_HOVER : TEXT_COLOR_ENABLED;
        font.drawStringWithShadow(label, textX, textY, textColor);
    }

    /**
     * Callback invoked after the selected state changes.
     */
    @FunctionalInterface
    public interface OnSelectionChanged {
        void onSelectionChanged(AbstractSelectionButton button, boolean selected);
    }
}
