package hollowrealm.performance.ime;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractCommandBlockEditScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import org.lwjgl.glfw.GLFW;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;

/**
 * Client-side tracker bridging Minecraft screens, vanilla EditBox/MultiLineEditBox,
 * ChatScreen command prefixes, mod text widgets (FTB Library, JEI, SophisticatedCore,
 * Ars Nouveau, FancyMenu), cursor coordinates, and the IME unlock keybinding into
 * {@link ImeFocusController} and {@link WindowsImm32Bridge}.
 * All Minecraft calls use verified Forge 1.20.1 SRG names.
 */
public final class ImeClientTracker {
    public static final KeyMapping UNLOCK_IME_KEY = new KeyMapping(
            "key.hrfixes.unlock_ime",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT,
            "key.categories.hrfixes");

    private static final ImeFocusController CONTROLLER = new ImeFocusController((imEnabled, englishMode, forceSync) -> {
        Minecraft mc = Minecraft.m_91087_();
        if (mc != null && mc.m_91268_() != null) {
            WindowsImm32Bridge.applyImeState(mc.m_91268_().m_85439_(), imEnabled, englishMode, ImeConfig.get());
        }
    });

    private static WeakReference<Object> activeTextWidget = new WeakReference<>(null);
    private static int lastGuiCaretX = 20;
    private static int lastGuiCaretY = 20;
    private static int lastLineHeight = 12;

    private static Field chatInputField;
    private static boolean chatInputFieldInit;

    private static boolean ftbReflectInit = false;
    private static Class<?> ftbScreenWrapperClass;
    private static Method ftbGetGuiMethod;
    private static Method ftbGetWidgetsMethod;
    private static Method ftbIsFocusedMethod;
    private static Class<?> ftbTextBoxClass;
    private static Class<?> ftbMultilineTextBoxClass;
    private static Method ftbGetXMethod;
    private static Method ftbGetYMethod;
    private static Method ftbGetHeightMethod;

    private ImeClientTracker() {
    }

