package gui.navigation;

import gui.AppContext;
import gui.controllers.ControllerFactory;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.net.URL;

/**
 * Manages navigation between application pages.
 */
public final class Navigator {

    private final StackPane contentArea;
    private final ControllerFactory controllerFactory;

    private Page currentPage;

    public Navigator (AppContext context, StackPane contentArea) {
        this.contentArea = contentArea;
        this.controllerFactory = new ControllerFactory(context);
    }

    /**
     * Loads and displays the requested page.
     *
     * @param page the destination page
     */
    public void navigateTo (Page page) {

        URL resource = getClass().getResource(page.getFxmlPath());

        if (resource == null) {
            throw new IllegalStateException(
                    "FXML resource not found: " + page.getFxmlPath()
            );
        }

        FXMLLoader loader = new FXMLLoader(resource);
        loader.setControllerFactory(controllerFactory);

        try {
            Parent view = loader.load();

            contentArea.getChildren().setAll(view);
            currentPage = page;

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to load page: " + page.getTitle(),
                    e
            );
        }
    }

    /**
     * Returns the currently displayed page.
     */
    public Page getCurrentPage () {
        return currentPage;
    }
}