package hollowrealm.performance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.bawnorton.mixinsquared.api.MixinCanceller;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FastJeiTypedItemStackCancellerTest {
    private static final String MODS_PROP = System.getProperty(
            "hrfixes.mods",
            "../deps/mods");

    private static final String TARGET_MIXIN = "com.misanthropy.fastjei.gen3.mixin.TypedItemStackMixin";
    private static final String TARGET_MIXIN_PATH = "com/misanthropy/fastjei/gen3/mixin/TypedItemStackMixin.class";
    private static final String EXPECTED_SHA256 =
            "51d916e9e19c5f184ba9a848dd92a0183aae8bd1f6ce09a802d2bd392c79d869";
    private static final List<String> LIBRARY_TARGET =
            List.of("mezz.jei.library.ingredients.itemStacks.TypedItemStack");
    private static final List<String> COMMON_TARGET =
            List.of("mezz.jei.common.ingredients.itemStacks.TypedItemStack");

    private static byte[] realTypedItemStackMixinBytes;

    @BeforeAll
    static void loadRealFastJeiMixinBytes() throws IOException {
        Path modsDir = Path.of(MODS_PROP);
        Path fastJeiJar;
        try (Stream<Path> stream = Files.list(modsDir)) {
            fastJeiJar = stream
                    .filter(Files::isRegularFile)
                    .filter(p -> {
                        String lower = p.getFileName().toString().toLowerCase();
                        return lower.endsWith(".jar") && lower.contains("fastjei");
                    })
                    .findFirst()
                    .orElseThrow(() -> new IOException("Missing FastJEI jar under " + modsDir));
        }
        try (ZipFile zf = new ZipFile(fastJeiJar.toFile())) {
            ZipEntry entry = zf.getEntry(TARGET_MIXIN_PATH);
            assertNotNull(entry, "Missing " + TARGET_MIXIN_PATH + " in " + fastJeiJar);
            realTypedItemStackMixinBytes = zf.getInputStream(entry).readAllBytes();
        }
        try {
            String actualSha = HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(realTypedItemStackMixinBytes));
            assertEquals(EXPECTED_SHA256, actualSha);
        } catch (NoSuchAlgorithmException ex) {
            throw new AssertionError(ex);
        }
    }

    @AfterEach
    void resetPluginState() {
        HRFixesMixinPlugin.resetVersionCacheForTests();
    }

    @Test
    void cancelsTargetMixinWhenVersionsFingerprintAndConfigMatch() {
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of(
                "fastjei", "2.4",
                "jei", "15.75.0.244"));
        HRFixesMixinPlugin.setResourceLookupForTests(path ->
                TARGET_MIXIN_PATH.equals(path) ? realTypedItemStackMixinBytes : null);
        HRFixesMixinPlugin.setFastJeiCancelToggleForTests(true);

        MixinCanceller canceller = new FastJeiTypedItemStackCanceller();
        assertTrue(canceller.shouldCancel(LIBRARY_TARGET, TARGET_MIXIN));
        assertTrue(canceller.shouldCancel(COMMON_TARGET, TARGET_MIXIN));

        // Other FastJEI optimizations must stay enabled
        assertFalse(canceller.shouldCancel(
                List.of("mezz.jei.library.startup.JeiStarter"),
                "com.misanthropy.fastjei.gen4.mixin.JeiStarterMixin"));
        assertFalse(canceller.shouldCancel(
                List.of("mezz.jei.library.ingredients.IngredientManager"),
                "com.misanthropy.fastjei.gen3.mixin.IngredientManagerMixin"));
        assertFalse(canceller.shouldCancel(LIBRARY_TARGET, null));
    }

    @Test
    void failsClosedOnVersionDriftByteMutationOrDisabledToggle() {
        MixinCanceller canceller = new FastJeiTypedItemStackCanceller();
        HRFixesMixinPlugin.setFastJeiCancelToggleForTests(true);
        HRFixesMixinPlugin.setResourceLookupForTests(path ->
                TARGET_MIXIN_PATH.equals(path) ? realTypedItemStackMixinBytes : null);

        // Historical 2.5 uses the exact same audited class. Never widen to R7's JEI 15.56.
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of("fastjei", "2.5", "jei", "15.75.0.244"));
        assertTrue(canceller.shouldCancel(LIBRARY_TARGET, TARGET_MIXIN));
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of("fastjei", "2.5", "jei", "15.56.0.205"));
        assertFalse(canceller.shouldCancel(LIBRARY_TARGET, TARGET_MIXIN));
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of("fastjei", "2.6", "jei", "15.75.0.244"));
        assertFalse(canceller.shouldCancel(LIBRARY_TARGET, TARGET_MIXIN));

        // jei version drift
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of("fastjei", "2.4", "jei", "15.99.0.0"));
        assertFalse(canceller.shouldCancel(LIBRARY_TARGET, TARGET_MIXIN));

        // fastjei absent
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of("jei", "15.75.0.244"));
        assertFalse(canceller.shouldCancel(LIBRARY_TARGET, TARGET_MIXIN));

        // jei absent
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of("fastjei", "2.4"));
        assertFalse(canceller.shouldCancel(LIBRARY_TARGET, TARGET_MIXIN));

        // 1-byte mutation in TypedItemStackMixin.class
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of("fastjei", "2.4", "jei", "15.75.0.244"));
        byte[] mutated = realTypedItemStackMixinBytes.clone();
        mutated[mutated.length - 1] ^= 0x01;
        HRFixesMixinPlugin.setResourceLookupForTests(path ->
                TARGET_MIXIN_PATH.equals(path) ? mutated : null);
        assertFalse(canceller.shouldCancel(LIBRARY_TARGET, TARGET_MIXIN));

        // missing class bytes
        HRFixesMixinPlugin.setResourceLookupForTests(path -> null);
        assertFalse(canceller.shouldCancel(LIBRARY_TARGET, TARGET_MIXIN));

        // disabled via config toggle
        HRFixesMixinPlugin.setResourceLookupForTests(path ->
                TARGET_MIXIN_PATH.equals(path) ? realTypedItemStackMixinBytes : null);
        HRFixesMixinPlugin.setFastJeiCancelToggleForTests(false);
        assertFalse(canceller.shouldCancel(LIBRARY_TARGET, TARGET_MIXIN));
    }

    @Test
    void readsEarlyBootstrapConfigToggleFromToml(@TempDir Path configDir) throws IOException {
        assertTrue(HRFixesMixinPlugin.readCancelFastJeiConfig(configDir));
        assertTrue(HRFixesConfig.isCancelFastJeiTypedItemStackMixinEnabled(configDir));

        Path cfg = configDir.resolve("hollowrealm-fixes-client.toml");

        Files.writeString(cfg, "[esotera_ui]\nenableEsoteraSkillScreenScaleClamp = true\n", StandardCharsets.UTF_8);
        assertTrue(HRFixesMixinPlugin.readCancelFastJeiConfig(configDir));

        Files.writeString(cfg,
                "[fastjei_compat]\n# cancelFastJeiTypedItemStackMixin = false\n",
                StandardCharsets.UTF_8);
        assertTrue(HRFixesMixinPlugin.readCancelFastJeiConfig(configDir));

        Files.writeString(cfg,
                "[fastjei_compat]\n\tcancelFastJeiTypedItemStackMixin = false\n",
                StandardCharsets.UTF_8);
        assertFalse(HRFixesMixinPlugin.readCancelFastJeiConfig(configDir));
        assertFalse(HRFixesConfig.isCancelFastJeiTypedItemStackMixinEnabled(configDir));

        Files.writeString(cfg,
                "[fastjei_compat]\ncancelFastJeiTypedItemStackMixin = true # keep enabled\n",
                StandardCharsets.UTF_8);
        assertTrue(HRFixesMixinPlugin.readCancelFastJeiConfig(configDir));

        Files.writeString(cfg,
                "\uFEFFcancelFastJeiTypedItemStackMixin = false\n",
                StandardCharsets.UTF_8);
        assertFalse(HRFixesMixinPlugin.readCancelFastJeiConfig(configDir));
    }
}
