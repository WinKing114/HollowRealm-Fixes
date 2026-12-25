package hollowrealm.performance;

import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.jei.ArcaneAnvilJeiRecipe;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Compacts Iron's Spellbooks' {@code ArcaneAnvilJeiRecipe.getRecipeItems()} expansion for
 * {@code Type.Imbue} recipes only.
 *
 * <p>In large modpacks, Iron's Spellbooks expands every imbueable item (~1,500–3,000 items) across
 * every enabled spell (~289) and every spell level (~6), producing millions of NBT-heavy
 * {@code ItemStack} copies during JEI startup (~22 GB transient allocation, ~2.5–3.1 GB Old Gen heap).
 *
 * <p>This helper preserves JEI discoverability without touching any in-game Arcane Anvil crafting logic:
 * <ul>
 *   <li>Every imbueable item remains searchable in JEI (pressing U on any imbueable item shows
 *       up to {@link #MAX_REPRESENTATIVE_SPELLS} deterministic min-level example spell imbuements).</li>
 *   <li>The showcase item ({@code minecraft:iron_sword}) retains one min-level entry per enabled spell
 *       so pressing U on any base spell scroll still displays Arcane Anvil imbuing.</li>
 *   <li>{@code Scroll_Upgrade}, {@code Item_Upgrade}, and {@code Affinity_Ring_Attune} recipes are untouched.</li>
 * </ul>
 */
public final class ArcaneAnvilJeiCompat {
    private static final Logger LOG = LogManager.getLogger("HR Fixes");
    static final int MAX_REPRESENTATIVE_SPELLS = 3;
    static final String SHOWCASE_ITEM_ID = "minecraft:iron_sword";

    private static final AtomicBoolean LOGGED_ACTIVE = new AtomicBoolean(false);
    private static final AtomicBoolean LOGGED_REFLECTION_WARN = new AtomicBoolean(false);
    private static volatile Field recipeTypeField;
    private static volatile boolean typeFieldResolved;
    private static volatile Field imbueScrollsField;
    private static volatile boolean imbueScrollsFieldResolved;

    private ArcaneAnvilJeiCompat() {
    }

    public static ArcaneAnvilJeiRecipe.Tuple<List<ItemStack>, List<ItemStack>, List<ItemStack>> buildCompactImbueTuple(
            ArcaneAnvilJeiRecipe recipe,
            Item leftItem,
            Item rightItem,
            AbstractSpell explicitSpell) {
        if (!HRFixesConfig.isCompactIronsSpellbooksArcaneAnvilJeiEnabled()) {
            return null;
        }
        if (recipe == null || leftItem == null || rightItem != null || !isImbueType(recipe)) {
            return null;
        }
        // In Iron's Spellbooks 3.16.5, focused scroll lookups pass a small explicit imbueScrolls list
        // (e.g. size 1 when pressing U on a specific scroll); preserve those targeted queries verbatim.
        if (shouldDeferCompactForExplicitScrollList(readImbueScrolls(recipe), MAX_REPRESENTATIVE_SPELLS)) {
            return null;
        }

        List<AbstractSpell> selectedSpells;
        if (explicitSpell != null) {
            selectedSpells = List.of(explicitSpell);
        } else {
            ResourceLocation itemKey = BuiltInRegistries.f_257033_.m_7981_(leftItem);
            boolean showcaseAll = itemKey != null && SHOWCASE_ITEM_ID.equals(itemKey.toString());
            AbstractSpell noneSpell = SpellRegistry.none();
            selectedSpells = selectRepresentativeSpells(
                    SpellRegistry.getEnabledSpells(),
                    AbstractSpell::getSpellId,
                    spell -> spell != null && spell != noneSpell && spell.getMinLevel() <= spell.getMaxLevel(),
                    showcaseAll,
                    MAX_REPRESENTATIVE_SPELLS);
        }

        List<ItemStack> left = List.of(new ItemStack(leftItem));
        List<ItemStack> right = new ArrayList<>(selectedSpells.size());
        List<ItemStack> output = new ArrayList<>(selectedSpells.size());
        Item scrollItem = ItemRegistry.SCROLL.get();

        for (AbstractSpell spell : selectedSpells) {
            int level = spell.getMinLevel();
            ItemStack scroll = new ItemStack(scrollItem);
            ISpellContainer.createScrollContainer(spell, level, scroll);
            ItemStack imbued = new ItemStack(leftItem);
            ISpellContainer.createScrollContainer(spell, level, imbued);
            right.add(scroll);
            output.add(imbued);
        }

        if (LOGGED_ACTIVE.compareAndSet(false, true)) {
            LOG.info("Compacting Iron's Spellbooks Arcane Anvil JEI imbue display (max {} representative spells/item + full min-level spell index on {}; gameplay unaffected)",
                    MAX_REPRESENTATIVE_SPELLS, SHOWCASE_ITEM_ID);
        }
        return new ArcaneAnvilJeiRecipe.Tuple<>(left, right, output);
    }

    static <T> List<T> selectRepresentativeSpells(
            List<T> enabledSpells,
            Function<T, String> idExtractor,
            Predicate<T> validFilter,
            boolean showcaseAll,
            int maxRepresentative) {
        if (enabledSpells == null || enabledSpells.isEmpty()) {
            return List.of();
        }
        List<T> sorted = new ArrayList<>(enabledSpells.size());
        for (T spell : enabledSpells) {
            if (validFilter.test(spell)) {
                sorted.add(spell);
            }
        }
        if (sorted.isEmpty()) {
            return List.of();
        }
        sorted.sort(Comparator.comparing(s -> Objects.requireNonNullElse(idExtractor.apply(s), "")));
        if (showcaseAll || maxRepresentative <= 0 || sorted.size() <= maxRepresentative) {
            return List.copyOf(sorted);
        }
        return List.copyOf(sorted.subList(0, maxRepresentative));
    }

    private static boolean isImbueType(ArcaneAnvilJeiRecipe recipe) {
        Field field = resolveTypeField();
        if (field == null) {
            return false;
        }
        try {
            Object value = field.get(recipe);
            return value instanceof Enum<?> enumValue && "Imbue".equals(enumValue.name());
        } catch (IllegalAccessException ex) {
            if (LOGGED_REFLECTION_WARN.compareAndSet(false, true)) {
                LOG.warn("Unable to inspect ArcaneAnvilJeiRecipe.type; falling back to vanilla JEI recipe items", ex);
            }
            return false;
        }
    }

    static boolean shouldDeferCompactForExplicitScrollList(List<?> imbueScrolls, int maxRepresentative) {
        return imbueScrolls != null && !imbueScrolls.isEmpty() && maxRepresentative > 0 && imbueScrolls.size() <= maxRepresentative;
    }

    private static List<?> readImbueScrolls(ArcaneAnvilJeiRecipe recipe) {
        Field field = resolveImbueScrollsField();
        if (field == null) {
            return null;
        }
        try {
            Object value = field.get(recipe);
            return value instanceof List<?> list ? list : null;
        } catch (IllegalAccessException ex) {
            return null;
        }
    }

    private static Field resolveImbueScrollsField() {
        if (!imbueScrollsFieldResolved) {
            try {
                Field field = ArcaneAnvilJeiRecipe.class.getDeclaredField("imbueScrolls");
                field.setAccessible(true);
                imbueScrollsField = field;
            } catch (NoSuchFieldException ignored) {
                // Iron's Spellbooks 3.16.4 does not declare imbueScrolls.
            } catch (Throwable ex) {
                if (LOGGED_REFLECTION_WARN.compareAndSet(false, true)) {
                    LOG.warn("Unable to inspect ArcaneAnvilJeiRecipe.imbueScrolls; falling back to default handling", ex);
                }
            } finally {
                imbueScrollsFieldResolved = true;
            }
        }
        return imbueScrollsField;
    }

    private static Field resolveTypeField() {
        if (!typeFieldResolved) {
            try {
                Field field = ArcaneAnvilJeiRecipe.class.getDeclaredField("type");
                field.setAccessible(true);
                recipeTypeField = field;
            } catch (Throwable ex) {
                if (LOGGED_REFLECTION_WARN.compareAndSet(false, true)) {
                    LOG.warn("Unable to resolve ArcaneAnvilJeiRecipe.type field; falling back to vanilla JEI recipe items", ex);
                }
            } finally {
                typeFieldResolved = true;
            }
        }
        return recipeTypeField;
    }
}
