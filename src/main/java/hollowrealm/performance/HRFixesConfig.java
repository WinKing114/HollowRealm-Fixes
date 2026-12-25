package hollowrealm.performance;

import java.nio.file.Path;
import net.minecraftforge.common.ForgeConfigSpec;

public final class HRFixesConfig {
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final Common COMMON;

    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final Client CLIENT;

    static {
        ForgeConfigSpec.Builder commonBuilder = new ForgeConfigSpec.Builder();
        COMMON = new Common(commonBuilder);
        COMMON_SPEC = commonBuilder.build();

        ForgeConfigSpec.Builder clientBuilder = new ForgeConfigSpec.Builder();
        CLIENT = new Client(clientBuilder);
        CLIENT_SPEC = clientBuilder.build();
    }

    private HRFixesConfig() {
    }

    public static boolean isCovenantRestoreEnabled() {
        return COMMON_SPEC.isLoaded() ? COMMON.enableCovenantEventRestore.get() : true;
    }

    public static boolean isSkipCovenantRestoreIfLegacyJsPresent() {
        return COMMON_SPEC.isLoaded() ? COMMON.skipCovenantRestoreIfLegacyJsPresent.get() : true;
    }

    public static boolean isEsoteraScaleClampEnabled() {
        return CLIENT_SPEC.isLoaded() ? CLIENT.enableEsoteraSkillScreenScaleClamp.get() : true;
    }

    public static int getEsoteraMinLogicalWidth() {
        return CLIENT_SPEC.isLoaded() ? CLIENT.esoteraMinLogicalWidth.get() : 640;
    }

    public static int getEsoteraMaxLogicalWidth() {
        return CLIENT_SPEC.isLoaded() ? CLIENT.esoteraMaxLogicalWidth.get() : 768;
    }

    public static int getEsoteraMinLogicalHeight() {
        return CLIENT_SPEC.isLoaded() ? CLIENT.esoteraMinLogicalHeight.get() : 360;
    }

    public static int getEsoteraMaxLogicalHeight() {
        return CLIENT_SPEC.isLoaded() ? CLIENT.esoteraMaxLogicalHeight.get() : 432;
    }

    public static int getEsoteraFixedScaleOverride() {
        return CLIENT_SPEC.isLoaded() ? CLIENT.esoteraFixedScaleOverride.get() : 0;
    }

    public static boolean isCancelFastJeiTypedItemStackMixinEnabled() {
        return CLIENT_SPEC.isLoaded()
                ? CLIENT.cancelFastJeiTypedItemStackMixin.get()
                : HRFixesMixinPlugin.readCancelFastJeiConfig();
    }

    static boolean isCancelFastJeiTypedItemStackMixinEnabled(Path configDir) {
        return HRFixesMixinPlugin.readCancelFastJeiConfig(configDir);
    }

    public static boolean isClearLeakedJeiRuntimeOnStopEnabled() {
        return CLIENT_SPEC.isLoaded() ? CLIENT.clearLeakedJeiRuntimeOnStop.get() : true;
    }

    public static boolean isCompactIronsSpellbooksArcaneAnvilJeiEnabled() {
        return CLIENT_SPEC.isLoaded() ? CLIENT.compactIronsSpellbooksArcaneAnvilJei.get() : true;
    }

    public static final class Common {
        public final ForgeConfigSpec.BooleanValue enableCovenantEventRestore;
        public final ForgeConfigSpec.BooleanValue skipCovenantRestoreIfLegacyJsPresent;

        private Common(ForgeConfigSpec.Builder builder) {
            builder.push("covenant_restore");
            this.enableCovenantEventRestore = builder
                    .comment("Restore Covenant of the Seven Forge-bus @SubscribeEvent listeners in pure Java (replaces kubejs/startup_scripts/covenant_timing_restore.js).")
                    .translation("hollowrealm_performance.config.covenant.enable")
                    .define("enableCovenantEventRestore", true);
            this.skipCovenantRestoreIfLegacyJsPresent = builder
                    .comment("Safety guard: skip Java registration and log a warning if kubejs/startup_scripts/covenant_timing_restore.js still exists so listeners are not double-registered.")
                    .translation("hollowrealm_performance.config.covenant.skip_if_legacy_js")
                    .define("skipCovenantRestoreIfLegacyJsPresent", true);
            builder.pop();
        }
    }

