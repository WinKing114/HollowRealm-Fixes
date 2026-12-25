package hollowrealm.performance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

class HRFixesMixinPluginTest {
    private static final String MODS_PROP = System.getProperty(
            "hrfixes.mods",
            "../deps/mods");
    private static final String CLIENT_SRG_PROP = System.getProperty(
            "hrfixes.srg",
            "../deps/libraries/net/minecraft/client/1.20.1-20230612.114412/client-1.20.1-20230612.114412-srg.jar");

    private static final Map<String, byte[]> REAL_CLASSES = new HashMap<>();

    private static final Map<String, String> AUDITED_VERSIONS = Map.ofEntries(
            Map.entry("lodestone", "1.20.1-1.6.4.1"),
            Map.entry("attributeslib", "1.3.7"),
            Map.entry("apotheosis", "7.4.8"),
            Map.entry("jei", "15.57.0.207"),
            Map.entry("l2hostility", "2.5.19"),
            Map.entry("l2damagetracker", "0.4.4"),
            Map.entry("collections_of_optimizations", "6.0.14"),
            Map.entry("structurify", "2.0.43"),
            Map.entry("goety", "2.5.61.1"),
            Map.entry("fancymenu", "3.11.0"),
            Map.entry("celestweaks", "1.0.0"),
            Map.entry("illageandspillage", "1.0.0"),
            Map.entry("esotera", "0.1.0"),
            Map.entry("jade", "11.13.3+forge"),
            Map.entry("modernui", "3.12.0.1"),
            Map.entry("tslatentitystatus", "1.6.6"));

    @BeforeAll
    static void loadRealTargetBytes() throws IOException {
        Path modsDir = Path.of(MODS_PROP);
        Path clientSrg = Path.of(CLIENT_SRG_PROP);
        loadFromJar(modsDir.resolve("ApothicAttributes-1.20.1-1.3.7.jar"),
                "dev/shadowsoffire/attributeslib/client/AttributesLibClient.class");
        loadFromJar(modsDir.resolve("lodestone-1.20.1-1.6.4.1.jar"),
                "team/lodestar/lodestone/mixin/common/attributeslib/AttributeLibClientMixin.class");
        loadFromJar(modsDir.resolve("[神化] Apotheosis-1.20.1-7.4.8.jar"),
                "dev/shadowsoffire/apotheosis/adventure/compat/AdventureJEIPlugin.class");
        loadFromJar(modsDir.resolve("[神化] Apotheosis-1.20.1-7.4.8.jar"),
                "dev/shadowsoffire/apotheosis/adventure/affix/augmenting/AugmentingScreen.class");
        loadFromJar(modsDir.resolve("tslatentitystatus-forge-1.20.1-1.6.6.jar"),
                "net/tslat/tes/api/util/TESClientUtil.class");
        loadFromJar(findJar(modsDir, "jei-1.20.1-forge-"),
                "mezz/jei/library/plugins/vanilla/anvil/SmithingRecipeCategory.class");
        Path jadeJar = findJar(modsDir, "jade-1.20.1-forge-");
        loadFromJar(jadeJar, "snownee/jade/util/JadeFont.class");
        loadFromJar(jadeJar, "snownee/jade/overlay/TooltipRenderer.class");
        loadFromJar(findJar(modsDir, "modernui-forge-1.20.1-"),
                "icyllis/modernui/mc/text/mixin/MixinFontRenderer.class");
        loadFromJar(modsDir.resolve("[莱特兰-恶意] l2hostility-2.5.19.jar"),
                "dev/xkmc/l2hostility/compat/kubejs/LHKJSPlugin.class");
        loadFromNestedJar(modsDir.resolve("[莱特兰-扩充] l2complements-2.6.1.jar"),
                "META-INF/jarjar/l2damagetracker-0.4.4.jar",
                "dev/xkmc/l2damagetracker/contents/attack/AttackEventHandler.class");
        Path goetyJar = modsDir.resolve("[诡厄巫法] goety-2.5.61.1.jar");
        loadFromJar(goetyJar, "com/Polarice3/Goety/common/capabilities/soulenergy/FocusCooldown.class");
        loadFromJar(goetyJar, "com/Polarice3/Goety/utils/SEHelper.class");
        loadFromJar(goetyJar, "com/Polarice3/Goety/utils/MiscCapHelper.class");
        loadFromJar(goetyJar, "com/Polarice3/Goety/utils/LichdomHelper.class");
        loadFromJar(modsDir.resolve("fancymenu_forge_3.11.0_MC_1.20.1.jar"),
                "de/keksuccino/fancymenu/mixin/mixins/common/client/MixinPoseStack.class");
        loadFromJar(modsDir.resolve("celestweaks-beta-0.9.9a.jar"),
                "com/theinvisguy/celestweaks/mixin/legacy/LootTableFillMixin.class");
        loadFromJar(clientSrg, "net/minecraft/client/gui/components/ChatComponent.class");
        loadFromJar(clientSrg, "net/minecraft/client/renderer/GameRenderer.class");
        loadFromJar(clientSrg, "com/mojang/blaze3d/vertex/PoseStack.class");
        loadFromJar(clientSrg, "net/minecraft/world/level/storage/loot/LootParams.class");
        loadFromJar(clientSrg, "net/minecraft/world/entity/ai/attributes/DefaultAttributes.class");
        loadFromJar(clientSrg, "net/minecraft/client/Minecraft.class");
        loadFromJar(clientSrg, "com/mojang/blaze3d/platform/Window.class");
        loadFromJar(clientSrg, "net/minecraft/client/gui/components/EditBox.class");
        loadFromJar(clientSrg, "net/minecraft/client/gui/components/AbstractWidget.class");
        loadFromJar(clientSrg, "net/minecraft/client/gui/screens/ChatScreen.class");
        loadFromJar(clientSrg, "net/minecraft/client/gui/Font.class");
        loadFromJar(clientSrg, "net/minecraft/client/renderer/Rect2i.class");
    }

