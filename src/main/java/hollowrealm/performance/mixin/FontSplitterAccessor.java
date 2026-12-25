package hollowrealm.performance.mixin;

import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Companion accessor for {@link JadeModernUIFontMixin} fallback path when Modern UI text engine is disabled.
 */
@Mixin(value = Font.class, remap = false)
public interface FontSplitterAccessor {
    @Mutable
    @Accessor(value = "f_92714_", remap = false)
    void hrFixes$setSplitter(StringSplitter splitter);
}
