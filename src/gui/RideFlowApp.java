package gui;

import gui.controllers.ControllerFactory;
import gui.util.DataLoader;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Entry point of the graphical Ride-Sharing System.
 */
public class RideFlowApp extends Application {

    @Override
    public void start (Stage stage) throws IOException {

        AppContext context = new AppContext();

        DataLoader.LoadResult result =
                DataLoader.load(context.getSystem());

        if (!result.isSuccessful()) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Startup Error");
            alert.setHeaderText("Failed to load initial data");
            alert.setContentText(
                    "One or more CSV files could not be opened."
            );
            alert.showAndWait();
            return;
        }

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fxml/MainLayout.fxml")
        );

        loader.setControllerFactory(
                new ControllerFactory(context)
        );

        Parent root = loader.load();

        Scene scene = new Scene(root, 1280, 800);
        scene.getStylesheets().addAll(
                getClass().getResource("/css/theme.css").toExternalForm(),
                getClass().getResource("/css/components.css").toExternalForm()
        );

        stage.setTitle("RideFlow - Ride-Sharing Management System");
        stage.setMinWidth(1000);
        stage.setMinHeight(650);
        stage.setScene(scene);
        stage.show();
    }

}