package gui.navigation;

/**
 * Defines the available application pages.
 */
public enum Page {
    DASHBOARD("Dashboard", "/fxml/Dashboard.fxml"),
    RIDERS("Riders", "/fxml/Riders.fxml"),
    DRIVERS("Drivers", "/fxml/Drivers.fxml"),
    RIDES("Rides", "/fxml/Rides.fxml"),
    SCHEDULES("Schedules", "/fxml/Schedules.fxml"),
    AVAILABILITY("Availability", "/fxml/Availability.fxml"),
    ANALYTICS("Analytics", "/fxml/Analytics.fxml");

    private final String title;
    private final String fxmlPath;

    Page (String title, String fxmlPath) {
        this.title = title;
        this.fxmlPath = fxmlPath;
    }

    public String getTitle () {
        return title;
    }

    public String getFxmlPath () {
        return fxmlPath;
    }
}