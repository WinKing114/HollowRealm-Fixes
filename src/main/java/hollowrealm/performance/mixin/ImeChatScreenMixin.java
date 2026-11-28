package hollowrealm.performance.mixin;

import hollowrealm.performance.ime.ImeClientTracker;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public abstract class ImeChatScreenMixin {
    @Inject(method = "m_7933_(III)Z", at = @At("TAIL"), remap = false)
    private void hrFixes$onKeyPressed(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        ImeClientTracker.onChatInputUpdated();
    }

    @Inject(method = "m_6375_(DDI)Z", at = @At("TAIL"), remap = false)
    private void hrFixes$onMouseClicked(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        ImeClientTracker.onChatInputUpdated();
    }
}
