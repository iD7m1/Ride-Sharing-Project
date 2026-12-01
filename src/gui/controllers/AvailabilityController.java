package gui.controllers;

import datastructures.LinkedList;
import gui.AppContext;
import gui.icons.IconFactory;
import gui.icons.IconType;
import interfaces.*;
import model.DateTime;
import model.TimeSlot;

import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.paint.Color;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/**
 * Controls driver availability searching based on vehicle
 * type and a requested time slot.
 */
public final class AvailabilityController {

    private final IRideSharingSystem system;

    @FXML
    private ComboBox<VehicleType> vehicleTypeComboBox;

    @FXML
    private DatePicker startDatePicker;

    @FXML
    private TextField startTimeField;

    @FXML
    private DatePicker endDatePicker;

    @FXML
    private TextField endTimeField;

    @FXML
    private Button searchButton;

    @FXML
    private Button clearButton;

    @FXML
    private Button viewScheduleButton;

    @FXML
    private Label matchingDriversLabel;

    @FXML
    private Label availableDriversLabel;

    @FXML
    private Label unavailableDriversLabel;

    @FXML
    private Label requestedSlotLabel;

    @FXML
    private Label resultCountLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private TableView<IDriver> driversTable;

    @FXML
    private TableColumn<IDriver, Number> idColumn;

    @FXML
    private TableColumn<IDriver, String> nameColumn;

    @FXML
    private TableColumn<IDriver, String> phoneColumn;

    @FXML
    private TableColumn<IDriver, String> plateColumn;

    @FXML
    private TableColumn<IDriver, String> vehicleTypeColumn;

    @FXML
    private TableColumn<IDriver, String> availabilityColumn;

    /**
     * Creates the controller using the shared application context.
     *
     * @param context the shared application context
     */
    public AvailabilityController (AppContext context) {
        this.system = context.getSystem();
    }

    /**
     * Initializes the driver availability page.
     */
    @FXML
    private void initialize () {
        initializeTable();
        initializeInputs();
        initializeIcons();
        initializeSelection();
        clearSearch();
    }

    /**
     * Configures the available drivers table.
     */
    private void initializeTable () {
        idColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(
                        data.getValue().getId()
                )
        );

        nameColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getName()
                )
        );

        phoneColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getPhoneNumber()
                )
        );

        plateColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getVehiclePlate()
                )
        );

        vehicleTypeColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        formatVehicleType(
                                data.getValue().getVehicleType()
                        )
                )
        );

        availabilityColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper("Available")
        );

        availabilityColumn.setCellFactory(column ->
                new TableCell<>() {

                    @Override
                    protected void updateItem (
                            String value,
                            boolean empty
                    ) {
                        super.updateItem(value, empty);

                        setText(null);
                        setGraphic(null);

                        if (!empty && value != null) {
                            Label badge = new Label(value);

                            badge.getStyleClass().addAll(
                                    "badge",
                                    "badge-success"
                            );

                            setGraphic(badge);
                        }
                    }
                }
        );

        driversTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        driversTable.getSelectionModel().setSelectionMode(
                SelectionMode.SINGLE
        );

        // Preserve the ID ordering returned by the system.
        for (TableColumn<IDriver, ?> column
                : driversTable.getColumns()) {
            column.setSortable(false);
        }
    }

    /**
     * Configures the vehicle type and date/time input controls.
     */
    private void initializeInputs () {
        vehicleTypeComboBox.getItems().setAll(
                VehicleType.values()
        );

        vehicleTypeComboBox.setPromptText(
                "Select vehicle type"
        );

        vehicleTypeComboBox.setConverter(
                new StringConverter<>() {

                    @Override
                    public String toString (VehicleType type) {
                        return type == null
                                ? ""
                                : formatVehicleType(type);
                    }

                    @Override
                    public VehicleType fromString (String text) {
                        for (VehicleType type
                                : VehicleType.values()) {

                            if (formatVehicleType(type).equals(text)) {
                                return type;
                            }
                        }

                        return null;
                    }
                }
        );

        startDatePicker.setEditable(false);
        endDatePicker.setEditable(false);

        startTimeField.setPromptText("HH:MM");
        endTimeField.setPromptText("HH:MM");

        startTimeField.setOnAction(
                event -> searchAvailableDrivers()
        );

        endTimeField.setOnAction(
                event -> searchAvailableDrivers()
        );

        // Invalidate previous results whenever the requested
        // vehicle type or time slot changes.

        vehicleTypeComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) ->
                        invalidateResults()
        );

        startDatePicker.valueProperty().addListener(
                (observable, oldValue, newValue) ->
                        invalidateResults()
        );

        endDatePicker.valueProperty().addListener(
                (observable, oldValue, newValue) ->
                        invalidateResults()
        );

        startTimeField.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        invalidateResults()
        );

        endTimeField.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        invalidateResults()
        );
    }

    /**
     * Initializes graphical icons for action buttons.
     */
    private void initializeIcons () {
        Color white = Color.WHITE;
        Color dark = Color.web("#334155");

        searchButton.setGraphic(
                IconFactory.create(
                        IconType.SEARCH,
                        16,
                        white
                )
        );

        clearButton.setGraphic(
                IconFactory.create(
                        IconType.REFRESH,
                        16,
                        dark
                )
        );

        viewScheduleButton.setGraphic(
                IconFactory.create(
                        IconType.CALENDAR,
                        16,
                        dark
                )
        );
    }

    /**
     * Configures selection-dependent schedule viewing.
     */
    private void initializeSelection () {
        viewScheduleButton.disableProperty().bind(
                driversTable.getSelectionModel()
                        .selectedItemProperty().isNull()
        );

        driversTable.setRowFactory(table -> {
            TableRow<IDriver> row = new TableRow<>();

            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    table.getSelectionModel().select(row.getIndex());

                    viewSchedule();
                }
            });

            return row;
        });
    }

    /**
     * Searches for drivers of the selected vehicle type
     * whose schedules do not conflict with the requested slot.
     */
    @FXML
    private void searchAvailableDrivers () {
        resetResults();

        try {
            VehicleType vehicleType =
                    vehicleTypeComboBox.getValue();

            if (vehicleType == null) {
                throw new IllegalArgumentException(
                        "Please select a vehicle type."
                );
            }

            IDateTime start = readDateTime(
                    startDatePicker,
                    startTimeField
            );

            IDateTime end = readDateTime(
                    endDatePicker,
                    endTimeField
            );

            if (start.compareTo(end) >= 0) {
                throw new IllegalArgumentException(
                        "Drop-off time must be after pickup time."
                );
            }

            ITimeSlot slot = new TimeSlot(start, end);

            LinkedList<IDriver> matchingDrivers =
                    system.searchDriversByVehicleType(
                            vehicleType
                    );

            LinkedList<IDriver> availableDrivers =
                    system.findAvailableDrivers(
                            slot,
                            vehicleType
                    );

            int matchingCount = countDrivers(
                    matchingDrivers
            );

            displayDrivers(availableDrivers);

            int availableCount =
                    driversTable.getItems().size();

            int unavailableCount =
                    matchingCount - availableCount;

            updateStatistics(
                    matchingCount,
                    availableCount,
                    unavailableCount
            );

            requestedSlotLabel.setText(
                    formatVehicleType(vehicleType)
                            + " | "
                            + start.format()
                            + " — "
                            + end.format()
            );

            if (matchingCount == 0) {
                showStatus(
                        "No registered drivers have the selected vehicle type.",
                        false
                );

            } else if (availableCount == 0) {
                showStatus(
                        "No drivers are available for the requested time slot.",
                        false
                );

            } else {
                showStatus(
                        availableCount
                                + (availableCount == 1
                                ? " driver is available"
                                : " drivers are available")
                                + " for the requested time slot.",
                        false
                );
            }

        } catch (IllegalArgumentException e) {
            showStatus(
                    e.getMessage() == null
                            ? "Invalid availability search input."
                            : e.getMessage(),
                    true
            );
        }
    }

    /**
     * Copies the available drivers returned by the system
     * into the JavaFX presentation table.
     *
     * @param drivers the available drivers
     */
    private void displayDrivers (LinkedList<IDriver> drivers) {
        driversTable.getSelectionModel().clearSelection();

        driversTable.getItems().clear();

        if (!drivers.empty()) {
            drivers.findFirst();

            while (true) {
                driversTable.getItems().add(
                        drivers.retrieve()
                );

                if (drivers.last()) {
                    break;
                }

                drivers.findNext();
            }
        }

        int count = driversTable.getItems().size();

        resultCountLabel.setText(
                count + (count == 1
                        ? " available driver"
                        : " available drivers")
        );

        driversTable.setPlaceholder(
                new Label(
                        "No available drivers found."
                )
        );
    }

    /**
     * Counts the drivers contained in a returned custom
     * linked list without relying on additional indexes.
     *
     * @param drivers the driver list
     * @return the number of drivers
     */
    private int countDrivers (LinkedList<IDriver> drivers) {
        if (drivers.empty()) {
            return 0;
        }

        int count = 0;

        drivers.findFirst();

        while (true) {
            count++;

            if (drivers.last()) {
                break;
            }

            drivers.findNext();
        }

        return count;
    }

    /**
     * Updates the availability statistics.
     *
     * @param matching the number of matching vehicle-type drivers
     * @param available the number of available drivers
     * @param unavailable the number of conflicting drivers
     */
    private void updateStatistics (
            int matching,
            int available,
            int unavailable
    ) {
        matchingDriversLabel.setText(
                String.valueOf(matching)
        );

        availableDriversLabel.setText(
                String.valueOf(available)
        );

        unavailableDriversLabel.setText(
                String.valueOf(unavailable)
        );
    }

    /**
     * Converts date and time input controls into the project's
     * immutable date/time representation.
     *
     * @param datePicker the date input
     * @param timeField the time input
     * @return the constructed date/time
     */
    private IDateTime readDateTime (
            DatePicker datePicker,
            TextField timeField
    ) {
        LocalDate date = datePicker.getValue();

        if (date == null) {
            throw new IllegalArgumentException(
                    "Please select both pickup and drop-off dates."
            );
        }

        String timeText = timeField.getText().trim();

        if (!timeText.matches("[0-9]{2}:[0-9]{2}")) {
            throw new IllegalArgumentException(
                    "Time must use the HH:MM format."
            );
        }

        try {
            LocalTime time = LocalTime.parse(timeText);

            return new DateTime(
                    date.getYear(),
                    date.getMonthValue(),
                    date.getDayOfMonth(),
                    time.getHour(),
                    time.getMinute()
            );

        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Invalid time. Use a time between 00:00 and 23:59."
            );
        }
    }

    /**
     * Clears all search inputs and displayed results.
     */
    @FXML
    private void clearSearch () {
        vehicleTypeComboBox.getSelectionModel()
                .clearSelection();

        vehicleTypeComboBox.setValue(null);

        startDatePicker.setValue(null);
        endDatePicker.setValue(null);

        startTimeField.clear();
        endTimeField.clear();

        resetResults();

        showStatus(
                "Select a vehicle type and enter the requested time slot.",
                false
        );
    }

    /**
     * Invalidates previous search results when an input changes.
     */
    private void invalidateResults () {
        resetResults();

        showStatus(
                "Search criteria changed. Run a new availability search.",
                false
        );
    }

    /**
     * Resets displayed results without changing search inputs.
     */
    private void resetResults () {
        driversTable.getSelectionModel().clearSelection();

        driversTable.getItems().clear();

        matchingDriversLabel.setText("—");
        availableDriversLabel.setText("—");
        unavailableDriversLabel.setText("—");

        requestedSlotLabel.setText(
                "No availability search performed."
        );

        resultCountLabel.setText(
                "No results to display"
        );

        driversTable.setPlaceholder(
                new Label(
                        "Search for available drivers using the form above."
                )
        );
    }

    /**
     * Displays the selected available driver's complete
     * chronological schedule.
     */
    @FXML
    private void viewSchedule () {
        IDriver driver = driversTable.getSelectionModel()
                .getSelectedItem();

        if (driver == null) {
            return;
        }

        TableView<IRide> scheduleTable = new TableView<>();

        TableColumn<IRide, Number> rideIdColumn =
                new TableColumn<>("Ride ID");

        rideIdColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(
                        data.getValue().getRideId()
                )
        );

        TableColumn<IRide, String> pickupColumn =
                new TableColumn<>("Pickup");

        pickupColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getPickupLocation()
                )
        );

        TableColumn<IRide, String> dropoffColumn =
                new TableColumn<>("Drop-off");

        dropoffColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getDropoffLocation()
                )
        );

        TableColumn<IRide, String> startColumn =
                new TableColumn<>("Pickup Time");

        startColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getTimeSlot()
                                .getStart().format()
                )
        );

        TableColumn<IRide, String> endColumn =
                new TableColumn<>("Drop-off Time");

        endColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getTimeSlot()
                                .getEnd().format()
                )
        );

        scheduleTable.getColumns().add(rideIdColumn);
        scheduleTable.getColumns().add(pickupColumn);
        scheduleTable.getColumns().add(dropoffColumn);
        scheduleTable.getColumns().add(startColumn);
        scheduleTable.getColumns().add(endColumn);

        rideIdColumn.setPrefWidth(80);
        pickupColumn.setPrefWidth(160);
        dropoffColumn.setPrefWidth(160);
        startColumn.setPrefWidth(180);
        endColumn.setPrefWidth(180);

        scheduleTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        for (TableColumn<IRide, ?> column
                : scheduleTable.getColumns()) {
            column.setSortable(false);
        }

        LinkedList<IRide> rides =
                driver.getSchedule().inOrder();

        if (!rides.empty()) {
            rides.findFirst();

            while (true) {
                scheduleTable.getItems().add(
                        rides.retrieve()
                );

                if (rides.last()) {
                    break;
                }

                rides.findNext();
            }
        }

        scheduleTable.setPlaceholder(
                new Label(
                        "This driver has no scheduled rides."
                )
        );

        scheduleTable.setPrefHeight(380);

        Dialog<ButtonType> dialog = new Dialog<>();

        dialog.setTitle("Driver Schedule");

        dialog.setHeaderText(
                driver.getName()
                        + " — Driver #" + driver.getId()
                        + " — "
                        + scheduleTable.getItems().size()
                        + " scheduled rides"
        );

        dialog.getDialogPane().setContent(scheduleTable);

        dialog.getDialogPane().setPrefWidth(850);

        dialog.getDialogPane().getButtonTypes().add(
                ButtonType.CLOSE
        );

        dialog.setResizable(true);

        configureDialog(dialog);

        dialog.showAndWait();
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
            case LUXURY_SEDAN -> "Luxury Sedan";
            case SUV -> "SUV";
            case VAN -> "Van";
        };
    }

    /**
     * Applies the application theme and owner window
     * to a dialog.
     *
     * @param dialog the dialog to configure
     */
    private void configureDialog (Dialog<?> dialog) {
        dialog.initOwner(
                driversTable.getScene().getWindow()
        );

        dialog.getDialogPane().getStylesheets().setAll(
                driversTable.getScene().getStylesheets()
        );

        dialog.getDialogPane().getStyleClass().add("root");
    }

    /**
     * Updates the availability search status message.
     *
     * @param message the status message
     * @param error whether the message describes an error
     */
    private void showStatus (String message, boolean error) {
        statusLabel.setText(message);

        statusLabel.getStyleClass().removeAll(
                "text-success",
                "text-danger",
                "text-muted"
        );

        statusLabel.getStyleClass().add(
                error ? "text-danger" : "text-muted"
        );
    }
}