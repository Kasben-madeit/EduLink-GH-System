package com.edulinkgh.utils;

import javafx.application.Platform;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.SimpleObjectProperty;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Checks the central EduLink service in the background.
 *
 * The application window is never blocked by this check. The home screen
 * can therefore open immediately when the computer is offline.
 */
public final class ConnectionMonitor {

    public enum State {
        CHECKING,
        ONLINE,
        OFFLINE
    }

    private static final ObjectProperty<State> STATE =
        new SimpleObjectProperty<>(
            State.CHECKING
        );

    private static final AtomicBoolean STARTED =
        new AtomicBoolean(false);

    private static final AtomicBoolean CHECKING =
        new AtomicBoolean(false);

    private static final ScheduledExecutorService EXECUTOR =
        Executors.newSingleThreadScheduledExecutor(
            new MonitorThreadFactory()
        );

    private ConnectionMonitor() {
    }

    public static ReadOnlyObjectProperty<State>
    stateProperty() {
        return STATE;
    }

    public static State getState() {
        return STATE.get();
    }

    public static boolean isOnline() {
        return STATE.get() == State.ONLINE;
    }

    public static void start() {
        if (
            !STARTED.compareAndSet(
                false,
                true
            )
        ) {
            return;
        }

        EXECUTOR.scheduleWithFixedDelay(
            ConnectionMonitor::checkConnection,
            0,
            8,
            TimeUnit.SECONDS
        );
    }

    public static void retryNow() {
        EXECUTOR.execute(
            ConnectionMonitor::checkConnection
        );
    }

    private static void checkConnection() {
        if (
            !CHECKING.compareAndSet(
                false,
                true
            )
        ) {
            return;
        }

        updateState(State.CHECKING);

        boolean available =
            ApiClient.isServerAvailable();

        updateState(
            available
                ? State.ONLINE
                : State.OFFLINE
        );

        CHECKING.set(false);
    }

    private static void updateState(
        State state
    ) {
        if (Platform.isFxApplicationThread()) {
            STATE.set(state);
            return;
        }

        Platform.runLater(
            () -> STATE.set(state)
        );
    }

    private static final class MonitorThreadFactory
        implements ThreadFactory {

        @Override
        public Thread newThread(
            Runnable runnable
        ) {
            Thread thread = new Thread(
                runnable,
                "edulink-connection-monitor"
            );

            thread.setDaemon(true);
            return thread;
        }
    }
}
