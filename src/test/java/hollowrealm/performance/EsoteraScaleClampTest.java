package hollowrealm.performance;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class EsoteraScaleClampTest {
    private static int clampDefault(int fbW, int fbH, int vanillaScale, int hwMax) {
        return EsoteraScaleClamp.computeClampedScale(
                fbW, fbH, vanillaScale, hwMax,
                true, 640, 768, 360, 432, 0);
    }

    @Test
    void clampsStandard16By9ResolutionsToLegibleViewport() {
        // 2K (2560x1440): scale 4 -> 640x360 logical regardless of global scale (2x or Auto=6x)
        for (int globalScale : new int[]{1, 2, 3, 4, 5, 6}) {
            assertEquals(4, clampDefault(2560, 1440, globalScale, 6), "2560x1440 @ global " + globalScale);
        }

        // 1080p (1920x1080): scale 3 -> 640x360 logical
        for (int globalScale : new int[]{1, 2, 3, 4}) {
            assertEquals(3, clampDefault(1920, 1080, globalScale, 4), "1920x1080 @ global " + globalScale);
        }

        // 720p (1280x720): scale 2 -> 640x360 logical
        for (int globalScale : new int[]{1, 2, 3}) {
            assertEquals(2, clampDefault(1280, 720, globalScale, 3), "1280x720 @ global " + globalScale);
        }

        // 4K (3840x2160): clamps into [5, 6] -> 768x432 .. 640x360
        assertEquals(5, clampDefault(3840, 2160, 2, 9));
        assertEquals(5, clampDefault(3840, 2160, 5, 9));
        assertEquals(6, clampDefault(3840, 2160, 6, 9));
        assertEquals(6, clampDefault(3840, 2160, 9, 9));
    }

    @Test
    void preservesMinimumLogicalViewportOnNonStandardAndUltrawideResolutions() {
        // 1600x900: never drops below 640x360 -> scale 2 (800x450)
        assertEquals(2, clampDefault(1600, 900, 1, 3));
        assertEquals(2, clampDefault(1600, 900, 3, 3));

        // 2560x1080 ultrawide: height caps scale at 3 (854x360)
        assertEquals(3, clampDefault(2560, 1080, 2, 4));
        assertEquals(3, clampDefault(2560, 1080, 4, 4));

        // 3440x1440 ultrawide: height caps scale at 4 (860x360)
        assertEquals(4, clampDefault(3440, 1440, 2, 6));
        assertEquals(4, clampDefault(3440, 1440, 6, 6));

        // Small vanilla default window 854x480 -> scale 1
        assertEquals(1, clampDefault(854, 480, 2, 2));
    }

    @Test
    void honorsDisabledToggleFixedOverrideAndMalformedBoundsSafely() {
        // Disabled -> exact vanillaScale untouched
        assertEquals(2, EsoteraScaleClamp.computeClampedScale(
                2560, 1440, 2, 6, false, 640, 768, 360, 432, 0));

        // Fixed scale override -> capped by hardware maximum
        assertEquals(3, EsoteraScaleClamp.computeClampedScale(
                2560, 1440, 2, 6, true, 640, 768, 360, 432, 3));
        assertEquals(4, EsoteraScaleClamp.computeClampedScale(
                1920, 1080, 2, 4, true, 640, 768, 360, 432, 8));

        // Inverted min > max bounds never throw or divide by zero
        assertEquals(3, EsoteraScaleClamp.computeClampedScale(
                2560, 1440, 2, 6, true, 800, 400, 400, 200, 0));
    }
}
