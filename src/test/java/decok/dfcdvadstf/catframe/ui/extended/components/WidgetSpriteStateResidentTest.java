package decok.dfcdvadstf.catframe.ui.extended.components;

import static org.junit.Assert.assertSame;

import org.junit.Test;

import net.minecraft.util.ResourceLocation;

public class WidgetSpriteStateResidentTest {

    @Test
    public void mapsAllSelectionAndHoverStates() {
        ResourceLocation enabled = new ResourceLocation("catframe:test_enabled");
        ResourceLocation selected = new ResourceLocation("catframe:test_selected");
        ResourceLocation highlighted = new ResourceLocation("catframe:test_highlighted");
        ResourceLocation selectedHighlighted = new ResourceLocation("catframe:test_selected_highlighted");
        WidgetSpriteStateResident sprites = new WidgetSpriteStateResident(
                enabled, selected, highlighted, selectedHighlighted);

        assertSame(enabled, sprites.get(false, false));
        assertSame(highlighted, sprites.get(false, true));
        assertSame(selected, sprites.get(true, false));
        assertSame(selectedHighlighted, sprites.get(true, true));
    }

    @Test
    public void threeStateSpritesReuseHighlightedForSelectedHover() {
        ResourceLocation enabled = new ResourceLocation("catframe:test_enabled");
        ResourceLocation selected = new ResourceLocation("catframe:test_selected");
        ResourceLocation highlighted = new ResourceLocation("catframe:test_highlighted");
        WidgetSpriteStateResident sprites = new WidgetSpriteStateResident(enabled, selected, highlighted);

        assertSame(highlighted, sprites.get(false, true));
        assertSame(highlighted, sprites.get(true, true));
    }
}
