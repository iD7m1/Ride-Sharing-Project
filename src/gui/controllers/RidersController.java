package gui.controllers;

import datastructures.LinkedList;
import gui.AppContext;
import gui.icons.IconFactory;
import gui.icons.IconType;
import interfaces.IRider;
import interfaces.IRide;
import interfaces.IRideSharingSystem;
import interfaces.IndexName;
import model.persons.Rider;

import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;

/**
 * Controls rider management operations, including searching,
 * registration, removal, phone updates and schedule viewing.
 */
public final class RidersController {

    private final IRideSharingSystem system;

    @FXML
    private TableView<IRider> ridersTable;

    @FXML
    private TableColumn<IRider, Number> idColumn;

    @FXML
    private TableColumn<IRider, String> nameColumn;

    @FXML
    private TableColumn<IRider, String> emailColumn;

    @FXML
    private TableColumn<IRider, String> phoneColumn;

    @FXML
    private TableColumn<IRider, String> cityColumn;

    @FXML
    private ComboBox<String> searchTypeComboBox;

    @FXML
    private TextField searchField;

    @FXML
    private Label resultCountLabel;

    @FXML
    private Label totalRidersLabel;

    @FXML
    private Label comparisonsLabel;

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
    public RidersController (AppContext context) {
        this.system = context.getSystem();
    }

