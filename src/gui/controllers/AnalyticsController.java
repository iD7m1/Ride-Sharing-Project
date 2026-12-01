package gui.controllers;

import gui.AppContext;
import gui.icons.IconFactory;
import gui.icons.IconType;
import interfaces.IndexName;
import interfaces.IRider;
import interfaces.IRideSharingSystem;

import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.paint.Color;

/**
 * Controls the analysis of the system's nine BST indexes
 * and the performance of rider ID searches.
 */
public final class AnalyticsController {

    private final IRideSharingSystem system;

    @FXML
    private Label totalIndexesLabel;

    @FXML
    private Label minimumHeightIndexesLabel;

    @FXML
    private Label maximumHeightLabel;

    @FXML
    private TableView<IndexStatistics> indexesTable;

    @FXML
    private TableColumn<IndexStatistics, String> indexNameColumn;

    @FXML
    private TableColumn<IndexStatistics, Number> sizeColumn;

    @FXML
    private TableColumn<IndexStatistics, Number> heightColumn;

    @FXML
    private TableColumn<IndexStatistics, Number> minimumHeightColumn;

    @FXML
    private TableColumn<IndexStatistics, Number> maximumHeightColumn;

    @FXML
    private TableColumn<IndexStatistics, Number> overheadColumn;

    @FXML
    private BarChart<String, Number> heightChart;

    @FXML
    private BarChart<String, Number> searchComparisonChart;

    @FXML
    private TextField riderIdField;

    @FXML
    private Label actualComparisonsLabel;

    @FXML
    private Label idealHeightLabel;

    @FXML
    private Label worstCaseLabel;

    @FXML
    private Label searchResultLabel;

    @FXML
    private Label searchExplanationLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private Button refreshButton;

    @FXML
    private Button analyzeButton;

    @FXML
    private Button clearButton;

    /**
     * Represents a snapshot of an index's statistics.
     *
     * @param index the index identifier
     * @param size the number of keys
     * @param height the actual tree height
     * @param minimumHeight the minimum possible height
     */
    private record IndexStatistics (
            IndexName index,
            int size,
            int height,
            int minimumHeight
    ) {

        /**
         * Returns the maximum possible height.
         *
         * @return the maximum height
         */
        private int maximumHeight () {
            return size;
        }

        /**
         * Returns the number of additional levels above
         * the minimum possible height.
         *
         * @return the height overhead
         */
        private int overhead () {
            return height - minimumHeight;
        }
    }

    /**
     * Creates the controller using the shared application context.
     *
     * @param context the shared application context
     */
    public AnalyticsController (AppContext context) {
        this.system = context.getSystem();
    }

    /**
     * Initializes the BST analytics page.
     */
    @FXML
    private void initialize () {
        initializeTable();
        initializeCharts();
        initializeIcons();
        initializeSearch();
        refreshAnalytics();
    }

