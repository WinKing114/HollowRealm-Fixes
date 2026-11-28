package hollowrealm.performance.ime;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.Structure;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef.HWND;
import com.sun.jna.platform.win32.WinDef.LPARAM;
import com.sun.jna.platform.win32.WinDef.LRESULT;
import com.sun.jna.platform.win32.WinDef.POINT;
import com.sun.jna.platform.win32.WinDef.RECT;
import com.sun.jna.platform.win32.WinDef.WPARAM;
import com.sun.jna.platform.win32.WinNT.HANDLE;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.win32.StdCallLibrary;
import com.sun.jna.win32.W32APIOptions;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.glfw.GLFWNativeWin32;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Windows IMM32 + User32 bridge providing full IMBlocker capabilities:
 * context attachment/detachment, async conversion status (CJK/ENG) switching,
 * composition/candidate cursor tracking, composition font sizing, and optional
 * exclusive-fullscreen In-Game IME preedit + candidate capture.
 */
public final class WindowsImm32Bridge {
    private static final Logger LOG = LogManager.getLogger("HR Fixes");

    private static final int IACE_DEFAULT = 0x0010;
    private static final int NI_COMPOSITIONSTR = 0x0015;
    private static final int CPS_CANCEL = 0x0004;
    private static final int IME_CMODE_NATIVE = 0x0001;
    private static final int IME_CMODE_FULLSHAPE = 0x0008;
    private static final int CFS_POINT = 0x0002;
    private static final int CFS_CANDIDATEPOS = 0x0040;

    private static final int GWLP_WNDPROC = -4;
    private static final int WM_IME_SETCONTEXT = 0x0281;
    private static final int WM_IME_NOTIFY = 0x0282;
    private static final int WM_IME_STARTCOMPOSITION = 0x010D;
    private static final int WM_IME_ENDCOMPOSITION = 0x010E;
    private static final int WM_IME_COMPOSITION = 0x010F;
    private static final long ISC_SHOWUICANDIDATEWINDOW = 0x00000001L;
    private static final int IMN_CLOSESTATUSWINDOW = 0x0001;
    private static final int IMN_OPENCANDIDATE = 0x0005;
    private static final int IMN_CHANGECANDIDATE = 0x0003;
    private static final int IMN_CLOSECANDIDATE = 0x0004;
    private static final int IMN_SETCONVERSIONMODE = 0x0006;
    private static final int GCS_COMPSTR = 0x0008;
    private static final int GCS_CURSORPOS = 0x0080;

    private static volatile boolean disabled = false;
    private static volatile boolean loggedInit = false;
    private static volatile boolean lastEnglishMode = false;
    private static volatile long stateChangeTimeMs = 0L;
    private static volatile long lastImOnTimestampMs = 0L;
    private static volatile String preeditText = "";
    private static volatile int preeditCursor = 0;
    private static volatile String[] candidateList = new String[0];
    private static volatile int candidateSelection = 0;

    private static volatile HWND activeHwnd = null;
    private static volatile Pointer originalWndProc = null;
    private static volatile WindowProcCallback wndProcCallback = null;
    private static volatile boolean wndProcHooked = false;

    private static final SetConversionStateWorker CONVERSION_WORKER = new SetConversionStateWorker();

    public static final class IngameImeSnapshot {
        public final String preedit;
        public final int cursorPos;
        public final String[] candidates;
        public final int selectedIndex;
        public final boolean englishMode;
        public final long stateChangeTimeMs;

        public IngameImeSnapshot(String preedit, int cursorPos, String[] candidates,
                                 int selectedIndex, boolean englishMode, long stateChangeTimeMs) {
            this.preedit = preedit;
            this.cursorPos = cursorPos;
            this.candidates = candidates;
            this.selectedIndex = selectedIndex;
            this.englishMode = englishMode;
            this.stateChangeTimeMs = stateChangeTimeMs;
        }
    }

