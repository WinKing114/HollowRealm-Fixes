package hollowrealm.performance.mixin;

import hollowrealm.performance.ArcaneAnvilJeiCompat;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.jei.ArcaneAnvilJeiRecipe;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ArcaneAnvilJeiRecipe.class, remap = false)
public abstract class ArcaneAnvilJeiRecipeMixin {
    @Shadow(remap = false)
    Item leftItem;

    @Shadow(remap = false)
    Item rightItem;

    @Shadow(remap = false)
    AbstractSpell spell;

    @Inject(method = "getRecipeItems", at = @At("HEAD"), cancellable = true, remap = false)
    private void hrfixes$compactImbueJeiDisplay(
            CallbackInfoReturnable<ArcaneAnvilJeiRecipe.Tuple<List<ItemStack>, List<ItemStack>, List<ItemStack>>> cir) {
        ArcaneAnvilJeiRecipe.Tuple<List<ItemStack>, List<ItemStack>, List<ItemStack>> compact =
                ArcaneAnvilJeiCompat.buildCompactImbueTuple(
                        (ArcaneAnvilJeiRecipe) (Object) this,
                        this.leftItem,
                        this.rightItem,
                        this.spell);
        if (compact != null) {
            cir.setReturnValue(compact);
        }
    }
}