    public static final class Client {
        public final ForgeConfigSpec.BooleanValue enableEsoteraSkillScreenScaleClamp;
        public final ForgeConfigSpec.IntValue esoteraMinLogicalWidth;
        public final ForgeConfigSpec.IntValue esoteraMaxLogicalWidth;
        public final ForgeConfigSpec.IntValue esoteraMinLogicalHeight;
        public final ForgeConfigSpec.IntValue esoteraMaxLogicalHeight;
        public final ForgeConfigSpec.IntValue esoteraFixedScaleOverride;
        public final ForgeConfigSpec.BooleanValue cancelFastJeiTypedItemStackMixin;
        public final ForgeConfigSpec.BooleanValue clearLeakedJeiRuntimeOnStop;
        public final ForgeConfigSpec.BooleanValue compactIronsSpellbooksArcaneAnvilJei;

        private Client(ForgeConfigSpec.Builder builder) {
            builder.push("esotera_ui");
            this.enableEsoteraSkillScreenScaleClamp = builder
                    .comment("Clamp GUI scale solely while Esotera SkillScreen is open so nodes, minimap, and tooltips stay legible across 720p/1080p/2K/4K without altering global options.guiScale.")
                    .translation("hollowrealm_performance.config.esotera.enable")
                    .define("enableEsoteraSkillScreenScaleClamp", true);
            this.esoteraMinLogicalWidth = builder
                    .comment("Minimum logical width (in GUI pixels) allowed for Esotera SkillScreen. Prevents excessive GUI scale from clipping the 640px canvas and HUD widgets.")
                    .translation("hollowrealm_performance.config.esotera.min_logical_width")
                    .defineInRange("esoteraMinLogicalWidth", 640, 320, 1920);
            this.esoteraMaxLogicalWidth = builder
                    .comment("Maximum logical width (in GUI pixels) targeted for Esotera SkillScreen. Prevents low global GUI scale (e.g. 2x on 1440p) from making text and nodes tiny.")
                    .translation("hollowrealm_performance.config.esotera.max_logical_width")
                    .defineInRange("esoteraMaxLogicalWidth", 768, 480, 3840);
            this.esoteraMinLogicalHeight = builder
                    .comment("Minimum logical height (in GUI pixels) allowed for Esotera SkillScreen.")
                    .translation("hollowrealm_performance.config.esotera.min_logical_height")
                    .defineInRange("esoteraMinLogicalHeight", 360, 240, 1080);
            this.esoteraMaxLogicalHeight = builder
                    .comment("Maximum logical height (in GUI pixels) targeted for Esotera SkillScreen.")
                    .translation("hollowrealm_performance.config.esotera.max_logical_height")
                    .defineInRange("esoteraMaxLogicalHeight", 432, 270, 2160);
            this.esoteraFixedScaleOverride = builder
                    .comment("Optional fixed integer GUI scale for Esotera SkillScreen (1-8, capped at hardware maximum). Set to 0 to use automatic logical-viewport clamping.")
                    .translation("hollowrealm_performance.config.esotera.fixed_scale_override")
                    .defineInRange("esoteraFixedScaleOverride", 0, 0, 8);
            builder.pop();

            builder.push("fastjei_compat");
            this.cancelFastJeiTypedItemStackMixin = builder
                    .comment("Cancel FastJEI 2.4's TypedItemStackMixin via MixinSquared so JEI 15.75's native 1-second expiring TypedItemStack cache stays active, preventing multi-gigabyte NBT ItemStack heap retention while keeping all other FastJEI optimizations enabled. Requires client restart.")
                    .translation("hollowrealm_performance.config.fastjei.cancel_typed_item_stack")
                    .define("cancelFastJeiTypedItemStackMixin", true);
            builder.pop();

            builder.push("jei_compat");
            this.clearLeakedJeiRuntimeOnStop = builder
                    .comment("Clear leaked IJeiRuntime references held by Patchouli, Ars Nouveau, ExtraSounds, FTB Library, FTB XMod Compat, and KubeJS when JeiStarter.stop() runs, preventing multi-gigabyte JEI heap retention across world switches/reloads.")
                    .translation("hollowrealm_performance.config.jei.clear_leaked_runtime")
                    .define("clearLeakedJeiRuntimeOnStop", true);
            this.compactIronsSpellbooksArcaneAnvilJei = builder
                    .comment("Compact Iron's Spellbooks Arcane Anvil JEI imbue recipe display (max 3 representative min-level spells per imbueable item plus full min-level spell index on iron sword) without altering any in-game Arcane Anvil crafting behavior.")
                    .translation("hollowrealm_performance.config.jei.compact_irons_arcane_anvil")
                    .define("compactIronsSpellbooksArcaneAnvilJei", true);
            builder.pop();
        }
    }
}
