package gui.controllers;

import datastructures.LinkedList;
import gui.AppContext;
import gui.icons.IconFactory;
import gui.icons.IconType;
import interfaces.*;

import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

/**
 * Controls the inspection of individual rider and driver
 * schedules and their associated BST statistics.
 */
public final class SchedulesController {

    private final IRideSharingSystem system;

    @FXML
    private ComboBox<String> personTypeComboBox;

    @FXML
    private TextField personIdField;

    @FXML
    private Button searchButton;

    @FXML
    private Button clearButton;

    @FXML
    private StackPane personIcon;

    @FXML
    private Label personNameLabel;

    @FXML
    private Label personDetailsLabel;

    @FXML
    private Label personPhoneLabel;

    @FXML
    private Label totalRidesLabel;

    @FXML
    private Label scheduleHeightLabel;

    @FXML
    private Label minimumHeightLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private TableView<IRide> scheduleTable;

    @FXML
    private TableColumn<IRide, Number> idColumn;

    @FXML
    private TableColumn<IRide, String> typeColumn;

    @FXML
    private TableColumn<IRide, String> pickupColumn;

    @FXML
    private TableColumn<IRide, String> dropoffColumn;

    @FXML
    private TableColumn<IRide, String> startColumn;

    @FXML
    private TableColumn<IRide, String> endColumn;

    @FXML
    private TableColumn<IRide, String> driverColumn;

    /**
     * Creates the controller using the shared application context.
     *
     * @param context the shared application context
     */
    public SchedulesController (AppContext context) {
        this.system = context.getSystem();
    }

    /**
     * Initializes the schedule inspection page.
     */
    @FXML
    private void initialize () {
        initializeTable();
        initializeSearch();
        initializeIcons();
        clearSchedule();
    }

