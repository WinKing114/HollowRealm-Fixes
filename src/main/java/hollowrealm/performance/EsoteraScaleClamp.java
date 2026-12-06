package hollowrealm.performance;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Applies an independent GUI scale clamp solely while Esotera's SkillScreen is open,
 * leaving global options.guiScale / options.txt untouched and restoring vanilla scale
 * immediately upon leaving SkillScreen or resizing the display.
 */
public final class EsoteraScaleClamp {
    static final String ESOTERA_SKILL_SCREEN_CLASS = "it.mralxart.esotera.client.gui.SkillScreen";

    private static boolean overrideActive;

    private EsoteraScaleClamp() {
    }

    public static void onScreenChanged(Minecraft mc) {
        syncScale(mc, false);
    }

    public static void onResizeDisplay(Minecraft mc) {
        syncScale(mc, true);
    }

    public static void ensureRestoredIfNeeded(Minecraft mc) {
        if (!overrideActive) {
            return;
        }
        if (mc == null || !isEsoteraSkillScreen(mc.f_91080_) || !HRFixesConfig.isEsoteraScaleClampEnabled()) {
            syncScale(mc, false);
        }
    }

    static boolean isEsoteraSkillScreen(Screen screen) {
        return screen != null && ESOTERA_SKILL_SCREEN_CLASS.equals(screen.getClass().getName());
    }

    private static void syncScale(Minecraft mc, boolean vanillaJustApplied) {
        if (mc == null) {
            overrideActive = false;
            return;
        }
        Window window = mc.m_91268_();
        if (window == null || mc.f_91066_ == null) {
            overrideActive = false;
            return;
        }
        boolean forceUnicode = mc.m_91390_();
        int configuredGuiScale = mc.f_91066_.m_231928_().m_231551_();
        int vanillaScale = window.m_85385_(configuredGuiScale, forceUnicode);

        if (isEsoteraSkillScreen(mc.f_91080_)) {
            int maxHardwareScale = window.m_85385_(0, forceUnicode);
            int targetScale = computeClampedScale(
                    window.m_85441_(),
                    window.m_85442_(),
                    vanillaScale,
                    maxHardwareScale,
                    HRFixesConfig.isEsoteraScaleClampEnabled(),
                    HRFixesConfig.getEsoteraMinLogicalWidth(),
                    HRFixesConfig.getEsoteraMaxLogicalWidth(),
                    HRFixesConfig.getEsoteraMinLogicalHeight(),
                    HRFixesConfig.getEsoteraMaxLogicalHeight(),
                    HRFixesConfig.getEsoteraFixedScaleOverride());
            if (targetScale != vanillaScale) {
                if (window.m_85449_() != (double) targetScale) {
                    window.m_85378_((double) targetScale);
                }
                overrideActive = true;
            } else {
                if (overrideActive && !vanillaJustApplied && window.m_85449_() != (double) vanillaScale) {
                    window.m_85378_((double) vanillaScale);
                }
                overrideActive = false;
            }
            return;
        }

        if (overrideActive) {
            overrideActive = false;
            if (!vanillaJustApplied && window.m_85449_() != (double) vanillaScale) {
                window.m_85378_((double) vanillaScale);
            }
        }
    }

    static int computeClampedScale(
            int framebufferWidth,
            int framebufferHeight,
            int vanillaScale,
            int maxHardwareScale,
            boolean enabled,
            int minLogicalWidth,
            int maxLogicalWidth,
            int minLogicalHeight,
            int maxLogicalHeight,
            int fixedScaleOverride) {
        int safeVanilla = Math.max(1, vanillaScale);
        if (!enabled || framebufferWidth <= 0 || framebufferHeight <= 0) {
            return safeVanilla;
        }
        int hwCap = Math.max(1, maxHardwareScale);
        if (fixedScaleOverride > 0) {
            return Math.max(1, Math.min(fixedScaleOverride, hwCap));
        }

        int minW = Math.max(1, minLogicalWidth);
        int maxW = Math.max(minW, maxLogicalWidth);
        int minH = Math.max(1, minLogicalHeight);
        int maxH = Math.max(minH, maxLogicalHeight);

        int maxAllowedScale = Math.min(hwCap, Math.max(1, Math.min(framebufferWidth / minW, framebufferHeight / minH)));
        int minNeededScale = Math.max(1, (int) Math.ceil(Math.max(
                framebufferWidth / (double) maxW,
                framebufferHeight / (double) maxH)));
        // Never allow minimum-scale clamping to push the logical viewport below minLogicalWidth x minLogicalHeight.
        int minAllowedScale = Math.min(minNeededScale, maxAllowedScale);

        if (safeVanilla < minAllowedScale) {
            return minAllowedScale;
        }
        if (safeVanilla > maxAllowedScale) {
            return maxAllowedScale;
        }
        return safeVanilla;
    }

    static boolean isOverrideActiveForTests() {
        return overrideActive;
    }

    static void resetForTests() {
        overrideActive = false;
    }
}
