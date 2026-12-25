package hollowrealm.performance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ArcaneAnvilJeiCompatTest {
    private static final String MODS_PROP = System.getProperty(
            "hrfixes.mods",
            "../deps/mods");

    private static final String RECIPE_CLASS = "io.redspace.ironsspellbooks.jei.ArcaneAnvilJeiRecipe";
    private static final String RECIPE_PATH = "io/redspace/ironsspellbooks/jei/ArcaneAnvilJeiRecipe.class";
    private static final String MAKER_PATH = "io/redspace/ironsspellbooks/jei/ArcaneAnvilRecipeMaker.class";
    private static final String IMBUE_HANDLER_PATH = "io/redspace/ironsspellbooks/jei/ArcaneAnvilImbueHandler.class";
    private static final String MIXIN = "hollowrealm.performance.mixin.ArcaneAnvilJeiRecipeMixin";

    private static byte[] realRecipeBytes;
    private static byte[] realMakerBytes;

    @BeforeAll
    static void loadRealIronsSpellbooksClasses() throws IOException {
        Path modsDir = Path.of(MODS_PROP);
        Path ironsJar;
        try (Stream<Path> stream = Files.list(modsDir)) {
            ironsJar = stream
                    .filter(Files::isRegularFile)
                    .filter(p -> {
                        String lower = p.getFileName().toString().toLowerCase();
                        return lower.endsWith(".jar") && lower.contains("irons_spellbooks");
                    })
                    .findFirst()
                    .orElseThrow(() -> new IOException("Missing irons_spellbooks jar under " + modsDir));
        }
        try (ZipFile zf = new ZipFile(ironsJar.toFile())) {
            ZipEntry recipeEntry = zf.getEntry(RECIPE_PATH);
            ZipEntry makerEntry = zf.getEntry(MAKER_PATH);
            assertNotNull(recipeEntry, "Missing " + RECIPE_PATH + " in " + ironsJar);
            assertNotNull(makerEntry, "Missing " + MAKER_PATH + " in " + ironsJar);
            realRecipeBytes = zf.getInputStream(recipeEntry).readAllBytes();
            realMakerBytes = zf.getInputStream(makerEntry).readAllBytes();
        }
    }

    @AfterEach
    void resetPluginState() {
        HRFixesMixinPlugin.resetVersionCacheForTests();
    }

    @Test
    void enablesArcaneAnvilMixinAgainstRealIronsSpellbooksJarAndFailsClosedOnDriftOrMutation() {
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of(
                "irons_spellbooks", "1.20.1-3.16.4",
                "jei", "15.75.0.244"));
        HRFixesMixinPlugin.setResourceLookupForTests(path -> {
            if (RECIPE_PATH.equals(path)) {
                return realRecipeBytes;
            }
            if (MAKER_PATH.equals(path)) {
                return realMakerBytes;
            }
            return null;
        });

        assertTrue(HRFixesMixinPlugin.evaluateDecision(RECIPE_CLASS, MIXIN).enabled());

        // Iron's Spellbooks version drift -> fail closed
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of(
                "irons_spellbooks", "1.20.1-3.17.0",
                "jei", "15.75.0.244"));
        assertFalse(HRFixesMixinPlugin.evaluateDecision(RECIPE_CLASS, MIXIN).enabled());

        // JEI version drift -> fail closed
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of(
                "irons_spellbooks", "1.20.1-3.16.4",
                "jei", "15.99.0.0"));
        assertFalse(HRFixesMixinPlugin.evaluateDecision(RECIPE_CLASS, MIXIN).enabled());

        // Missing Iron's Spellbooks -> fail closed
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of("jei", "15.75.0.244"));
        assertFalse(HRFixesMixinPlugin.evaluateDecision(RECIPE_CLASS, MIXIN).enabled());

        // 1-byte mutation in ArcaneAnvilJeiRecipe.class -> fail closed
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of(
                "irons_spellbooks", "1.20.1-3.16.4",
                "jei", "15.75.0.244"));
        byte[] mutatedRecipe = realRecipeBytes.clone();
        mutatedRecipe[mutatedRecipe.length - 1] ^= 0x01;
        HRFixesMixinPlugin.setResourceLookupForTests(path -> {
            if (RECIPE_PATH.equals(path)) {
                return mutatedRecipe;
            }
            if (MAKER_PATH.equals(path)) {
                return realMakerBytes;
            }
            return null;
        });
        assertFalse(HRFixesMixinPlugin.evaluateDecision(RECIPE_CLASS, MIXIN).enabled());

        // 1-byte mutation in ArcaneAnvilRecipeMaker.class -> fail closed
        byte[] mutatedMaker = realMakerBytes.clone();
        mutatedMaker[mutatedMaker.length - 1] ^= 0x01;
        HRFixesMixinPlugin.setResourceLookupForTests(path -> {
            if (RECIPE_PATH.equals(path)) {
                return realRecipeBytes;
            }
            if (MAKER_PATH.equals(path)) {
                return mutatedMaker;
            }
            return null;
        });
        assertFalse(HRFixesMixinPlugin.evaluateDecision(RECIPE_CLASS, MIXIN).enabled());
    }

    @Test
    void compactsRepresentativeSpellsDeterministicallyAndCutsCartesianExplosion() {
        record FakeSpell(String id, int minLevel, int maxLevel, boolean valid) {
        }

        List<FakeSpell> spells = new ArrayList<>();
        spells.add(new FakeSpell("irons_spellbooks:none", 1, 1, false));
        for (int i = 289; i >= 1; i--) {
            spells.add(new FakeSpell(String.format("irons_spellbooks:spell_%03d", i), 1, 6, true));
        }

        List<FakeSpell> regularSelected = ArcaneAnvilJeiCompat.selectRepresentativeSpells(
                spells,
                FakeSpell::id,
                FakeSpell::valid,
                false,
                ArcaneAnvilJeiCompat.MAX_REPRESENTATIVE_SPELLS);
        assertEquals(3, regularSelected.size());
        assertEquals("irons_spellbooks:spell_001", regularSelected.get(0).id());
        assertEquals("irons_spellbooks:spell_002", regularSelected.get(1).id());
        assertEquals("irons_spellbooks:spell_003", regularSelected.get(2).id());

        List<FakeSpell> showcaseSelected = ArcaneAnvilJeiCompat.selectRepresentativeSpells(
                spells,
                FakeSpell::id,
                FakeSpell::valid,
                true,
                ArcaneAnvilJeiCompat.MAX_REPRESENTATIVE_SPELLS);
        assertEquals(289, showcaseSelected.size());
        assertEquals("irons_spellbooks:spell_001", showcaseSelected.get(0).id());
        assertEquals("irons_spellbooks:spell_289", showcaseSelected.get(288).id());

        // Quantitative check: 2,000 imbueable items x 289 spells x 6 levels
        int imbueableItems = 2000;
        long vanillaStacks = (long) imbueableItems * (1L + 2L * 289L * 6L);
        long compactStacks = (1L + 2L * showcaseSelected.size())
                + (long) (imbueableItems - 1) * (1L + 2L * regularSelected.size());
        assertEquals(6_938_000L, vanillaStacks);
        assertEquals(14_572L, compactStacks);
        assertTrue(compactStacks * 400L < vanillaStacks, "Expected >400x ItemStack reduction");

        // Edge cases: null / empty
        assertTrue(ArcaneAnvilJeiCompat.selectRepresentativeSpells(null, FakeSpell::id, FakeSpell::valid, false, 3).isEmpty());
        assertTrue(ArcaneAnvilJeiCompat.selectRepresentativeSpells(List.of(), FakeSpell::id, FakeSpell::valid, true, 3).isEmpty());

        // ISS 3.16.5 focused scroll list (size 1..3) defers to vanilla; bulk imbueScrolls list (>3) compacts
        assertTrue(ArcaneAnvilJeiCompat.shouldDeferCompactForExplicitScrollList(List.of("scroll_fireball_lv5"), 3));
        assertTrue(ArcaneAnvilJeiCompat.shouldDeferCompactForExplicitScrollList(List.of("a", "b", "c"), 3));
        assertFalse(ArcaneAnvilJeiCompat.shouldDeferCompactForExplicitScrollList(List.of("a", "b", "c", "d"), 3));
        assertFalse(ArcaneAnvilJeiCompat.shouldDeferCompactForExplicitScrollList(List.of(), 3));
        assertFalse(ArcaneAnvilJeiCompat.shouldDeferCompactForExplicitScrollList(null, 3));
    }

    @Test
    void enablesArcaneAnvilMixinForIss3165AcrossAuditedJeiAndRejectsCrossVersionOrMutation() throws IOException {
        // Cross-version mismatch: declaring 3.16.5 with 3.16.4 bytes must fail closed
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of(
                "irons_spellbooks", "1.20.1-3.16.5",
                "jei", "15.56.0.205"));
        HRFixesMixinPlugin.setResourceLookupForTests(path -> {
            if (RECIPE_PATH.equals(path)) return realRecipeBytes;
            if (MAKER_PATH.equals(path)) return realMakerBytes;
            return null;
        });
        assertFalse(HRFixesMixinPlugin.evaluateDecision(RECIPE_CLASS, MIXIN).enabled());

        // 3.16.4 also applies on JEI 15.56.0.205
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of(
                "irons_spellbooks", "1.20.1-3.16.4",
                "jei", "15.56.0.205"));
        assertTrue(HRFixesMixinPlugin.evaluateDecision(RECIPE_CLASS, MIXIN).enabled());

        String iss3165Env = System.getenv("HR_REAL_ISS_3165");
        if (iss3165Env != null && !iss3165Env.isBlank() && Files.isRegularFile(Path.of(iss3165Env))) {
            byte[] recipe3165;
            byte[] maker3165;
            byte[] handler3165;
            try (ZipFile zf = new ZipFile(iss3165Env)) {
                recipe3165 = zf.getInputStream(zf.getEntry(RECIPE_PATH)).readAllBytes();
                maker3165 = zf.getInputStream(zf.getEntry(MAKER_PATH)).readAllBytes();
                handler3165 = zf.getInputStream(zf.getEntry(IMBUE_HANDLER_PATH)).readAllBytes();
            }
            HRFixesMixinPlugin.ResourceLookup lookup3165 = path -> {
                if (RECIPE_PATH.equals(path)) return recipe3165;
                if (MAKER_PATH.equals(path)) return maker3165;
                if (IMBUE_HANDLER_PATH.equals(path)) return handler3165;
                return null;
            };

            // Positive on both R7 JEI 15.56.0.205 and JEI 15.75.0.244
            for (String jeiVer : new String[]{"15.56.0.205", "15.75.0.244"}) {
                HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of(
                        "irons_spellbooks", "1.20.1-3.16.5",
                        "jei", jeiVer));
                HRFixesMixinPlugin.setResourceLookupForTests(lookup3165);
                assertTrue(HRFixesMixinPlugin.evaluateDecision(RECIPE_CLASS, MIXIN).enabled(),
                        "Expected APPLY for ISS 3.16.5 x JEI " + jeiVer);
            }

            // Cross-version mismatch: declaring 3.16.4 with 3.16.5 bytes must fail closed
            HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of(
                    "irons_spellbooks", "1.20.1-3.16.4",
                    "jei", "15.56.0.205"));
            HRFixesMixinPlugin.setResourceLookupForTests(lookup3165);
            assertFalse(HRFixesMixinPlugin.evaluateDecision(RECIPE_CLASS, MIXIN).enabled());

            // 1-byte mutation in any of the three 3.16.5 classes must fail closed
            HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of(
                    "irons_spellbooks", "1.20.1-3.16.5",
                    "jei", "15.56.0.205"));
            for (String mutatedPath : new String[]{RECIPE_PATH, MAKER_PATH, IMBUE_HANDLER_PATH}) {
                HRFixesMixinPlugin.setResourceLookupForTests(path -> {
                    byte[] raw = RECIPE_PATH.equals(path) ? recipe3165
                            : MAKER_PATH.equals(path) ? maker3165
                            : IMBUE_HANDLER_PATH.equals(path) ? handler3165 : null;
                    if (raw != null && mutatedPath.equals(path)) {
                        byte[] copy = raw.clone();
                        copy[copy.length - 1] ^= 0x01;
                        return copy;
                    }
                    return raw;
                });
                assertFalse(HRFixesMixinPlugin.evaluateDecision(RECIPE_CLASS, MIXIN).enabled(),
                        "Expected SKIP when mutating " + mutatedPath);
            }
        }
    }
}
