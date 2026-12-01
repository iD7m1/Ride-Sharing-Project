package gui.controllers;

import datastructures.LinkedList;
import gui.AppContext;
import gui.icons.IconFactory;
import gui.icons.IconType;
import interfaces.*;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

/**
 * Controls the dashboard and displays live statistics
 * about the ride-sharing system.
 */
public final class DashboardController {

    private final IRideSharingSystem system;

    @FXML
    private Label totalRidersLabel;

    @FXML
    private Label totalDriversLabel;

    @FXML
    private Label totalRidesLabel;

    @FXML
    private StackPane ridersIcon;

    @FXML
    private StackPane driversIcon;

    @FXML
    private StackPane ridesIcon;

    @FXML
    private PieChart rideDistributionChart;

    @FXML
    private BarChart<String, Number> vehicleDistributionChart;

    @FXML
    private Label ridersIndexSizeLabel;

    @FXML
    private Label ridersIndexHeightLabel;

    @FXML
    private Label ridersIndexMinimumHeightLabel;

    @FXML
    private Label driversIndexSizeLabel;

    @FXML
    private Label driversIndexHeightLabel;

    @FXML
    private Label driversIndexMinimumHeightLabel;

    @FXML
    private Label ridesIndexSizeLabel;

    @FXML
    private Label ridesIndexHeightLabel;

    @FXML
    private Label ridesIndexMinimumHeightLabel;

    /**
     * Creates the dashboard controller using the shared
     * application context.
     *
     * @param context the shared application context
     */
    public DashboardController (AppContext context) {
        this.system = context.getSystem();
    }

    /**
     * Initializes the dashboard after its FXML view is loaded.
     */
    @FXML
    private void initialize () {
        initializeIcons();
        initializeCharts();
        refreshDashboard();
    }

    /**
     * Initializes the statistic card icons.
     */
    private void initializeIcons () {
        ridersIcon.getChildren().setAll(
                IconFactory.create(
                        IconType.USERS,
                        24,
                        Color.web("#2563eb")
                )
        );

        driversIcon.getChildren().setAll(
                IconFactory.create(
                        IconType.CAR,
                        24,
                        Color.web("#16a34a")
                )
        );

        ridesIcon.getChildren().setAll(
                IconFactory.create(
                        IconType.ROUTE,
                        24,
                        Color.web("#7c3aed")
                )
        );
    }

    /**
     * Configures the dashboard charts.
     */
    private void initializeCharts () {
        rideDistributionChart.setAnimated(false);
        rideDistributionChart.setLegendVisible(true);
        rideDistributionChart.setLabelsVisible(false);
        rideDistributionChart.setClockwise(true);

        vehicleDistributionChart.setAnimated(false);
        vehicleDistributionChart.setLegendVisible(false);
        vehicleDistributionChart.setCategoryGap(20);
        vehicleDistributionChart.setBarGap(4);
    }

    /**
     * Refreshes all dashboard statistics using the current
     * state of the ride-sharing system.
     */
    @FXML
    private void refreshDashboard () {
        updateStatistics();
        updateRideDistribution();
        updateVehicleDistribution();
        updateIndexStatistics();
    }

    /**
     * Updates the total numbers of riders, drivers and rides.
     */
    private void updateStatistics () {
        int riders = system.indexSize(IndexName.RIDERS_BY_ID);
        int drivers = system.indexSize(IndexName.DRIVERS_BY_ID);
        int rides = system.indexSize(IndexName.RIDES_BY_ID);

        totalRidersLabel.setText(String.valueOf(riders));
        totalDriversLabel.setText(String.valueOf(drivers));
        totalRidesLabel.setText(String.valueOf(rides));
    }

    /**
     * Calculates and displays the distribution of private
     * and shared rides.
     */
    private void updateRideDistribution () {
        LinkedList<IRide> rides =
                system.getAllRidesAlphabetically();

        int privateCount = 0;
        int sharedCount = 0;

        if (!rides.empty()) {
            rides.findFirst();

            while (true) {
                IRide ride = rides.retrieve();

                if (ride instanceof IPrivateRide) {
                    privateCount++;
                } else if (ride instanceof ISharedRide) {
                    sharedCount++;
                }

                if (rides.last()) {
                    break;
                }

                rides.findNext();
            }
        }

        rideDistributionChart.getData().clear();

        rideDistributionChart.getData().addAll(
                new PieChart.Data("Private", privateCount),
                new PieChart.Data("Shared", sharedCount)
        );
    }

    /**
     * Calculates and displays the number of drivers
     * registered under each vehicle type.
     */
    private void updateVehicleDistribution () {
        int[] counts = new int[VehicleType.values().length];

        LinkedList<IDriver> drivers = system.getAllDrivers();

        if (!drivers.empty()) {
            drivers.findFirst();

            while (true) {
                IDriver driver = drivers.retrieve();

                counts[driver.getVehicleType().ordinal()]++;

                if (drivers.last()) {
                    break;
                }

                drivers.findNext();
            }
        }

        XYChart.Series<String, Number> series =
                new XYChart.Series<>();

        for (VehicleType type : VehicleType.values()) {
            series.getData().add(
                    new XYChart.Data<>(
                            formatVehicleType(type),
                            counts[type.ordinal()]
                    )
            );
        }

        vehicleDistributionChart.getData().clear();
        vehicleDistributionChart.getData().add(series);
    }

    /**
     * Converts a vehicle type into a human-readable label.
     *
     * @param type the vehicle type
     * @return the formatted vehicle type
     */
    private String formatVehicleType (VehicleType type) {
        return switch (type) {
            case SEDAN -> "Sedan";
            case LUXURY_SEDAN -> "Luxury";
            case SUV -> "SUV";
            case VAN -> "Van";
        };
    }

    /**
     * Updates the performance statistics of the three
     * primary BST indexes.
     */
    private void updateIndexStatistics () {
        updateIndexRow(
                IndexName.RIDERS_BY_ID,
                ridersIndexSizeLabel,
                ridersIndexHeightLabel,
                ridersIndexMinimumHeightLabel
        );

        updateIndexRow(
                IndexName.DRIVERS_BY_ID,
                driversIndexSizeLabel,
                driversIndexHeightLabel,
                driversIndexMinimumHeightLabel
        );

        updateIndexRow(
                IndexName.RIDES_BY_ID,
                ridesIndexSizeLabel,
                ridesIndexHeightLabel,
                ridesIndexMinimumHeightLabel
        );
    }

    /**
     * Updates the displayed statistics of an individual index.
     *
     * @param index the BST index
     * @param sizeLabel the size label
     * @param heightLabel the actual height label
     * @param minimumHeightLabel the minimum height label
     */
    private void updateIndexRow (
            IndexName index,
            Label sizeLabel,
            Label heightLabel,
            Label minimumHeightLabel
    ) {
        int size = system.indexSize(index);
        int height = system.indexHeight(index);
        int minimum = minimumHeight(size);

        sizeLabel.setText(String.valueOf(size));
        heightLabel.setText(String.valueOf(height));
        minimumHeightLabel.setText(String.valueOf(minimum));
    }

    /**
     * Calculates the minimum possible BST height for
     * the specified number of nodes.
     *
     * @param size the number of nodes
     * @return the minimum possible height
     */
    private int minimumHeight (int size) {
        return Integer.SIZE - Integer.numberOfLeadingZeros(size);
    }
}