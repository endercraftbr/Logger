package me.prism3.logger.database;

import com.tcoded.folialib.FoliaLib;
import me.prism3.logger.Main;
import me.prism3.logger.utils.Log;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Utility class for handling database operations asynchronously.
 * This prevents blocking region threads on Folia and improves performance on Spigot/Paper.
 */
public class AsyncDatabase {

    private final FoliaLib foliaLib;

    public AsyncDatabase() {
        this.foliaLib = Main.getInstance().getFoliaLib();
    }

    /**
     * Execute a database operation asynchronously without expecting a result.
     * This is fire-and-forget - errors are logged but not propagated.
     *
     * @param operation The database operation to execute
     */
    public void executeAsync(Runnable operation) {
        this.foliaLib.getScheduler().runAsync(task -> {
            try {
                operation.run();
            } catch (Exception e) {
                Log.severe("Async database operation failed: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }

    /**
     * Execute a database query asynchronously and handle the result on the main/global thread.
     * The query runs async, then the callback is executed on the main thread with the result.
     *
     * @param query The database query that returns a result
     * @param callback The callback to handle the result on the main thread (can be null)
     * @param <T> The type of result expected
     */
    public <T> void queryAsync(Supplier<T> query, Consumer<T> callback) {
        this.foliaLib.getScheduler().runAsync(task -> {
            try {
                T result = query.get();
                
                // If callback is provided, run it on the main thread
                if (callback != null) {
                    this.foliaLib.getScheduler().runNextTick(t -> {
                        try {
                            callback.accept(result);
                        } catch (Exception e) {
                            Log.severe("Async database callback failed: " + e.getMessage());
                            e.printStackTrace();
                        }
                    });
                }
            } catch (Exception e) {
                Log.severe("Async database query failed: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }

    /**
     * Execute a database operation with error handling callback.
     *
     * @param operation The database operation to execute
     * @param onError Consumer to handle any errors that occur
     */
    public void executeAsync(Runnable operation, Consumer<Exception> onError) {
        this.foliaLib.getScheduler().runAsync(task -> {
            try {
                operation.run();
            } catch (Exception e) {
                if (onError != null) {
                    this.foliaLib.getScheduler().runNextTick(t -> onError.accept(e));
                } else {
                    Log.severe("Async database operation failed: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        });
    }
}
