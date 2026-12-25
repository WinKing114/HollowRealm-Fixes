package hollowrealm.performance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;

class JeiRuntimeLeakCleanupTest {
    private static final String MODS_PROP = System.getProperty(
            "hrfixes.mods",
            "../deps/mods");

    private static final String JEI_STARTER = "mezz.jei.library.startup.JeiStarter";
    private static final String JEI_STARTER_PATH = "mezz/jei/library/startup/JeiStarter.class";
    private static final String MIXIN = "hollowrealm.performance.mixin.JeiRuntimeLeakCleanupMixin";
    private static final String RUNTIME_DESC = "Lmezz/jei/api/runtime/IJeiRuntime;";

    private static byte[] realJeiStarterBytes;
    private static byte[] realJei1556StarterBytes;

    @BeforeAll
    static void loadRealJeiStarter() throws IOException {
        Path modsDir = Path.of(MODS_PROP);
        realJeiStarterBytes = readClassFromModJar(modsDir, "jei-1.20.1-forge-15.75.0.244", JEI_STARTER_PATH);
        realJei1556StarterBytes = readClassFromModJar(modsDir, "jei-1.20.1-forge-15.56.0.205", JEI_STARTER_PATH);
    }

    @AfterEach
    void resetPluginState() {
        HRFixesMixinPlugin.resetVersionCacheForTests();
        DummyStaticHolder.jeiRuntime = null;
    }

    @Test
    void enablesJeiStarterMixinAgainstRealJeiJarAndFailsClosedOnDriftOrMutation() {
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of("jei", "15.75.0.244"));
        HRFixesMixinPlugin.setResourceLookupForTests(path ->
                JEI_STARTER_PATH.equals(path) ? realJeiStarterBytes : null);

        assertTrue(HRFixesMixinPlugin.evaluateDecision(JEI_STARTER, MIXIN).enabled());

