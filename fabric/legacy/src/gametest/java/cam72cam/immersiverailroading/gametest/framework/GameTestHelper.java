package cam72cam.immersiverailroading.gametest.framework;

import net.minecraft.server.world.ServerWorld;

import java.util.ArrayList;
import java.util.List;

/** The part of the helper of the game that the tests use, the game only has it since 1.17 */
public class GameTestHelper {
    private final ServerWorld level;
    private final List<Runnable> eachTick = new ArrayList<>();
    private final List<Delayed> delayed = new ArrayList<>();
    private Runnable condition;
    private boolean succeeded;

    private record Delayed(long tick, Runnable action) {
    }

    GameTestHelper(ServerWorld level) {
        this.level = level;
    }

    public ServerWorld getLevel() {
        return level;
    }

    /** Counted from the start of the test */
    public void runAfterDelay(long ticks, Runnable action) {
        delayed.add(new Delayed(now + ticks, action));
    }

    public void onEachTick(Runnable action) {
        eachTick.add(action);
    }

    public void succeed() {
        succeeded = true;
    }

    /** As soon as it does not throw anything any more */
    public void succeedWhen(Runnable condition) {
        this.condition = condition;
    }

    private long now = 0;
    private Throwable unfulfilled;

    /** @return true once the test has succeeded */
    boolean tick(int timeout) {
        now++;
        for (Runnable action : new ArrayList<>(eachTick)) {
            action.run();
        }
        for (Delayed action : new ArrayList<>(delayed)) {
            if (action.tick <= now) {
                delayed.remove(action);
                action.action.run();
            }
        }
        if (condition != null && !succeeded) {
            try {
                condition.run();
                succeeded = true;
            } catch (GameTestAssertException e) {
                unfulfilled = e;
            }
        }
        if (!succeeded && now > timeout) {
            throw new GameTestAssertException("Not finished after " + timeout + " ticks" + (unfulfilled == null ? "" : ": " + unfulfilled.getMessage()));
        }
        return succeeded;
    }

    boolean hasSucceeded() {
        return succeeded;
    }
}
