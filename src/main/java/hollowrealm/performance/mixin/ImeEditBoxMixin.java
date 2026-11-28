package hollowrealm.performance.mixin;

import hollowrealm.performance.ime.ImeClientTracker;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EditBox.class)
public abstract class ImeEditBoxMixin {
    @Shadow(remap = false)
    public abstract boolean m_94213_(); // canConsumeInput

    @Inject(method = "m_93692_(Z)V", at = @At("TAIL"), remap = false)
    private void hrFixes$onSetFocused(boolean focused, CallbackInfo ci) {
        ImeClientTracker.onWidgetFocusChanged(this, focused && this.m_94213_());
    }

    @Inject(method = "m_94194_(Z)V", at = @At("TAIL"), remap = false)
    private void hrFixes$onSetVisible(boolean visible, CallbackInfo ci) {
        ImeClientTracker.onWidgetFocusChanged(this, this.m_94213_());
    }

    @Inject(method = "m_94186_(Z)V", at = @At("TAIL"), remap = false)
    private void hrFixes$onSetEditable(boolean editable, CallbackInfo ci) {
        ImeClientTracker.onWidgetFocusChanged(this, this.m_94213_());
    }
}
