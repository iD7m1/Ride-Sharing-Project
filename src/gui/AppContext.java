package gui;

import interfaces.IRideSharingSystem;
import system.RideSharingSystem;

/**
 * Maintains the shared application state
 * throughout the GUI session.
 */
public final class AppContext {

    private final IRideSharingSystem system;

    /**
     * Creates the application context with
     * a new ride-sharing system instance.
     */
    public AppContext () {
        system = new RideSharingSystem();
    }

    /**
     * Returns the shared ride-sharing system.
     *
     * @return the system instance
     */
    public IRideSharingSystem getSystem () {
        return system;
    }
}