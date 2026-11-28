package hollowrealm.performance.mixin;

import hollowrealm.performance.ime.ImeClientTracker;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.MultiLineEditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractWidget.class)
public abstract class ImeAbstractWidgetMixin {
    @Inject(method = "m_93692_(Z)V", at = @At("TAIL"), remap = false)
    private void hrFixes$onSetFocused(boolean focused, CallbackInfo ci) {
        if ((Object) this instanceof MultiLineEditBox) {
            ImeClientTracker.onWidgetFocusChanged(this, focused);
        }
    }
}
