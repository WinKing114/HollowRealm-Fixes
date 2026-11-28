package hollowrealm.performance.ime;

import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;

/**
 * Optional Cloth Config screen for editing {@link ImeConfig} in-game.
 * Loaded reflectively only when {@code cloth_config} is present.
 */
public final class ImeClothConfigScreen {
    private ImeClothConfigScreen() {
    }

    public static Screen create(Screen parent) {
        ImeConfig cfg = ImeConfig.get();
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.m_237115_("text.autoconfig.hrfixes_ime.title"))
                .setSavingRunnable(() -> {
                    cfg.save();
                    ImeClientTracker.onConfigReloaded();
                });

        ConfigEntryBuilder eb = builder.entryBuilder();

        ConfigCategory basic = builder.getOrCreateCategory(
                Component.m_237115_("text.autoconfig.hrfixes_ime.option.basicSettings"));
        basic.addEntry(eb.startBooleanToggle(
                        Component.m_237115_("text.autoconfig.hrfixes_ime.option.basicSettings.enabled"),
                        cfg.basicSettings.enabled)
                .setDefaultValue(true)
                .setSaveConsumer(v -> cfg.basicSettings.enabled = v)
                .build());
        basic.addEntry(eb.startEnumSelector(
                        Component.m_237115_("text.autoconfig.hrfixes_ime.option.basicSettings.englishStateImpl"),
                        ImeConfig.EnglishStateImpl.class,
                        cfg.basicSettings.englishStateImpl)
                .setDefaultValue(ImeConfig.EnglishStateImpl.CONVERSION_STATUS)
                .setTooltip(Component.m_237115_("text.autoconfig.hrfixes_ime.option.basicSettings.englishStateImpl.@Tooltip"))
                .setSaveConsumer(v -> cfg.basicSettings.englishStateImpl = v)
                .build());
        basic.addEntry(eb.startEnumSelector(
                        Component.m_237115_("text.autoconfig.hrfixes_ime.option.basicSettings.primaryEnglishState"),
                        ImeConfig.PrimaryEnglishState.class,
                        cfg.basicSettings.primaryEnglishState)
                .setDefaultValue(ImeConfig.PrimaryEnglishState.CJK)
                .setTooltip(Component.m_237115_("text.autoconfig.hrfixes_ime.option.basicSettings.primaryEnglishState.@Tooltip"))
                .setSaveConsumer(v -> cfg.basicSettings.primaryEnglishState = v)
                .build());
        basic.addEntry(eb.startStrList(
                        Component.m_237115_("text.autoconfig.hrfixes_ime.option.basicSettings.screenWhitelist"),
                        new ArrayList<>(cfg.basicSettings.screenWhitelist))
                .setDefaultValue(new ArrayList<>())
                .setTooltip(Component.m_237115_("text.autoconfig.hrfixes_ime.option.basicSettings.screenWhitelist.@Tooltip"))
                .setSaveConsumer(v -> cfg.basicSettings.screenWhitelist = new ArrayList<>(v))
                .build());
        basic.addEntry(eb.startStrList(
                        Component.m_237115_("text.autoconfig.hrfixes_ime.option.basicSettings.screenBlacklist"),
                        new ArrayList<>(cfg.basicSettings.screenBlacklist))
                .setDefaultValue(new ArrayList<>())
                .setTooltip(Component.m_237115_("text.autoconfig.hrfixes_ime.option.basicSettings.screenBlacklist.@Tooltip"))
                .setSaveConsumer(v -> cfg.basicSettings.screenBlacklist = new ArrayList<>(v))
                .build());
        basic.addEntry(eb.startBooleanToggle(
                        Component.m_237115_("text.autoconfig.hrfixes_ime.option.basicSettings.enableScreenRecovering"),
                        cfg.basicSettings.enableScreenRecovering)
                .setDefaultValue(false)
                .setSaveConsumer(v -> cfg.basicSettings.enableScreenRecovering = v)
                .build());
        basic.addEntry(eb.startStrList(
                        Component.m_237115_("text.autoconfig.hrfixes_ime.option.basicSettings.recoveredScreens"),
                        new ArrayList<>(cfg.basicSettings.recoveredScreens))
                .setDefaultValue(new ArrayList<>())
                .setTooltip(Component.m_237115_("text.autoconfig.hrfixes_ime.option.basicSettings.recoveredScreens.@Tooltip"))
                .setSaveConsumer(v -> cfg.basicSettings.recoveredScreens = new ArrayList<>(v))
                .build());

