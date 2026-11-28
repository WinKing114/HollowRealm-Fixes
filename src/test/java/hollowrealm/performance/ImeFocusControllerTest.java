package hollowrealm.performance;

import hollowrealm.performance.ime.ImeConfig;
import hollowrealm.performance.ime.ImeFocusController;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

public class ImeFocusControllerTest {
    private record StateEvent(boolean imEnabled, boolean englishMode) {
    }

    @Test
    void togglesImeOnlyOnStateTransitionsAndDisablesInWorld() {
        List<StateEvent> events = new ArrayList<>();
        ImeFocusController controller = new ImeFocusController((im, eng, force) -> events.add(new StateEvent(im, eng)));
        ImeConfig cfg = ImeConfig.createDefaultInMemory();

        // In-world gameplay -> disabled
        controller.update(cfg, true, false, false, false, false, false, false, false);
        Assertions.assertEquals(List.of(new StateEvent(false, false)), events);
        Assertions.assertFalse(controller.isImeEnabled());

        // Steady-state tick -> no redundant native call
        controller.update(cfg, true, false, false, false, false, false, false, false);
        Assertions.assertEquals(1, events.size());

        // Open inventory without focused search box -> stays disabled
        controller.update(cfg, true, true, false, false, false, false, false, false);
        Assertions.assertEquals(1, events.size());

        // Focus JEI / FTB / EditBox search field -> enabled (CJK)
        controller.update(cfg, true, true, false, false, false, true, false, false);
        Assertions.assertTrue(controller.isImeEnabled());
        Assertions.assertFalse(controller.isEnglishMode());

        // Close screen back to world -> disabled immediately so WASD works
        controller.update(cfg, true, false, false, false, false, false, false, false);
        Assertions.assertFalse(controller.isImeEnabled());

        // Chat / Sign / Book screen -> enabled (CJK), then '/' command switches to English
        controller.update(cfg, true, true, false, false, true, false, false, false);
        Assertions.assertTrue(controller.isImeEnabled());
        Assertions.assertFalse(controller.isEnglishMode());

        controller.update(cfg, true, true, false, false, true, false, true, false);
        Assertions.assertTrue(controller.isImeEnabled());
        Assertions.assertTrue(controller.isEnglishMode());

        // Deleting '/' restores CJK
        controller.update(cfg, true, true, false, false, true, false, false, false);
        Assertions.assertFalse(controller.isEnglishMode());

        // Window loses focus (Alt-Tab) -> disabled, then resyncs on regain
        controller.update(cfg, false, true, false, false, true, false, false, false);
        Assertions.assertFalse(controller.isImeEnabled());
        controller.update(cfg, true, true, false, false, true, false, false, true);
        Assertions.assertTrue(controller.isImeEnabled());
    }

    @Test
    void supportsWhitelistBlacklistPrimaryEnglishDisableImAndUnlockHotkey() {
        List<StateEvent> events = new ArrayList<>();
        ImeFocusController controller = new ImeFocusController((im, eng, force) -> events.add(new StateEvent(im, eng)));
        ImeConfig cfg = ImeConfig.createDefaultInMemory();

        // Screen whitelist activates IME even without focused EditBox
        controller.update(cfg, true, true, true, false, false, false, false, false);
        Assertions.assertTrue(controller.isImeEnabled());

        // Screen blacklist blocks IME even with focused EditBox
        controller.update(cfg, true, true, true, true, true, true, false, false);
        Assertions.assertFalse(controller.isImeEnabled());

        // primaryEnglishState = ENG -> search boxes start in English while ChatScreen stays CJK
        cfg.basicSettings.primaryEnglishState = ImeConfig.PrimaryEnglishState.ENG;
        controller.update(cfg, true, true, false, false, false, true, false, false);
        Assertions.assertTrue(controller.isImeEnabled());
        Assertions.assertTrue(controller.isEnglishMode());

        controller.update(cfg, true, true, false, false, true, false, false, false);
        Assertions.assertTrue(controller.isImeEnabled());
        Assertions.assertFalse(controller.isEnglishMode());

        // DISABLE_IM detaches IME whenever English mode is wanted
        cfg.basicSettings.englishStateImpl = ImeConfig.EnglishStateImpl.DISABLE_IM;
        controller.update(cfg, true, true, false, false, true, false, true, false);
        Assertions.assertFalse(controller.isImeEnabled());

        // Unlock hotkey forces IME on inside open screen, and clears when screen closes
        Assertions.assertTrue(controller.toggleUnlockOverride(cfg));
        Assertions.assertTrue(controller.isImeEnabled());
        Assertions.assertFalse(controller.isEnglishMode());

        controller.update(cfg, true, false, false, false, false, false, false, false);
        Assertions.assertFalse(controller.isUnlockOverrideActive());
        Assertions.assertFalse(controller.isImeEnabled());
    }
}
