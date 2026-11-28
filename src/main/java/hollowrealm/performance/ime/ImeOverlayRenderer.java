package hollowrealm.performance.ime;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Renders the IMBlocker-style in-game IME preedit + candidate overlay (when
 * {@code windowsCompatibilitySettings.enableIngameIME} is active) and a brief
 * {@code 中 / EN} state indicator badge near the active text caret.
 * All Minecraft calls use verified Forge 1.20.1 SRG names.
 */
public final class ImeOverlayRenderer {
    private static final long BADGE_DURATION_MS = 1400L;

    private ImeOverlayRenderer() {
    }

    public static void render(GuiGraphics graphics, int guiCaretX, int guiCaretY, int lineHeight, ImeConfig cfg, boolean imeEnabled) {
        Minecraft mc = Minecraft.m_91087_();
        if (mc == null || mc.f_91062_ == null || !imeEnabled) {
            return;
        }
        Font font = mc.f_91062_;
        WindowsImm32Bridge.IngameImeSnapshot snap = WindowsImm32Bridge.snapshot();
        int screenW = graphics.m_280168_() != null ? mc.m_91268_().m_85445_() : 854;
        int screenH = mc.m_91268_().m_85447_();

        int x = Math.max(4, Math.min(guiCaretX, Math.max(4, screenW - 140)));
        int y = Math.max(4, Math.min(guiCaretY + Math.max(10, lineHeight) + 2, Math.max(4, screenH - 28)));

        if (cfg.windowsCompatibilitySettings.enableIngameIME
                && (!snap.preedit.isEmpty() || snap.candidates.length > 0)) {
            int maxW = Math.max(80, font.m_92895_(snap.preedit) + 12);
            for (int i = 0; i < snap.candidates.length; i++) {
                String row = (i + 1) + ". " + snap.candidates[i];
                maxW = Math.max(maxW, font.m_92895_(row) + 12);
            }
            int rowH = 12;
            int totalH = (snap.preedit.isEmpty() ? 0 : rowH) + snap.candidates.length * rowH + 6;
            if (x + maxW > screenW - 4) x = Math.max(4, screenW - maxW - 4);
            if (y + totalH > screenH - 4) y = Math.max(4, guiCaretY - totalH - 4);

            graphics.m_280509_(x, y, x + maxW, y + totalH, 0xD814141C);
            int curY = y + 3;
            if (!snap.preedit.isEmpty()) {
                graphics.m_280056_(font, snap.preedit, x + 5, curY, 0xFFE6C875, true);
                curY += rowH;
            }
            for (int i = 0; i < snap.candidates.length; i++) {
                int color = (i == snap.selectedIndex) ? 0xFF7CF5FF : 0xFFE8E8F0;
                graphics.m_280056_(font, (i + 1) + ". " + snap.candidates[i], x + 5, curY, color, false);
                curY += rowH;
            }
            return;
        }

        long age = System.currentTimeMillis() - snap.stateChangeTimeMs;
        if (age >= 0 && age < BADGE_DURATION_MS) {
            String badge = snap.englishMode ? "EN" : "中";
            int bw = font.m_92895_(badge) + 8;
            int bx = Math.max(4, Math.min(guiCaretX + 2, screenW - bw - 4));
            int by = Math.max(4, guiCaretY - 14);
            graphics.m_280509_(bx, by, bx + bw, by + 12, 0xC814141C);
            graphics.m_280056_(font, badge, bx + 4, by + 2, snap.englishMode ? 0xFF9CD3FF : 0xFFFFD875, false);
        }
    }
}
