package hollowrealm.performance.mixin;

import dev.shadowsoffire.apotheosis.adventure.affix.augmenting.AugmentingScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fixes Apotheosis 7.4.8's reversed Z-order draw sequence in {@link AugmentingScreen#m_7286_}
 * ({@code renderBg}). Vanilla Apotheosis draws the selected affix description text (with drop
 * shadow) directly onto the light-gray {@code #C6C6C6} GUI texture first, and only afterward
 * renders the dark purple {@link TooltipRenderUtil#renderTooltipBackground} box at {@code z=0}.
 *
 * <p>Under Modern UI's TrueType text renderer, foreground glyphs write depth at {@code z=+0.03}
 * for every anti-aliased edge pixel with {@code alpha >= 0.01}, so the late {@code z=0} tooltip
 * background overwrites the drop shadow while failing the depth test against the foreground edge
 * pixels—permanently trapping a bright gray/white halo blended from the GUI texture behind them.
 * Rendering the dark tooltip box before the affix text restores clean dark-background blending
 * and preserves drop shadows without altering any Augmenting Table behavior.
 */
@Mixin(value = AugmentingScreen.class, remap = false)
public abstract class ApotheosisAugmentingScreenMixin {
    private static final int AFFIX_BOX_BG = 0xF0100010;
    private static final int AFFIX_BOX_BORDER = 0xFF36454F;

    @Inject(
            method = "m_7286_(Lnet/minecraft/client/gui/GuiGraphics;FII)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/Font;m_92923_(Lnet/minecraft/network/chat/FormattedText;I)Ljava/util/List;",
                    ordinal = 0,
                    shift = At.Shift.BEFORE,
                    remap = false
            ),
            require = 1,
            remap = false
    )
    private void hrFixes$renderAffixTooltipBgBeforeText(
            GuiGraphics gfx, float partialTick, int mouseX, int mouseY, CallbackInfo ci) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        int left = screen.getGuiLeft();
        int top = screen.getGuiTop();
        TooltipRenderUtil.renderTooltipBackground(
                gfx,
                left + 42,
                top + 39,
                117,
                65,
                0,
                AFFIX_BOX_BG,
                AFFIX_BOX_BG,
                AFFIX_BOX_BORDER,
                AFFIX_BOX_BORDER);
    }

    @Redirect(
            method = "m_7286_(Lnet/minecraft/client/gui/GuiGraphics;FII)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/inventory/tooltip/TooltipRenderUtil;renderTooltipBackground(Lnet/minecraft/client/gui/GuiGraphics;IIIIIIIII)V",
                    ordinal = 0,
                    remap = false
            ),
            require = 1,
            remap = false
    )
    private void hrFixes$skipLateAffixTooltipBg(
            GuiGraphics gfx,
            int x,
            int y,
            int width,
            int height,
            int z,
            int bgTop,
            int bgBottom,
            int borderTop,
            int borderBottom) {
        // Rendered before affix text in hrFixes$renderAffixTooltipBgBeforeText.
    }
}