    /**
     * Configures the index statistics table.
     */
    private void initializeTable () {
        indexNameColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        formatIndexName(
                                data.getValue().index()
                        )
                )
        );

        sizeColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(
                        data.getValue().size()
                )
        );

        heightColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(
                        data.getValue().height()
                )
        );

        minimumHeightColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(
                        data.getValue().minimumHeight()
                )
        );

        maximumHeightColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(
                        data.getValue().maximumHeight()
                )
        );

        overheadColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(
                        data.getValue().overhead()
                )
        );

        overheadColumn.setCellFactory(column ->
                new TableCell<>() {

                    @Override
                    protected void updateItem (
                            Number value,
                            boolean empty
                    ) {
                        super.updateItem(value, empty);

                        setText(null);
                        setGraphic(null);

                        if (!empty && value != null) {
                            int overhead = value.intValue();

                            Label badge = new Label(
                                    overhead == 0
                                            ? "0"
                                            : "+" + overhead
                            );

                            badge.getStyleClass().addAll(
                                    "badge",
                                    overhead == 0
                                            ? "badge-success"
                                            : "badge-warning"
                            );

                            setGraphic(badge);
                        }
                    }
                }
        );

        indexesTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        indexesTable.setPlaceholder(
                new Label("No index statistics available.")
        );

        indexesTable.getSelectionModel().setSelectionMode(
                SelectionMode.SINGLE
        );

        // Preserve the order of the instructor's IndexName enum.
        for (TableColumn<IndexStatistics, ?> column
                : indexesTable.getColumns()) {
            column.setSortable(false);
        }
    }

    /**
     * Configures the index height and search comparison charts.
     */
    private void initializeCharts () {
        heightChart.setAnimated(false);
        heightChart.setLegendVisible(true);
        heightChart.setCategoryGap(18);
        heightChart.setBarGap(3);

        searchComparisonChart.setAnimated(false);
        searchComparisonChart.setLegendVisible(false);
        searchComparisonChart.setCategoryGap(30);
        searchComparisonChart.setBarGap(5);
    }

    /**
     * Initializes graphical icons for action buttons.
     */
    private void initializeIcons () {
        Color dark = Color.web("#334155");

        refreshButton.setGraphic(
                IconFactory.create(
                        IconType.REFRESH,
                        16,
                        dark
                )
        );

        analyzeButton.setGraphic(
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
                        dark
                )
        );
    }

    /**
     * Initializes rider ID search input behavior.
     */
    private void initializeSearch () {
        riderIdField.setPromptText(
                "Enter rider ID..."
        );

        riderIdField.setOnAction(
                event -> analyzeSearch()
        );

        riderIdField.textProperty().addListener(
                (observable, oldValue, newValue) ->
                        resetSearchResults()
        );
    }

    /**
     * Retrieves current statistics for all nine indexes
     * and updates the table, summary cards and charts.
     */
    @FXML
    private void refreshAnalytics () {
        indexesTable.getSelectionModel().clearSelection();
        indexesTable.getItems().clear();

        int minimumHeightCount = 0;
        int maximumActualHeight = 0;

        XYChart.Series<String, Number> actualSeries =
                new XYChart.Series<>();

        actualSeries.setName("Actual Height");

        XYChart.Series<String, Number> minimumSeries =
                new XYChart.Series<>();

        minimumSeries.setName("Minimum Height");

        for (IndexName index : IndexName.values()) {
            int size = system.indexSize(index);

            int height = system.indexHeight(index);

            int minimum = minimumHeight(size);

            IndexStatistics statistics =
                    new IndexStatistics(
                            index,
                            size,
                            height,
                            minimum
                    );

            indexesTable.getItems().add(statistics);

            if (height == minimum) {
                minimumHeightCount++;
            }

            if (height > maximumActualHeight) {
                maximumActualHeight = height;
            }

            String shortName = formatShortIndexName(index);

            actualSeries.getData().add(
                    new XYChart.Data<>(
                            shortName,
                            height
                    )
            );

            minimumSeries.getData().add(
                    new XYChart.Data<>(
                            shortName,
                            minimum
                    )
            );
        }

        int indexCount = IndexName.values().length;

        totalIndexesLabel.setText(
                String.valueOf(indexCount)
        );

        minimumHeightIndexesLabel.setText(
                minimumHeightCount + " / " + indexCount
        );

        maximumHeightLabel.setText(
                String.valueOf(maximumActualHeight)
        );

        heightChart.getData().clear();

        heightChart.getData().add(actualSeries);
        heightChart.getData().add(minimumSeries);

        clearSearch();

        showStatus(
                "Statistics refreshed for all "
                        + indexCount
                        + " BST indexes.",
                false
        );
    }

    /**
     * Analyzes the number of key comparisons performed
     * by a rider ID search.
     */
    @FXML
    private void analyzeSearch () {
        resetSearchResults();

        String input = riderIdField.getText().trim();

        if (input.isEmpty()) {
            showSearchResult(
                    "Please enter a rider ID.",
                    true
            );

            return;
        }

        try {
            int riderId = Integer.parseInt(input);

            int size = system.indexSize(
                    IndexName.RIDERS_BY_ID
            );

            int actualHeight = system.indexHeight(
                    IndexName.RIDERS_BY_ID
            );

            int idealHeight = minimumHeight(size);

            int comparisons =
                    system.nbKeyCompRiderById(riderId);

            IRider rider =
                    system.searchRiderById(riderId);

            actualComparisonsLabel.setText(
                    String.valueOf(comparisons)
            );

            idealHeightLabel.setText(
                    String.valueOf(idealHeight)
            );

            worstCaseLabel.setText(
                    String.valueOf(size)
            );

            if (rider == null) {
                showSearchResult(
                        "Rider #" + riderId + " was not found.",
                        true
                );
            } else {
                showSearchResult(
                        "Rider #" + riderId
                                + " found: "
                                + rider.getName(),
                        false
                );
            }

            updateSearchChart(
                    comparisons,
                    idealHeight,
                    actualHeight,
                    size
            );

            updateSearchExplanation(
                    comparisons,
                    idealHeight,
                    actualHeight,
                    size
            );

        } catch (NumberFormatException e) {
            showSearchResult(
                    "Please enter a valid integer rider ID.",
                    true
            );
        }
    }

    /**
     * Updates the search comparison chart.
     *
     * @param comparisons actual search comparisons
     * @param idealHeight minimum possible tree height
     * @param actualHeight actual rider ID index height
     * @param size maximum possible tree height
     */
    private void updateSearchChart (
            int comparisons,
            int idealHeight,
            int actualHeight,
            int size
    ) {
        XYChart.Series<String, Number> series =
                new XYChart.Series<>();

        series.setName("Comparisons");

        series.getData().add(
                new XYChart.Data<>(
                        "Actual",
                        comparisons
                )
        );

        series.getData().add(
                new XYChart.Data<>(
                        "Min. Height",
                        idealHeight
                )
        );

        series.getData().add(
                new XYChart.Data<>(
                        "Current Height",
                        actualHeight
                )
        );

        series.getData().add(
                new XYChart.Data<>(
                        "Worst Case",
                        size
                )
        );

        searchComparisonChart.getData().clear();

        searchComparisonChart.getData().add(series);
    }

    /**
     * Generates an explanation of the measured search
     * performance and its theoretical benchmarks.
     *
     * @param comparisons actual key comparisons
     * @param idealHeight minimum possible tree height
     * @param actualHeight actual tree height
     * @param size number of keys in the index
     */
    private void updateSearchExplanation (
            int comparisons,
            int idealHeight,
            int actualHeight,
            int size
    ) {
        if (size == 0) {
            searchExplanationLabel.setText(
                    "The rider ID index is empty. "
                            + "No key comparisons were required."
            );

            return;
        }

        StringBuilder explanation = new StringBuilder();

        explanation.append("The rider ID index contains ")
                .append(size)
                .append(" key(s) and has an actual height of ")
                .append(actualHeight)
                .append(". ");

        explanation.append("This search visited ")
                .append(comparisons)
                .append(" node(s). ");

        if (comparisons > idealHeight) {
            explanation.append(
                    "The search required "
            );

            explanation.append(comparisons - idealHeight)
                    .append(
                            " more comparisons than the "
                                    + "minimum-height tree's "
                                    + "worst-case benchmark. "
                    );

        } else {
            explanation.append(
                    "The measured comparisons do not exceed "
                            + "the minimum-height tree's "
                            + "worst-case benchmark. "
            );
        }

        if (actualHeight == size && size > 1) {
            explanation.append(
                    "The current index is completely skewed. "
                            + "Its worst-case search complexity "
                            + "is linear."
            );

        } else if (actualHeight == idealHeight) {
            explanation.append(
                    "The current index has the minimum "
                            + "possible height for its size."
            );

        } else {
            explanation.append(
                    "The current index has "
            );

            explanation.append(actualHeight - idealHeight)
                    .append(
                            " additional level(s) above "
                                    + "the minimum possible height."
                    );
        }

        searchExplanationLabel.setText(
                explanation.toString()
        );
    }

    /**
     * Clears the rider ID search input and analysis results.
     */
    @FXML
    private void clearSearch () {
        riderIdField.clear();

        resetSearchResults();
    }

    /**
     * Resets search results without changing the input field.
     */
    private void resetSearchResults () {
        actualComparisonsLabel.setText("—");

        idealHeightLabel.setText("—");

        worstCaseLabel.setText("—");

        searchComparisonChart.getData().clear();

        showSearchResult(
                "Enter a rider ID to analyze search performance.",
                false
        );

        searchResultLabel.getStyleClass().removeAll(
                "text-success",
                "text-danger"
        );

        if (!searchResultLabel.getStyleClass()
                .contains("text-muted")) {

            searchResultLabel.getStyleClass().add(
                    "text-muted"
            );
        }

        searchExplanationLabel.setText(
                "Actual key comparisons will be compared "
                        + "with the current tree height, "
                        + "the minimum possible height and "
                        + "the worst-case height."
        );
    }

    /**
     * Calculates the minimum possible height of a BST
     * containing the specified number of keys.
     *
     * @param size the number of keys
     * @return the minimum possible height
     */
    private int minimumHeight (int size) {
        return Integer.SIZE
                - Integer.numberOfLeadingZeros(size);
    }

    /**
     * Returns the descriptive name of an index.
     *
     * @param index the index identifier
     * @return the formatted index name
     */
    private String formatIndexName (IndexName index) {
        return switch (index) {
            case RIDERS_BY_ID ->
                    "Riders by ID";

            case RIDERS_BY_NAME ->
                    "Riders by Name";

            case RIDERS_BY_HOME_CITY ->
                    "Riders by Home City";

            case DRIVERS_BY_ID ->
                    "Drivers by ID";

            case DRIVERS_BY_PLATE ->
                    "Drivers by Plate";

            case DRIVERS_BY_VEHICLE_TYPE ->
                    "Drivers by Vehicle Type";

            case RIDES_BY_ID ->
                    "Rides by ID";

            case RIDES_BY_PICKUP_LOCATION ->
                    "Rides by Pickup Location";

            case RIDES_BY_PICKUP_TIME ->
                    "Rides by Pickup Time";
        };
    }

    /**
     * Returns an abbreviated index name for chart labels.
     *
     * @param index the index identifier
     * @return the abbreviated index name
     */
    private String formatShortIndexName (IndexName index) {
        return switch (index) {
            case RIDERS_BY_ID ->
                    "R-ID";

            case RIDERS_BY_NAME ->
                    "R-Name";

            case RIDERS_BY_HOME_CITY ->
                    "R-City";

            case DRIVERS_BY_ID ->
                    "D-ID";

            case DRIVERS_BY_PLATE ->
                    "D-Plate";

            case DRIVERS_BY_VEHICLE_TYPE ->
                    "D-Type";

            case RIDES_BY_ID ->
                    "T-ID";

            case RIDES_BY_PICKUP_LOCATION ->
                    "T-Loc";

            case RIDES_BY_PICKUP_TIME ->
                    "T-Time";
        };
    }

    /**
     * Displays the rider search result message.
     *
     * @param message the result message
     * @param error whether the search failed
     */
    private void showSearchResult (
            String message,
            boolean error
    ) {
        searchResultLabel.setText(message);

        searchResultLabel.getStyleClass().removeAll(
                "text-success",
                "text-danger",
                "text-muted"
        );

        searchResultLabel.getStyleClass().add(
                error ? "text-danger" : "text-success"
        );
    }

    /**
     * Updates the analytics page status message.
     *
     * @param message the status message
     * @param error whether the message describes an error
     */
    private void showStatus (
            String message,
            boolean error
    ) {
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