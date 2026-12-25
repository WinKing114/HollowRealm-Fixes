package hollowrealm.performance.mixin;

import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import snownee.jade.util.JadeFont;

/**
 * Preserves Modern UI's {@code ModernStringSplitter} inside {@link JadeFont} so Jade tooltip
 * width measurement matches {@code ModernTextRenderer}'s actual TrueType rendering width,
 * fixing Chinese/italic text overflow without shrinking Modern UI global font size.
 */
@Mixin(value = JadeFont.class, remap = false)
public abstract class JadeModernUIFontMixin {
    @Redirect(
            method = "<init>(Lnet/minecraft/client/gui/Font;)V",
            at = @At(
                    value = "FIELD",
                    target = "Lsnownee/jade/util/JadeFont;f_92714_:Lnet/minecraft/client/StringSplitter;",
                    opcode = Opcodes.PUTFIELD,
                    remap = false
            ),
            require = 1,
            remap = false
    )
    private void hrFixes$preserveModernUISplitter(JadeFont instance, StringSplitter vanillaSplitter) {
        Font font = (Font) (Object) instance;
        StringSplitter current = font.m_92865_();
        if (current != null && current.getClass() != StringSplitter.class) {
            return;
        }
        ((FontSplitterAccessor) font).hrFixes$setSplitter(vanillaSplitter);
    }
}
