package gui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/**
 * Entry point of the graphical Ride-Sharing System application.
 */
public class GuiMain extends Application {

    @Override
    public void start (Stage stage) {
        Label label = new Label("Welcome to RideFlow");

        StackPane root = new StackPane(label);

        Scene scene = new Scene(root, 1000, 650);

        stage.setTitle("RideFlow - Ride-Sharing Management System");
        stage.setScene(scene);
        stage.show();
    }

    public static void main (String[] args) {
        launch(args);
    }
}