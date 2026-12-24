package net.dumbcode.projectnublar.client.renderer.bake;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.Executor;

/** Another thread that runs its tasks when the test says so. */
public final class HandExecutor implements Executor {
    private final Deque<Runnable> tasks = new ArrayDeque<>();

    /** Creates the executor, with no task. */
    public HandExecutor() {}

    @Override
    public synchronized void execute(Runnable task) {
        this.tasks.add(task);
    }

    /** Returns how many tasks wait. */
    public synchronized int waiting() {
        return this.tasks.size();
    }

    /** Runs the tasks that wait longest. */
    public void run(int count) {
        for (int i = 0; i < count; i++) {
            next().run();
        }
    }

    /** Runs every task, also those that a task adds. */
    public void runAll() {
        while (waiting() > 0) {
            next().run();
        }
    }

    private synchronized Runnable next() {
        return this.tasks.remove();
    }
}
