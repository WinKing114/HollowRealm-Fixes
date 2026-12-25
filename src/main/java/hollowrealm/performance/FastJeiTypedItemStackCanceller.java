package hollowrealm.performance;

import com.bawnorton.mixinsquared.api.MixinCanceller;
import java.util.List;

/**
 * Cancels FastJEI 2.4's {@code TypedItemStackMixin} via MixinSquared so JEI 15.75's native
 * 1-second expiring {@code TypedItemStack} cache remains active instead of permanently pinning
 * millions of NBT-heavy {@code ItemStack} copies (e.g., Iron's Spellbooks arcane anvil imbue
 * recipes) in Old Gen heap.
 *
 * <p>All remaining FastJEI optimizations (GEN4 async startup, search, etc.) stay untouched.
 * Strictly fail-closed on version drift, bytecode SHA-256 mismatch, or disabled config toggle.
 */
public final class FastJeiTypedItemStackCanceller implements MixinCanceller {
    static final String TARGET_MIXIN = "com.misanthropy.fastjei.gen3.mixin.TypedItemStackMixin";

    @Override
    public boolean shouldCancel(List<String> targetClassNames, String mixinClassName) {
        if (!TARGET_MIXIN.equals(mixinClassName)) {
            return false;
        }
        return HRFixesMixinPlugin.shouldCancelFastJeiTypedItemStackMixin(targetClassNames);
    }
}
