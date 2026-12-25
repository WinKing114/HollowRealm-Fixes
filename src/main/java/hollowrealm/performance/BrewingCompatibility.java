package hollowrealm.performance;

import java.util.Arrays;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

/** Keeps the legacy recipe's own checks; filters only candidates with a different potion tag. */
public final class BrewingCompatibility {
    private static final ThreadLocal<Boolean> RUNNING_DEFERRED = new ThreadLocal<>();

    private BrewingCompatibility() {}

    /** Returns true if the caller must cancel its current (parallel) invocation. */
    public static boolean defer(Consumer<Runnable> enqueue, Runnable original) {
        if (Boolean.TRUE.equals(RUNNING_DEFERRED.get())) return false;
        enqueue.accept(() -> {
            RUNNING_DEFERRED.set(true);
            try {
                original.run();
            } finally {
                RUNNING_DEFERRED.remove();
            }
        });
        return true;
    }

    public static <T> T[] exactChoices(T[] choices, T input, Function<T, ?> tag) {
        Object id = tag.apply(input);
        T[] kept = null;
        int count = 0;
        for (T choice : choices) {
            if (Objects.equals(id, tag.apply(choice))) {
                if (kept != null) kept[count] = choice;
                count++;
            } else if (kept == null) {
                kept = Arrays.copyOf(choices, choices.length - 1);
            }
        }
        if (kept == null) return choices;
        return count == kept.length ? kept : Arrays.copyOf(kept, count);
    }
}
