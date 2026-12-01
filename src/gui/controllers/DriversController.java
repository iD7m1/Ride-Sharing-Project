package gui.controllers;

import datastructures.LinkedList;
import gui.AppContext;
import gui.icons.IconFactory;
import gui.icons.IconType;
import interfaces.IDriver;
import interfaces.IRide;
import interfaces.IRideSharingSystem;
import interfaces.IndexName;
import interfaces.VehicleType;
import model.persons.Driver;

import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;
import javafx.util.StringConverter;

/**
 * Controls driver management operations, including searching,
 * registration, removal, phone updates and schedule viewing.
 */
public final class DriversController {

    private final IRideSharingSystem system;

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
    private ComboBox<VehicleType> vehicleTypeComboBox;

    @FXML
    private TextField searchField;

    @FXML
    private Label totalDriversLabel;

    @FXML
    private Label vehicleTypesLabel;

    @FXML
    private Label resultCountLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private Button addButton;

    @FXML
    private Button searchButton;

    @FXML
    private Button refreshButton;

    @FXML
    private Button removeButton;

    @FXML
    private Button updatePhoneButton;

    @FXML
    private Button viewScheduleButton;

    /**
     * Creates the controller using the shared application context.
     *
     * @param context the shared application context
     */
    public DriversController (AppContext context) {
        this.system = context.getSystem();
    }

    /**
     * Initializes the driver management page.
     */
    @FXML
    private void initialize () {
        initializeTable();
        initializeSearch();
        initializeIcons();
        initializeSelection();
        refreshDrivers();
    }

    /**
     * Configures table columns and their value factories.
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

        driversTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        driversTable.setPlaceholder(
                new Label("No drivers found.")
        );

        driversTable.getSelectionModel().setSelectionMode(
                SelectionMode.SINGLE
        );

        // Preserve the ordering returned by the BST indexes.
        for (TableColumn<IDriver, ?> column
                : driversTable.getColumns()) {
            column.setSortable(false);
        }
    }

    /**
     * Initializes the driver ID search and vehicle type filter.
     */
    private void initializeSearch () {
        vehicleTypeComboBox.getItems().add(null);

        vehicleTypeComboBox.getItems().addAll(
                VehicleType.values()
        );

        vehicleTypeComboBox.setConverter(
                createVehicleTypeConverter("All vehicle types")
        );

        vehicleTypeComboBox.setPromptText("All vehicle types");

        vehicleTypeComboBox.getSelectionModel().select(0);

        searchField.setPromptText("Enter driver ID...");

        searchField.setOnAction(event -> searchDrivers());

        vehicleTypeComboBox.setOnAction(
                event -> searchDrivers()
        );
    }

