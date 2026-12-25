package hollowrealm.performance;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BrewingCompatibilityTest {
    private static final String REGISTER = "auviotre.enigmatic.addon.EnigmaticAddons";
    private static final String INPUT = "auviotre.enigmatic.addon.contents.brewing.AddonBrewingRecipe";
    private static final String LEGACY = "com/aizistral/enigmaticlegacy/brewing/AbstractBrewingRecipe.class";

    @AfterEach void reset() { HRFixesMixinPlugin.resetVersionCacheForTests(); }

    @Test void runsWholeCallbackOnceAfterQueueAndClearsGuardAfterThrowing() {
        final var pending = new ArrayDeque<Runnable>();
        final var count = new int[] {0};
        assertTrue(BrewingCompatibility.defer(pending::add, () -> {
            assertFalse(BrewingCompatibility.defer(task -> fail("redispatched"), () -> fail("recursed")));
            ++count[0];
            throw new IllegalStateException("test original callback failure");
        }));
        assertEquals(0, count[0]);
        assertEquals(1, pending.size());
        assertThrows(IllegalStateException.class, () -> pending.remove().run());
        assertEquals(1, count[0]);
        assertTrue(pending.isEmpty());
        assertTrue(BrewingCompatibility.defer(pending::add, () -> ++count[0]));
        pending.remove().run();
        assertEquals(2, count[0]);
    }

    @Test void distinctTagsNeverCollapseIntoAnUnknownPotionAndCachedChoicesAreUntouched() {
        record Candidate(String potion, String lore) {}
        var a = new Candidate("a", "original lore");
        var b = new Candidate("b", "");
        var customA = new Candidate("a", "named by a player");
        var plain = new Candidate(null, "");
        var inventory = new Candidate[] {a, b, customA, plain};
        assertArrayEquals(new Candidate[] {a, customA}, BrewingCompatibility.exactChoices(inventory, customA, Candidate::potion));
        assertArrayEquals(new Candidate[] {plain}, BrewingCompatibility.exactChoices(inventory, plain, Candidate::potion));
        assertArrayEquals(new Candidate[] {a,b,customA,plain}, inventory);
        assertEquals(0, BrewingCompatibility.exactChoices(inventory, new Candidate("unknown", ""), Candidate::potion).length);
        var exact = new Candidate[] {a, customA};
        assertSame(exact, BrewingCompatibility.exactChoices(exact, customA, Candidate::potion));
    }

    @Test void exactRealJarPairOnlyAndOldStandalonePatchWins() throws Exception {
        var mods = Path.of(System.getProperty("hrfixes.mods"));
        var classFiles = Map.of(LEGACY, read(mods, "*EnigmaticLegacy-2.30.1.jar", LEGACY),
                path(REGISTER), read(mods, "*enigmaticaddons-1.2.7.jar", path(REGISTER)),
                path(INPUT), read(mods, "*enigmaticaddons-1.2.7.jar", path(INPUT)));
        HRFixesMixinPlugin.setResourceLookupForTests(classFiles::get);
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of("enigmaticlegacy", "2.30.1", "enigmaticaddons", "1.2.7"));
        assertDecision(true);
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of("enigmaticlegacy", "2.30.1"));
        assertDecision(false);
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of("enigmaticlegacy", "2.30.1", "enigmaticaddons", "1.2.6"));
        assertDecision(false);
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of("enigmaticlegacy", "2.30.1", "enigmaticaddons", "1.2.7", "hr_brew_compat", "1.0.0"));
        assertDecision(false);
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of("enigmaticlegacy", "2.30.1", "enigmaticaddons", "1.2.7"));
        HRFixesMixinPlugin.setResourceLookupForTests(p -> p.equals(path(INPUT)) ? new byte[0] : classFiles.get(p));
        assertDecision(false);
    }

    private static void assertDecision(boolean active) {
        assertEquals(active, HRFixesMixinPlugin.evaluateDecision(REGISTER, "DeferredEnigmaticAddonsMixin").enabled());
        assertEquals(active, HRFixesMixinPlugin.evaluateDecision(INPUT, "ExactEnigmaticPotionInputMixin").enabled());
    }

    private static String path(String cls) { return cls.replace('.', '/') + ".class"; }

    private static byte[] read(Path mods, String pattern, String name) throws Exception {
        try (var dirs = Files.newDirectoryStream(mods, pattern)) {
            try (var jar = new ZipFile(dirs.iterator().next().toFile())) {
                return jar.getInputStream(jar.getEntry(name)).readAllBytes();
            }
        }
    }
}
