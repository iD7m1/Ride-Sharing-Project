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
     * Loads the datasets in their required order, checking fallback paths
     * when launched from subdirectories.
     *
     * @param system the ride-sharing system
     * @return the loading results
     */
    public static LoadResult load (IRideSharingSystem system) {
        int riders = loadWithFallback(system, "riders_100.csv", "riders");
        int drivers = loadWithFallback(system, "drivers_30.csv", "drivers");
        int rides = loadWithFallback(system, "rides_40.csv", "rides");

        return new LoadResult(riders, drivers, rides);
    }

    private static int loadWithFallback (
            IRideSharingSystem system,
            String fileName,
            String type
    ) {
        String[] paths = { "csv/" + fileName, "../csv/" + fileName, fileName };

        for (String path : paths) {
            int count = switch (type) {
                case "riders" -> system.loadRidersFromCSV(path);
                case "drivers" -> system.loadDriversFromCSV(path);
                default -> system.loadRidesFromCSV(path);
            };
            if (count != -1) {
                return count;
            }
        }
        return -1;
    }
}