    private static Path findJar(Path modsDir, String needle) throws IOException {
        try (Stream<Path> files = Files.list(modsDir)) {
            return files
                    .filter(p -> {
                        String name = p.getFileName().toString().toLowerCase();
                        return name.endsWith(".jar") && name.contains(needle.toLowerCase());
                    })
                    .findFirst()
                    .orElseThrow(() -> new IOException("Missing jar containing " + needle + " in " + modsDir));
        }
    }

    private static void loadFromJar(Path jar, String entryName) throws IOException {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            ZipEntry entry = zip.getEntry(entryName);
            if (entry == null) {
                throw new IOException("Missing " + entryName + " in " + jar);
            }
            REAL_CLASSES.put(entryName, zip.getInputStream(entry).readAllBytes());
        }
    }

    private static void loadFromNestedJar(Path outerJar, String innerJarEntry, String entryName) throws IOException {
        try (ZipFile outer = new ZipFile(outerJar.toFile())) {
            ZipEntry inner = outer.getEntry(innerJarEntry);
            if (inner == null) {
                throw new IOException("Missing inner jar " + innerJarEntry + " in " + outerJar);
            }
            try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(outer.getInputStream(inner).readAllBytes()))) {
                ZipEntry e;
                while ((e = zis.getNextEntry()) != null) {
                    if (entryName.equals(e.getName())) {
                        REAL_CLASSES.put(entryName, zis.readAllBytes());
                        return;
                    }
                }
            }
        }
        throw new IOException("Missing nested " + entryName);
    }

    @AfterEach
    void cleanup() {
        HRFixesMixinPlugin.resetVersionCacheForTests();
    }

    @Test
    void enablesAllElevenLiveMixinsAgainstRealInstalledModBytes() {
        HRFixesMixinPlugin.setInstalledVersionsForTests(AUDITED_VERSIONS);
        HRFixesMixinPlugin.setResourceLookupForTests(REAL_CLASSES::get);
        HRFixesMixinPlugin plugin = new HRFixesMixinPlugin();

        assertTrue(plugin.shouldApplyMixin("dev.xkmc.l2hostility.compat.kubejs.LHKJSPlugin",
                "hollowrealm.performance.mixin.KubeJsAttackCacheMixin"));
        assertTrue(plugin.shouldApplyMixin("com.Polarice3.Goety.common.capabilities.soulenergy.FocusCooldown",
                "hollowrealm.performance.mixin.GoetyFocusCooldownMixin"));
        assertTrue(plugin.shouldApplyMixin("com.Polarice3.Goety.utils.SEHelper",
                "hollowrealm.performance.mixin.GoetySEHelperMixin"));
        assertTrue(plugin.shouldApplyMixin("com.Polarice3.Goety.utils.MiscCapHelper",
                "hollowrealm.performance.mixin.GoetyMiscCapHelperMixin"));
        assertTrue(plugin.shouldApplyMixin("com.Polarice3.Goety.utils.LichdomHelper",
                "hollowrealm.performance.mixin.GoetyLichdomHelperMixin"));
        assertTrue(plugin.shouldApplyMixin("dev.shadowsoffire.apotheosis.adventure.compat.AdventureJEIPlugin",
                "hollowrealm.performance.mixin.ApotheosisJeiMixin"));
        assertTrue(plugin.shouldApplyMixin("mezz.jei.library.plugins.vanilla.anvil.SmithingRecipeCategory",
                "hollowrealm.performance.mixin.SocketingJeiLayoutMixin"));
        assertTrue(plugin.shouldApplyMixin("dev.shadowsoffire.attributeslib.client.AttributesLibClient",
                "hollowrealm.performance.mixin.LodestoneTooltipMixin"));
        assertTrue(plugin.shouldApplyMixin("net.minecraft.client.gui.components.ChatComponent",
                "hollowrealm.performance.mixin.ChatLineHeightGuardMixin"));
        assertTrue(plugin.shouldApplyMixin("net.minecraft.client.renderer.GameRenderer",
                "hollowrealm.performance.mixin.FancyMenuGameRendererMixin"));
        assertTrue(plugin.shouldApplyMixin("com.mojang.blaze3d.vertex.PoseStack",
                "hollowrealm.performance.mixin.FancyMenuPoseStackMixin"));
        assertTrue(plugin.shouldApplyMixin("net.minecraft.world.level.storage.loot.LootTable",
                "hollowrealm.performance.mixin.CelestweaksLootTableGuardMixin"));
        assertTrue(plugin.shouldApplyMixin("net.minecraft.client.Minecraft",
                "hollowrealm.performance.mixin.EsoteraScreenScaleMixin"));
        assertTrue(plugin.shouldApplyMixin("net.minecraft.client.gui.Font",
                "hollowrealm.performance.mixin.FontSplitterAccessor"));
        assertTrue(plugin.shouldApplyMixin("snownee.jade.util.JadeFont",
                "hollowrealm.performance.mixin.JadeModernUIFontMixin"));
        assertTrue(plugin.shouldApplyMixin("snownee.jade.overlay.TooltipRenderer",
                "hollowrealm.performance.mixin.JadeTooltipHorizontalClampMixin"));
        assertTrue(plugin.shouldApplyMixin("dev.shadowsoffire.apotheosis.adventure.affix.augmenting.AugmentingScreen",
                "hollowrealm.performance.mixin.ApotheosisAugmentingScreenMixin"));
        assertTrue(plugin.shouldApplyMixin("net.tslat.tes.api.util.TESClientUtil",
                "hollowrealm.performance.mixin.TESModernUITextMixin"));
    }

    @Test
    void restoresAuditedJei1575SocketingWithoutAcceptingDifferentSmithingBytes() throws IOException {
        String category = "mezz.jei.library.plugins.vanilla.anvil.SmithingRecipeCategory";
        String path = category.replace('.', '/') + ".class";
        var versions = new HashMap<>(AUDITED_VERSIONS);
        versions.put("jei", "15.75.0.244");
        HRFixesMixinPlugin.setInstalledVersionsForTests(versions);
        try (ZipFile jar = new ZipFile(findJar(Path.of(MODS_PROP), "jei-1.20.1-forge-15.75.0.244").toFile());
             var stream = jar.getInputStream(jar.getEntry(path))) {
            var bytes = stream.readAllBytes();
            HRFixesMixinPlugin.setResourceLookupForTests(key -> path.equals(key) ? bytes : REAL_CLASSES.get(key));
            assertTrue(HRFixesMixinPlugin.evaluateDecision(category, "SocketingJeiLayoutMixin").enabled());
            assertTrue(HRFixesMixinPlugin.evaluateDecision("dev.shadowsoffire.apotheosis.adventure.compat.AdventureJEIPlugin",
                    "ApotheosisJeiMixin").enabled());
        }
        HRFixesMixinPlugin.setResourceLookupForTests(REAL_CLASSES::get);
        assertFalse(HRFixesMixinPlugin.evaluateDecision(category, "SocketingJeiLayoutMixin").enabled());
    }

    @Test
    void failsClosedWhenVersionsDriftOrRemovedMixinsAreQueriedOrBytesMutate() {
        Map<String, String> drifted = new HashMap<>(AUDITED_VERSIONS);
        drifted.put("jei", "15.99.0.0");
        drifted.put("l2damagetracker", "0.4.99");
        drifted.put("goety", "2.5.99.0");
        drifted.put("fancymenu", "3.9.99");
        drifted.put("jade", "11.99.0+forge");
        drifted.put("modernui", "3.99.0.0");
        drifted.put("apotheosis", "7.99.0");
        drifted.put("tslatentitystatus", "1.99.0");
        HRFixesMixinPlugin.setInstalledVersionsForTests(drifted);
        HRFixesMixinPlugin.setResourceLookupForTests(path -> {
            byte[] raw = REAL_CLASSES.get(path);
            if (raw != null && path.endsWith("AttributesLibClient.class")) {
                byte[] mutated = raw.clone();
                mutated[mutated.length - 1] ^= 0x01;
                return mutated;
            }
            return raw;
        });

        HRFixesMixinPlugin plugin = new HRFixesMixinPlugin();
        assertFalse(plugin.shouldApplyMixin("dev.xkmc.l2hostility.compat.kubejs.LHKJSPlugin",
                "hollowrealm.performance.mixin.KubeJsAttackCacheMixin"));
        assertFalse(plugin.shouldApplyMixin("com.Polarice3.Goety.common.capabilities.soulenergy.FocusCooldown",
                "hollowrealm.performance.mixin.GoetyFocusCooldownMixin"));
        assertFalse(plugin.shouldApplyMixin("com.Polarice3.Goety.utils.SEHelper",
                "hollowrealm.performance.mixin.GoetySEHelperMixin"));
        assertFalse(plugin.shouldApplyMixin("com.Polarice3.Goety.utils.MiscCapHelper",
                "hollowrealm.performance.mixin.GoetyMiscCapHelperMixin"));
        assertFalse(plugin.shouldApplyMixin("com.Polarice3.Goety.utils.LichdomHelper",
                "hollowrealm.performance.mixin.GoetyLichdomHelperMixin"));
        assertFalse(plugin.shouldApplyMixin("dev.shadowsoffire.apotheosis.adventure.compat.AdventureJEIPlugin",
                "hollowrealm.performance.mixin.ApotheosisJeiMixin"));
        assertFalse(plugin.shouldApplyMixin("mezz.jei.library.plugins.vanilla.anvil.SmithingRecipeCategory",
                "hollowrealm.performance.mixin.SocketingJeiLayoutMixin"));
        assertFalse(plugin.shouldApplyMixin("dev.shadowsoffire.attributeslib.client.AttributesLibClient",
                "hollowrealm.performance.mixin.LodestoneTooltipMixin"));
        assertFalse(plugin.shouldApplyMixin("net.minecraft.client.renderer.GameRenderer",
                "hollowrealm.performance.mixin.FancyMenuGameRendererMixin"));
        assertFalse(plugin.shouldApplyMixin("com.mojang.blaze3d.vertex.PoseStack",
                "hollowrealm.performance.mixin.FancyMenuPoseStackMixin"));
        assertFalse(plugin.shouldApplyMixin("net.minecraft.client.gui.Font",
                "hollowrealm.performance.mixin.FontSplitterAccessor"));
        assertFalse(plugin.shouldApplyMixin("snownee.jade.util.JadeFont",
                "hollowrealm.performance.mixin.JadeModernUIFontMixin"));
        assertFalse(plugin.shouldApplyMixin("snownee.jade.overlay.TooltipRenderer",
                "hollowrealm.performance.mixin.JadeTooltipHorizontalClampMixin"));
        assertFalse(plugin.shouldApplyMixin("dev.shadowsoffire.apotheosis.adventure.affix.augmenting.AugmentingScreen",
                "hollowrealm.performance.mixin.ApotheosisAugmentingScreenMixin"));
        assertFalse(plugin.shouldApplyMixin("net.tslat.tes.api.util.TESClientUtil",
                "hollowrealm.performance.mixin.TESModernUITextMixin"));

        // Fingerprint mutation must also fail closed even when versions match
        HRFixesMixinPlugin.resetVersionCacheForTests();
        HRFixesMixinPlugin.setInstalledVersionsForTests(AUDITED_VERSIONS);
        HRFixesMixinPlugin.setResourceLookupForTests(path -> {
            byte[] raw = REAL_CLASSES.get(path);
            if (raw != null && (path.endsWith("FocusCooldown.class") || path.endsWith("MixinPoseStack.class") || path.endsWith("LootTableFillMixin.class")
                    || path.endsWith("JadeFont.class") || path.endsWith("TooltipRenderer.class") || path.endsWith("MixinFontRenderer.class")
                    || path.endsWith("AugmentingScreen.class") || path.endsWith("TESClientUtil.class"))) {
                byte[] mutated = raw.clone();
                mutated[mutated.length - 1] ^= 0x01;
                return mutated;
            }
            return raw;
        });
        HRFixesMixinPlugin mutatedPlugin = new HRFixesMixinPlugin();
        assertFalse(mutatedPlugin.shouldApplyMixin("com.Polarice3.Goety.common.capabilities.soulenergy.FocusCooldown",
                "hollowrealm.performance.mixin.GoetyFocusCooldownMixin"));
        assertFalse(mutatedPlugin.shouldApplyMixin("net.minecraft.client.renderer.GameRenderer",
                "hollowrealm.performance.mixin.FancyMenuGameRendererMixin"));
        assertFalse(mutatedPlugin.shouldApplyMixin("com.mojang.blaze3d.vertex.PoseStack",
                "hollowrealm.performance.mixin.FancyMenuPoseStackMixin"));
        assertFalse(mutatedPlugin.shouldApplyMixin("net.minecraft.world.level.storage.loot.LootTable",
                "hollowrealm.performance.mixin.CelestweaksLootTableGuardMixin"));
        assertFalse(mutatedPlugin.shouldApplyMixin("net.minecraft.client.gui.Font",
                "hollowrealm.performance.mixin.FontSplitterAccessor"));
        assertFalse(mutatedPlugin.shouldApplyMixin("snownee.jade.util.JadeFont",
                "hollowrealm.performance.mixin.JadeModernUIFontMixin"));
        assertFalse(mutatedPlugin.shouldApplyMixin("snownee.jade.overlay.TooltipRenderer",
                "hollowrealm.performance.mixin.JadeTooltipHorizontalClampMixin"));
        assertFalse(mutatedPlugin.shouldApplyMixin("dev.shadowsoffire.apotheosis.adventure.affix.augmenting.AugmentingScreen",
                "hollowrealm.performance.mixin.ApotheosisAugmentingScreenMixin"));
        assertFalse(mutatedPlugin.shouldApplyMixin("net.tslat.tes.api.util.TESClientUtil",
                "hollowrealm.performance.mixin.TESModernUITextMixin"));

        // Removed 1.x mixins must always fail closed
        assertFalse(plugin.shouldApplyMixin("cn.leolezury.eternalstarlight.common.network.SyncAttachmentsPacket",
                "hollowrealm.performance.mixin.AttachmentClientMixin"));
        assertFalse(plugin.shouldApplyMixin("com.k1sak1.goetyawaken.common.entities.ally.illager.SorcererServant",
                "hollowrealm.performance.mixin.SorcererWorldgenRandomMixin"));
        assertFalse(plugin.shouldApplyMixin("com.qiuyue.goetyominous.common.entities.hostile.cultists.Zealot",
                "hollowrealm.performance.mixin.ZealotWorldgenRandomMixin"));
        assertFalse(plugin.shouldApplyMixin("dev.ftb.mods.ftbquests.client.gui.quests.ViewQuestPanel",
                "hollowrealm.performance.mixin.QuestPanelLifecycleMixin"));
    }

    @Test
    void synchronizesLodestoneLambdaAndTransformsFancyMenuPoseStackIdempotently() {
        ClassNode node = new ClassNode();
        new ClassReader(REAL_CLASSES.get("dev/shadowsoffire/attributeslib/client/AttributesLibClient.class")).accept(node, 0);
        MethodNode target = node.methods.stream()
                .filter(m -> "lambda$applyTextFor$6".equals(m.name))
                .findFirst()
                .orElseThrow();
        assertEquals(0, target.access & Opcodes.ACC_SYNCHRONIZED);

        assertTrue(HRFixesMixinPlugin.applyLodestoneSynchronization(node));
        assertTrue((target.access & Opcodes.ACC_SYNCHRONIZED) != 0);
        assertTrue(HRFixesMixinPlugin.applyLodestoneSynchronization(node));
        assertTrue((target.access & Opcodes.ACC_SYNCHRONIZED) != 0);

        ClassWriter cw = new ClassWriter(0);
        node.accept(cw);
        assertTrue(cw.toByteArray().length > 1000);

        // Verify FancyMenu MixinPoseStack postApply transformation against real FancyMenu 3.9.14 bytecode
        ClassNode fmNode = new ClassNode();
        new ClassReader(REAL_CLASSES.get("de/keksuccino/fancymenu/mixin/mixins/common/client/MixinPoseStack.class")).accept(fmNode, 0);
        MethodNode fmCheck = fmNode.methods.stream()
                .filter(m -> "isRenderSystemModelViewStack_FancyMenu".equals(m.name))
                .findFirst()
                .orElseThrow();
        int beforeInsnCount = fmCheck.instructions.size();
        assertTrue(HRFixesMixinPlugin.applyFancyMenuPoseStackGuard(fmNode));
        int afterFirstPassCount = fmCheck.instructions.size();
        assertTrue(afterFirstPassCount > beforeInsnCount);
        // Second pass must be idempotent
        assertTrue(HRFixesMixinPlugin.applyFancyMenuPoseStackGuard(fmNode));
        assertEquals(afterFirstPassCount, fmCheck.instructions.size());

        ClassWriter fmWriter = new ClassWriter(0);
        fmNode.accept(fmWriter);
        assertTrue(fmWriter.toByteArray().length > 5000);

        HRFixesMixinPlugin.setInstalledVersionsForTests(AUDITED_VERSIONS);
        assertTrue(HRFixesMixinPlugin.shouldDisableStructurifyOverlap());
        HRFixesMixinPlugin.resetVersionCacheForTests();
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of("structurify", "2.0.43"));
        assertFalse(HRFixesMixinPlugin.shouldDisableStructurifyOverlap());

        // Verify LootParams.class actually declares SRG m_287267_ (getOptionalParameter)
        ClassNode lpNode = new ClassNode();
        new ClassReader(REAL_CLASSES.get("net/minecraft/world/level/storage/loot/LootParams.class")).accept(lpNode, 0);
        assertTrue(lpNode.methods.stream().anyMatch(m ->
                "m_287267_".equals(m.name)
                        && "(Lnet/minecraft/world/level/storage/loot/parameters/LootContextParam;)Ljava/lang/Object;".equals(m.desc)));

        // Verify Celestweaks LootTableFillMixin optional-parameter rewrite
        ClassNode ctNode = new ClassNode();
        new ClassReader(REAL_CLASSES.get("com/theinvisguy/celestweaks/mixin/legacy/LootTableFillMixin.class")).accept(ctNode, 0);
        assertTrue(HRFixesMixinPlugin.applyCelestweaksLootTableGuard(ctNode));
        MethodNode afterFill = ctNode.methods.stream()
                .filter(m -> m.name.contains("celestweaks$afterFill"))
                .findFirst()
                .orElseThrow();
        boolean hasRequired = false;
        boolean hasBadSrg = false;
        boolean hasOptional = false;
        for (var insn : afterFill.instructions) {
            if (insn instanceof org.objectweb.asm.tree.MethodInsnNode call && "net/minecraft/world/level/storage/loot/LootParams".equals(call.owner)) {
                if ("m_287156_".equals(call.name)) hasRequired = true;
                if ("m_287159_".equals(call.name)) hasBadSrg = true;
                if ("m_287267_".equals(call.name)) hasOptional = true;
            }
        }
        assertFalse(hasRequired);
        assertFalse(hasBadSrg);
        assertTrue(hasOptional);

        // Verify IllageAndSpillage mixin enables against real clientSrg classes
        HRFixesMixinPlugin.setInstalledVersionsForTests(AUDITED_VERSIONS);
        HRFixesMixinPlugin.setResourceLookupForTests(REAL_CLASSES::get);
        HRFixesMixinPlugin plugin230 = new HRFixesMixinPlugin();
        assertTrue(plugin230.shouldApplyMixin("net.minecraft.world.entity.ai.attributes.DefaultAttributes",
                "hollowrealm.performance.mixin.IllageAndSpillageAttributesGuardMixin"));

        // Verify CoO 6.0.8 / 6.0.12 / 6.0.14 Structurify overlap gate
        for (String cooVersion : new String[]{"6.0.8", "6.0.12", "6.0.14"}) {
            HRFixesMixinPlugin.resetVersionCacheForTests();
            HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of(
                    "collections_of_optimizations", cooVersion,
                    "structurify", "2.0.43"));
            assertTrue(HRFixesMixinPlugin.shouldDisableStructurifyOverlap(), "Expected overlap gate enabled for CoO " + cooVersion);
        }

        // Verify EsoteraScreenScaleMixin skips gracefully when esotera is absent
        HRFixesMixinPlugin.resetVersionCacheForTests();
        HRFixesMixinPlugin.setInstalledVersionsForTests(Map.of("goety", "2.5.61.1"));
        HRFixesMixinPlugin.setResourceLookupForTests(REAL_CLASSES::get);
        HRFixesMixinPlugin.Decision noEsotera = HRFixesMixinPlugin.evaluateDecision(
                "net.minecraft.client.Minecraft",
                "hollowrealm.performance.mixin.EsoteraScreenScaleMixin");
        assertFalse(noEsotera.enabled());
        assertFalse(noEsotera.relevant());
    }

    @Test
    void enablesAllThreeJadeMixinsForJade11134AndFailsClosedOnDriftOrUnauditedVersion() throws IOException {
        Map<String, byte[]> lookup = new HashMap<>(REAL_CLASSES);
        String realJade11134 = System.getenv("HR_REAL_JADE_11_13_4");
        if (realJade11134 != null && !realJade11134.isBlank() && Files.isRegularFile(Path.of(realJade11134))) {
            try (ZipFile zf = new ZipFile(realJade11134)) {
                for (String path : new String[]{"snownee/jade/util/JadeFont.class", "snownee/jade/overlay/TooltipRenderer.class"}) {
                    ZipEntry e = zf.getEntry(path);
                    assertTrue(e != null, "Missing " + path + " in " + realJade11134);
                    lookup.put(path, zf.getInputStream(e).readAllBytes());
                }
            }
        }

        Map<String, String> jade11134Versions = new HashMap<>(AUDITED_VERSIONS);
        jade11134Versions.put("jade", "11.13.4+forge");
        HRFixesMixinPlugin.setInstalledVersionsForTests(jade11134Versions);
        HRFixesMixinPlugin.setResourceLookupForTests(lookup::get);
        HRFixesMixinPlugin plugin = new HRFixesMixinPlugin();
        assertTrue(plugin.shouldApplyMixin("net.minecraft.client.gui.Font",
                "hollowrealm.performance.mixin.FontSplitterAccessor"));
        assertTrue(plugin.shouldApplyMixin("snownee.jade.util.JadeFont",
                "hollowrealm.performance.mixin.JadeModernUIFontMixin"));
        assertTrue(plugin.shouldApplyMixin("snownee.jade.overlay.TooltipRenderer",
                "hollowrealm.performance.mixin.JadeTooltipHorizontalClampMixin"));

        // Unaudited Jade 11.13.5+forge must fail closed even with identical class bytes
        HRFixesMixinPlugin.resetVersionCacheForTests();
        Map<String, String> unauditedJade = new HashMap<>(AUDITED_VERSIONS);
        unauditedJade.put("jade", "11.13.5+forge");
        HRFixesMixinPlugin.setInstalledVersionsForTests(unauditedJade);
        HRFixesMixinPlugin.setResourceLookupForTests(lookup::get);
        assertFalse(HRFixesMixinPlugin.evaluateDecision("net.minecraft.client.gui.Font",
                "hollowrealm.performance.mixin.FontSplitterAccessor").enabled());
        assertFalse(HRFixesMixinPlugin.evaluateDecision("snownee.jade.util.JadeFont",
                "hollowrealm.performance.mixin.JadeModernUIFontMixin").enabled());
        assertFalse(HRFixesMixinPlugin.evaluateDecision("snownee.jade.overlay.TooltipRenderer",
                "hollowrealm.performance.mixin.JadeTooltipHorizontalClampMixin").enabled());

        // 1-byte drift on Jade 11.13.4+forge must fail closed
        HRFixesMixinPlugin.resetVersionCacheForTests();
        HRFixesMixinPlugin.setInstalledVersionsForTests(jade11134Versions);
        HRFixesMixinPlugin.setResourceLookupForTests(path -> {
            byte[] raw = lookup.get(path);
            if (raw != null && (path.endsWith("JadeFont.class") || path.endsWith("TooltipRenderer.class"))) {
                byte[] mutated = raw.clone();
                mutated[mutated.length - 1] ^= 0x01;
                return mutated;
            }
            return raw;
        });
        assertFalse(HRFixesMixinPlugin.evaluateDecision("net.minecraft.client.gui.Font",
                "hollowrealm.performance.mixin.FontSplitterAccessor").enabled());
        assertFalse(HRFixesMixinPlugin.evaluateDecision("snownee.jade.util.JadeFont",
                "hollowrealm.performance.mixin.JadeModernUIFontMixin").enabled());
        assertFalse(HRFixesMixinPlugin.evaluateDecision("snownee.jade.overlay.TooltipRenderer",
                "hollowrealm.performance.mixin.JadeTooltipHorizontalClampMixin").enabled());
    }
}
