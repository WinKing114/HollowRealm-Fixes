package hollowrealm.performance.mixin;

import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = LootTable.class, priority = 2000)
public abstract class CelestweaksLootTableGuardMixin {
}
