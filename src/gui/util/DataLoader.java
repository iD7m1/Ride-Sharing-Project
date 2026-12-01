package gui.util;

import interfaces.IRideSharingSystem;

/**
 * Loads the initial CSV datasets into the ride-sharing system.
 */
public final class DataLoader {

    private DataLoader () {
    }

    /**
     * Represents the results of initial data loading.
     */
    public record LoadResult (
            int riders,
            int drivers,
            int rides
    ) {
        public boolean isSuccessful () {
            return riders >= 0 && drivers >= 0 && rides >= 0;
        }
    }

    /**
     * Loads the datasets in their required order.
     *
     * @param system the ride-sharing system
     * @return the loading results
     */
    public static LoadResult load (IRideSharingSystem system) {

        int riders = system.loadRidersFromCSV(
                "csv/riders_100.csv"
        );

        int drivers = system.loadDriversFromCSV(
                "csv/drivers_30.csv"
        );

        int rides = system.loadRidesFromCSV(
                "csv/rides_40.csv"
        );

        return new LoadResult(riders, drivers, rides);
    }
}