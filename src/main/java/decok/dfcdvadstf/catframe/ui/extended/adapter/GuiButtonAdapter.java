package decok.dfcdvadstf.catframe.ui.extended.adapter;

import decok.dfcdvadstf.catframe.ui.GuiGraphicsExtractor;
import decok.dfcdvadstf.catframe.ui.components.AbstractComponent;
import decok.dfcdvadstf.catframe.ui.components.events.GuiEventListener;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;

/**
 * <p>
 * Vanilla GuiButton adapter — wraps the vanilla {@link GuiButton} as a {@link GuiEventListener}.<br>
 * Used for transitional compatibility in the Tab system.
 * </p>
 */
public class GuiButtonAdapter extends AbstractComponent {

    private final GuiButton delegate;

    public GuiButtonAdapter(GuiButton delegate) {
        super(delegate.xPosition, delegate.yPosition, delegate.width, delegate.height);
        this.delegate = delegate;
    }

    /**
     * Returns the wrapped vanilla button.
     * <p>返回被包装的原版按钮。</p>
     */
    public GuiButton getDelegate() {
        return delegate;
    }

    @Override
    public void setX(int x) {
        super.setX(x);
        delegate.xPosition = x;
    }

    @Override
    public void setY(int y) {
        super.setY(y);
        delegate.yPosition = y;
    }

    /**
     * 委托原版 {@link GuiButton#drawButton} 完成绘制 —— 可见性检查已由
     * {@link #extractRenderState} 在调用前处理。<br>
     * Delegates drawing to vanilla {@link GuiButton#drawButton} — the visibility
     * check is already handled by {@link #extractRenderState}.
     */
    @Override
    protected void renderWidget(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        delegate.visible = true;
        delegate.drawButton(Minecraft.getMinecraft(), mouseX, mouseY);
    }

    /**
     * Forwards the click to the delegate only — no sound is played here.<br>
     * When the delegate also lives in the owning {@code GuiScreen.buttonList},
     * vanilla {@code GuiScreen.mouseClicked} already fires
     * {@link GuiButton#func_146113_a} for it, so playing it again would
     * duplicate the press sound.<br>
     * 仅将点击委托给被包装的按钮 —— 此处不播放音效：若该按钮同时存在于所属
     * {@code GuiScreen.buttonList} 中，原版 {@code GuiScreen.mouseClicked} 已通过
     * {@link GuiButton#func_146113_a} 播放过一次按下音效，重复播放会叠加。
     */
    @Override
    public void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        if (active && visible) {
            delegate.mousePressed(Minecraft.getMinecraft(), mouseX, mouseY);
        }
    }
}
