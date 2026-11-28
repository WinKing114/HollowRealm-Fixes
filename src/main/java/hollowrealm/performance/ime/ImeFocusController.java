package hollowrealm.performance.ime;

import java.util.Objects;

/**
 * Pure-Java state machine deciding both:
 * <ul>
 *   <li>whether the OS Input Method Editor (IME) should be attached/active, and</li>
 *   <li>whether the active IME should be forced into temporary English conversion mode
 *       (e.g. when typing commands matching {@code commandPrefixRegex} or when
 *       {@code primaryEnglishState == ENG}).</li>
 * </ul>
 */
public final class ImeFocusController {
    @FunctionalInterface
    public interface StateSink {
        void apply(boolean imEnabled, boolean englishMode, boolean forceSync);
    }

    private final StateSink stateSink;
    private boolean windowActive = true;
    private boolean hasScreen = false;
    private boolean fullscreenTextScreen = false;
    private boolean focusedTextWidget = false;
    private boolean commandMode = false;
    private boolean screenWhitelisted = false;
    private boolean screenBlacklisted = false;
    private boolean unlockOverride = false;

    private Boolean lastAppliedImEnabled = null;
    private Boolean lastAppliedEnglishMode = null;

    public ImeFocusController(StateSink stateSink) {
        this.stateSink = Objects.requireNonNull(stateSink, "stateSink");
    }

    public static boolean shouldEnableIme(
            boolean enabled,
            boolean windowActive,
            boolean hasScreen,
            boolean screenWhitelisted,
            boolean screenBlacklisted,
            boolean fullscreenTextScreen,
            boolean focusedTextWidget,
            boolean unlockOverride,
            ImeConfig.EnglishStateImpl impl,
            boolean conversionStatusApiEnabled,
            boolean commandMode,
            ImeConfig.PrimaryEnglishState primaryEnglishState) {
        if (!enabled || !windowActive || !hasScreen || screenBlacklisted) {
            return false;
        }
        if (unlockOverride) {
            return true;
        }
        boolean textActive = screenWhitelisted || fullscreenTextScreen || focusedTextWidget;
        if (!textActive) {
            return false;
        }
        boolean wantEnglish = shouldUseEnglishMode(fullscreenTextScreen, screenWhitelisted, commandMode, primaryEnglishState);
        boolean useDisableImFallback = impl == ImeConfig.EnglishStateImpl.DISABLE_IM
                || (impl == ImeConfig.EnglishStateImpl.CONVERSION_STATUS && !conversionStatusApiEnabled);
        if (wantEnglish && useDisableImFallback) {
            return false;
        }
        return true;
    }

    public static boolean shouldUseEnglishMode(
            boolean fullscreenTextScreen,
            boolean screenWhitelisted,
            boolean commandMode,
            ImeConfig.PrimaryEnglishState primaryEnglishState) {
        if (commandMode) {
            return true;
        }
        if (primaryEnglishState == ImeConfig.PrimaryEnglishState.ENG
                && !fullscreenTextScreen
                && !screenWhitelisted) {
            return true;
        }
        return false;
    }

    public synchronized void update(
            ImeConfig cfg,
            boolean windowActive,
            boolean hasScreen,
            boolean screenWhitelisted,
            boolean screenBlacklisted,
            boolean fullscreenTextScreen,
            boolean focusedTextWidget,
            boolean commandMode,
            boolean forceSync) {
        this.windowActive = windowActive;
        this.hasScreen = hasScreen;
        this.screenWhitelisted = screenWhitelisted;
        this.screenBlacklisted = screenBlacklisted;
        this.fullscreenTextScreen = fullscreenTextScreen;
        this.focusedTextWidget = focusedTextWidget;
        this.commandMode = commandMode;
        if (!hasScreen) {
            this.unlockOverride = false;
        }

        boolean desiredIm = shouldEnableIme(
                cfg.basicSettings.enabled,
                windowActive,
                hasScreen,
                screenWhitelisted,
                screenBlacklisted,
                fullscreenTextScreen,
                focusedTextWidget,
                this.unlockOverride,
                cfg.basicSettings.englishStateImpl,
                cfg.windowsCompatibilitySettings.enableConversionStatusApi,
                commandMode,
                cfg.basicSettings.primaryEnglishState);
        boolean desiredEnglish = !this.unlockOverride && shouldUseEnglishMode(
                fullscreenTextScreen,
                screenWhitelisted,
                commandMode,
                cfg.basicSettings.primaryEnglishState);

        if (forceSync
                || this.lastAppliedImEnabled == null
                || this.lastAppliedImEnabled.booleanValue() != desiredIm
                || this.lastAppliedEnglishMode == null
                || this.lastAppliedEnglishMode.booleanValue() != desiredEnglish) {
            this.lastAppliedImEnabled = desiredIm;
            this.lastAppliedEnglishMode = desiredEnglish;
            this.stateSink.apply(desiredIm, desiredEnglish, forceSync);
        }
    }

    public synchronized boolean toggleUnlockOverride(ImeConfig cfg) {
        if (!this.hasScreen) {
            this.unlockOverride = false;
            return false;
        }
        this.unlockOverride = !this.unlockOverride;
        update(cfg, this.windowActive, this.hasScreen, this.screenWhitelisted, this.screenBlacklisted,
                this.fullscreenTextScreen, this.focusedTextWidget, this.commandMode, true);
        return this.unlockOverride;
    }

    public synchronized void clearUnlockOverride() {
        this.unlockOverride = false;
    }

    public synchronized boolean isUnlockOverrideActive() {
        return this.unlockOverride;
    }

    public synchronized boolean isImeEnabled() {
        return this.lastAppliedImEnabled != null && this.lastAppliedImEnabled.booleanValue();
    }

    public synchronized boolean isEnglishMode() {
        return this.lastAppliedEnglishMode != null && this.lastAppliedEnglishMode.booleanValue();
    }
}