    public static void initClient(IEventBus modBus) {
        ImeConfig.get();
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(UNLOCK_IME_KEY));
        MinecraftForge.EVENT_BUS.addListener((ScreenEvent.KeyPressed.Pre event) -> {
            ImeConfig cfg = ImeConfig.get();
            if (cfg.advanceSettings.enableUnlockKey
                    && UNLOCK_IME_KEY.m_90832_(event.getKeyCode(), event.getScanCode())) {
                CONTROLLER.toggleUnlockOverride(cfg);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((ScreenEvent.Render.Post event) -> {
            ImeConfig cfg = ImeConfig.get();
            if (cfg.basicSettings.enabled && CONTROLLER.isImeEnabled()) {
                ImeOverlayRenderer.render(
                        event.getGuiGraphics(),
                        lastGuiCaretX,
                        lastGuiCaretY,
                        lastLineHeight,
                        cfg,
                        true);
            }
        });
        if (ModList.get().isLoaded("cloth_config")) {
            try {
                ModLoadingContext.get().registerExtensionPoint(
                        ConfigScreenHandler.ConfigScreenFactory.class,
                        () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> ImeClothConfigScreen.create(parent)));
            } catch (Throwable ignored) {
            }
        }
    }

    public static void onConfigReloaded() {
        sync(true);
    }

    public static void onScreenChanged(Screen newScreen) {
        CONTROLLER.clearUnlockOverride();
        if (newScreen == null) {
            activeTextWidget = new WeakReference<>(null);
        } else {
            ImeConfig.get().recordRecoveredScreen(newScreen.getClass().getName());
        }
        sync(false);
    }

    public static void onWindowActiveChanged(boolean active) {
        if (!WindowsImm32Bridge.isSupported()) {
            return;
        }
        sync(active);
    }

    public static void onWidgetFocusChanged(Object widget, boolean focused) {
        if (!WindowsImm32Bridge.isSupported()) {
            return;
        }
        if (focused) {
            activeTextWidget = new WeakReference<>(widget);
        } else if (activeTextWidget.get() == widget) {
            activeTextWidget = new WeakReference<>(null);
        }
        sync(false);
    }

    public static void onChatInputUpdated() {
        if (!WindowsImm32Bridge.isSupported()) {
            return;
        }
        sync(false);
    }

    public static void onClientTick() {
        if (!WindowsImm32Bridge.isSupported()) {
            return;
        }
        sync(false);
    }

    private static void sync(boolean force) {
        if (!WindowsImm32Bridge.isSupported()) {
            return;
        }
        Minecraft mc = Minecraft.m_91087_();
        if (mc == null) {
            return;
        }
        ImeConfig cfg = ImeConfig.get();
        boolean windowActive = mc.m_91302_();
        Screen screen = mc.f_91080_;
        boolean hasScreen = screen != null;
        String screenName = hasScreen ? screen.getClass().getName() : null;
        boolean whitelisted = hasScreen && cfg.isScreenWhitelisted(screenName);
        boolean blacklisted = hasScreen && cfg.isScreenBlacklisted(screenName);
        boolean fullscreenText = isFullscreenTextScreen(screen);
        boolean textWidgetFocused = hasScreen && !fullscreenText && hasFocusedTextInput(screen);
        boolean commandMode = hasScreen && isCommandInputActive(screen, cfg);

        CONTROLLER.update(
                cfg,
                windowActive,
                hasScreen,
                whitelisted,
                blacklisted,
                fullscreenText,
                textWidgetFocused,
                commandMode,
                force);

        if (CONTROLLER.isImeEnabled()) {
            updateCaretPosition(mc, screen, cfg);
        }
    }

    private static boolean isFullscreenTextScreen(Screen screen) {
        return screen instanceof ChatScreen
                || screen instanceof AbstractSignEditScreen
                || screen instanceof BookEditScreen
                || screen instanceof AbstractCommandBlockEditScreen;
    }

    private static boolean isCommandInputActive(Screen screen, ImeConfig cfg) {
        if (screen instanceof ChatScreen chat) {
            EditBox box = getChatEditBox(chat);
            if (box != null) {
                return cfg.matchesCommandPrefix(box.m_94155_());
            }
        }
        return false;
    }

    private static EditBox getChatEditBox(ChatScreen chat) {
        if (!chatInputFieldInit) {
            chatInputFieldInit = true;
            try {
                chatInputField = ChatScreen.class.getDeclaredField("f_95573_");
                chatInputField.setAccessible(true);
            } catch (Throwable ignored) {
                try {
                    chatInputField = ChatScreen.class.getDeclaredField("input");
                    chatInputField.setAccessible(true);
                } catch (Throwable ignored2) {
                    chatInputField = null;
                }
            }
        }
        if (chatInputField != null) {
            try {
                Object val = chatInputField.get(chat);
                if (val instanceof EditBox box) {
                    return box;
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static boolean hasFocusedTextInput(Screen screen) {
        Object tracked = activeTextWidget.get();
        if (isEditableTextWidget(tracked)) {
            return true;
        }
        GuiEventListener focused = screen.m_7222_();
        if (isEditableTextWidget(focused)) {
            activeTextWidget = new WeakReference<>(focused);
            return true;
        }
        for (GuiEventListener child : screen.m_6702_()) {
            if (isEditableTextWidget(child)) {
                activeTextWidget = new WeakReference<>(child);
                return true;
            }
        }
        return hasFocusedFtbTextBox(screen);
    }

    private static boolean isEditableTextWidget(Object widget) {
        if (widget instanceof EditBox box) {
            return box.m_94213_();
        }
        if (widget instanceof MultiLineEditBox box) {
            return box.m_93696_();
        }
        return false;
    }

    private static void updateCaretPosition(Minecraft mc, Screen screen, ImeConfig cfg) {
        Window win = mc.m_91268_();
        if (win == null) {
            return;
        }
        double scale = Math.max(1.0D, win.m_85449_());
        int guiX = 20;
        int guiY = Math.max(20, win.m_85447_() - 24);
        int guiH = 12;

        Object target = activeTextWidget.get();
        if (screen instanceof ChatScreen chat) {
            EditBox box = getChatEditBox(chat);
            if (box != null) {
                target = box;
            }
        }

        if (target instanceof EditBox box) {
            guiX = box.m_252754_() + 4;
            guiY = box.m_252907_();
            guiH = Math.max(10, box.m_93694_());
            if (mc.f_91062_ != null) {
                String text = box.m_94155_();
                int cursor = Math.max(0, Math.min(box.m_94207_(), text.length()));
                String prefix = text.substring(0, cursor);
                int textW = mc.f_91062_.m_92895_(prefix);
                guiX = Math.min(box.m_252754_() + box.m_5711_() - 4, box.m_252754_() + 4 + textW);
            }
        } else if (target instanceof MultiLineEditBox box) {
            guiX = box.m_252754_() + 4;
            guiY = box.m_252907_() + 4;
            guiH = 12;
        } else if (target != null && ftbTextBoxClass != null && ftbTextBoxClass.isInstance(target)) {
            try {
                if (ftbGetXMethod != null && ftbGetYMethod != null && ftbGetHeightMethod != null) {
                    guiX = ((Number) ftbGetXMethod.invoke(target)).intValue() + 4;
                    guiY = ((Number) ftbGetYMethod.invoke(target)).intValue();
                    guiH = Math.max(10, ((Number) ftbGetHeightMethod.invoke(target)).intValue());
                }
            } catch (Throwable ignored) {
            }
        }

        lastGuiCaretX = guiX;
        lastGuiCaretY = guiY;
        lastLineHeight = guiH;

        int pixelX = (int) Math.round(guiX * scale);
        int pixelY = (int) Math.round(guiY * scale);
        int lineHeightPx = (int) Math.round(guiH * scale);
        WindowsImm32Bridge.updateCursorPosition(win.m_85439_(), pixelX, pixelY, lineHeightPx, cfg);
    }

    private static boolean hasFocusedFtbTextBox(Screen screen) {
        initFtbReflection();
        if (ftbScreenWrapperClass == null || !ftbScreenWrapperClass.isInstance(screen)) {
            return false;
        }
        try {
            Object gui = ftbGetGuiMethod.invoke(screen);
            return hasFocusedFtbWidget(gui);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean hasFocusedFtbWidget(Object container) {
        if (container == null || ftbGetWidgetsMethod == null) {
            return false;
        }
        try {
            Object widgetsObj = ftbGetWidgetsMethod.invoke(container);
            if (!(widgetsObj instanceof Collection<?> widgets)) {
                return false;
            }
            for (Object w : widgets) {
                if (w == null) {
                    continue;
                }
                if ((ftbTextBoxClass != null && ftbTextBoxClass.isInstance(w))
                        || (ftbMultilineTextBoxClass != null && ftbMultilineTextBoxClass.isInstance(w))) {
                    if (Boolean.TRUE.equals(ftbIsFocusedMethod.invoke(w))) {
                        activeTextWidget = new WeakReference<>(w);
                        return true;
                    }
                }
                if (hasFocusedFtbWidget(w)) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static void initFtbReflection() {
        if (ftbReflectInit) {
            return;
        }
        ftbReflectInit = true;
        try {
            ftbScreenWrapperClass = Class.forName("dev.ftb.mods.ftblibrary.ui.ScreenWrapper");
            ftbGetGuiMethod = ftbScreenWrapperClass.getMethod("getGui");
            Class<?> panelClass = Class.forName("dev.ftb.mods.ftblibrary.ui.Panel");
            ftbGetWidgetsMethod = panelClass.getMethod("getWidgets");
            Class<?> focusableClass = Class.forName("dev.ftb.mods.ftblibrary.ui.IFocusableWidget");
            ftbIsFocusedMethod = focusableClass.getMethod("isFocused");
            ftbTextBoxClass = Class.forName("dev.ftb.mods.ftblibrary.ui.TextBox");
            ftbMultilineTextBoxClass = Class.forName("dev.ftb.mods.ftblibrary.ui.MultilineTextBox");
            Class<?> widgetClass = Class.forName("dev.ftb.mods.ftblibrary.ui.Widget");
            ftbGetXMethod = widgetClass.getMethod("getX");
            ftbGetYMethod = widgetClass.getMethod("getY");
            ftbGetHeightMethod = widgetClass.getMethod("getHeight");
        } catch (Throwable ignored) {
            ftbScreenWrapperClass = null;
        }
    }
}
