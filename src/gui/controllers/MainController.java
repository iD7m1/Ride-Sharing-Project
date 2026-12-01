package gui.controllers;

import gui.AppContext;
import gui.navigation.Navigator;
import gui.navigation.Page;
import gui.icons.IconFactory;
import gui.icons.IconType;
import javafx.scene.paint.Color;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

/**
 * Controls the permanent application shell and
 * manages navigation between application pages.
 */
public final class MainController {

    private final AppContext context;

    private Navigator navigator;
    private Button activeButton;

    @FXML
    private StackPane contentArea;

    @FXML
    private Label pageTitle;

    @FXML
    private Button dashboardButton;

    @FXML
    private Button ridersButton;

    @FXML
    private Button driversButton;

    @FXML
    private Button ridesButton;

    @FXML
    private Button schedulesButton;

    @FXML
    private Button availabilityButton;

    @FXML
    private Button analyticsButton;

    @FXML
    private StackPane brandIcon;

    @FXML
    private StackPane profileIcon;

    public MainController (AppContext context) {
        this.context = context;
    }

    /**
     * Initializes navigation and displays the default page.
     */
    @FXML
    private void initialize () {
        navigator = new Navigator(context, contentArea);

        initializeIcons();

        showDashboard();
        brandIcon.getChildren().setAll(
                IconFactory.create(
                        IconType.CAR,
                        26,
                        Color.WHITE
                )
        );

        profileIcon.getChildren().setAll(
                IconFactory.create(
                        IconType.USER,
                        22,
                        Color.web("#2563eb")
                )
        );
    }

    /**
     * Displays the requested page and updates the shell.
     *
     * @param page the destination page
     * @param button the associated navigation button
     */
    private void navigate (Page page, Button button) {

        if (navigator.getCurrentPage() == page)
            return;

        navigator.navigateTo(page);

        pageTitle.setText(page.getTitle());

        if (activeButton != null)
            activeButton.getStyleClass().remove("nav-button-active");

        activeButton = button;
        activeButton.getStyleClass().add("nav-button-active");
    }

    @FXML
    private void showDashboard () {
        navigate(Page.DASHBOARD, dashboardButton);
    }

    @FXML
    private void showRiders () {
        navigate(Page.RIDERS, ridersButton);
    }

    @FXML
    private void showDrivers () {
        navigate(Page.DRIVERS, driversButton);
    }

    @FXML
    private void showRides () {
        navigate(Page.RIDES, ridesButton);
    }

    @FXML
    private void showSchedules () {
        navigate(Page.SCHEDULES, schedulesButton);
    }

    @FXML
    private void showAvailability () {
        navigate(Page.AVAILABILITY, availabilityButton);
    }

    /**
     * Initializes the vector icons of the navigation buttons.
     */
    private void initializeIcons () {
        Color color = Color.web("#cbd5e1");

        dashboardButton.setGraphic(
                IconFactory.create(IconType.DASHBOARD, 20, color)
        );

        ridersButton.setGraphic(
                IconFactory.create(IconType.USERS, 20, color)
        );

        driversButton.setGraphic(
                IconFactory.create(IconType.CAR, 20, color)
        );

        ridesButton.setGraphic(
                IconFactory.create(IconType.ROUTE, 20, color)
        );

        schedulesButton.setGraphic(
                IconFactory.create(IconType.CALENDAR, 20, color)
        );

        availabilityButton.setGraphic(
                IconFactory.create(IconType.CLOCK, 20, color)
        );

        analyticsButton.setGraphic(
                IconFactory.create(IconType.ANALYTICS, 20, color)
        );
    }

    @FXML
    private void showAnalytics () {
        navigate(Page.ANALYTICS, analyticsButton);
    }
}