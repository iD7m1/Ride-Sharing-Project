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
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/**
 * Controls ride management operations, including private
 * and shared ride scheduling, searching, participant viewing
 * and ride cancellation.
 */
public final class RidesController {

    private final IRideSharingSystem system;

    @FXML
    private TableView<IRide> ridesTable;

    @FXML
    private TableColumn<IRide, Number> idColumn;

    @FXML
    private TableColumn<IRide, String> typeColumn;

    @FXML
    private TableColumn<IRide, String> pickupColumn;

    @FXML
    private TableColumn<IRide, String> dropoffColumn;

    @FXML
    private TableColumn<IRide, String> driverColumn;

    @FXML
    private TableColumn<IRide, String> startColumn;

    @FXML
    private TableColumn<IRide, String> endColumn;

    @FXML
    private ComboBox<String> searchTypeComboBox;

    @FXML
    private TextField searchField;

    @FXML
    private Label totalRidesLabel;

    @FXML
    private Label privateRidesLabel;

    @FXML
    private Label sharedRidesLabel;

    @FXML
    private Label resultCountLabel;

    @FXML
    private Label sortOrderLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private Button addButton;

    @FXML
    private Button searchButton;

    @FXML
    private Button rangeButton;

    @FXML
    private Button refreshButton;

    @FXML
    private Button cancelButton;

    @FXML
    private Button participantsButton;

    @FXML
    private Button detailsButton;

    /**
     * Creates the controller using the shared application context.
     *
     * @param context the shared application context
     */
    public RidesController (AppContext context) {
        this.system = context.getSystem();
    }

    /**
     * Initializes the ride management page.
     */
    @FXML
    private void initialize () {
        initializeTable();
        initializeSearch();
        initializeIcons();
        initializeSelection();
        refreshRides();
    }

    /**
     * Configures the ride table columns.
     */
    private void initializeTable () {
        idColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(
                        data.getValue().getRideId()
                )
        );

        typeColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        getRideType(data.getValue())
                )
        );

        pickupColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getPickupLocation()
                )
        );

        dropoffColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getDropoffLocation()
                )
        );

        driverColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getDriver().getName()
                )
        );

        startColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getTimeSlot()
                                .getStart().format()
                )
        );

        endColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getTimeSlot()
                                .getEnd().format()
                )
        );

        typeColumn.setCellFactory(column -> new TableCell<>() {

            @Override
            protected void updateItem (String type, boolean empty) {
                super.updateItem(type, empty);

                setText(null);
                setGraphic(null);

                if (!empty && type != null) {
                    Label badge = new Label(type);

                    badge.getStyleClass().addAll(
                            "badge",
                            type.equals("Private")
                                    ? "badge-success"
                                    : "badge-purple"
                    );

                    setGraphic(badge);
                }
            }
        });

        ridesTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        ridesTable.setPlaceholder(
                new Label("No rides found.")
        );

        ridesTable.getSelectionModel().setSelectionMode(
                SelectionMode.SINGLE
        );

        // Preserve the ordering returned by the BST indexes.
        for (TableColumn<IRide, ?> column : ridesTable.getColumns()) {
            column.setSortable(false);
        }
    }

    /**
     * Initializes the supported ride search modes.
     */
    private void initializeSearch () {
        searchTypeComboBox.getItems().setAll(
                "Pickup Location",
                "Rider Name"
        );

        searchTypeComboBox.setValue("Pickup Location");

        searchField.setPromptText("Enter pickup location...");

        searchTypeComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) -> {
                    searchField.clear();

                    if ("Rider Name".equals(newValue)) {
                        searchField.setPromptText(
                                "Enter rider's full name..."
                        );
                    } else {
                        searchField.setPromptText(
                                "Enter pickup location..."
                        );
                    }
                }
        );

        searchField.setOnAction(event -> searchRides());
    }

    /**
     * Initializes action button icons.
     */
    private void initializeIcons () {
        Color white = Color.WHITE;
        Color dark = Color.web("#334155");

        addButton.setGraphic(
                IconFactory.create(IconType.PLUS, 16, white)
        );

        searchButton.setGraphic(
                IconFactory.create(IconType.SEARCH, 16, white)
        );

        rangeButton.setGraphic(
                IconFactory.create(IconType.CALENDAR, 16, dark)
        );

        refreshButton.setGraphic(
                IconFactory.create(IconType.REFRESH, 16, dark)
        );

        cancelButton.setGraphic(
                IconFactory.create(IconType.TRASH, 16, white)
        );

        participantsButton.setGraphic(
                IconFactory.create(IconType.USERS, 16, dark)
        );

        detailsButton.setGraphic(
                IconFactory.create(IconType.INFO, 16, dark)
        );
    }

    /**
     * Configures selection-dependent actions and double-click
     * ride details.
     */
    private void initializeSelection () {
        cancelButton.disableProperty().bind(
                ridesTable.getSelectionModel()
                        .selectedItemProperty().isNull()
        );

        participantsButton.disableProperty().bind(
                ridesTable.getSelectionModel()
                        .selectedItemProperty().isNull()
        );

        detailsButton.disableProperty().bind(
                ridesTable.getSelectionModel()
                        .selectedItemProperty().isNull()
        );

        ridesTable.setRowFactory(table -> {
            TableRow<IRide> row = new TableRow<>();

            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    table.getSelectionModel().select(row.getIndex());
                    viewDetails();
                }
            });

            return row;
        });
    }

    /**
     * Displays all rides alphabetically by pickup location
     * and refreshes the summary statistics.
     */
    @FXML
    private void refreshRides () {
        searchField.clear();

        LinkedList<IRide> rides =
                system.getAllRidesAlphabetically();

        displayRides(rides);

        updateStatistics(rides);

        sortOrderLabel.setText("Pickup location, then ID");

        showStatus("All scheduled rides displayed.", false);
    }

    /**
     * Searches for rides using the selected indexed search mode.
     */
    @FXML
    private void searchRides () {
        String query = searchField.getText().trim();

        if (query.isEmpty()) {
            refreshRides();
            return;
        }

        if ("Rider Name".equals(searchTypeComboBox.getValue())) {
            displayRides(
                    system.searchRidesByRiderName(query)
            );
        } else {
            displayRides(
                    system.searchRidesByPickupLocation(query)
            );
        }

        sortOrderLabel.setText("Sorted by ID");

        showSearchStatus();
    }

    /**
     * Opens a dialog for searching rides within an inclusive
     * pickup date/time range.
     */
    @FXML
    private void searchByTimeRange () {
        Dialog<ButtonType> dialog = new Dialog<>();

        dialog.setTitle("Search by Time Range");

        dialog.setHeaderText(
                "Find rides within a pickup date/time range"
        );

        DatePicker fromDate = new DatePicker();
        DatePicker toDate = new DatePicker();

        fromDate.setEditable(false);
        toDate.setEditable(false);

        TextField fromTime = new TextField("00:00");
        TextField toTime = new TextField("23:59");

        Label errorLabel = createErrorLabel();

        GridPane form = createForm();

        form.add(new Label("From Date"), 0, 0);
        form.add(fromDate, 1, 0);

        form.add(new Label("From Time"), 0, 1);
        form.add(fromTime, 1, 1);

        form.add(new Label("To Date"), 0, 2);
        form.add(toDate, 1, 2);

        form.add(new Label("To Time"), 0, 3);
        form.add(toTime, 1, 3);

        form.add(errorLabel, 0, 4, 2, 1);

        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().setPrefWidth(460);

        ButtonType searchType = new ButtonType(
                "Search",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                searchType,
                ButtonType.CANCEL
        );

        configureDialog(dialog);

        Button confirmButton = (Button)
                dialog.getDialogPane().lookupButton(searchType);

        confirmButton.getStyleClass().add("btn-primary");

        confirmButton.addEventFilter(
                javafx.event.ActionEvent.ACTION,
                event -> {
                    try {
                        IDateTime from = readDateTime(
                                fromDate,
                                fromTime
                        );

                        IDateTime to = readDateTime(
                                toDate,
                                toTime
                        );

                        if (from.compareTo(to) > 0) {
                            throw new IllegalArgumentException(
                                    "The start of the range cannot be after its end."
                            );
                        }

                        LinkedList<IRide> results =
                                system.searchRidesByPickupTimeRange(
                                        from,
                                        to
                                );

                        searchField.clear();

                        displayRides(results);

                        sortOrderLabel.setText(
                                "Pickup time, then ID"
                        );

                        showSearchStatus();

                    } catch (IllegalArgumentException e) {
                        errorLabel.setText(e.getMessage());
                        event.consume();
                    }
                }
        );

        dialog.showAndWait();
    }

    /**
     * Copies returned ride results into the JavaFX table.
     *
     * @param rides the rides returned by the system
     */
    private void displayRides (LinkedList<IRide> rides) {
        ridesTable.getSelectionModel().clearSelection();
        ridesTable.getItems().clear();

        if (!rides.empty()) {
            rides.findFirst();

            while (true) {
                ridesTable.getItems().add(rides.retrieve());

                if (rides.last()) {
                    break;
                }

                rides.findNext();
            }
        }

        updateResultCount();
    }

    /**
     * Updates the number of displayed rides.
     */
    private void updateResultCount () {
        int count = ridesTable.getItems().size();

        resultCountLabel.setText(
                count + (count == 1 ? " ride found" : " rides found")
        );
    }

    /**
     * Calculates the total, private and shared ride counts.
     *
     * @param rides all rides currently stored in the system
     */
    private void updateStatistics (LinkedList<IRide> rides) {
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

        totalRidesLabel.setText(
                String.valueOf(
                        system.indexSize(IndexName.RIDES_BY_ID)
                )
        );

        privateRidesLabel.setText(
                String.valueOf(privateCount)
        );

        sharedRidesLabel.setText(
                String.valueOf(sharedCount)
        );
    }

    /**
     * Displays a message describing the search result.
     */
    private void showSearchStatus () {
        if (ridesTable.getItems().isEmpty()) {
            showStatus("No matching rides found.", false);
        } else {
            showStatus("Search completed successfully.", false);
        }
    }

    /**
     * Opens the ride scheduling dialog and supports both
     * private and shared ride registration.
     */
    @FXML
    private void addRide () {
        Dialog<ButtonType> dialog = new Dialog<>();

        dialog.setTitle("Schedule Ride");

        dialog.setHeaderText(
                "Schedule a private or shared ride"
        );

        ComboBox<String> rideTypeField = new ComboBox<>();

        rideTypeField.getItems().setAll(
                "Private",
                "Shared"
        );

        rideTypeField.setValue("Private");

        TextField pickupField = new TextField();
        TextField dropoffField = new TextField();

        DatePicker startDateField = new DatePicker();
        DatePicker endDateField = new DatePicker();

        startDateField.setEditable(false);
        endDateField.setEditable(false);

        TextField startTimeField = new TextField();
        TextField endTimeField = new TextField();

        ComboBox<IDriver> driverField = new ComboBox<>();

        TextField riderIdsField = new TextField();

        pickupField.setPromptText("Pickup location");
        dropoffField.setPromptText("Drop-off location");

        startTimeField.setPromptText("HH:MM");
        endTimeField.setPromptText("HH:MM");

        driverField.setPromptText("Select driver");

        riderIdsField.setPromptText("Rider ID");

        Label riderIdsLabel = new Label("Rider ID");

        Label hintLabel = new Label(
                "Enter the ID of one registered rider."
        );

        hintLabel.getStyleClass().addAll(
                "text-muted",
                "text-small"
        );

        hintLabel.setWrapText(true);

        rideTypeField.setMaxWidth(Double.MAX_VALUE);
        driverField.setMaxWidth(Double.MAX_VALUE);

        populateDriverComboBox(driverField);

        rideTypeField.valueProperty().addListener(
                (observable, oldValue, newValue) -> {
                    riderIdsField.clear();

                    if ("Shared".equals(newValue)) {
                        riderIdsLabel.setText("Rider IDs");

                        riderIdsField.setPromptText(
                                "Example: 12, 25, 38"
                        );

                        hintLabel.setText(
                                "Enter at least two distinct rider IDs, "
                                        + "separated by commas."
                        );
                    } else {
                        riderIdsLabel.setText("Rider ID");

                        riderIdsField.setPromptText("Rider ID");

                        hintLabel.setText(
                                "Enter the ID of one registered rider."
                        );
                    }
                }
        );

        Label errorLabel = createErrorLabel();

        GridPane form = createForm();

        form.add(new Label("Ride Type"), 0, 0);
        form.add(rideTypeField, 1, 0);

        form.add(new Label("Pickup Location"), 0, 1);
        form.add(pickupField, 1, 1);

        form.add(new Label("Drop-off Location"), 0, 2);
        form.add(dropoffField, 1, 2);

        form.add(new Label("Pickup Date"), 0, 3);
        form.add(startDateField, 1, 3);

        form.add(new Label("Pickup Time"), 0, 4);
        form.add(startTimeField, 1, 4);

        form.add(new Label("Drop-off Date"), 0, 5);
        form.add(endDateField, 1, 5);

        form.add(new Label("Drop-off Time"), 0, 6);
        form.add(endTimeField, 1, 6);

        form.add(new Label("Driver"), 0, 7);
        form.add(driverField, 1, 7);

        form.add(riderIdsLabel, 0, 8);
        form.add(riderIdsField, 1, 8);

        form.add(hintLabel, 0, 9, 2, 1);
        form.add(errorLabel, 0, 10, 2, 1);

        ScrollPane scrollPane = new ScrollPane(form);

        scrollPane.setFitToWidth(true);

        scrollPane.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.NEVER
        );

        scrollPane.setPrefViewportHeight(520);

        dialog.getDialogPane().setContent(scrollPane);
        dialog.getDialogPane().setPrefWidth(560);

        ButtonType scheduleType = new ButtonType(
                "Schedule Ride",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                scheduleType,
                ButtonType.CANCEL
        );

        configureDialog(dialog);

        Button scheduleButton = (Button)
                dialog.getDialogPane().lookupButton(scheduleType);

        scheduleButton.getStyleClass().add("btn-primary");

        scheduleButton.addEventFilter(
                javafx.event.ActionEvent.ACTION,
                event -> {
                    try {
                        String pickup =
                                pickupField.getText().trim();

                        String dropoff =
                                dropoffField.getText().trim();

                        if (pickup.isEmpty() || dropoff.isEmpty()) {
                            throw new IllegalArgumentException(
                                    "Pickup and drop-off locations are required."
                            );
                        }

                        IDateTime start = readDateTime(
                                startDateField,
                                startTimeField
                        );

                        IDateTime end = readDateTime(
                                endDateField,
                                endTimeField
                        );

                        ITimeSlot slot = new TimeSlot(start, end);

                        IDriver driver = driverField.getValue();

                        if (driver == null) {
                            throw new IllegalArgumentException(
                                    "Please select a driver."
                            );
                        }

                        int[] riderIds = parseRiderIds(
                                riderIdsField.getText()
                        );

                        boolean shared = "Shared".equals(
                                rideTypeField.getValue()
                        );

                        if (shared && riderIds.length < 2) {
                            throw new IllegalArgumentException(
                                    "A shared ride requires at least two riders."
                            );
                        }

                        if (!shared && riderIds.length != 1) {
                            throw new IllegalArgumentException(
                                    "A private ride requires exactly one rider."
                            );
                        }

                        validateRiders(riderIds);

                        int rideId;

                        if (shared) {
                            rideId = system.scheduleSharedRide(
                                    pickup,
                                    dropoff,
                                    slot,
                                    riderIds,
                                    driver.getId()
                            );
                        } else {
                            rideId = system.schedulePrivateRide(
                                    pickup,
                                    dropoff,
                                    slot,
                                    riderIds[0],
                                    driver.getId()
                            );
                        }

                        if (rideId == -1) {
                            throw new IllegalArgumentException(
                                    "The ride could not be scheduled. "
                                            + "Check the driver and rider schedules "
                                            + "for overlapping rides."
                            );
                        }

                        refreshRides();

                        showStatus(
                                "Ride #" + rideId +
                                        " scheduled successfully.",
                                false
                        );

                    } catch (IllegalArgumentException e) {
                        errorLabel.setText(
                                e.getMessage() == null
                                        ? "Invalid ride information."
                                        : e.getMessage()
                        );

                        event.consume();
                    }
                }
        );

        dialog.showAndWait();
    }

    /**
     * Populates the driver selection control with registered
     * drivers in ID order.
     *
     * @param comboBox the driver selection control
     */
    private void populateDriverComboBox (
            ComboBox<IDriver> comboBox
    ) {
        LinkedList<IDriver> drivers = system.getAllDrivers();

        if (!drivers.empty()) {
            drivers.findFirst();

            while (true) {
                comboBox.getItems().add(drivers.retrieve());

                if (drivers.last()) {
                    break;
                }

                drivers.findNext();
            }
        }

        comboBox.setCellFactory(list -> new ListCell<>() {

            @Override
            protected void updateItem (IDriver driver, boolean empty) {
                super.updateItem(driver, empty);

                setText(empty || driver == null
                        ? null
                        : formatDriver(driver));
            }
        });

        comboBox.setButtonCell(new ListCell<>() {

            @Override
            protected void updateItem (IDriver driver, boolean empty) {
                super.updateItem(driver, empty);

                setText(empty || driver == null
                        ? "Select driver"
                        : formatDriver(driver));
            }
        });
    }

    /**
     * Formats a driver for display in the selection control.
     *
     * @param driver the driver
     * @return the formatted driver information
     */
    private String formatDriver (IDriver driver) {
        return "#" + driver.getId()
                + " - " + driver.getName()
                + " (" + driver.getVehicleType() + ")";
    }

    /**
     * Parses comma-separated rider IDs.
     *
     * @param input the entered rider IDs
     * @return an array containing the rider IDs
     */
    private int[] parseRiderIds (String input) {
        if (input.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Please enter the rider ID or IDs."
            );
        }

        String[] parts = input.split(",", -1);

        int[] ids = new int[parts.length];

        try {
            for (int i = 0; i < parts.length; i++) {
                ids[i] = Integer.parseInt(parts[i].trim());
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Rider IDs must be valid integers separated by commas."
            );
        }

        return ids;
    }

    /**
     * Validates rider existence and provides a descriptive
     * error before submitting the scheduling request.
     *
     * @param riderIds the requested rider IDs
     */
    private void validateRiders (int[] riderIds) {
        for (int id : riderIds) {
            if (system.searchRiderById(id) == null) {
                throw new IllegalArgumentException(
                        "Rider #" + id + " does not exist."
                );
            }
        }

        for (int i = 0; i < riderIds.length; i++) {
            for (int j = i + 1; j < riderIds.length; j++) {
                if (riderIds[i] == riderIds[j]) {
                    throw new IllegalArgumentException(
                            "Duplicate rider ID: " + riderIds[i]
                    );
                }
            }
        }
    }

    /**
     * Converts date and time input controls into the project's
     * immutable date/time representation.
     *
     * @param datePicker the selected date
     * @param timeField the entered time
     * @return the constructed date/time
     */
    private IDateTime readDateTime (
            DatePicker datePicker,
            TextField timeField
    ) {
        LocalDate date = datePicker.getValue();

        if (date == null) {
            throw new IllegalArgumentException(
                    "Please select all required dates."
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
     * Cancels the selected ride after confirmation.
     */
    @FXML
    private void cancelRide () {
        IRide ride = getSelectedRide();

        if (ride == null) {
            return;
        }

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        confirmation.setTitle("Cancel Ride");

        confirmation.setHeaderText(
                "Cancel ride #" + ride.getRideId() + "?"
        );

        confirmation.setContentText(
                "Ride type: " + getRideType(ride) + "\n" +
                        "Pickup: " + ride.getPickupLocation() + "\n" +
                        "Drop-off: " + ride.getDropoffLocation() + "\n\n" +
                        "This ride will be removed from all indexes " +
                        "and affected driver and rider schedules.\n\n" +
                        "This operation cannot be undone."
        );

        ButtonType cancelRideType = new ButtonType(
                "Cancel Ride",
                ButtonBar.ButtonData.OK_DONE
        );

        confirmation.getButtonTypes().setAll(
                cancelRideType,
                ButtonType.CANCEL
        );

        configureDialog(confirmation);

        Button confirmButton = (Button)
                confirmation.getDialogPane()
                        .lookupButton(cancelRideType);

        confirmButton.getStyleClass().add("btn-danger");

        confirmation.showAndWait().ifPresent(result -> {
            if (result == cancelRideType) {
                if (system.cancelRide(ride.getRideId())) {
                    refreshRides();

                    showStatus(
                            "Ride #" + ride.getRideId() +
                                    " cancelled successfully.",
                            false
                    );
                } else {
                    showStatus(
                            "The ride could not be cancelled.",
                            true
                    );
                }
            }
        });
    }

    /**
     * Displays the participants of the selected private
     * or shared ride.
     */
    @FXML
    private void viewParticipants () {
        IRide ride = getSelectedRide();

        if (ride == null) {
            return;
        }

        TableView<IRider> participantsTable = new TableView<>();

        TableColumn<IRider, Number> riderIdColumn =
                new TableColumn<>("ID");

        riderIdColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(
                        data.getValue().getId()
                )
        );

        TableColumn<IRider, String> nameColumn =
                new TableColumn<>("Full Name");

        nameColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getName()
                )
        );

        TableColumn<IRider, String> phoneColumn =
                new TableColumn<>("Phone Number");

        phoneColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getPhoneNumber()
                )
        );

        TableColumn<IRider, String> cityColumn =
                new TableColumn<>("Home City");

        cityColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getHomeCity()
                )
        );

        participantsTable.getColumns().add(riderIdColumn);
        participantsTable.getColumns().add(nameColumn);
        participantsTable.getColumns().add(phoneColumn);
        participantsTable.getColumns().add(cityColumn);

        riderIdColumn.setPrefWidth(70);
        nameColumn.setPrefWidth(200);
        phoneColumn.setPrefWidth(150);
        cityColumn.setPrefWidth(150);

        participantsTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        for (TableColumn<IRider, ?> column
                : participantsTable.getColumns()) {
            column.setSortable(false);
        }

        if (ride instanceof IPrivateRide privateRide) {
            participantsTable.getItems().add(
                    privateRide.getRider()
            );

        } else if (ride instanceof ISharedRide) {
            LinkedList<IRider> participants =
                    system.getSharedRideParticipants(
                            ride.getRideId()
                    );

            if (!participants.empty()) {
                participants.findFirst();

                while (true) {
                    participantsTable.getItems().add(
                            participants.retrieve()
                    );

                    if (participants.last()) {
                        break;
                    }

                    participants.findNext();
                }
            }
        }

        participantsTable.setPlaceholder(
                new Label("No participants found.")
        );

        participantsTable.setPrefHeight(320);

        Dialog<ButtonType> dialog = new Dialog<>();

        dialog.setTitle("Ride Participants");

        dialog.setHeaderText(
                getRideType(ride) + " Ride #" +
                        ride.getRideId() + " — " +
                        participantsTable.getItems().size() +
                        " participant(s)"
        );

        dialog.getDialogPane().setContent(participantsTable);
        dialog.getDialogPane().setPrefWidth(650);

        dialog.getDialogPane().getButtonTypes().add(
                ButtonType.CLOSE
        );

        dialog.setResizable(true);

        configureDialog(dialog);

        dialog.showAndWait();
    }

    /**
     * Displays detailed information about the selected ride.
     */
    @FXML
    private void viewDetails () {
        IRide ride = getSelectedRide();

        if (ride == null) {
            return;
        }

        IDriver driver = ride.getDriver();

        StringBuilder details = new StringBuilder();

        details.append("Ride ID: ")
                .append(ride.getRideId())
                .append("\n");

        details.append("Ride Type: ")
                .append(getRideType(ride))
                .append("\n\n");

        details.append("Pickup Location: ")
                .append(ride.getPickupLocation())
                .append("\n");

        details.append("Drop-off Location: ")
                .append(ride.getDropoffLocation())
                .append("\n");

        details.append("Pickup Time: ")
                .append(ride.getTimeSlot().getStart().format())
                .append("\n");

        details.append("Drop-off Time: ")
                .append(ride.getTimeSlot().getEnd().format())
                .append("\n\n");

        details.append("Driver ID: ")
                .append(driver.getId())
                .append("\n");

        details.append("Driver Name: ")
                .append(driver.getName())
                .append("\n");

        details.append("Vehicle Plate: ")
                .append(driver.getVehiclePlate())
                .append("\n");

        details.append("Vehicle Type: ")
                .append(driver.getVehicleType())
                .append("\n\n");

        details.append("Participants:\n");

        if (ride instanceof IPrivateRide privateRide) {
            appendRiderDetails(
                    details,
                    privateRide.getRider()
            );

        } else if (ride instanceof ISharedRide) {
            LinkedList<IRider> participants =
                    system.getSharedRideParticipants(
                            ride.getRideId()
                    );

            if (!participants.empty()) {
                participants.findFirst();

                while (true) {
                    appendRiderDetails(
                            details,
                            participants.retrieve()
                    );

                    if (participants.last()) {
                        break;
                    }

                    participants.findNext();
                }
            }
        }

        TextArea detailsArea = new TextArea(
                details.toString()
        );

        detailsArea.setEditable(false);
        detailsArea.setWrapText(true);
        detailsArea.setPrefRowCount(18);

        Dialog<ButtonType> dialog = new Dialog<>();

        dialog.setTitle("Ride Details");

        dialog.setHeaderText(
                getRideType(ride) + " Ride #" + ride.getRideId()
        );

        dialog.getDialogPane().setContent(detailsArea);
        dialog.getDialogPane().setPrefWidth(540);

        dialog.getDialogPane().getButtonTypes().add(
                ButtonType.CLOSE
        );

        dialog.setResizable(true);

        configureDialog(dialog);

        dialog.showAndWait();
    }

    /**
     * Appends a rider's identification to a ride description.
     *
     * @param builder the description builder
     * @param rider the rider to append
     */
    private void appendRiderDetails (
            StringBuilder builder,
            IRider rider
    ) {
        builder.append("  #")
                .append(rider.getId())
                .append(" - ")
                .append(rider.getName())
                .append("\n");
    }

    /**
     * Determines the human-readable type of a ride.
     *
     * @param ride the ride
     * @return the ride type
     */
    private String getRideType (IRide ride) {
        return ride instanceof IPrivateRide
                ? "Private"
                : "Shared";
    }

    /**
     * Returns the currently selected ride.
     *
     * @return the selected ride, or null
     */
    private IRide getSelectedRide () {
        return ridesTable.getSelectionModel().getSelectedItem();
    }

    /**
     * Creates a consistently styled dialog form.
     *
     * @return the configured grid pane
     */
    private GridPane createForm () {
        GridPane form = new GridPane();

        form.setHgap(16);
        form.setVgap(14);
        form.setPadding(new Insets(16));

        return form;
    }

    /**
     * Creates an inline validation error label.
     *
     * @return the configured error label
     */
    private Label createErrorLabel () {
        Label label = new Label();

        label.getStyleClass().add("error-message");
        label.setWrapText(true);
        label.setMaxWidth(440);

        return label;
    }

    /**
     * Applies the application theme and owner window
     * to a dialog.
     *
     * @param dialog the dialog to configure
     */
    private void configureDialog (Dialog<?> dialog) {
        dialog.initOwner(
                ridesTable.getScene().getWindow()
        );

        dialog.getDialogPane().getStylesheets().setAll(
                ridesTable.getScene().getStylesheets()
        );

        dialog.getDialogPane().getStyleClass().add("root");
    }

    /**
     * Updates the status message of the management page.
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