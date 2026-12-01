package gui.icons;

import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/**
 * Creates reusable, scalable vector icons.
 */
public final class IconFactory {

    private IconFactory () {
    }

    /**
     * Creates an icon with the requested size and color.
     *
     * @param type the icon type
     * @param size the icon container size
     * @param color the stroke color
     * @return the vector icon container
     */
    public static StackPane create (
            IconType type,
            double size,
            Color color
    ) {
        SVGPath path = new SVGPath();

        path.setContent(type.getPath());
        path.getStyleClass().add("vector-icon");
        path.setFill(Color.TRANSPARENT);
        path.setStroke(color);
        path.setStrokeWidth(1.8);

        path.setStrokeLineCap(StrokeLineCap.ROUND);
        path.setStrokeLineJoin(StrokeLineJoin.ROUND);

        double scale = size / 24.0;

        path.setScaleX(scale);
        path.setScaleY(scale);

        StackPane container = new StackPane(path);

        container.setMinSize(size, size);
        container.setPrefSize(size, size);
        container.setMaxSize(size, size);

        container.setMouseTransparent(true);

        return container;
    }
}