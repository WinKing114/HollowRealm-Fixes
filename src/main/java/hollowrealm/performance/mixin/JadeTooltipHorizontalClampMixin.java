package hollowrealm.performance.mixin;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import snownee.jade.overlay.TooltipRenderer;

/**
 * Horizontal auto-scale safeguard for Jade 11.13.3+forge.
 * Shrinks {@code realScale} only when a tooltip's rendered width would exceed 92% of the current
 * GUI-scaled screen width (floored at 0.5x of the configured scale), preventing long Chinese lines
 * from overflowing screen edges at GUI scale 3x/4x while leaving normal tooltips untouched.
 */
@Mixin(value = TooltipRenderer.class, remap = false)
public abstract class JadeTooltipHorizontalClampMixin {
    private static final float MAX_SCREEN_WIDTH_RATIO = 0.92f;

    @Shadow(remap = false)
    private Vec2 totalSize;

    @Shadow(remap = false)
    private float realScale;

    @Inject(
            method = "recalculateRealRect()V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/Rect2i;m_110090_()I",
                    ordinal = 1,
                    remap = false
            ),
            require = 1,
            remap = false
    )
    private void hrFixes$clampHorizontalScale(CallbackInfo ci) {
        if (this.totalSize == null || this.totalSize.f_82470_ <= 0.0f || this.realScale <= 0.0f) {
            return;
        }
        Window window = Minecraft.m_91087_().m_91268_();
        float maxWidth = window.m_85445_() * MAX_SCREEN_WIDTH_RATIO;
        if (maxWidth <= 0.0f) {
            return;
        }
        float contentWidth = this.totalSize.f_82470_ + 2.0f;
        if (contentWidth * this.realScale > maxWidth) {
            float minScale = this.realScale * 0.5f;
            float fitScale = maxWidth / contentWidth;
            this.realScale = Math.max(minScale, fitScale);
        }
    }
}
