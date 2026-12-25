package hollowrealm.performance.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.FormattedCharSequence;
import net.tslat.tes.api.util.TESClientUtil;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Routes TslatEntityStatus (TES 1.6.6) {@code DROP_SHADOW} and {@code OUTLINED} text rendering
 * through {@link Font#m_272191_} ({@code drawInBatch}) and {@link Font#m_168645_}
 * ({@code drawInBatch8xOutline}) instead of manually instantiating {@link Font.StringRenderOutput}.
 *
 * <p>Direct {@code Font.StringRenderOutput} usage bypasses Modern UI's {@code ModernTextRenderer},
 * causing TES in-world entity nameplates to fall back to vanilla {@code Font.getFontSet} lookup
 * (where stale/missing {@code FontSet} state under Modern UI + ImmediatelyFast renders
 * {@code SpecialGlyphs.MISSING} boxes and mismatches {@code ModernStringSplitter} centering width).
 * Delegating to {@code Font.drawInBatch} / {@code drawInBatch8xOutline} preserves drop-shadow and
 * outline styles while ensuring full CJK/TrueType/SDF rendering and exact centering alignment.
 */
@Mixin(value = TESClientUtil.class, remap = false)
public abstract class TESModernUITextMixin {
    @Inject(
            method = "renderDropShadowStyleText(Lnet/minecraft/client/gui/Font;Lorg/joml/Matrix4f;Lnet/minecraft/util/FormattedCharSequence;FFIIILnet/minecraft/client/renderer/MultiBufferSource$BufferSource;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 1,
            remap = false
    )
    private static void hrFixes$routeDropShadowThroughModernUI(
            Font font,
            Matrix4f pose,
            FormattedCharSequence text,
            float x,
            float y,
            int textColour,
            int shadowColour,
            int packedLight,
            MultiBufferSource.BufferSource buffer,
            CallbackInfo ci) {
        int colour = (textColour & 0xFC000000) == 0 ? (textColour | 0xFF000000) : textColour;
        font.m_272191_(text, x, y, colour, true, pose, buffer, Font.DisplayMode.NORMAL, 0, packedLight);
        ci.cancel();
    }

    @Inject(
            method = "renderOutlineStyleText(Lnet/minecraft/client/gui/Font;Lorg/joml/Matrix4f;Lnet/minecraft/util/FormattedCharSequence;FFIIILnet/minecraft/client/renderer/MultiBufferSource$BufferSource;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 1,
            remap = false
    )
    private static void hrFixes$routeOutlineThroughModernUI(
            Font font,
            Matrix4f pose,
            FormattedCharSequence text,
            float x,
            float y,
            int textColour,
            int outlineColour,
            int packedLight,
            MultiBufferSource.BufferSource buffer,
            CallbackInfo ci) {
        int colour = (textColour & 0xFC000000) == 0 ? (textColour | 0xFF000000) : textColour;
        int outline = (outlineColour & 0xFC000000) == 0 ? (outlineColour | 0xFF000000) : outlineColour;
        font.m_168645_(text, x, y, colour, outline, pose, buffer, packedLight);
        ci.cancel();
    }
}
