package gui.controllers;

import gui.AppContext;
import javafx.util.Callback;

/**
 * Creates FXML controllers and injects the shared
 * application context into their constructors.
 */
public final class ControllerFactory
        implements Callback<Class<?>, Object> {

    private final AppContext context;

    public ControllerFactory (AppContext context) {
        this.context = context;
    }

    /**
     * Creates an instance of the requested controller.
     *
     * @param controllerClass the controller class
     * @return the initialized controller instance
     */
    @Override
    public Object call (Class<?> controllerClass) {
        try {
            return controllerClass
                    .getConstructor(AppContext.class)
                    .newInstance(context);

        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                    "Failed to create controller: "
                            + controllerClass.getName(),
                    e
            );
        }
    }
}