    /**
     * Configures the schedule table and its column factories.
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

        driverColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getDriver().getName()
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

        scheduleTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        scheduleTable.setSelectionModel(
                scheduleTable.getSelectionModel()
        );

        scheduleTable.getSelectionModel().setSelectionMode(
                SelectionMode.SINGLE
        );

        // Preserve the chronological order of the schedule BST.
        for (TableColumn<IRide, ?> column
                : scheduleTable.getColumns()) {
            column.setSortable(false);
        }

        scheduleTable.setRowFactory(table -> {
            TableRow<IRide> row = new TableRow<>();

            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    viewRideDetails(row.getItem());
                }
            });

            return row;
        });
    }

    /**
     * Initializes person type selection and ID searching.
     */
    private void initializeSearch () {
        personTypeComboBox.getItems().setAll(
                "Rider",
                "Driver"
        );

        personTypeComboBox.setValue("Rider");

        personIdField.setPromptText("Enter rider ID...");

        personTypeComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) -> {
                    clearSchedule();

                    if ("Driver".equals(newValue)) {
                        personIdField.setPromptText(
                                "Enter driver ID..."
                        );
                    } else {
                        personIdField.setPromptText(
                                "Enter rider ID..."
                        );
                    }
                }
        );

        personIdField.setOnAction(
                event -> searchSchedule()
        );
    }

    /**
     * Initializes graphical icons.
     */
    private void initializeIcons () {
        searchButton.setGraphic(
                IconFactory.create(
                        IconType.SEARCH,
                        16,
                        Color.WHITE
                )
        );

        clearButton.setGraphic(
                IconFactory.create(
                        IconType.REFRESH,
                        16,
                        Color.web("#334155")
                )
        );

        updatePersonIcon(null);
    }

    /**
     * Searches for a registered rider or driver and displays
     * the corresponding individual schedule.
     */
    @FXML
    private void searchSchedule () {
        String input = personIdField.getText().trim();

        resetScheduleDisplay();

        if (input.isEmpty()) {
            showStatus(
                    "Please enter a person ID.",
                    true
            );

            return;
        }

        try {
            int id = Integer.parseInt(input);

            IPerson person;

            if ("Driver".equals(personTypeComboBox.getValue())) {
                person = system.searchDriverById(id);
            } else {
                person = system.searchRiderById(id);
            }

            if (person == null) {
                showStatus(
                        personTypeComboBox.getValue()
                                + " #" + id + " was not found.",
                        true
                );

                return;
            }

            displayPerson(person);
            displaySchedule(person);

        } catch (NumberFormatException e) {
            showStatus(
                    "Please enter a valid integer ID.",
                    true
            );
        }
    }

    /**
     * Displays the selected person's identification
     * and contact information.
     *
     * @param person the selected rider or driver
     */
    private void displayPerson (IPerson person) {
        personNameLabel.setText(person.getName());

        personPhoneLabel.setText(
                "Phone: " + person.getPhoneNumber()
        );

        if (person instanceof IRider rider) {
            personDetailsLabel.setText(
                    "Rider #" + rider.getId()
                            + " | " + rider.getHomeCity()
            );

        } else if (person instanceof IDriver driver) {
            personDetailsLabel.setText(
                    "Driver #" + driver.getId()
                            + " | "
                            + formatVehicleType(
                            driver.getVehicleType()
                    )
                            + " | "
                            + driver.getVehiclePlate()
            );
        }

        updatePersonIcon(person);
    }

    /**
     * Displays a person's schedule in chronological order
     * and updates the schedule BST statistics.
     *
     * @param person the selected rider or driver
     */
    private void displaySchedule (IPerson person) {
        IBST<ITimeSlot, IRide> schedule =
                person.getSchedule();

        LinkedList<IRide> rides = schedule.inOrder();

        scheduleTable.getItems().clear();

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

        int size = schedule.size();
        int height = schedule.height();

        totalRidesLabel.setText(
                String.valueOf(size)
        );

        scheduleHeightLabel.setText(
                String.valueOf(height)
        );

        minimumHeightLabel.setText(
                String.valueOf(minimumHeight(size))
        );

        scheduleTable.setPlaceholder(
                new Label("This person has no scheduled rides.")
        );

        if (size == 0) {
            showStatus(
                    "The selected person has no scheduled rides.",
                    false
            );
        } else {
            showStatus(
                    size + (size == 1
                            ? " ride displayed"
                            : " rides displayed")
                            + " in chronological order.",
                    false
            );
        }
    }

    /**
     * Calculates the minimum possible height of a BST
     * containing the specified number of nodes.
     *
     * @param size the number of nodes
     * @return the minimum possible height
     */
    private int minimumHeight (int size) {
        return Integer.SIZE
                - Integer.numberOfLeadingZeros(size);
    }

    /**
     * Clears the search input and displayed schedule.
     */
    @FXML
    private void clearSchedule () {
        personIdField.clear();

        resetScheduleDisplay();

        showStatus(
                "Select a person type and enter an ID.",
                false
        );
    }

    /**
     * Resets person information, statistics and table results
     * without modifying the search input.
     */
    private void resetScheduleDisplay () {
        personNameLabel.setText("No person selected");

        personDetailsLabel.setText(
                "Search for a registered rider or driver."
        );

        personPhoneLabel.setText("Phone: —");

        totalRidesLabel.setText("—");
        scheduleHeightLabel.setText("—");
        minimumHeightLabel.setText("—");

        scheduleTable.getSelectionModel().clearSelection();

        scheduleTable.getItems().clear();

        scheduleTable.setPlaceholder(
                new Label("Search for a person to view their schedule.")
        );

        updatePersonIcon(null);
    }

    /**
     * Updates the person icon according to the selected type.
     *
     * @param person the selected person, or null
     */
    private void updatePersonIcon (IPerson person) {
        IconType type;
        Color color;

        if (person instanceof IDriver) {
            type = IconType.CAR;
            color = Color.web("#16a34a");
        } else {
            type = IconType.USER;
            color = Color.web("#2563eb");
        }

        personIcon.getChildren().setAll(
                IconFactory.create(type, 28, color)
        );
    }

    /**
     * Returns the human-readable ride type.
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
     * Displays detailed information about a ride selected
     * from the chronological schedule.
     *
     * @param ride the selected ride
     */
    private void viewRideDetails (IRide ride) {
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
                .append(
                        ride.getTimeSlot().getStart().format()
                )
                .append("\n");

        details.append("Drop-off Time: ")
                .append(
                        ride.getTimeSlot().getEnd().format()
                )
                .append("\n\n");

        IDriver driver = ride.getDriver();

        details.append("Driver: #")
                .append(driver.getId())
                .append(" - ")
                .append(driver.getName())
                .append("\n");

        details.append("Vehicle Plate: ")
                .append(driver.getVehiclePlate())
                .append("\n");

        details.append("Vehicle Type: ")
                .append(
                        formatVehicleType(driver.getVehicleType())
                )
                .append("\n\n");

        details.append("Participants:\n");

        if (ride instanceof IPrivateRide privateRide) {
            appendRider(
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
                    appendRider(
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

        dialog.setTitle("Scheduled Ride Details");

        dialog.setHeaderText(
                getRideType(ride)
                        + " Ride #" + ride.getRideId()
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
     * Appends rider identification to the ride description.
     *
     * @param builder the description builder
     * @param rider the participant
     */
    private void appendRider (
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
     * Applies the application theme and owner window
     * to a dialog.
     *
     * @param dialog the dialog to configure
     */
    private void configureDialog (Dialog<?> dialog) {
        dialog.initOwner(
                scheduleTable.getScene().getWindow()
        );

        dialog.getDialogPane().getStylesheets().setAll(
                scheduleTable.getScene().getStylesheets()
        );

        dialog.getDialogPane().getStyleClass().add("root");
    }

    /**
     * Updates the schedule inspection status message.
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