    /**
     * Initializes the graphical icons of the action buttons.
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

        refreshButton.setGraphic(
                IconFactory.create(IconType.REFRESH, 16, dark)
        );

        removeButton.setGraphic(
                IconFactory.create(IconType.TRASH, 16, white)
        );

        updatePhoneButton.setGraphic(
                IconFactory.create(IconType.USER, 16, dark)
        );

        viewScheduleButton.setGraphic(
                IconFactory.create(IconType.CALENDAR, 16, dark)
        );
    }

    /**
     * Configures selection-dependent actions and double-click
     * schedule viewing.
     */
    private void initializeSelection () {
        removeButton.disableProperty().bind(
                driversTable.getSelectionModel()
                        .selectedItemProperty().isNull()
        );

        updatePhoneButton.disableProperty().bind(
                driversTable.getSelectionModel()
                        .selectedItemProperty().isNull()
        );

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
     * Displays all registered drivers and resets the search
     * and vehicle type filter.
     */
    @FXML
    private void refreshDrivers () {
        searchField.clear();

        vehicleTypeComboBox.getSelectionModel().select(0);

        displayDrivers(system.getAllDrivers());

        updateStatistics();

        showStatus("All registered drivers displayed.", false);
    }

    /**
     * Searches for drivers by ID, vehicle type, or both.
     */
    @FXML
    private void searchDrivers () {
        String query = searchField.getText().trim();

        VehicleType selectedType =
                vehicleTypeComboBox.getValue();

        if (query.isEmpty()) {
            if (selectedType == null) {
                displayDrivers(system.getAllDrivers());
            } else {
                displayDrivers(
                        system.searchDriversByVehicleType(
                                selectedType
                        )
                );
            }

            showSearchStatus();
            return;
        }

        try {
            int id = Integer.parseInt(query);

            IDriver driver = system.searchDriverById(id);

            driversTable.getSelectionModel().clearSelection();
            driversTable.getItems().clear();

            if (driver != null &&
                    (selectedType == null ||
                            driver.getVehicleType() == selectedType)) {

                driversTable.getItems().add(driver);

                driversTable.getSelectionModel().selectFirst();
            }

            updateResultCount();
            showSearchStatus();

        } catch (NumberFormatException e) {
            showStatus(
                    "Please enter a valid integer driver ID.",
                    true
            );
        }
    }

    /**
     * Copies a returned custom linked list into the
     * JavaFX table's presentation items.
     *
     * @param drivers the drivers returned by the system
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

        updateResultCount();
    }

    /**
     * Updates the number of displayed driver records.
     */
    private void updateResultCount () {
        int count = driversTable.getItems().size();

        resultCountLabel.setText(
                count + (count == 1
                        ? " driver found"
                        : " drivers found")
        );
    }

    /**
     * Updates the driver and vehicle type statistics.
     */
    private void updateStatistics () {
        totalDriversLabel.setText(
                String.valueOf(
                        system.indexSize(IndexName.DRIVERS_BY_ID)
                )
        );

        vehicleTypesLabel.setText(
                String.valueOf(
                        system.indexSize(
                                IndexName.DRIVERS_BY_VEHICLE_TYPE
                        )
                )
        );
    }

    /**
     * Displays a message describing the search result.
     */
    private void showSearchStatus () {
        if (driversTable.getItems().isEmpty()) {
            showStatus("No matching drivers found.", false);
        } else {
            showStatus("Search completed successfully.", false);
        }
    }

    /**
     * Opens the driver registration dialog.
     */
    @FXML
    private void addDriver () {
        Dialog<ButtonType> dialog = new Dialog<>();

        dialog.setTitle("Add Driver");
        dialog.setHeaderText("Register a new driver");

        TextField idField = new TextField();
        TextField nameField = new TextField();
        TextField phoneField = new TextField();
        TextField plateField = new TextField();

        ComboBox<VehicleType> typeField = new ComboBox<>();

        idField.setPromptText("Driver ID");
        nameField.setPromptText("Full name");
        phoneField.setPromptText("10-digit phone number");
        plateField.setPromptText("ABC1234");

        typeField.getItems().setAll(VehicleType.values());

        typeField.setConverter(
                createVehicleTypeConverter("Select vehicle type")
        );

        typeField.setPromptText("Select vehicle type");
        typeField.setMaxWidth(Double.MAX_VALUE);

        Label errorLabel = new Label();

        errorLabel.getStyleClass().add("error-message");
        errorLabel.setWrapText(true);

        GridPane form = new GridPane();

        form.setHgap(16);
        form.setVgap(14);
        form.setPadding(new Insets(16));

        form.add(new Label("Driver ID"), 0, 0);
        form.add(idField, 1, 0);

        form.add(new Label("Full Name"), 0, 1);
        form.add(nameField, 1, 1);

        form.add(new Label("Phone Number"), 0, 2);
        form.add(phoneField, 1, 2);

        form.add(new Label("Vehicle Plate"), 0, 3);
        form.add(plateField, 1, 3);

        form.add(new Label("Vehicle Type"), 0, 4);
        form.add(typeField, 1, 4);

        form.add(errorLabel, 0, 5, 2, 1);

        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().setPrefWidth(460);

        ButtonType saveType = new ButtonType(
                "Add Driver",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                saveType,
                ButtonType.CANCEL
        );

        configureDialog(dialog);

        Button saveButton = (Button)
                dialog.getDialogPane().lookupButton(saveType);

        saveButton.getStyleClass().add("btn-primary");

        saveButton.addEventFilter(
                javafx.event.ActionEvent.ACTION,
                event -> {
                    try {
                        int id = Integer.parseInt(
                                idField.getText().trim()
                        );

                        String name = nameField.getText().trim();

                        String phone = phoneField.getText().trim();

                        String plate = plateField.getText().trim();

                        VehicleType type = typeField.getValue();

                        if (name.isEmpty() || phone.isEmpty()
                                || plate.isEmpty() || type == null) {

                            throw new IllegalArgumentException(
                                    "All fields are required."
                            );
                        }

                        if (!phone.matches("[0-9]{10}")) {
                            throw new IllegalArgumentException(
                                    "Phone number must contain exactly 10 digits."
                            );
                        }

                        if (!plate.matches("[A-Z]{3}[0-9]{4}")) {
                            throw new IllegalArgumentException(
                                    "Vehicle plate must contain three uppercase letters "
                                            + "followed by four digits."
                            );
                        }

                        IDriver driver = new Driver(
                                id,
                                name,
                                phone,
                                plate,
                                type
                        );

                        if (!system.addDriver(driver)) {
                            throw new IllegalArgumentException(
                                    "A driver with this ID or vehicle plate already exists."
                            );
                        }

                    } catch (NumberFormatException e) {
                        errorLabel.setText(
                                "Please enter a valid integer driver ID."
                        );

                        event.consume();

                    } catch (IllegalArgumentException e) {
                        errorLabel.setText(
                                e.getMessage() == null
                                        ? "Invalid driver information."
                                        : e.getMessage()
                        );

                        event.consume();
                    }
                }
        );

        dialog.showAndWait().ifPresent(result -> {
            if (result == saveType) {
                refreshDrivers();

                showStatus(
                        "Driver registered successfully.",
                        false
                );
            }
        });
    }

    /**
     * Removes the selected driver after confirmation.
     * Cascade deletion is handled by the system.
     */
    @FXML
    private void removeDriver () {
        IDriver driver = getSelectedDriver();

        if (driver == null) {
            return;
        }

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        confirmation.setTitle("Remove Driver");

        confirmation.setHeaderText(
                "Remove " + driver.getName() + "?"
        );

        confirmation.setContentText(
                "Driver ID: " + driver.getId() + "\n" +
                        "Vehicle plate: " + driver.getVehiclePlate() + "\n" +
                        "Scheduled rides: " + driver.getSchedule().size() +
                        "\n\n" +
                        "This operation will delete all private and shared " +
                        "rides assigned to this driver and remove them " +
                        "from every affected index and schedule.\n\n" +
                        "This operation cannot be undone."
        );

        ButtonType removeType = new ButtonType(
                "Remove Driver",
                ButtonBar.ButtonData.OK_DONE
        );

        confirmation.getButtonTypes().setAll(
                removeType,
                ButtonType.CANCEL
        );

        configureDialog(confirmation);

        Button confirmButton = (Button)
                confirmation.getDialogPane().lookupButton(removeType);

        confirmButton.getStyleClass().add("btn-danger");

        confirmation.showAndWait().ifPresent(result -> {
            if (result == removeType) {
                if (system.removeDriver(driver.getId())) {
                    refreshDrivers();

                    showStatus(
                            "Driver removed successfully.",
                            false
                    );
                } else {
                    showStatus(
                            "Driver could not be removed.",
                            true
                    );
                }
            }
        });
    }

    /**
     * Opens a dialog for updating the selected driver's phone.
     */
    @FXML
    private void updatePhone () {
        IDriver driver = getSelectedDriver();

        if (driver == null) {
            return;
        }

        TextInputDialog dialog = new TextInputDialog(
                driver.getPhoneNumber()
        );

        dialog.setTitle("Update Phone Number");

        dialog.setHeaderText(
                "Update phone number for " + driver.getName()
        );

        dialog.setContentText("Phone number:");

        configureDialog(dialog);

        Button saveButton = (Button)
                dialog.getDialogPane().lookupButton(ButtonType.OK);

        saveButton.setText("Save");
        saveButton.getStyleClass().add("btn-primary");

        saveButton.addEventFilter(
                javafx.event.ActionEvent.ACTION,
                event -> {
                    String phone = dialog.getEditor()
                            .getText().trim();

                    try {
                        if (!phone.matches("[0-9]{10}")) {
                            throw new IllegalArgumentException();
                        }

                        driver.setPhoneNumber(phone);

                    } catch (IllegalArgumentException e) {
                        event.consume();

                        showError(
                                "Invalid Phone Number",
                                "Phone number must contain exactly 10 digits."
                        );
                    }
                }
        );

        dialog.showAndWait().ifPresent(result -> {
            driversTable.refresh();

            showStatus(
                    "Phone number updated successfully.",
                    false
            );
        });
    }

    /**
     * Displays the selected driver's schedule in chronological
     * order using the schedule BST.
     */
    @FXML
    private void viewSchedule () {
        IDriver driver = getSelectedDriver();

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
                new TableColumn<>("Start");

        startColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getTimeSlot()
                                .getStart().toString()
                )
        );