    /**
     * Initializes the rider management page.
     */
    @FXML
    private void initialize () {
        initializeTable();
        initializeSearch();
        initializeIcons();
        initializeSelection();
        refreshRiders();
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

        emailColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getEmail()
                )
        );

        phoneColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getPhoneNumber()
                )
        );

        cityColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getHomeCity()
                )
        );

        ridersTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        ridersTable.setPlaceholder(
                new Label("No riders found.")
        );

        ridersTable.getSelectionModel().setSelectionMode(
                SelectionMode.SINGLE
        );

        // Preserve the ordering returned by the BST indexes.
        for (TableColumn<IRider, ?> column : ridersTable.getColumns()) {
            column.setSortable(false);
        }
    }

    /**
     * Initializes the supported rider search modes.
     */
    private void initializeSearch () {
        searchTypeComboBox.getItems().setAll(
                "ID",
                "Full Name",
                "Home City"
        );

        searchTypeComboBox.setValue("ID");

        searchField.setPromptText("Enter rider ID...");

        searchTypeComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) -> {
                    searchField.clear();
                    comparisonsLabel.setText("—");

                    if (newValue == null) {
                        return;
                    }

                    switch (newValue) {
                        case "ID" ->
                                searchField.setPromptText(
                                        "Enter rider ID..."
                                );

                        case "Full Name" ->
                                searchField.setPromptText(
                                        "Enter full name..."
                                );

                        case "Home City" ->
                                searchField.setPromptText(
                                        "Enter home city..."
                                );
                    }
                }
        );

        searchField.setOnAction(event -> searchRiders());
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
     * Enables selection-dependent actions only when a rider
     * is selected.
     */
    private void initializeSelection () {
        removeButton.disableProperty().bind(
                ridersTable.getSelectionModel()
                        .selectedItemProperty().isNull()
        );

        updatePhoneButton.disableProperty().bind(
                ridersTable.getSelectionModel()
                        .selectedItemProperty().isNull()
        );

        viewScheduleButton.disableProperty().bind(
                ridersTable.getSelectionModel()
                        .selectedItemProperty().isNull()
        );

        ridersTable.setRowFactory(table -> {
            TableRow<IRider> row = new TableRow<>();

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
     * Displays all registered riders and resets search results.
     */
    @FXML
    private void refreshRiders () {
        searchField.clear();
        comparisonsLabel.setText("—");

        displayRiders(system.getAllRiders());

        updateTotalRiders();

        showStatus("All registered riders displayed.", false);
    }

    /**
     * Performs an indexed search using the selected search mode.
     */
    @FXML
    private void searchRiders () {
        String query = searchField.getText().trim();

        if (query.isEmpty()) {
            refreshRiders();
            return;
        }

        comparisonsLabel.setText("—");

        switch (searchTypeComboBox.getValue()) {
            case "ID" -> searchById(query);

            case "Full Name" -> {
                displayRiders(system.searchRidersByName(query));
                showSearchStatus();
            }

            case "Home City" -> {
                displayRiders(system.searchRidersByHomeCity(query));
                showSearchStatus();
            }

            default -> showStatus("Invalid search type.", true);
        }
    }

    /**
     * Searches for a rider by ID and displays the number
     * of BST key comparisons.
     *
     * @param query the entered rider ID
     */
    private void searchById (String query) {
        try {
            int id = Integer.parseInt(query);

            IRider rider = system.searchRiderById(id);

            int comparisons = system.nbKeyCompRiderById(id);

            comparisonsLabel.setText(
                    String.valueOf(comparisons)
            );

            ridersTable.getSelectionModel().clearSelection();
            ridersTable.getItems().clear();

            if (rider != null) {
                ridersTable.getItems().add(rider);
                ridersTable.getSelectionModel().selectFirst();
            }

            updateResultCount();
            showSearchStatus();

        } catch (NumberFormatException e) {
            showStatus("Please enter a valid integer rider ID.", true);
        }
    }

    /**
     * Copies a returned custom linked list into the
     * JavaFX table's presentation items.
     *
     * @param riders the riders returned by the system
     */
    private void displayRiders (LinkedList<IRider> riders) {
        ridersTable.getSelectionModel().clearSelection();
        ridersTable.getItems().clear();

        if (!riders.empty()) {
            riders.findFirst();

            while (true) {
                ridersTable.getItems().add(riders.retrieve());

                if (riders.last()) {
                    break;
                }

                riders.findNext();
            }
        }

        updateResultCount();
    }

    /**
     * Updates the number of displayed search results.
     */
    private void updateResultCount () {
        int count = ridersTable.getItems().size();

        resultCountLabel.setText(
                count + (count == 1 ? " rider found" : " riders found")
        );
    }

    /**
     * Updates the total number of registered riders.
     */
    private void updateTotalRiders () {
        totalRidersLabel.setText(
                String.valueOf(
                        system.indexSize(IndexName.RIDERS_BY_ID)
                )
        );
    }

    /**
     * Displays a status message describing the search result.
     */
    private void showSearchStatus () {
        if (ridersTable.getItems().isEmpty()) {
            showStatus("No matching riders found.", false);
        } else {
            showStatus("Search completed successfully.", false);
        }
    }

    /**
     * Opens the rider registration dialog.
     */
    @FXML
    private void addRider () {
        Dialog<ButtonType> dialog = new Dialog<>();

        dialog.setTitle("Add Rider");
        dialog.setHeaderText("Register a new rider");

        TextField idField = new TextField();
        TextField nameField = new TextField();
        TextField emailField = new TextField();
        TextField phoneField = new TextField();
        TextField cityField = new TextField();

        idField.setPromptText("Rider ID");
        nameField.setPromptText("Full name");
        emailField.setPromptText("Email address");
        phoneField.setPromptText("10-digit phone number");
        cityField.setPromptText("Home city");

        Label errorLabel = new Label();
        errorLabel.getStyleClass().add("error-message");
        errorLabel.setWrapText(true);

        GridPane form = new GridPane();

        form.setHgap(16);
        form.setVgap(14);
        form.setPadding(new Insets(16));

        form.add(new Label("Rider ID"), 0, 0);
        form.add(idField, 1, 0);

        form.add(new Label("Full Name"), 0, 1);
        form.add(nameField, 1, 1);

        form.add(new Label("Email"), 0, 2);
        form.add(emailField, 1, 2);

        form.add(new Label("Phone Number"), 0, 3);
        form.add(phoneField, 1, 3);

        form.add(new Label("Home City"), 0, 4);
        form.add(cityField, 1, 4);

        form.add(errorLabel, 0, 5, 2, 1);

        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().setPrefWidth(460);

        ButtonType saveType = new ButtonType(
                "Add Rider",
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
                        String email = emailField.getText().trim();
                        String phone = phoneField.getText().trim();
                        String city = cityField.getText().trim();

                        if (name.isEmpty() || email.isEmpty()
                                || phone.isEmpty() || city.isEmpty()) {
                            throw new IllegalArgumentException(
                                    "All fields are required."
                            );
                        }

                        if (!phone.matches("[0-9]{10}")) {
                            throw new IllegalArgumentException(
                                    "Phone number must contain exactly 10 digits."
                            );
                        }

                        IRider rider = new Rider(
                                id,
                                name,
                                email,
                                phone,
                                city
                        );

                        if (!system.addRider(rider)) {
                            throw new IllegalArgumentException(
                                    "A rider with this ID already exists."
                            );
                        }

                    } catch (NumberFormatException e) {
                        errorLabel.setText(
                                "Please enter a valid integer rider ID."
                        );

                        event.consume();

                    } catch (IllegalArgumentException e) {
                        errorLabel.setText(
                                e.getMessage() == null
                                        ? "Invalid rider information."
                                        : e.getMessage()
                        );

                        event.consume();
                    }
                }
        );

        dialog.showAndWait().ifPresent(result -> {
            if (result == saveType) {
                refreshRiders();
                showStatus("Rider registered successfully.", false);
            }
        });
    }

    /**
     * Removes the selected rider after confirmation.
     * Cascade deletion is handled by the system.
     */
    @FXML
    private void removeRider () {
        IRider rider = getSelectedRider();

        if (rider == null) {
            return;
        }

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        confirmation.setTitle("Remove Rider");
        confirmation.setHeaderText(
                "Remove " + rider.getName() + "?"
        );

        confirmation.setContentText(
                "Rider ID: " + rider.getId() + "\n\n" +
                        "This operation will:\n" +
                        "• Delete the rider's private rides.\n" +
                        "• Remove the rider from shared rides.\n" +
                        "• Delete shared rides left without participants.\n\n" +
                        "This operation cannot be undone."
        );

        ButtonType removeType = new ButtonType(
                "Remove Rider",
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
                if (system.removeRider(rider.getId())) {
                    refreshRiders();

                    showStatus(
                            "Rider removed successfully.",
                            false
                    );
                } else {
                    showStatus("Rider could not be removed.", true);
                }
            }
        });
    }

    /**
     * Opens a dialog for updating the selected rider's phone.
     */
    @FXML
    private void updatePhone () {
        IRider rider = getSelectedRider();

        if (rider == null) {
            return;
        }

        TextInputDialog dialog = new TextInputDialog(
                rider.getPhoneNumber()
        );

        dialog.setTitle("Update Phone Number");
        dialog.setHeaderText(
                "Update phone number for " + rider.getName()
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

                        rider.setPhoneNumber(phone);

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
            ridersTable.refresh();

            showStatus(
                    "Phone number updated successfully.",
                    false
            );
        });
    }

    /**
     * Displays the selected rider's schedule in chronological
     * order using the schedule BST.
     */
    @FXML
    private void viewSchedule () {
        IRider rider = getSelectedRider();

        if (rider == null) {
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

        TableColumn<IRide, String> driverColumn =
                new TableColumn<>("Driver");

        driverColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getDriver().getName()
                )
        );

        scheduleTable.getColumns().add(rideIdColumn);
        scheduleTable.getColumns().add(pickupColumn);
        scheduleTable.getColumns().add(dropoffColumn);
        scheduleTable.getColumns().add(startColumn);
        scheduleTable.getColumns().add(endColumn);
        scheduleTable.getColumns().add(driverColumn);

        rideIdColumn.setPrefWidth(70);
        pickupColumn.setPrefWidth(140);
        dropoffColumn.setPrefWidth(140);
        startColumn.setPrefWidth(155);
        endColumn.setPrefWidth(155);
        driverColumn.setPrefWidth(140);

        scheduleTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        for (TableColumn<IRide, ?> column
                : scheduleTable.getColumns()) {
            column.setSortable(false);
        }

        scheduleTable.setPlaceholder(
                new Label("This rider has no scheduled rides.")
        );

        LinkedList<IRide> rides = rider.getSchedule().inOrder();

        if (!rides.empty()) {
            rides.findFirst();

            while (true) {
                scheduleTable.getItems().add(rides.retrieve());

                if (rides.last()) {
                    break;
                }

                rides.findNext();
            }
        }

        scheduleTable.setPrefHeight(400);

        Dialog<ButtonType> dialog = new Dialog<>();

        dialog.setTitle("Rider Schedule");

        dialog.setHeaderText(
                rider.getName() +
                        " — Rider #" + rider.getId() +
                        " — " + scheduleTable.getItems().size() +
                        " scheduled rides"
        );

        dialog.getDialogPane().setContent(scheduleTable);
        dialog.getDialogPane().setPrefWidth(900);

        dialog.getDialogPane().getButtonTypes().add(
                ButtonType.CLOSE
        );

        dialog.setResizable(true);

        configureDialog(dialog);

        dialog.showAndWait();
    }

    /**
     * Returns the currently selected rider.
     *
     * @return the selected rider, or null
     */
    private IRider getSelectedRider () {
        return ridersTable.getSelectionModel().getSelectedItem();
    }

    /**
     * Applies the application theme and owner window
     * to a dialog.
     *
     * @param dialog the dialog to configure
     */
    private void configureDialog (Dialog<?> dialog) {
        dialog.initOwner(
                ridersTable.getScene().getWindow()
        );

        dialog.getDialogPane().getStylesheets().setAll(
                ridersTable.getScene().getStylesheets()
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