    public static class COMPOSITIONFORM extends Structure {
        public int dwStyle;
        public POINT ptCurrentPos = new POINT();
        public RECT rcArea = new RECT();

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("dwStyle", "ptCurrentPos", "rcArea");
        }
    }

    public static class CANDIDATEFORM extends Structure {
        public int dwIndex;
        public int dwStyle;
        public POINT ptCurrentPos = new POINT();
        public RECT rcArea = new RECT();

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("dwIndex", "dwStyle", "ptCurrentPos", "rcArea");
        }
    }

    public static class LOGFONTW extends Structure {
        public int lfHeight;
        public int lfWidth;
        public int lfEscapement;
        public int lfOrientation;
        public int lfWeight;
        public byte lfItalic;
        public byte lfUnderline;
        public byte lfStrikeOut;
        public byte lfCharSet;
        public byte lfOutPrecision;
        public byte lfClipPrecision;
        public byte lfQuality;
        public byte lfPitchAndFamily;
        public char[] lfFaceName = new char[32];

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList(
                    "lfHeight", "lfWidth", "lfEscapement", "lfOrientation", "lfWeight",
                    "lfItalic", "lfUnderline", "lfStrikeOut", "lfCharSet", "lfOutPrecision",
                    "lfClipPrecision", "lfQuality", "lfPitchAndFamily", "lfFaceName");
        }
    }

    public interface Imm32 extends StdCallLibrary {
        Imm32 INSTANCE = Native.load("imm32", Imm32.class, W32APIOptions.DEFAULT_OPTIONS);

        HANDLE ImmGetContext(HWND hWnd);

        boolean ImmReleaseContext(HWND hWnd, HANDLE hIMC);

        boolean ImmAssociateContextEx(HWND hWnd, HANDLE hIMC, int dwFlags);

        boolean ImmNotifyIME(HANDLE hIMC, int dwAction, int dwIndex, int dwValue);

        boolean ImmGetOpenStatus(HANDLE hIMC);

        boolean ImmSetOpenStatus(HANDLE hIMC, boolean fOpen);

        boolean ImmGetConversionStatus(HANDLE hIMC, IntByReference lpfdwConversion, IntByReference lpfdwSentence);

        boolean ImmSetConversionStatus(HANDLE hIMC, int fdwConversion, int fdwSentence);

        boolean ImmSetCompositionWindow(HANDLE hIMC, COMPOSITIONFORM lpCompForm);

        boolean ImmSetCandidateWindow(HANDLE hIMC, CANDIDATEFORM lpCandidate);

        boolean ImmGetCompositionFontW(HANDLE hIMC, LOGFONTW lplf);

        boolean ImmSetCompositionFontW(HANDLE hIMC, LOGFONTW lplf);

        int ImmGetCompositionStringW(HANDLE hIMC, int dwIndex, char[] lpBuf, int dwBufLen);

        int ImmGetCandidateListW(HANDLE hIMC, int dwIndex, Pointer lpCandList, int dwBufLen);
    }

    public interface WindowProcCallback extends StdCallLibrary.StdCallCallback {
        LRESULT callback(HWND hWnd, int uMsg, WPARAM wParam, LPARAM lParam);
    }

    public interface User32Ext extends StdCallLibrary {
        User32Ext INSTANCE = Native.load("user32", User32Ext.class, W32APIOptions.DEFAULT_OPTIONS);

        Pointer SetWindowLongPtrW(HWND hWnd, int nIndex, WindowProcCallback dwNewLong);

        Pointer SetWindowLongPtrW(HWND hWnd, int nIndex, Pointer dwNewLong);

        LRESULT CallWindowProcW(Pointer lpPrevWndFunc, HWND hWnd, int Msg, WPARAM wParam, LPARAM lParam);
    }

    private WindowsImm32Bridge() {
    }

    public static boolean isSupported() {
        if (disabled) {
            return false;
        }
        String os = System.getProperty("os.name", "");
        return os.regionMatches(true, 0, "Windows", 0, 7);
    }

    public static void applyImeState(long glfwWindowHandle, boolean enabled, boolean englishMode, ImeConfig cfg) {
        if (!isSupported() || glfwWindowHandle == 0L) {
            return;
        }
        try {
            HWND hwnd = resolveHwnd(glfwWindowHandle);
            if (hwnd == null) {
                return;
            }
            activeHwnd = hwnd;
            Imm32 imm = Imm32.INSTANCE;
            if (!loggedInit) {
                loggedInit = true;
                LOG.info("Initialized Windows IMM32 focus guard (IMBlocker full feature set)");
            }
            if (cfg.windowsCompatibilitySettings.enableIngameIME && !wndProcHooked) {
                installWndProcHook(hwnd);
            } else if (!cfg.windowsCompatibilitySettings.enableIngameIME && wndProcHooked) {
                clearCompositionState();
            }

            if (enabled) {
                imm.ImmAssociateContextEx(hwnd, null, IACE_DEFAULT);
                lastImOnTimestampMs = System.currentTimeMillis();
                if (cfg.windowsCompatibilitySettings.enableConversionStatusApi
                        && cfg.basicSettings.englishStateImpl == ImeConfig.EnglishStateImpl.CONVERSION_STATUS) {
                    CONVERSION_WORKER.request(hwnd, englishMode);
                }
            } else {
                clearCompositionState();
                HANDLE himc = imm.ImmGetContext(hwnd);
                if (himc != null) {
                    try {
                        imm.ImmNotifyIME(himc, NI_COMPOSITIONSTR, CPS_CANCEL, 0);
                        imm.ImmSetOpenStatus(himc, false);
                    } finally {
                        imm.ImmReleaseContext(hwnd, himc);
                    }
                }
                imm.ImmAssociateContextEx(hwnd, null, 0);
            }

            if (lastEnglishMode != englishMode) {
                lastEnglishMode = englishMode;
                stateChangeTimeMs = System.currentTimeMillis();
            }
        } catch (Throwable t) {
            disabled = true;
            LOG.warn("Windows IMM32 focus guard disabled after native error: {}", t.toString());
        }
    }

    public static void updateCursorPosition(long glfwWindowHandle, int pixelX, int pixelY, int lineHeightPx, ImeConfig cfg) {
        if (!isSupported() || glfwWindowHandle == 0L) {
            return;
        }
        if (!cfg.windowsCompatibilitySettings.enableCursorPositionTracking
                && !cfg.windowsCompatibilitySettings.enableCompositionFontTweaks) {
            return;
        }
        try {
            HWND hwnd = resolveHwnd(glfwWindowHandle);
            if (hwnd == null) {
                return;
            }
            Imm32 imm = Imm32.INSTANCE;
            HANDLE himc = imm.ImmGetContext(hwnd);
            if (himc == null) {
                return;
            }
            try {
                if (cfg.windowsCompatibilitySettings.enableCursorPositionTracking) {
                    COMPOSITIONFORM cf = new COMPOSITIONFORM();
                    cf.dwStyle = CFS_POINT;
                    cf.ptCurrentPos.x = Math.max(0, pixelX);
                    cf.ptCurrentPos.y = Math.max(0, pixelY);
                    imm.ImmSetCompositionWindow(himc, cf);

                    CANDIDATEFORM cand = new CANDIDATEFORM();
                    cand.dwIndex = 0;
                    cand.dwStyle = CFS_CANDIDATEPOS;
                    cand.ptCurrentPos.x = Math.max(0, pixelX);
                    cand.ptCurrentPos.y = Math.max(0, pixelY + Math.max(12, lineHeightPx));
                    imm.ImmSetCandidateWindow(himc, cand);
                }
                if (cfg.windowsCompatibilitySettings.enableCompositionFontTweaks && lineHeightPx > 0) {
                    LOGFONTW lf = new LOGFONTW();
                    if (imm.ImmGetCompositionFontW(himc, lf)) {
                        int targetHeight = -Math.max(12, Math.min(48, lineHeightPx));
                        if (lf.lfHeight != targetHeight) {
                            lf.lfHeight = targetHeight;
                            imm.ImmSetCompositionFontW(himc, lf);
                        }
                    }
                }
            } finally {
                imm.ImmReleaseContext(hwnd, himc);
            }
        } catch (Throwable ignored) {
        }
    }

    public static IngameImeSnapshot snapshot() {
        return new IngameImeSnapshot(
                preeditText,
                preeditCursor,
                candidateList,
                candidateSelection,
                lastEnglishMode,
                stateChangeTimeMs);
    }

    private static HWND resolveHwnd(long glfwWindowHandle) {
        long hwndPtr = GLFWNativeWin32.glfwGetWin32Window(glfwWindowHandle);
        if (hwndPtr == 0L) {
            return null;
        }
        return new HWND(Pointer.createConstant(hwndPtr));
    }

    private static synchronized void installWndProcHook(HWND hwnd) {
        if (wndProcHooked) {
            return;
        }
        wndProcCallback = (hWnd, uMsg, wParam, lParam) -> {
            ImeConfig cfg = ImeConfig.get();
            if (cfg.windowsCompatibilitySettings.enableIngameIME) {
                if (uMsg == WM_IME_SETCONTEXT) {
                    long cleaned = lParam.longValue() & ~ISC_SHOWUICANDIDATEWINDOW;
                    return User32Ext.INSTANCE.CallWindowProcW(originalWndProc, hWnd, uMsg, wParam, new LPARAM(cleaned));
                }
                if (uMsg == WM_IME_STARTCOMPOSITION) {
                    preeditText = "";
                    preeditCursor = 0;
                    return new LRESULT(0);
                }
                if (uMsg == WM_IME_COMPOSITION) {
                    int flags = lParam.intValue();
                    if ((flags & GCS_COMPSTR) != 0) {
                        readComposition(hWnd);
                    }
                    return User32Ext.INSTANCE.CallWindowProcW(originalWndProc, hWnd, uMsg, wParam, lParam);
                }
                if (uMsg == WM_IME_ENDCOMPOSITION) {
                    clearCompositionState();
                    return new LRESULT(0);
                }
                if (uMsg == WM_IME_NOTIFY) {
                    int cmd = wParam.intValue();
                    if (cmd == IMN_OPENCANDIDATE || cmd == IMN_CHANGECANDIDATE) {
                        readCandidates(hWnd);
                        return new LRESULT(0);
                    }
                    if (cmd == IMN_CLOSECANDIDATE || cmd == IMN_CLOSESTATUSWINDOW) {
                        candidateList = new String[0];
                        candidateSelection = 0;
                        return new LRESULT(0);
                    }
                    if (cmd == IMN_SETCONVERSIONMODE) {
                        syncConversionIndicator(hWnd);
                    }
                }
            }
            return User32Ext.INSTANCE.CallWindowProcW(originalWndProc, hWnd, uMsg, wParam, lParam);
        };
        originalWndProc = User32Ext.INSTANCE.SetWindowLongPtrW(hwnd, GWLP_WNDPROC, wndProcCallback);
        wndProcHooked = originalWndProc != null;
    }

    private static void readComposition(HWND hwnd) {
        Imm32 imm = Imm32.INSTANCE;
        HANDLE himc = imm.ImmGetContext(hwnd);
        if (himc == null) {
            return;
        }
        try {
            int bytes = imm.ImmGetCompositionStringW(himc, GCS_COMPSTR, null, 0);
            if (bytes > 0) {
                char[] buf = new char[bytes / 2];
                imm.ImmGetCompositionStringW(himc, GCS_COMPSTR, buf, bytes);
                preeditText = new String(buf);
            } else {
                preeditText = "";
            }
            int cursor = imm.ImmGetCompositionStringW(himc, GCS_CURSORPOS, null, 0);
            preeditCursor = Math.max(0, Math.min(cursor, preeditText.length()));
        } finally {
            imm.ImmReleaseContext(hwnd, himc);
        }
    }

    private static void readCandidates(HWND hwnd) {
        Imm32 imm = Imm32.INSTANCE;
        HANDLE himc = imm.ImmGetContext(hwnd);
        if (himc == null) {
            return;
        }
        try {
            int size = imm.ImmGetCandidateListW(himc, 0, null, 0);
            if (size <= 24) {
                candidateList = new String[0];
                return;
            }
            com.sun.jna.Memory mem = new com.sun.jna.Memory(size);
            imm.ImmGetCandidateListW(himc, 0, mem, size);
            int count = mem.getInt(8);
            int selection = mem.getInt(12);
            int pageStart = mem.getInt(16);
            int pageSize = Math.max(1, mem.getInt(20));
            int visible = Math.min(pageSize, Math.max(0, count - pageStart));
            String[] out = new String[visible];
            for (int i = 0; i < visible; i++) {
                int offset = mem.getInt(24 + (pageStart + i) * 4);
                out[i] = (offset >= 24 && offset < size) ? mem.getWideString(offset) : "";
            }
            candidateList = out;
            candidateSelection = Math.max(0, selection - pageStart);
        } finally {
            imm.ImmReleaseContext(hwnd, himc);
        }
    }

    private static void syncConversionIndicator(HWND hwnd) {
        Imm32 imm = Imm32.INSTANCE;
        HANDLE himc = imm.ImmGetContext(hwnd);
        if (himc == null) {
            return;
        }
        try {
            IntByReference conv = new IntByReference();
            IntByReference sent = new IntByReference();
            if (imm.ImmGetConversionStatus(himc, conv, sent)) {
                boolean eng = (conv.getValue() & IME_CMODE_NATIVE) == 0;
                if (lastEnglishMode != eng) {
                    lastEnglishMode = eng;
                    stateChangeTimeMs = System.currentTimeMillis();
                }
            }
        } finally {
            imm.ImmReleaseContext(hwnd, himc);
        }
    }

    private static void clearCompositionState() {
        preeditText = "";
        preeditCursor = 0;
        candidateList = new String[0];
        candidateSelection = 0;
    }

    private static final class SetConversionStateWorker implements Runnable {
        private final AtomicBoolean started = new AtomicBoolean(false);
        private volatile HWND pendingHwnd;
        private volatile boolean pendingEnglish;
        private volatile boolean hasPending;

        void request(HWND hwnd, boolean englishMode) {
            if (started.compareAndSet(false, true)) {
                Thread t = new Thread(this, "HRFixes-IME-Conversion");
                t.setDaemon(true);
                t.start();
            }
            synchronized (this) {
                pendingHwnd = hwnd;
                pendingEnglish = englishMode;
                hasPending = true;
                notifyAll();
            }
        }

        @Override
        public void run() {
            while (true) {
                HWND hwnd;
                boolean eng;
                synchronized (this) {
                    while (!hasPending) {
                        try {
                            wait();
                        } catch (InterruptedException ignored) {
                        }
                    }
                    hwnd = pendingHwnd;
                    eng = pendingEnglish;
                    hasPending = false;
                }
                long elapsed = System.currentTimeMillis() - lastImOnTimestampMs;
                if (elapsed < 60L) {
                    try {
                        Thread.sleep(60L - elapsed);
                    } catch (InterruptedException ignored) {
                    }
                }
                applyConversionStatus(hwnd, eng);
            }
        }

        private static void applyConversionStatus(HWND hwnd, boolean englishMode) {
            if (hwnd == null || disabled) {
                return;
            }
            try {
                Imm32 imm = Imm32.INSTANCE;
                HANDLE himc = imm.ImmGetContext(hwnd);
                if (himc == null) {
                    return;
                }
                try {
                    if (!imm.ImmGetOpenStatus(himc)) {
                        imm.ImmSetOpenStatus(himc, true);
                    }
                    IntByReference conv = new IntByReference();
                    IntByReference sent = new IntByReference();
                    if (imm.ImmGetConversionStatus(himc, conv, sent)) {
                        int val = conv.getValue();
                        int next = englishMode
                                ? (val & ~IME_CMODE_NATIVE & ~IME_CMODE_FULLSHAPE)
                                : (val | IME_CMODE_NATIVE);
                        if (next != val) {
                            imm.ImmSetConversionStatus(himc, next, sent.getValue());
                        }
                    }
                } finally {
                    imm.ImmReleaseContext(hwnd, himc);
                }
            } catch (Throwable ignored) {
            }
        }
    }
}