        TableColumn<IRide, String> endColumn =
                new TableColumn<>("End");

        endColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getTimeSlot()
                                .getEnd().toString()
                )
        );

        scheduleTable.getColumns().add(rideIdColumn);
        scheduleTable.getColumns().add(pickupColumn);
        scheduleTable.getColumns().add(dropoffColumn);
        scheduleTable.getColumns().add(startColumn);
        scheduleTable.getColumns().add(endColumn);

        rideIdColumn.setPrefWidth(80);
        pickupColumn.setPrefWidth(170);
        dropoffColumn.setPrefWidth(170);
        startColumn.setPrefWidth(180);
        endColumn.setPrefWidth(180);

        scheduleTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        for (TableColumn<IRide, ?> column
                : scheduleTable.getColumns()) {
            column.setSortable(false);
        }

        scheduleTable.setPlaceholder(
                new Label("This driver has no scheduled rides.")
        );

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

        scheduleTable.setPrefHeight(400);

        Dialog<ButtonType> dialog = new Dialog<>();

        dialog.setTitle("Driver Schedule");

        dialog.setHeaderText(
                driver.getName() +
                        " — Driver #" + driver.getId() +
                        " — " + scheduleTable.getItems().size() +
                        " scheduled rides"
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
     * Returns the currently selected driver.
     *
     * @return the selected driver, or null
     */
    private IDriver getSelectedDriver () {
        return driversTable.getSelectionModel().getSelectedItem();
    }

    /**
     * Converts a vehicle type into a human-readable label.
     *
     * @param type the vehicle type
     * @return the formatted vehicle type
     */
    private String formatVehicleType (VehicleType type) {
        if (type == null) {
            return "";
        }

        return switch (type) {
            case SEDAN -> "Sedan";
            case LUXURY_SEDAN -> "Luxury Sedan";
            case SUV -> "SUV";
            case VAN -> "Van";
        };
    }

    /**
     * Creates a converter for displaying vehicle types
     * in non-editable combo boxes.
     *
     * @param nullLabel the label representing a null value
     * @return the vehicle type converter
     */
    private StringConverter<VehicleType> createVehicleTypeConverter (
            String nullLabel
    ) {
        return new StringConverter<>() {

            @Override
            public String toString (VehicleType type) {
                return type == null
                        ? nullLabel
                        : formatVehicleType(type);
            }

            @Override
            public VehicleType fromString (String text) {
                for (VehicleType type : VehicleType.values()) {
                    if (formatVehicleType(type).equals(text)) {
                        return type;
                    }
                }

                return null;
            }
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
     * Displays an error dialog.
     *
     * @param title the dialog title
     * @param message the error message
     */
    private void showError (String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);

        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);

        configureDialog(alert);

        alert.showAndWait();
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