        ConfigCategory adv = builder.getOrCreateCategory(
                Component.m_237115_("text.autoconfig.hrfixes_ime.option.advanceSettings"));
        adv.addEntry(eb.startStrField(
                        Component.m_237115_("text.autoconfig.hrfixes_ime.option.advanceSettings.commandPrefixRegex"),
                        cfg.advanceSettings.commandPrefixRegex)
                .setDefaultValue("^/")
                .setTooltip(Component.m_237115_("text.autoconfig.hrfixes_ime.option.advanceSettings.commandPrefixRegex.@Tooltip"))
                .setSaveConsumer(v -> cfg.advanceSettings.commandPrefixRegex = v)
                .build());
        adv.addEntry(eb.startBooleanToggle(
                        Component.m_237115_("text.autoconfig.hrfixes_ime.option.advanceSettings.enableUnlockKey"),
                        cfg.advanceSettings.enableUnlockKey)
                .setDefaultValue(true)
                .setSaveConsumer(v -> cfg.advanceSettings.enableUnlockKey = v)
                .build());

        ConfigCategory win = builder.getOrCreateCategory(
                Component.m_237115_("text.autoconfig.hrfixes_ime.option.windowsCompatibilitySettings"));
        win.addEntry(eb.startBooleanToggle(
                        Component.m_237115_("text.autoconfig.hrfixes_ime.option.windowsCompatibilitySettings.enableConversionStatusApi"),
                        cfg.windowsCompatibilitySettings.enableConversionStatusApi)
                .setDefaultValue(true)
                .setTooltip(Component.m_237115_("text.autoconfig.hrfixes_ime.option.windowsCompatibilitySettings.enableConversionStatusApi.@Tooltip"))
                .setSaveConsumer(v -> cfg.windowsCompatibilitySettings.enableConversionStatusApi = v)
                .build());
        win.addEntry(eb.startBooleanToggle(
                        Component.m_237115_("text.autoconfig.hrfixes_ime.option.windowsCompatibilitySettings.enableCursorPositionTracking"),
                        cfg.windowsCompatibilitySettings.enableCursorPositionTracking)
                .setDefaultValue(true)
                .setSaveConsumer(v -> cfg.windowsCompatibilitySettings.enableCursorPositionTracking = v)
                .build());
        win.addEntry(eb.startBooleanToggle(
                        Component.m_237115_("text.autoconfig.hrfixes_ime.option.windowsCompatibilitySettings.enableCompositionFontTweaks"),
                        cfg.windowsCompatibilitySettings.enableCompositionFontTweaks)
                .setDefaultValue(true)
                .setSaveConsumer(v -> cfg.windowsCompatibilitySettings.enableCompositionFontTweaks = v)
                .build());
        win.addEntry(eb.startBooleanToggle(
                        Component.m_237115_("text.autoconfig.hrfixes_ime.option.windowsCompatibilitySettings.enableIngameIME"),
                        cfg.windowsCompatibilitySettings.enableIngameIME)
                .setDefaultValue(false)
                .setTooltip(Component.m_237115_("text.autoconfig.hrfixes_ime.option.windowsCompatibilitySettings.enableIngameIME.@Tooltip"))
                .setSaveConsumer(v -> cfg.windowsCompatibilitySettings.enableIngameIME = v)
                .build());

        return builder.build();
    }
}
