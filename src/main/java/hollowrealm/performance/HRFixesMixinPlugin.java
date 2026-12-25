package hollowrealm.performance;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.loading.LoadingModList;
import net.minecraftforge.fml.loading.moddiscovery.ModInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LocalVariableNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

public final class HRFixesMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOG = LogManager.getLogger("HR Fixes");

    private static final List<String> LODESTONE = List.of("1.20.1-1.6.4.1");
    private static final List<String> ATTRIBUTESLIB = List.of("1.3.7");
    private static final List<String> APOTHEOSIS = List.of("7.4.8");
    private static final List<String> JEI = List.of("15.56.0.205", "15.57.0.207", "15.75.0.244");
    private static final List<String> COO_OVERLAP = List.of("4.6", "5.5", "6.0.6", "6.0.8", "6.0.12", "6.0.14", "6.5");
    private static final List<String> STRUCTURIFY = List.of("2.0.42", "2.0.43");
    private static final List<String> L2HOSTILITY = List.of("2.5.19");
    private static final List<String> L2DAMAGETRACKER = List.of("0.4.4");
    private static final List<String> GOETY = List.of("2.5.60.5", "2.5.60.6", "2.5.61.1");
    private static final List<String> FANCYMENU = List.of("3.9.14", "3.11.0");
    private static final List<String> CELESTWEAKS = List.of("1.0.0");
    private static final List<String> JADE = List.of("11.13.3+forge", "11.13.4+forge");
    private static final List<String> MODERNUI = List.of("3.12.0.1");
    private static final List<String> FASTJEI_TYPED_STACK = List.of("2.4", "2.5");
    private static final List<String> JEI_TYPED_STACK = List.of("15.75.0.244");
    private static final List<String> JEI_LEAK_CLEANUP = List.of("15.56.0.205", "15.75.0.244");
    private static final List<String> IRONS_SPELLBOOKS = List.of("1.20.1-3.16.4", "1.20.1-3.16.5");
    private static final List<String> TES = List.of("1.6.6");
    private static final String ENIGMATIC_ADDONS = "auviotre.enigmatic.addon.EnigmaticAddons";
    private static final String ENIGMATIC_INPUT = "auviotre.enigmatic.addon.contents.brewing.AddonBrewingRecipe";
    private static final String ENIGMATIC_LEGACY_BREW = "com/aizistral/enigmaticlegacy/brewing/AbstractBrewingRecipe.class";

    private static final String L2_KUBEJS_PLUGIN = "dev.xkmc.l2hostility.compat.kubejs.LHKJSPlugin";
    private static final String L2_KUBEJS_PLUGIN_PATH = "dev/xkmc/l2hostility/compat/kubejs/LHKJSPlugin.class";
    private static final String L2_KUBEJS_PLUGIN_SHA256 = "b32703b98f588d6fb49adc976b7d599f32f48c00a908e30531f5e4b65547161f";
    private static final String L2_ATTACK_EVENT_HANDLER = "dev.xkmc.l2damagetracker.contents.attack.AttackEventHandler";
    private static final String L2_ATTACK_EVENT_HANDLER_PATH = "dev/xkmc/l2damagetracker/contents/attack/AttackEventHandler.class";
    private static final String L2_ATTACK_EVENT_HANDLER_SHA256 = "f662ae8e993946d354f4a709d6526818fe6e82bb7d21fe776415c61c14f6a090";
    private static final String L2_REMOVE_IF = "(Ljava/util/function/Predicate;)Z";

    private static final String CHAT_COMPONENT = "net.minecraft.client.gui.components.ChatComponent";
    private static final String CHAT_RENDER = "(Lnet/minecraft/client/gui/GuiGraphics;III)V";

    private static final String TOOLTIP_TARGET = "dev.shadowsoffire.attributeslib.client.AttributesLibClient";
    private static final String TOOLTIP_METHOD = "lambda$applyTextFor$6";
    private static final String TOOLTIP_DESCRIPTOR = "(Ljava/util/Map;Lnet/minecraft/world/entity/ai/attributes/Attribute;Lnet/minecraft/world/entity/ai/attributes/AttributeModifier;)V";
    private static final String TOOLTIP_CLASS_SHA256 = "a3aebc9f96f6d549a017dd038671bd0cc6abfb93e861c16bfe4e8ed6be8765eb";
    private static final String LODESTONE_MIXIN_CLASS_SHA256 = "e6fa7b392a31ab6e772f0b2bfde34bb7ca32d95c9884f8065ccf121940e544c2";
    private static final String ATTRIBUTESLIB_CLIENT = "dev/shadowsoffire/attributeslib/client/AttributesLibClient.class";
    private static final String LODESTONE_MIXIN_CLASS = "team/lodestar/lodestone/mixin/common/attributeslib/AttributeLibClientMixin.class";

    private static final String SMITHING_CATEGORY = "mezz.jei.library.plugins.vanilla.anvil.SmithingRecipeCategory";
    private static final String SMITHING_SET_RECIPE = "(Lmezz/jei/api/gui/builder/IRecipeLayoutBuilder;Lnet/minecraft/world/item/crafting/SmithingRecipe;Lmezz/jei/api/recipe/IFocusGroup;)V";
    private static final String SLOT_BUILDER = "Lmezz/jei/api/gui/builder/IRecipeSlotBuilder;";
    private static final String ADVENTURE_JEI_PLUGIN = "dev.shadowsoffire.apotheosis.adventure.compat.AdventureJEIPlugin";
    private static final String REGISTER_VANILLA_EXTENSIONS = "(Lmezz/jei/api/registration/IVanillaCategoryExtensionRegistration;)V";

    private static final String GOETY_FOCUS_COOLDOWN = "com.Polarice3.Goety.common.capabilities.soulenergy.FocusCooldown";
    private static final String GOETY_FOCUS_COOLDOWN_SHA256 = "586c48cedf265e652db8bed56cc27a2e7a7f61dcf3266985bdc76be19e107aaf";

    private static final String GOETY_SE_HELPER = "com.Polarice3.Goety.utils.SEHelper";
    private static final String GOETY_SE_HELPER_SHA256 = "c575d7a0d43c97f985571b8af067108748a2f1062b040340954a5543ef1ef3b1";

    private static final String GOETY_MISC_HELPER = "com.Polarice3.Goety.utils.MiscCapHelper";
    private static final String GOETY_MISC_HELPER_SHA256 = "593b43afb9d4bdd95bdeb3aed1878b6127596a1adaf7275952e872c621f5d3b0";

    private static final String GOETY_LICHDOM_HELPER = "com.Polarice3.Goety.utils.LichdomHelper";
    private static final String GOETY_LICHDOM_HELPER_SHA256 = "9d0da14362a49b0ff270e231796442e018f82ceb21cb75a6cf6b2d25f3020d45";

    private static final String GAME_RENDERER = "net.minecraft.client.renderer.GameRenderer";
    private static final String POSE_STACK = "com.mojang.blaze3d.vertex.PoseStack";
    private static final String FANCYMENU_POSE_STACK_MIXIN_PATH = "de/keksuccino/fancymenu/mixin/mixins/common/client/MixinPoseStack.class";
    private static final String FANCYMENU_POSE_STACK_MIXIN_SHA256 = "d37c2213a9a87d48217fbb4e420659e289bc7820fe1de015b033ad6b2aa03f78";
    private static final String FANCYMENU_MODEL_VIEW_CHECK = "isRenderSystemModelViewStack_FancyMenu";
    private static final String FANCYMENU_GUARD_OWNER = "hollowrealm/performance/FancyMenuPoseStackGuard";
    private static final String FANCYMENU_GUARD_METHOD = "shouldSkipPoseStackTracking";

    private static final String LOOT_TABLE = "net.minecraft.world.level.storage.loot.LootTable";
    private static final String LOOT_PARAMS = "net.minecraft.world.level.storage.loot.LootParams";
    private static final String CELESTWEAKS_LOOT_MIXIN_PATH = "com/theinvisguy/celestweaks/mixin/legacy/LootTableFillMixin.class";
    private static final String CELESTWEAKS_LOOT_MIXIN_SHA256 = "f2cda0c506d45aa44cc5c675465ba7cdfc0c2584098e71670c8606bb071ef4e5";
    private static final String LOOT_PARAMS_OWNER = "net/minecraft/world/level/storage/loot/LootParams";
    private static final String LOOT_PARAMS_GET_REQUIRED = "m_287156_";
    private static final String LOOT_PARAMS_GET_OPTIONAL = "m_287267_";
    private static final String LOOT_PARAMS_GET_DESC = "(Lnet/minecraft/world/level/storage/loot/parameters/LootContextParam;)Ljava/lang/Object;";
    private static final String COO_FANCYMENU_POSESTACK_CLASS = "com/misanthropy/collections_of_optimizations/mixin/fancymenu/MixinGuiGraphicsPoseStack.class";
    private static final String DEFAULT_ATTRIBUTES = "net.minecraft.world.entity.ai.attributes.DefaultAttributes";
    private static final String MINECRAFT_CLIENT = "net.minecraft.client.Minecraft";
    private static final String BLAZE_WINDOW = "com.mojang.blaze3d.platform.Window";
    private static final String MC_FONT = "net.minecraft.client.gui.Font";
    private static final String MC_RECT2I = "net.minecraft.client.renderer.Rect2i";
    private static final String JADE_FONT = "snownee.jade.util.JadeFont";
    private static final String JADE_FONT_PATH = "snownee/jade/util/JadeFont.class";
    private static final String JADE_FONT_SHA256 = "e6d49926ba3f1d7dbabe91e17dc97e635b769c0e22f822a306d2c0ce4059f4e7";
    private static final Map<String, String> JADE_FONT_SHA256_BY_VERSION = Map.of(
            "11.13.3+forge", JADE_FONT_SHA256,
            "11.13.4+forge", JADE_FONT_SHA256);
    private static final String JADE_TOOLTIP_RENDERER = "snownee.jade.overlay.TooltipRenderer";
    private static final String JADE_TOOLTIP_RENDERER_PATH = "snownee/jade/overlay/TooltipRenderer.class";
    private static final String JADE_TOOLTIP_RENDERER_SHA256 = "77a4c79d7a50eb2817fe493500bc6e59339b29b935f36214aef2be082b76cec8";
    private static final Map<String, String> JADE_TOOLTIP_RENDERER_SHA256_BY_VERSION = Map.of(
            "11.13.3+forge", JADE_TOOLTIP_RENDERER_SHA256,
            "11.13.4+forge", JADE_TOOLTIP_RENDERER_SHA256);
    private static final String MODERNUI_FONT_MIXIN_PATH = "icyllis/modernui/mc/text/mixin/MixinFontRenderer.class";
    private static final String MODERNUI_FONT_MIXIN_SHA256 = "9d23a124a5b7be084778dba9c0d5b157faa2ab536ab3184aa4e5f3b42d45d551";
    private static final String FASTJEI_TYPED_STACK_MIXIN_PATH = "com/misanthropy/fastjei/gen3/mixin/TypedItemStackMixin.class";
    private static final String FASTJEI_TYPED_STACK_MIXIN_SHA256 = "51d916e9e19c5f184ba9a848dd92a0183aae8bd1f6ce09a802d2bd392c79d869";
    private static final String JEI_STARTER = "mezz.jei.library.startup.JeiStarter";
    private static final String JEI_STARTER_PATH = "mezz/jei/library/startup/JeiStarter.class";
    private static final String JEI_STARTER_SHA256_15_56 = "50e3d1de05aac343be71d39b070221a214a7258c0bc0b0936b3571029efd2f9f";
    private static final String JEI_STARTER_SHA256_15_75 = "09d99395050f830d3ea650617c3104a5ab051b8c1d1a08ee7dc6374def903c07";
    private static final Map<String, String> JEI_STARTER_SHA256_BY_VERSION = Map.of(
            "15.56.0.205", JEI_STARTER_SHA256_15_56,
            "15.75.0.244", JEI_STARTER_SHA256_15_75);
    private static final String ARCANE_ANVIL_JEI_RECIPE = "io.redspace.ironsspellbooks.jei.ArcaneAnvilJeiRecipe";
    private static final String ARCANE_ANVIL_JEI_RECIPE_PATH = "io/redspace/ironsspellbooks/jei/ArcaneAnvilJeiRecipe.class";
    private static final String ARCANE_ANVIL_JEI_RECIPE_SHA256_3_16_4 = "a26d43a71ac936d98cd8528293a9b9b58e946b3e104b094819cb7f1dea6d4bb9";
    private static final String ARCANE_ANVIL_JEI_RECIPE_SHA256_3_16_5 = "211592bf8c61d4c40fc9559d30dd8f1192f1ef0061a302ce66c983b2dfea7d14";
    private static final Map<String, String> ARCANE_ANVIL_JEI_RECIPE_SHA256_BY_VERSION = Map.of(
            "1.20.1-3.16.4", ARCANE_ANVIL_JEI_RECIPE_SHA256_3_16_4,
            "1.20.1-3.16.5", ARCANE_ANVIL_JEI_RECIPE_SHA256_3_16_5);
    private static final String ARCANE_ANVIL_RECIPE_MAKER_PATH = "io/redspace/ironsspellbooks/jei/ArcaneAnvilRecipeMaker.class";
    private static final String ARCANE_ANVIL_RECIPE_MAKER_SHA256_3_16_4 = "d4f840876270740a1510a2e8c1348bd02e0b634e96fb213aa3787521ac0dc41b";
    private static final String ARCANE_ANVIL_RECIPE_MAKER_SHA256_3_16_5 = "9d53a2182690d1f94e271a4df53f2b31c81b745885438592bdb7f1cf0b18335f";
    private static final Map<String, String> ARCANE_ANVIL_RECIPE_MAKER_SHA256_BY_VERSION = Map.of(
            "1.20.1-3.16.4", ARCANE_ANVIL_RECIPE_MAKER_SHA256_3_16_4,
            "1.20.1-3.16.5", ARCANE_ANVIL_RECIPE_MAKER_SHA256_3_16_5);
    private static final String ARCANE_ANVIL_IMBUE_HANDLER_PATH = "io/redspace/ironsspellbooks/jei/ArcaneAnvilImbueHandler.class";
    private static final String ARCANE_ANVIL_IMBUE_HANDLER_SHA256_3_16_5 = "58a5249801c1f998c348b8567e96794d07ce3cc002d4112c6faeb2aba55d8810";
    private static final String APOTH_AUGMENTING_SCREEN = "dev.shadowsoffire.apotheosis.adventure.affix.augmenting.AugmentingScreen";
    private static final String APOTH_AUGMENTING_SCREEN_PATH = "dev/shadowsoffire/apotheosis/adventure/affix/augmenting/AugmentingScreen.class";
    private static final String APOTH_AUGMENTING_SCREEN_SHA256 = "3aee77a60b4f0ae69102c1b0702dac4239a49d93d5eefcdc8e5e8bffad5bf0fd";
    private static final String TES_CLIENT_UTIL = "net.tslat.tes.api.util.TESClientUtil";
    private static final String TES_CLIENT_UTIL_PATH = "net/tslat/tes/api/util/TESClientUtil.class";
    private static final String TES_CLIENT_UTIL_SHA256 = "7bab67a71cf8afc0c0d017ebff691b0b20f496594458891a48884bd97e87ebba";

    private static final ResourceLookup DEFAULT_LOOKUP = path -> {
        try (InputStream stream = MixinService.getService().getResourceAsStream(path)) {
            return stream == null ? null : stream.readAllBytes();
        }
    };

    private static volatile Map<String, String> installedVersions;
    private static volatile ResourceLookup resourceLookup = DEFAULT_LOOKUP;
    private static final Set<String> LOGGED_OVERLAP_GATE = ConcurrentHashMap.newKeySet();
    private static final Set<String> LOGGED_FASTJEI_CANCEL = ConcurrentHashMap.newKeySet();
    private static volatile Boolean fastJeiCancelToggleOverrideForTests;

    private final Map<String, Decision> decisions = new ConcurrentHashMap<>();

    @FunctionalInterface
    interface ResourceLookup {
        byte[] load(String path) throws IOException;
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    private static Map<String, String> versions() {
        Map<String, String> cached = installedVersions;
        if (cached != null) {
            return cached;
        }
        LoadingModList modList = LoadingModList.get();
        if (modList == null) {
            return Map.of();
        }
        Map<String, String> collected = new LinkedHashMap<>();
        for (ModInfo info : modList.getMods()) {
            collected.put(info.getModId(), info.getVersion().toString());
        }
        if (!collected.isEmpty()) {
            installedVersions = Map.copyOf(collected);
        }
        return collected;
    }

    private static Gate gate(String modId, List<String> allowedVersions) {
        String version = versions().get(modId);
        if (version == null) {
            return new Gate(modId + " is not installed", false);
        }
        if (allowedVersions.contains(version)) {
            return null;
        }
        return new Gate(modId + " " + version + " is not audited (expected " + String.join(" / ", allowedVersions) + ")", true);
    }

    private static Gate firstGate(Gate... gates) {
        for (Gate gate : gates) {
            if (gate != null) {
                return gate;
            }
        }
        return null;
    }

    private static Decision skip(Gate gate) {
        return new Decision(false, gate.problem(), gate.relevant());
    }

    private static Decision apply(String reason) {
        return new Decision(true, reason, false);
    }

    public static boolean shouldDisableStructurifyOverlap() {
        Gate cooGate = gate("collections_of_optimizations", COO_OVERLAP);
        Gate structurifyGate = gate("structurify", STRUCTURIFY);
        boolean disable = cooGate == null && structurifyGate == null;
        if (LOGGED_OVERLAP_GATE.add(String.valueOf(disable))) {
            if (disable) {
                LOG.info("CoO/Structurify overlap gate: disabling CoO's Structurify overlap mixin for {} x {}",
                        versions().get("collections_of_optimizations"), versions().get("structurify"));
            } else {
                LOG.info("CoO/Structurify overlap gate: keeping CoO mixins ({}; {})",
                        cooGate == null ? "CoO audited" : cooGate.problem(),
                        structurifyGate == null ? "Structurify audited" : structurifyGate.problem());
            }
        }
        return disable;
    }

    private static final Pattern CANCEL_FASTJEI_LINE = Pattern.compile(
            "^\\s*cancelFastJeiTypedItemStackMixin\\s*=\\s*(true|false)\\b.*$");

    static boolean readCancelFastJeiConfig() {
        try {
            return readCancelFastJeiConfig(FMLPaths.CONFIGDIR.get());
        } catch (Throwable ignored) {
            return true;
        }
    }

    static boolean readCancelFastJeiConfig(Path configDir) {
        if (configDir == null) {
            return true;
        }
        Path cfg = configDir.resolve("hollowrealm-fixes-client.toml");
        if (!Files.isRegularFile(cfg)) {
            return true;
        }
        try {
            for (String line : Files.readAllLines(cfg, StandardCharsets.UTF_8)) {
                String clean = (!line.isEmpty() && line.charAt(0) == '\uFEFF') ? line.substring(1) : line;
                Matcher matcher = CANCEL_FASTJEI_LINE.matcher(clean);
                if (matcher.matches()) {
                    return Boolean.parseBoolean(matcher.group(1));
                }
            }
        } catch (IOException ignored) {
            return true;
        }
        return true;
    }

    static boolean shouldCancelFastJeiTypedItemStackMixin(List<String> targetClassNames) {
        Boolean override = fastJeiCancelToggleOverrideForTests;
        boolean configEnabled = override != null ? override : readCancelFastJeiConfig();
        Decision decision = evaluateFastJeiTypedItemStackCancel(configEnabled);
        String logKey = decision.enabled() + "|" + decision.reason();
        if (LOGGED_FASTJEI_CANCEL.add(logKey)) {
            if (decision.enabled()) {
                LOG.info("CANCEL {} -> {} ({})", FastJeiTypedItemStackCanceller.TARGET_MIXIN, targetClassNames, decision.reason());
            } else if (decision.relevant()) {
                LOG.warn("KEEP {} -> {}: {}", FastJeiTypedItemStackCanceller.TARGET_MIXIN, targetClassNames, decision.reason());
            } else {
                LOG.info("KEEP {} -> {}: {}", FastJeiTypedItemStackCanceller.TARGET_MIXIN, targetClassNames, decision.reason());
            }
        }
        return decision.enabled();
    }

    static Decision evaluateFastJeiTypedItemStackCancel(boolean configEnabled) {
        if (!configEnabled) {
            return new Decision(false, "disabled by hollowrealm-fixes-client.toml (cancelFastJeiTypedItemStackMixin=false)", false);
        }
        Gate modGate = firstGate(gate("fastjei", FASTJEI_TYPED_STACK), gate("jei", JEI_TYPED_STACK));
        if (modGate != null) {
            return skip(modGate);
        }
        if (!fingerprint(FASTJEI_TYPED_STACK_MIXIN_PATH, FASTJEI_TYPED_STACK_MIXIN_SHA256)) {
            return new Decision(false, "FastJEI TypedItemStackMixin.class fingerprint changed; re-audit before cancelling", true);
        }
        return apply("audited FastJEI 2.4/2.5 x JEI 15.75.0.244 TypedItemStackMixin fingerprint; restoring JEI expiring cache");
    }

    static void setFastJeiCancelToggleForTests(Boolean enabled) {
        fastJeiCancelToggleOverrideForTests = enabled;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        String key = targetClassName + "|" + mixinClassName;
        Decision decision = this.decisions.get(key);
        if (decision == null) {
            Decision computed = decide(targetClassName, mixinClassName);
            Decision existing = this.decisions.putIfAbsent(key, computed);
            if (existing == null) {
                decision = computed;
                logDecision(targetClassName, mixinClassName, decision);
            } else {
                decision = existing;
            }
        }
        return decision.enabled();
    }

    private static void logDecision(String targetClassName, String mixinClassName, Decision decision) {
        String shortMixin = simpleName(mixinClassName);
        if (decision.enabled()) {
            LOG.info("APPLY {} -> {} ({})", shortMixin, targetClassName, decision.reason());
        } else if (decision.relevant()) {
            LOG.warn("SKIP {} -> {}: {}", shortMixin, targetClassName, decision.reason());
        } else {
            LOG.info("SKIP {} -> {}: {}", shortMixin, targetClassName, decision.reason());
        }
    }

    static Decision evaluateDecision(String targetClassName, String mixinClassName) {
        return decide(targetClassName, mixinClassName);
    }

    private static Decision decide(String targetClassName, String mixinClassName) {
        try {
            return gate(targetClassName, mixinClassName);
        } catch (RuntimeException ex) {
            LOG.error("Compatibility gate failed for {} -> {}; skipping this patch", mixinClassName, targetClassName, ex);
            return new Decision(false, "gate error: " + ex, true);
        }
    }

    private static Decision gate(String targetClassName, String mixinClassName) {
        return switch (simpleName(mixinClassName)) {
            case "CoreDataFixesEffectiveResourcesMixin" -> "net.minecraft.server.packs.resources.MultiPackResourceManager".equals(targetClassName)
                    ? apply("audit effective server data pack resources") : new Decision(false, "unexpected resource manager target", true);
            case "RoacwEmptyTagMixin" -> historicalGate(targetClassName, "net.minecraft.tags.TagLoader", "roacw", "1.2.4", null, null);
            case "GoetyRefreshOverlayPackMixin" -> historicalGate(targetClassName, "com.chronaljade.client.OverlayPackFinder",
                    "goety_refresh", "1.14-hotfix-2", "com/chronaljade/client/OverlayPackFinder.class",
                    "95d4b76574bbb1fa76b7308d0b27a9baa5fedc6e61236d048cee0d99da99efe6");
            case "FeaturifyTFCommandsMixin" -> historicalPreloadGate(targetClassName, true);
            case "BalmWorldGenNullServerGuardMixin" -> historicalPreloadGate(targetClassName, false);
            case "LodestoneTooltipMixin" -> lodestone(targetClassName);
            case "ApotheosisJeiMixin" -> apotheosisJei(targetClassName);
            case "SocketingJeiLayoutMixin" -> socketingLayout(targetClassName);
            case "KubeJsAttackCacheMixin" -> l2KubeJsCache(targetClassName);
            case "ChatLineHeightGuardMixin" -> chatLineHeight(targetClassName);
            case "GoetyFocusCooldownMixin" -> goetyFocusCooldown(targetClassName);
            case "GoetySEHelperMixin" -> goetySeHelper(targetClassName);
            case "GoetyMiscCapHelperMixin" -> goetyMiscCapHelper(targetClassName);
            case "GoetyLichdomHelperMixin" -> goetyLichdomHelper(targetClassName);
            case "FancyMenuGameRendererMixin" -> fancyMenuGameRenderer(targetClassName);
            case "FancyMenuPoseStackMixin" -> fancyMenuPoseStack(targetClassName);
            case "CelestweaksLootTableGuardMixin" -> celestweaksLootTableGuard(targetClassName);
            case "IllageAndSpillageAttributesGuardMixin" -> illageAndSpillageAttributesGuard(targetClassName);
            case "EsoteraScreenScaleMixin" -> esoteraScreenScale(targetClassName);
            case "FontSplitterAccessor" -> jadeFontGate(targetClassName, MC_FONT,
                    "audited Jade 11.13.3/11.13.4+forge x ModernUI 3.12.0.1 FontSplitterAccessor gate");
            case "JadeModernUIFontMixin" -> jadeFontGate(targetClassName, JADE_FONT,
                    "audited JadeFont/ModernUI MixinFontRenderer pair and fingerprints");
            case "JadeTooltipHorizontalClampMixin" -> jadeTooltipHorizontalClamp(targetClassName);
            case "JeiRuntimeLeakCleanupMixin" -> jeiRuntimeLeakCleanup(targetClassName);
            case "ArcaneAnvilJeiRecipeMixin" -> arcaneAnvilJeiRecipe(targetClassName);
            case "ApotheosisAugmentingScreenMixin" -> apotheosisAugmentingScreen(targetClassName);
            case "TESModernUITextMixin" -> tesModernUiText(targetClassName);
            case "DeferredEnigmaticAddonsMixin", "ExactEnigmaticPotionInputMixin" ->
                    enigmaticBrewing(targetClassName, simpleName(mixinClassName));
            default -> new Decision(false, "no audited gate for this mixin", true);
        };
    }

    private static Decision historicalPreloadGate(String target, boolean commands) {
        Gate featurify = gate("featurify", List.of("2.0.17"));
        if (featurify != null) return skip(featurify);
        if (!fingerprint("com/faboslav/featurify/common/registry/RegistryManagerProvider.class",
                "6a7470dbcc20a932ee06ec7fd47394d6c7bac9ef50bfb9989236d17abf9a8566")) {
            return new Decision(false, "Featurify registry preload fingerprint changed", true);
        }
        if (commands) return historicalGate(target, "net.minecraft.server.ServerFunctionLibrary", "twilightforest", "4.3.2508",
                "twilightforest/command/TFCommand.class", "a585d6eab4fb82709ce260289ec8ba3c77ac2d40125bf8df370f8089d7d9edea");
        if (!fingerprint("com/faboslav/featurify/forge/platform/ForgeBiomeModifications.class",
                "d8040239dfc3ae6338ead48cad0c4a640f0b614ed4c622a57a4e84b9e7b05790")) {
            return new Decision(false, "Featurify biome preload call fingerprint changed", true);
        }
        return historicalGate(target, "net.blay09.mods.balm.forge.world.ForgeBalmWorldGen", "balm", "7.3.44",
                "net/blay09/mods/balm/forge/world/ForgeBalmWorldGen.class", "da842d64031f8dc58ffe99f6d4637d532c84c5d301033626dd6bfa34f91e971f");
    }

    private static Decision historicalGate(String target, String expected, String mod, String version, String path, String sha) {
        if (!expected.equals(target)) return new Decision(false, "unexpected historical compatibility target", true);
        Gate modGate = gate(mod, List.of(version));
        if (modGate != null) return skip(modGate);
        if (path != null && !fingerprint(path, sha)) return new Decision(false, mod + " class fingerprint changed", true);
        return apply("audited " + mod + " " + version + " compatibility");
    }

    private static Decision enigmaticBrewing(String target, String mixin) {
        String expected = mixin.equals("DeferredEnigmaticAddonsMixin") ? ENIGMATIC_ADDONS : ENIGMATIC_INPUT;
        if (!expected.equals(target)) return new Decision(false, "unexpected brewing target", true);
        if (versions().containsKey("hr_brew_compat")) {
            return new Decision(false, "standalone brewing patch is installed; leaving it as sole owner", false);
        }
        Gate pair = firstGate(gate("enigmaticlegacy", List.of("2.30.1")), gate("enigmaticaddons", List.of("1.2.7")));
        if (pair != null) return skip(pair);
        // Both fixes were validated as one feature. Fail closed together if either input changes.
        if (!fingerprint(ENIGMATIC_LEGACY_BREW, "c198432ebf8b2cd8f09393f7cbc3925fa4faf95085327202205b152fa783f37b")
                || !fingerprint(ENIGMATIC_ADDONS.replace('.', '/') + ".class", "63104999fa6997b298fbb629bd6d661d5e0c14b211d234ee42ba262b983f1fd1")
                || !fingerprint(ENIGMATIC_INPUT.replace('.', '/') + ".class", "b1f59b1a58bfece9035302039c10a08f8301083544e2139032fd5784a7c96f1b")) {
            return new Decision(false, "Enigmatic brewing class fingerprint changed", true);
        }
        return apply("audited Enigmatic Legacy 2.30.1 and Enigmatic Addons 1.2.7 brewing compatibility");
    }

    private static Decision lodestone(String targetClassName) {
        if (!TOOLTIP_TARGET.equals(targetClassName)) {
            return new Decision(false, "unexpected target class", true);
        }
        Gate modGate = firstGate(gate("lodestone", LODESTONE), gate("attributeslib", ATTRIBUTESLIB));
        if (modGate != null) {
            return skip(modGate);
        }
        if (!fingerprint(ATTRIBUTESLIB_CLIENT, TOOLTIP_CLASS_SHA256)) {
            return new Decision(false, "AttributesLibClient.class fingerprint changed; re-audit before enabling", true);
        }
        if (!fingerprint(LODESTONE_MIXIN_CLASS, LODESTONE_MIXIN_CLASS_SHA256)) {
            return new Decision(false, "Lodestone AttributeLibClientMixin.class fingerprint changed; re-audit before enabling", true);
        }
        return apply("audited Lodestone/AttributesLib pair and fingerprints");
    }

    private static Decision apotheosisJei(String targetClassName) {
        Gate modGate = firstGate(gate("apotheosis", APOTHEOSIS), gate("jei", JEI));
        if (modGate != null) {
            return skip(modGate);
        }
        if (!ADVENTURE_JEI_PLUGIN.equals(targetClassName)) {
            return new Decision(false, "unexpected target class", true);
        }
        ClassNode node = readClass(targetClassName, ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG | ClassReader.SKIP_CODE);
        if (node == null) {
            return new Decision(false, "AdventureJEIPlugin class bytes are missing or unreadable", true);
        }
        if (node.methods.stream().anyMatch(m -> "registerVanillaCategoryExtensions".equals(m.name) && REGISTER_VANILLA_EXTENSIONS.equals(m.desc))) {
            return new Decision(false, "AdventureJEIPlugin already registers vanilla category extensions", true);
        }
        return apply("audited Apotheosis JEI plugin without socketing extension");
    }

    private static Decision socketingLayout(String targetClassName) {
        Gate modGate = firstGate(gate("apotheosis", APOTHEOSIS), gate("jei", JEI));
        if (modGate != null) {
            return skip(modGate);
        }
        if (!SMITHING_CATEGORY.equals(targetClassName)) {
            return new Decision(false, "unexpected target class", true);
        }
        if ("15.75.0.244".equals(versions().get("jei")) && !fingerprint(SMITHING_CATEGORY.replace('.', '/') + ".class",
                "06ee78521327d6b1ad2d6caaf27e70be434372e5d772f151348e76175f7e36d3")) {
            return new Decision(false, "JEI 15.75 smithing fingerprint changed", true);
        }
        if (!hasMethod(targetClassName, "setRecipe", SMITHING_SET_RECIPE)) {
            return new Decision(false, "SmithingRecipeCategory.setRecipe signature changed", true);
        }
        if (!hasSmithingLocals(targetClassName)) {
            return new Decision(false, "SmithingRecipeCategory.setRecipe local layout changed", true);
        }
        return apply("audited JEI smithing layout and local capture");
    }

    private static Decision l2KubeJsCache(String targetClassName) {
        Gate modGate = firstGate(gate("l2hostility", L2HOSTILITY), gate("l2damagetracker", L2DAMAGETRACKER));
        if (modGate != null) {
            return skip(modGate);
        }
        if (!L2_KUBEJS_PLUGIN.equals(targetClassName)) {
            return new Decision(false, "unexpected target class", true);
        }
        if (!fingerprint(L2_KUBEJS_PLUGIN_PATH, L2_KUBEJS_PLUGIN_SHA256)) {
            return new Decision(false, "LHKJSPlugin.class fingerprint changed; re-audit before enabling", true);
        }
        if (!fingerprint(L2_ATTACK_EVENT_HANDLER_PATH, L2_ATTACK_EVENT_HANDLER_SHA256)) {
            return new Decision(false, "AttackEventHandler.class fingerprint changed; re-audit before enabling", true);
        }
        if (!l2ClearCachesShape()) {
            return new Decision(false, "LHKJSPlugin.clearCaches no longer has one Collection.removeIf site", true);
        }
        if (!l2RegistrationIsSynchronized()) {
            return new Decision(false, "AttackEventHandler.register is no longer the synchronized writer", true);
        }
        return apply("audited L2 Hostility cache clear under the AttackEventHandler registration lock");
    }

    private static Decision chatLineHeight(String targetClassName) {
        if (!CHAT_COMPONENT.equals(targetClassName)) {
            return new Decision(false, "unexpected target class", true);
        }
        ClassNode node = readClass(CHAT_COMPONENT, ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG);
        if (!evaluateChatLineHeightShape(node)) {
            return new Decision(false, "ChatComponent render or line-height computation changed", true);
        }
        return apply("audited vanilla chat line-height computation");
    }

    private static Decision checkGoety(String target, String expected, String sha256) {
        if (!expected.equals(target)) {
            return new Decision(false, "unexpected target class", true);
        }
        Gate modGate = gate("goety", GOETY);
        if (modGate != null) return skip(modGate);
        if (!fingerprint(expected.replace('.', '/') + ".class", sha256)) {
            return new Decision(false, simpleName(expected) + ".class fingerprint changed; re-audit before enabling", true);
        }
        return null;
    }

    private static Decision goetyFocusCooldown(String targetClassName) {
        Decision failure = checkGoety(targetClassName, GOETY_FOCUS_COOLDOWN, GOETY_FOCUS_COOLDOWN_SHA256);
        if (failure != null) return failure;
        ClassNode node = readClass(GOETY_FOCUS_COOLDOWN, ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG | ClassReader.SKIP_CODE);
        if (!evaluateGoetyFocusCooldownShape(node)) {
            return new Decision(false, "FocusCooldown fields or cooldown query descriptors changed", true);
        }
        return apply("audited Goety FocusCooldown empty-map and empty-stack guard");
    }

    private static Decision goetySeHelper(String targetClassName) {
        Decision failure = checkGoety(targetClassName, GOETY_SE_HELPER, GOETY_SE_HELPER_SHA256);
        if (failure != null) return failure;
        ClassNode node = readClass(GOETY_SE_HELPER, ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG | ClassReader.SKIP_CODE);
        if (!evaluateGoetySeHelperShape(node)) {
            return new Decision(false, "SEHelper capability or cooldown descriptors changed", true);
        }
        return apply("audited Goety SEHelper lazy capability fallback and single-lookup cooldown queries");
    }

    private static Decision goetyMiscCapHelper(String targetClassName) {
        Decision failure = checkGoety(targetClassName, GOETY_MISC_HELPER, GOETY_MISC_HELPER_SHA256);
        if (failure != null) return failure;
        if (!hasStaticMethod(GOETY_MISC_HELPER, "getCapability", "(Lnet/minecraft/world/entity/LivingEntity;)Lcom/Polarice3/Goety/common/capabilities/misc/IMisc;")) {
            return new Decision(false, "MiscCapHelper.getCapability descriptor changed", true);
        }
        return apply("audited Goety MiscCapHelper lazy capability fallback");
    }

    private static Decision goetyLichdomHelper(String targetClassName) {
        Decision failure = checkGoety(targetClassName, GOETY_LICHDOM_HELPER, GOETY_LICHDOM_HELPER_SHA256);
        if (failure != null) return failure;
        if (!hasStaticMethod(GOETY_LICHDOM_HELPER, "getCapability", "(Lnet/minecraft/world/entity/player/Player;)Lcom/Polarice3/Goety/common/capabilities/lichdom/ILichdom;")) {
            return new Decision(false, "LichdomHelper.getCapability descriptor changed", true);
        }
        return apply("audited Goety LichdomHelper lazy capability fallback");
    }

    private static Decision checkFancyMenu() {
        if (isCoOFancyMenuPoseStackActive()) {
            return new Decision(false, "CoO MixinGuiGraphicsPoseStack already handles FancyMenu PoseStack", false);
        }
        Gate modGate = gate("fancymenu", FANCYMENU);
        if (modGate != null) {
            return skip(modGate);
        }
        if (!fingerprint(FANCYMENU_POSE_STACK_MIXIN_PATH, FANCYMENU_POSE_STACK_MIXIN_SHA256)) {
            return new Decision(false, "FancyMenu MixinPoseStack.class fingerprint changed; re-audit before enabling", true);
        }
        return null;
    }

    private static Decision fancyMenuGameRenderer(String targetClassName) {
        if (!GAME_RENDERER.equals(targetClassName)) {
            return new Decision(false, "unexpected target class", true);
        }
        Decision failure = checkFancyMenu();
        if (failure != null) return failure;
        if (!hasMethod(GAME_RENDERER, "m_109089_", "(FJLcom/mojang/blaze3d/vertex/PoseStack;)V")
                || !hasMethod(GAME_RENDERER, "m_109093_", "(FJZ)V")) {
            return new Decision(false, "GameRenderer renderLevel/render SRG signatures changed", true);
        }
        return apply("audited FancyMenu 3.9.14 GameRenderer.renderLevel scope tracker");
    }

    private static Decision fancyMenuPoseStack(String targetClassName) {
        if (!POSE_STACK.equals(targetClassName)) {
            return new Decision(false, "unexpected target class", true);
        }
        Decision failure = checkFancyMenu();
        if (failure != null) return failure;
        ClassNode node = readClass(POSE_STACK, ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG | ClassReader.SKIP_CODE);
        if (!evaluatePoseStackShape(node)) {
            return new Decision(false, "PoseStack SRG transform methods changed", true);
        }
        return apply("audited FancyMenu 3.9.14 PoseStack 3D world-rendering skip guard");
    }

    private static boolean isCoOFancyMenuPoseStackActive() {
        try {
            return versions().containsKey("collections_of_optimizations")
                    && resource(COO_FANCYMENU_POSESTACK_CLASS) != null;
        } catch (IOException ignored) {
            return false;
        }
    }

    private static Decision illageAndSpillageAttributesGuard(String targetClassName) {
        if (!DEFAULT_ATTRIBUTES.equals(targetClassName)) {
            return new Decision(false, "unexpected target class", true);
        }
        if (!versions().containsKey("illageandspillage")) {
            return new Decision(false, "illageandspillage is not installed", false);
        }
        if (!hasStaticMethod(DEFAULT_ATTRIBUTES, "m_22299_", "(Lnet/minecraft/resources/ResourceLocation;)V")) {
            return new Decision(false, "DefaultAttributes.m_22299_ missing; re-audit before enabling", true);
        }
        return apply("suppress illageandspillage:bone/axe non-living projectile attribute warning");
    }

    private static Decision esoteraScreenScale(String targetClassName) {
        if (!MINECRAFT_CLIENT.equals(targetClassName)) {
            return new Decision(false, "unexpected target class", true);
        }
        if (!versions().containsKey("esotera")) {
            return new Decision(false, "esotera is not installed", false);
        }
        if (!hasMethod(MINECRAFT_CLIENT, "m_91152_", "(Lnet/minecraft/client/gui/screens/Screen;)V")
                || !hasMethod(MINECRAFT_CLIENT, "m_5741_", "()V")
                || !hasMethod(MINECRAFT_CLIENT, "m_91383_", "(Z)V")) {
            return new Decision(false, "Minecraft setScreen/resizeDisplay/runTick SRG signatures changed", true);
        }
        if (!hasMethod(BLAZE_WINDOW, "m_85378_", "(D)V")
                || !hasMethod(BLAZE_WINDOW, "m_85385_", "(IZ)I")
                || !hasMethod(BLAZE_WINDOW, "m_85449_", "()D")) {
            return new Decision(false, "Window guiScale SRG signatures changed", true);
        }
        return apply("audited Minecraft/Window SRG hooks for Esotera SkillScreen independent scale clamp");
    }

    private static Decision jadeFontGate(String targetClassName, String expected, String reason) {
        if (!expected.equals(targetClassName)) {
            return new Decision(false, "unexpected target class", true);
        }
        Gate modGate = firstGate(gate("jade", JADE), gate("modernui", MODERNUI));
        if (modGate != null) {
            return skip(modGate);
        }
        String expectedJadeFontSha = JADE_FONT_SHA256_BY_VERSION.get(versions().get("jade"));
        if (expectedJadeFontSha == null || !fingerprint(JADE_FONT_PATH, expectedJadeFontSha)) {
            return new Decision(false, "JadeFont.class fingerprint changed; re-audit before enabling", true);
        }
        if (!fingerprint(MODERNUI_FONT_MIXIN_PATH, MODERNUI_FONT_MIXIN_SHA256)) {
            return new Decision(false, "ModernUI MixinFontRenderer.class fingerprint changed; re-audit before enabling", true);
        }
        if (!hasMethod(MC_FONT, "m_92865_", "()Lnet/minecraft/client/StringSplitter;")) {
            return new Decision(false, "Font.m_92865_ (getSplitter) missing; re-audit before enabling", true);
        }
        return apply(reason);
    }

    private static Decision jadeTooltipHorizontalClamp(String targetClassName) {
        if (!JADE_TOOLTIP_RENDERER.equals(targetClassName)) {
            return new Decision(false, "unexpected target class", true);
        }
        Gate modGate = gate("jade", JADE);
        if (modGate != null) {
            return skip(modGate);
        }
        String expectedTooltipSha = JADE_TOOLTIP_RENDERER_SHA256_BY_VERSION.get(versions().get("jade"));
        if (expectedTooltipSha == null || !fingerprint(JADE_TOOLTIP_RENDERER_PATH, expectedTooltipSha)) {
            return new Decision(false, "Jade TooltipRenderer.class fingerprint changed; re-audit before enabling", true);
        }
        if (!hasMethod(MC_RECT2I, "m_110090_", "()I")
                || !hasMethod(BLAZE_WINDOW, "m_85445_", "()I")
                || !hasStaticMethod(MINECRAFT_CLIENT, "m_91087_", "()Lnet/minecraft/client/Minecraft;")
                || !hasMethod(MINECRAFT_CLIENT, "m_91268_", "()Lcom/mojang/blaze3d/platform/Window;")) {
            return new Decision(false, "Minecraft/Window/Rect2i SRG signatures changed; re-audit before enabling", true);
        }
        return apply("audited Jade TooltipRenderer fingerprint and Minecraft/Window/Rect2i SRG hooks");
    }

    private static boolean l2ClearCachesShape() {
        ClassNode node = readClass(L2_KUBEJS_PLUGIN, ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG);
        if (node == null) {
            return false;
        }
        int methods = 0;
        int removeIfSites = 0;
        for (MethodNode method : node.methods) {
            if (!"clearCaches".equals(method.name) || !"()V".equals(method.desc)) {
                continue;
            }
            methods++;
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode call
                        && "java/util/Collection".equals(call.owner)
                        && "removeIf".equals(call.name)
                        && L2_REMOVE_IF.equals(call.desc)) {
                    removeIfSites++;
                }
            }
        }
        return methods == 1 && removeIfSites == 1;
    }

    private static boolean l2RegistrationIsSynchronized() {
        ClassNode node = readClass(L2_ATTACK_EVENT_HANDLER, ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG | ClassReader.SKIP_CODE);
        if (node == null) {
            return false;
        }
        boolean hasSyncedRegister = node.methods.stream().anyMatch(m ->
                "register".equals(m.name)
                        && "(ILdev/xkmc/l2damagetracker/contents/attack/AttackListener;)V".equals(m.desc)
                        && (m.access & Opcodes.ACC_STATIC) != 0
                        && (m.access & Opcodes.ACC_SYNCHRONIZED) != 0);
        boolean hasGetListeners = node.methods.stream().anyMatch(m ->
                "getListeners".equals(m.name)
                        && "()Ljava/util/Collection;".equals(m.desc)
                        && (m.access & Opcodes.ACC_STATIC) != 0);
        return hasSyncedRegister && hasGetListeners;
    }

    static boolean evaluateChatLineHeightShape(ClassNode node) {
        if (node == null) {
            return false;
        }
        boolean hasRender = node.methods.stream().anyMatch(m -> "m_280165_".equals(m.name) && CHAT_RENDER.equals(m.desc));
        if (!hasRender) {
            return false;
        }
        int lineHeightMethods = 0;
        int optionGetSites = 0;
        for (MethodNode method : node.methods) {
            if (!"m_240691_".equals(method.name) || !"()I".equals(method.desc)) {
                continue;
            }
            lineHeightMethods++;
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode call
                        && "net/minecraft/client/OptionInstance".equals(call.owner)
                        && "m_231551_".equals(call.name)
                        && "()Ljava/lang/Object;".equals(call.desc)) {
                    optionGetSites++;
                }
            }
        }
        return lineHeightMethods == 1 && optionGetSites == 1;
    }

    static boolean evaluateGoetyFocusCooldownShape(ClassNode node) {
        if (node == null || node.fields == null || node.methods == null) {
            return false;
        }
        boolean hasCooldownsField = node.fields.stream().anyMatch(f -> "cooldowns".equals(f.name) && "Ljava/util/Map;".equals(f.desc));
        boolean hasSpecificField = node.fields.stream().anyMatch(f -> "cooldownsSpecific".equals(f.name) && "Ljava/util/Map;".equals(f.desc));
        return hasCooldownsField
                && hasSpecificField
                && hasInstanceMethodOnNode(node, "getSpecificCooldownPercent", "(Lnet/minecraft/world/item/ItemStack;)F")
                && hasInstanceMethodOnNode(node, "isOnSpecificCooldown", "(Lnet/minecraft/world/item/ItemStack;)Z")
                && hasInstanceMethodOnNode(node, "removeSpecificCooldown", "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;)V")
                && hasInstanceMethodOnNode(node, "getCooldownPercent", "(Lnet/minecraft/world/item/Item;)F")
                && hasInstanceMethodOnNode(node, "isOnCooldown", "(Lnet/minecraft/world/item/Item;)Z");
    }

    static boolean evaluateGoetySeHelperShape(ClassNode node) {
        if (node == null || node.methods == null) {
            return false;
        }
        return hasStaticMethodOnNode(node, "getCapability", "(Lnet/minecraft/world/entity/player/Player;)Lcom/Polarice3/Goety/common/capabilities/soulenergy/ISoulEnergy;")
                && hasStaticMethodOnNode(node, "getFocusCoolDown", "(Lnet/minecraft/world/entity/player/Player;)Lcom/Polarice3/Goety/common/capabilities/soulenergy/FocusCooldown;")
                && hasStaticMethodOnNode(node, "isOnCooldown", "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)Z")
                && hasStaticMethodOnNode(node, "getCooldownPercent", "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)F");
    }

    static boolean evaluatePoseStackShape(ClassNode node) {
        if (node == null || node.methods == null) {
            return false;
        }
        return hasInstanceMethodOnNode(node, "m_85836_", "()V")
                && hasInstanceMethodOnNode(node, "m_85849_", "()V")
                && hasInstanceMethodOnNode(node, "m_85841_", "(FFF)V")
                && hasInstanceMethodOnNode(node, "m_252781_", "(Lorg/joml/Quaternionf;)V")
                && hasInstanceMethodOnNode(node, "m_252880_", "(FFF)V");
    }

    private static Decision celestweaksLootTableGuard(String targetClassName) {
        if (!LOOT_TABLE.equals(targetClassName)) {
            return new Decision(false, "unexpected target class", true);
        }
        Gate modGate = gate("celestweaks", CELESTWEAKS);
        if (modGate != null) {
            return skip(modGate);
        }
        if (!fingerprint(CELESTWEAKS_LOOT_MIXIN_PATH, CELESTWEAKS_LOOT_MIXIN_SHA256)) {
            return new Decision(false, "Celestweaks LootTableFillMixin.class fingerprint changed; re-audit before enabling", true);
        }
        if (!hasMethod(LOOT_PARAMS, LOOT_PARAMS_GET_OPTIONAL, LOOT_PARAMS_GET_DESC)) {
            return new Decision(false, "LootParams.m_287267_ (getOptionalParameter) missing; re-audit before enabling", true);
        }
        return apply("audited Celestweaks LootTableFillMixin fingerprint and LootParams.m_287267_");
    }

    private static Decision jeiRuntimeLeakCleanup(String targetClassName) {
        if (!JEI_STARTER.equals(targetClassName)) {
            return new Decision(false, "unexpected target class", true);
        }
        Gate modGate = gate("jei", JEI_LEAK_CLEANUP);
        if (modGate != null) {
            return skip(modGate);
        }
        String jeiVersion = versions().get("jei");
        String expectedStarterSha = JEI_STARTER_SHA256_BY_VERSION.get(jeiVersion);
        if (expectedStarterSha == null || !fingerprint(JEI_STARTER_PATH, expectedStarterSha)) {
            return new Decision(false, "JEI JeiStarter.class fingerprint changed; re-audit before enabling", true);
        }
        if (!evaluateJeiStarterShape(readClass(JEI_STARTER, ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG))) {
            return new Decision(false, "JEI JeiStarter stop()/plugins bytecode shape changed; re-audit before enabling", true);
        }
        return apply("audited JEI " + jeiVersion + " JeiStarter.stop() fingerprint and bytecode shape");
    }

    static boolean evaluateJeiStarterShape(ClassNode node) {
        if (node == null || node.fields == null || node.methods == null) {
            return false;
        }
        boolean hasPluginsField = node.fields.stream()
                .anyMatch(f -> "plugins".equals(f.name) && "Ljava/util/List;".equals(f.desc));
        if (!hasPluginsField) {
            return false;
        }
        int stopMethods = 0;
        int onStoppedCalls = 0;
        for (MethodNode method : node.methods) {
            if (!"stop".equals(method.name) || !"()V".equals(method.desc)) {
                continue;
            }
            stopMethods++;
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode call
                        && "mezz/jei/common/Internal".equals(call.owner)
                        && "onRuntimeStopped".equals(call.name)
                        && "()V".equals(call.desc)) {
                    onStoppedCalls++;
                }
            }
        }
        return stopMethods == 1 && onStoppedCalls == 1;
    }

    private static Decision arcaneAnvilJeiRecipe(String targetClassName) {
        if (!ARCANE_ANVIL_JEI_RECIPE.equals(targetClassName)) {
            return new Decision(false, "unexpected target class", true);
        }
        Gate modGate = firstGate(gate("irons_spellbooks", IRONS_SPELLBOOKS), gate("jei", JEI));
        if (modGate != null) {
            return skip(modGate);
        }
        String issVersion = versions().get("irons_spellbooks");
        String expectedRecipeSha = ARCANE_ANVIL_JEI_RECIPE_SHA256_BY_VERSION.get(issVersion);
        String expectedMakerSha = ARCANE_ANVIL_RECIPE_MAKER_SHA256_BY_VERSION.get(issVersion);
        if (expectedRecipeSha == null || !fingerprint(ARCANE_ANVIL_JEI_RECIPE_PATH, expectedRecipeSha)) {
            return new Decision(false, "Iron's Spellbooks ArcaneAnvilJeiRecipe.class fingerprint changed; re-audit before enabling", true);
        }
        if (expectedMakerSha == null || !fingerprint(ARCANE_ANVIL_RECIPE_MAKER_PATH, expectedMakerSha)) {
            return new Decision(false, "Iron's Spellbooks ArcaneAnvilRecipeMaker.class fingerprint changed; re-audit before enabling", true);
        }
        if ("1.20.1-3.16.5".equals(issVersion)
                && !fingerprint(ARCANE_ANVIL_IMBUE_HANDLER_PATH, ARCANE_ANVIL_IMBUE_HANDLER_SHA256_3_16_5)) {
            return new Decision(false, "Iron's Spellbooks ArcaneAnvilImbueHandler.class fingerprint changed; re-audit before enabling", true);
        }
        if (!evaluateArcaneAnvilJeiRecipeShape(readClass(ARCANE_ANVIL_JEI_RECIPE, ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG | ClassReader.SKIP_CODE))) {
            return new Decision(false, "Iron's Spellbooks ArcaneAnvilJeiRecipe bytecode shape changed; re-audit before enabling", true);
        }
        return apply("audited Iron's Spellbooks " + issVersion + " ArcaneAnvilJeiRecipe + ArcaneAnvilRecipeMaker fingerprints");
    }

    static boolean evaluateArcaneAnvilJeiRecipeShape(ClassNode node) {
        if (node == null || node.fields == null || node.methods == null) {
            return false;
        }
        boolean hasType = node.fields.stream()
                .anyMatch(f -> "type".equals(f.name) && "Lio/redspace/ironsspellbooks/jei/ArcaneAnvilJeiRecipe$Type;".equals(f.desc));
        boolean hasLeft = node.fields.stream()
                .anyMatch(f -> "leftItem".equals(f.name) && "Lnet/minecraft/world/item/Item;".equals(f.desc));
        boolean hasRight = node.fields.stream()
                .anyMatch(f -> "rightItem".equals(f.name) && "Lnet/minecraft/world/item/Item;".equals(f.desc));
        boolean hasSpell = node.fields.stream()
                .anyMatch(f -> "spell".equals(f.name) && "Lio/redspace/ironsspellbooks/api/spells/AbstractSpell;".equals(f.desc));
        boolean hasGetRecipeItems = hasInstanceMethodOnNode(
                node,
                "getRecipeItems",
                "()Lio/redspace/ironsspellbooks/jei/ArcaneAnvilJeiRecipe$Tuple;");
        return hasType && hasLeft && hasRight && hasSpell && hasGetRecipeItems;
    }

    private static Decision apotheosisAugmentingScreen(String targetClassName) {
        if (!APOTH_AUGMENTING_SCREEN.equals(targetClassName)) {
            return new Decision(false, "unexpected target class", true);
        }
        Gate modGate = gate("apotheosis", APOTHEOSIS);
        if (modGate != null) {
            return skip(modGate);
        }
        if (!fingerprint(APOTH_AUGMENTING_SCREEN_PATH, APOTH_AUGMENTING_SCREEN_SHA256)) {
            return new Decision(false, "Apotheosis AugmentingScreen.class fingerprint changed; re-audit before enabling", true);
        }
        if (!evaluateApotheosisAugmentingScreenShape(readClass(APOTH_AUGMENTING_SCREEN, ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG))) {
            return new Decision(false, "Apotheosis AugmentingScreen.m_7286_ bytecode shape changed; re-audit before enabling", true);
        }
        return apply("audited Apotheosis 7.4.8 AugmentingScreen fingerprint and renderBg Z-order shape");
    }

    static boolean evaluateApotheosisAugmentingScreenShape(ClassNode node) {
        if (node == null || node.methods == null) {
            return false;
        }
        int renderBgMethods = 0;
        int fontSplitCalls = 0;
        int tooltipBgCalls = 0;
        for (MethodNode method : node.methods) {
            if (!"m_7286_".equals(method.name) || !"(Lnet/minecraft/client/gui/GuiGraphics;FII)V".equals(method.desc)) {
                continue;
            }
            renderBgMethods++;
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode call) {
                    if ("net/minecraft/client/gui/Font".equals(call.owner)
                            && "m_92923_".equals(call.name)
                            && "(Lnet/minecraft/network/chat/FormattedText;I)Ljava/util/List;".equals(call.desc)) {
                        fontSplitCalls++;
                    } else if ("net/minecraft/client/gui/screens/inventory/tooltip/TooltipRenderUtil".equals(call.owner)
                            && "renderTooltipBackground".equals(call.name)
                            && "(Lnet/minecraft/client/gui/GuiGraphics;IIIIIIIII)V".equals(call.desc)) {
                        tooltipBgCalls++;
                    }
                }
            }
        }
        return renderBgMethods == 1 && fontSplitCalls == 1 && tooltipBgCalls == 2;
    }

    private static Decision tesModernUiText(String targetClassName) {
        if (!TES_CLIENT_UTIL.equals(targetClassName)) {
            return new Decision(false, "unexpected target class", true);
        }
        Gate modGate = firstGate(gate("tslatentitystatus", TES), gate("modernui", MODERNUI));
        if (modGate != null) {
            return skip(modGate);
        }
        if (!fingerprint(TES_CLIENT_UTIL_PATH, TES_CLIENT_UTIL_SHA256)) {
            return new Decision(false, "TESClientUtil.class fingerprint changed; re-audit before enabling", true);
        }
        if (!fingerprint(MODERNUI_FONT_MIXIN_PATH, MODERNUI_FONT_MIXIN_SHA256)) {
            return new Decision(false, "ModernUI MixinFontRenderer.class fingerprint changed; re-audit before enabling", true);
        }
        if (!evaluateTesClientUtilShape(readClass(TES_CLIENT_UTIL, ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG | ClassReader.SKIP_CODE))) {
            return new Decision(false, "TESClientUtil text render signatures changed; re-audit before enabling", true);
        }
        if (!hasMethod(MC_FONT, "m_272191_",
                "(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)I")
                || !hasMethod(MC_FONT, "m_168645_",
                "(Lnet/minecraft/util/FormattedCharSequence;FFIILorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;I)V")) {
            return new Decision(false, "Minecraft Font SRG drawInBatch/drawInBatch8xOutline signatures changed", true);
        }
        return apply("audited TES 1.6.6 x ModernUI 3.12.0.1 TESClientUtil/MixinFontRenderer pair and Font SRG signatures");
    }

    static boolean evaluateTesClientUtilShape(ClassNode node) {
        if (node == null || node.methods == null) {
            return false;
        }
        String desc = "(Lnet/minecraft/client/gui/Font;Lorg/joml/Matrix4f;Lnet/minecraft/util/FormattedCharSequence;FFIIILnet/minecraft/client/renderer/MultiBufferSource$BufferSource;)V";
        return hasStaticMethodOnNode(node, "renderDropShadowStyleText", desc)
                && hasStaticMethodOnNode(node, "renderOutlineStyleText", desc);
    }

    private static byte[] resource(String path) throws IOException {
        return resourceLookup.load(path);
    }

    private static ClassNode readClass(String className, int parsingOptions) {
        try {
            byte[] bytes = resource(className.replace('.', '/') + ".class");
            if (bytes == null) {
                return null;
            }
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, parsingOptions);
            return node;
        } catch (IOException | RuntimeException ignored) {
            return null;
        }
    }

    private static boolean hasMethod(String className, String name, String desc) {
        ClassNode node = readClass(className, ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG | ClassReader.SKIP_CODE);
        return hasInstanceMethodOnNode(node, name, desc);
    }

    private static boolean hasStaticMethod(String className, String name, String desc) {
        ClassNode node = readClass(className, ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG | ClassReader.SKIP_CODE);
        return hasStaticMethodOnNode(node, name, desc);
    }

    private static boolean hasInstanceMethodOnNode(ClassNode node, String name, String desc) {
        if (node == null) {
            return false;
        }
        long count = node.methods.stream()
                .filter(m -> name.equals(m.name) && desc.equals(m.desc) && (m.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE | Opcodes.ACC_STATIC)) == 0)
                .count();
        return count == 1L;
    }

    private static boolean hasStaticMethodOnNode(ClassNode node, String name, String desc) {
        if (node == null) {
            return false;
        }
        long count = node.methods.stream()
                .filter(m -> name.equals(m.name) && desc.equals(m.desc)
                        && (m.access & Opcodes.ACC_STATIC) != 0
                        && (m.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) == 0)
                .count();
        return count == 1L;
    }

    private static boolean hasSmithingLocals(String className) {
        ClassNode node = readClass(className, ClassReader.SKIP_FRAMES);
        if (node == null) {
            return false;
        }
        for (MethodNode method : node.methods) {
            if (!"setRecipe".equals(method.name) || !SMITHING_SET_RECIPE.equals(method.desc)) {
                continue;
            }
            if ((method.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE | Opcodes.ACC_STATIC)) != 0
                    || method.localVariables == null || method.localVariables.isEmpty()) {
                return false;
            }
            int returnIndex = -1;
            for (int i = 0; i < method.instructions.size(); i++) {
                if (method.instructions.get(i).getOpcode() == Opcodes.RETURN) {
                    returnIndex = i;
                }
            }
            if (returnIndex < 0) {
                return false;
            }
            String[] expectedLocals = new String[]{
                    "Lmezz/jei/api/recipe/category/extensions/vanilla/smithing/ISmithingCategoryExtension;",
                    SLOT_BUILDER, SLOT_BUILDER, SLOT_BUILDER, SLOT_BUILDER
            };
            for (int i = 0; i < expectedLocals.length; i++) {
                int matches = 0;
                for (LocalVariableNode local : method.localVariables) {
                    int start = method.instructions.indexOf(local.start);
                    int end = method.instructions.indexOf(local.end);
                    if (local.index == 4 + i && expectedLocals[i].equals(local.desc) && start >= 0 && start <= returnIndex && returnIndex < end) {
                        matches++;
                    }
                }
                if (matches != 1) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    private static boolean fingerprint(String path, String expectedSha256) {
        try {
            byte[] bytes = resource(path);
            if (bytes == null) {
                return false;
            }
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
            return expectedSha256.equals(HexFormat.of().formatHex(digest));
        } catch (IOException | RuntimeException | NoSuchAlgorithmException ignored) {
            return false;
        }
    }

    private static String simpleName(String className) {
        int dot = className.lastIndexOf('.');
        return dot < 0 ? className : className.substring(dot + 1);
    }

    static void setInstalledVersionsForTests(Map<String, String> versions) {
        installedVersions = versions == null ? null : Map.copyOf(versions);
    }

    static void setResourceLookupForTests(ResourceLookup lookup) {
        resourceLookup = lookup == null ? DEFAULT_LOOKUP : lookup;
    }

    static void resetVersionCacheForTests() {
        installedVersions = null;
        resourceLookup = DEFAULT_LOOKUP;
        LOGGED_OVERLAP_GATE.clear();
        LOGGED_FASTJEI_CANCEL.clear();
        fastJeiCancelToggleOverrideForTests = null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        String shortMixin = simpleName(mixinClassName);
        LOG.info("MERGED {} -> {}", shortMixin, targetClassName);
        if ("LodestoneTooltipMixin".equals(shortMixin) && TOOLTIP_TARGET.equals(targetClassName)) {
            applyLodestoneSynchronization(targetClass);
        } else if ("FancyMenuPoseStackMixin".equals(shortMixin) && POSE_STACK.equals(targetClassName)) {
            applyFancyMenuPoseStackGuard(targetClass);
        } else if ("CelestweaksLootTableGuardMixin".equals(shortMixin) && LOOT_TABLE.equals(targetClassName)) {
            applyCelestweaksLootTableGuard(targetClass);
        }
    }

    static boolean applyLodestoneSynchronization(ClassNode targetClass) {
        try {
            List<MethodNode> callbacks = targetClass.methods.stream()
                    .filter(m -> TOOLTIP_METHOD.equals(m.name) && TOOLTIP_DESCRIPTOR.equals(m.desc))
                    .toList();
            if (callbacks.size() != 1) {
                LOG.warn("SKIP Lodestone tooltip synchronization: expected exactly one audited callback, found {}", callbacks.size());
                return false;
            }
            MethodNode callback = callbacks.get(0);
            if ((callback.access & Opcodes.ACC_STATIC) == 0 || (callback.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0) {
                LOG.warn("SKIP Lodestone tooltip synchronization: transformed method shape changed");
                return false;
            }
            if ((callback.access & Opcodes.ACC_SYNCHRONIZED) != 0) {
                LOG.info("Lodestone tooltip callback is already synchronized; nothing to do");
                return true;
            }
            callback.access |= Opcodes.ACC_SYNCHRONIZED;
            LOG.info("Serialized audited Lodestone/AttributesLib base-modifier callback");
            return true;
        } catch (RuntimeException ex) {
            LOG.error("Lodestone tooltip synchronization failed; leaving the callback unchanged", ex);
            return false;
        }
    }

    static boolean applyFancyMenuPoseStackGuard(ClassNode targetClass) {
        try {
            List<MethodNode> candidates = targetClass.methods.stream()
                    .filter(m -> "()Z".equals(m.desc)
                            && (FANCYMENU_MODEL_VIEW_CHECK.equals(m.name) || m.name.endsWith("$" + FANCYMENU_MODEL_VIEW_CHECK)))
                    .toList();
            if (candidates.size() != 1) {
                LOG.warn("SKIP FancyMenu PoseStack guard: expected 1 {} method, found {}",
                        FANCYMENU_MODEL_VIEW_CHECK, candidates.size());
                return false;
            }
            MethodNode method = candidates.get(0);
            if ((method.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0
                    || method.instructions == null
                    || method.instructions.size() == 0) {
                LOG.warn("SKIP FancyMenu PoseStack guard: unexpected method flags or empty body");
                return false;
            }
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode call
                        && FANCYMENU_GUARD_OWNER.equals(call.owner)
                        && FANCYMENU_GUARD_METHOD.equals(call.name)
                        && "()Z".equals(call.desc)) {
                    LOG.info("FancyMenu PoseStack guard is already applied; nothing to do");
                    return true;
                }
            }
            LabelNode continueLabel = new LabelNode();
            InsnList prefix = new InsnList();
            prefix.add(new MethodInsnNode(
                    Opcodes.INVOKESTATIC,
                    FANCYMENU_GUARD_OWNER,
                    FANCYMENU_GUARD_METHOD,
                    "()Z",
                    false));
            prefix.add(new JumpInsnNode(Opcodes.IFEQ, continueLabel));
            prefix.add(new InsnNode(Opcodes.ICONST_1));
            prefix.add(new InsnNode(Opcodes.IRETURN));
            prefix.add(continueLabel);
            prefix.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            method.instructions.insert(prefix);
            method.maxStack = Math.max(method.maxStack, 2);
            method.maxLocals = Math.max(method.maxLocals, 1);
            LOG.info("Guarded FancyMenu PoseStack matrix tracker during GameRenderer.renderLevel");
            return true;
        } catch (RuntimeException ex) {
            LOG.error("FancyMenu PoseStack guard failed; leaving PoseStack unchanged", ex);
            return false;
        }
    }

    static boolean applyCelestweaksLootTableGuard(ClassNode targetClass) {
        try {
            if (targetClass == null || targetClass.methods == null) {
                return false;
            }
            int patchedMethods = 0;
            int patchedCalls = 0;
            for (MethodNode method : targetClass.methods) {
                if (method.name == null || !method.name.contains("celestweaks$afterFill") || method.instructions == null) {
                    continue;
                }
                patchedMethods++;
                for (AbstractInsnNode insn : method.instructions) {
                    if (insn instanceof MethodInsnNode call
                            && call.getOpcode() == Opcodes.INVOKEVIRTUAL
                            && LOOT_PARAMS_OWNER.equals(call.owner)
                            && LOOT_PARAMS_GET_REQUIRED.equals(call.name)
                            && LOOT_PARAMS_GET_DESC.equals(call.desc)) {
                        call.name = LOOT_PARAMS_GET_OPTIONAL;
                        patchedCalls++;
                    }
                }
            }
            if (patchedMethods == 0) {
                LOG.warn("SKIP Celestweaks LootTable guard: no celestweaks$afterFill method found on {}", targetClass.name);
                return false;
            }
            LOG.info("Guarded Celestweaks LootTableFillMixin ({} method(s), {} LootParams.getOptionalParameter rewrite(s))",
                    patchedMethods, patchedCalls);
            return true;
        } catch (RuntimeException ex) {
            LOG.error("Celestweaks LootTable guard failed; leaving LootTable unchanged", ex);
            return false;
        }
    }

    private record Gate(String problem, boolean relevant) {
    }

    record Decision(boolean enabled, String reason, boolean relevant) {
    }
}