        // Version drift -> fail closed
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of("jei", "15.99.0.0"));
        assertFalse(HRFixesMixinPlugin.evaluateDecision(JEI_STARTER, MIXIN).enabled());

        // Missing JEI -> fail closed
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of());
        assertFalse(HRFixesMixinPlugin.evaluateDecision(JEI_STARTER, MIXIN).enabled());

        // 1-byte mutation -> fail closed
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of("jei", "15.75.0.244"));
        byte[] mutated = realJeiStarterBytes.clone();
        mutated[mutated.length - 1] ^= 0x01;
        HRFixesMixinPlugin.setResourceLookupForTests(path ->
                JEI_STARTER_PATH.equals(path) ? mutated : null);
        assertFalse(HRFixesMixinPlugin.evaluateDecision(JEI_STARTER, MIXIN).enabled());
    }

    @Test
    void enablesJeiStarterMixinForJei1556WithoutWideningFastJeiCancelAndRejectsCrossVersionHashes() {
        // Positive: JEI 15.56.0.205 + exact 15.56 JeiStarter.class bytes -> APPLY
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of(
                "jei", "15.56.0.205",
                "fastjei", "2.5"));
        HRFixesMixinPlugin.setResourceLookupForTests(path ->
                JEI_STARTER_PATH.equals(path) ? realJei1556StarterBytes : null);
        assertTrue(HRFixesMixinPlugin.evaluateDecision(JEI_STARTER, MIXIN).enabled());
        // Boundary: FastJEI 2.5 x JEI 15.56.0.205 must still KEEP (never cancel)
        assertFalse(HRFixesMixinPlugin.evaluateFastJeiTypedItemStackCancel(true).enabled());

        // Cross-version hash mismatch: 15.56.0.205 with 15.75.0.244 bytes -> SKIP
        HRFixesMixinPlugin.setResourceLookupForTests(path ->
                JEI_STARTER_PATH.equals(path) ? realJeiStarterBytes : null);
        assertFalse(HRFixesMixinPlugin.evaluateDecision(JEI_STARTER, MIXIN).enabled());

        // Cross-version hash mismatch: 15.75.0.244 with 15.56.0.205 bytes -> SKIP
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of("jei", "15.75.0.244"));
        HRFixesMixinPlugin.setResourceLookupForTests(path ->
                JEI_STARTER_PATH.equals(path) ? realJei1556StarterBytes : null);
        assertFalse(HRFixesMixinPlugin.evaluateDecision(JEI_STARTER, MIXIN).enabled());

        // 1-byte mutation on 15.56.0.205 -> SKIP
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of("jei", "15.56.0.205"));
        byte[] mutated1556 = realJei1556StarterBytes.clone();
        mutated1556[mutated1556.length - 1] ^= 0x01;
        HRFixesMixinPlugin.setResourceLookupForTests(path ->
                JEI_STARTER_PATH.equals(path) ? mutated1556 : null);
        assertFalse(HRFixesMixinPlugin.evaluateDecision(JEI_STARTER, MIXIN).enabled());
    }

    @Test
    void allSixTargetModJarsDeclareExactAuditedJeiRuntimeFields() throws IOException {
        Path modsDir = Path.of(MODS_PROP);
        Map<String, String> staticJarPrefixes = Map.of(
                "Patchouli", "patchouli-",
                "ArsNouveau", "ars_nouveau-",
                "ExtraSounds", "extrasounds-",
                "FTBLibrary", "ftb-library-",
                "FTBXModCompat", "ftb-xmod-compat-"
        );

        for (JeiRuntimeLeakCleanup.StaticTarget target : JeiRuntimeLeakCleanup.DEFAULT_STATIC_TARGETS) {
            String prefix = staticJarPrefixes.get(target.label());
            assertNotNull(prefix, "Missing jar prefix mapping for " + target.label());
            byte[] bytes = readClassFromModJar(modsDir, prefix, target.className().replace('.', '/') + ".class");
            FieldNode field = findField(bytes, target.fieldName());
            assertNotNull(field, "Missing field " + target.fieldName() + " in " + target.className());
            assertEquals(RUNTIME_DESC, field.desc, "Unexpected descriptor on " + target.className());
            assertTrue((field.access & Opcodes.ACC_STATIC) != 0, target.className() + "#" + target.fieldName() + " must be static");
        }

        for (JeiRuntimeLeakCleanup.InstanceTarget target : JeiRuntimeLeakCleanup.DEFAULT_INSTANCE_TARGETS) {
            byte[] bytes = readClassFromModJar(modsDir, "kubejs-forge-", target.className().replace('.', '/') + ".class");
            FieldNode field = findField(bytes, target.fieldName());
            assertNotNull(field, "Missing field " + target.fieldName() + " in " + target.className());
            assertEquals(RUNTIME_DESC, field.desc, "Unexpected descriptor on " + target.className());
            assertEquals(0, field.access & Opcodes.ACC_STATIC, target.className() + "#" + target.fieldName() + " must be an instance field");
        }
    }

    @Test
    void clearsStaticAndInstanceFieldsSafelyAndSkipsAbsentOrMalformedTargets() {
        DummyStaticHolder.jeiRuntime = new Object();
        DummyInstancePlugin pluginInstance = new DummyInstancePlugin();
        pluginInstance.runtime = new Object();

        List<JeiRuntimeLeakCleanup.StaticTarget> staticTargets = List.of(
                new JeiRuntimeLeakCleanup.StaticTarget("DummyStatic", DummyStaticHolder.class.getName(), "jeiRuntime"),
                new JeiRuntimeLeakCleanup.StaticTarget("AbsentMod", "com.example.nonexistent.AbsentJeiPlugin", "jeiRuntime"),
                new JeiRuntimeLeakCleanup.StaticTarget("MissingField", DummyStaticHolder.class.getName(), "noSuchField")
        );
        List<JeiRuntimeLeakCleanup.InstanceTarget> instanceTargets = List.of(
                new JeiRuntimeLeakCleanup.InstanceTarget("DummyInstance", DummyInstancePlugin.class.getName(), "runtime")
        );

        JeiRuntimeLeakCleanup.CleanupSummary first = JeiRuntimeLeakCleanup.clearLeakedRuntimes(
                List.of("unrelatedPlugin", pluginInstance),
                staticTargets,
                instanceTargets,
                getClass().getClassLoader());

        assertNull(DummyStaticHolder.jeiRuntime);
        assertNull(pluginInstance.runtime);
        assertEquals(2, first.clearedCount());
        assertEquals(4, first.scannedTargets());
        assertEquals(List.of("DummyStatic", "DummyInstance"), first.clearedLabels());
        assertEquals(1, first.errors().size());

        // Second pass when already cleared must be a clean 0-clear no-op
        JeiRuntimeLeakCleanup.CleanupSummary second = JeiRuntimeLeakCleanup.clearLeakedRuntimes(
                List.of(pluginInstance),
                staticTargets,
                instanceTargets,
                getClass().getClassLoader());
        assertEquals(0, second.clearedCount());
        assertTrue(second.clearedLabels().isEmpty());
    }

    private static byte[] readClassFromModJar(Path modsDir, String jarSubstr, String entryPath) throws IOException {
        Path jar;
        try (Stream<Path> stream = Files.list(modsDir)) {
            jar = stream
                    .filter(Files::isRegularFile)
                    .filter(p -> {
                        String lower = p.getFileName().toString().toLowerCase();
                        return lower.endsWith(".jar") && lower.contains(jarSubstr.toLowerCase());
                    })
                    .findFirst()
                    .orElseThrow(() -> new IOException("Missing jar containing " + jarSubstr + " under " + modsDir));
        }
        try (ZipFile zf = new ZipFile(jar.toFile())) {
            ZipEntry entry = zf.getEntry(entryPath);
            assertNotNull(entry, "Missing " + entryPath + " in " + jar);
            return zf.getInputStream(entry).readAllBytes();
        }
    }

    private static FieldNode findField(byte[] classBytes, String fieldName) {
        ClassNode node = new ClassNode();
        new ClassReader(classBytes).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return node.fields.stream().filter(f -> fieldName.equals(f.name)).findFirst().orElse(null);
    }

    private static final class DummyStaticHolder {
        private static Object jeiRuntime;
    }

    private static final class DummyInstancePlugin {
        private Object runtime;
    }
}
