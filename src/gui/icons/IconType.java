package gui.icons;

/**
 * Defines the vector paths used by application icons.
 */
public enum IconType {

    DASHBOARD(
            "M3 3 H10 V10 H3 Z " +
                    "M14 3 H21 V10 H14 Z " +
                    "M3 14 H10 V21 H3 Z " +
                    "M14 14 H21 V21 H14 Z"
    ),

    USERS(
            "M16 21 V19 A4 4 0 0 0 12 15 H6 " +
                    "A4 4 0 0 0 2 19 V21 " +
                    "M13 7 A4 4 0 1 1 5 7 A4 4 0 1 1 13 7 " +
                    "M22 21 V19 A4 4 0 0 0 19 15.13 " +
                    "M16 3.13 A4 4 0 0 1 16 10.87"
    ),

    CAR(
            "M5 17 H19 " +
                    "M5 17 V21 H3 V13 L6 5 H18 L21 13 V21 H19 V17 " +
                    "M3 13 H21 " +
                    "M6 15 H8 M16 15 H18"
    ),

    ROUTE(
            "M8 18 A3 3 0 1 1 2 18 A3 3 0 1 1 8 18 " +
                    "M22 6 A3 3 0 1 1 16 6 A3 3 0 1 1 22 6 " +
                    "M8 18 H16 A4 4 0 0 0 16 10 H8 " +
                    "A4 4 0 0 1 8 2 H12"
    ),

    CALENDAR(
            "M3 5 H21 V21 H3 Z " +
                    "M7 3 V7 M17 3 V7 M3 10 H21 " +
                    "M7 14 H9 M12 14 H14 M17 14 H19 " +
                    "M7 17 H9 M12 17 H14"
    ),

    CLOCK(
            "M22 12 A10 10 0 1 1 2 12 " +
                    "A10 10 0 1 1 22 12 " +
                    "M12 6 V12 L16 14"
    ),

    ANALYTICS(
            "M3 3 V21 H21 " +
                    "M7 17 V12 H10 V17 Z " +
                    "M12 17 V8 H15 V17 Z " +
                    "M17 17 V4 H20 V17 Z"
    ),

    PLUS(
            "M12 5 V19 M5 12 H19"
    ),

    SEARCH(
            "M17 10 A7 7 0 1 1 3 10 " +
                    "A7 7 0 1 1 17 10 " +
                    "M15 15 L21 21"
    ),

    TRASH(
            "M3 6 H21 M9 6 V3 H15 V6 " +
                    "M5 6 L6 21 H18 L19 6 " +
                    "M10 10 V17 M14 10 V17"
    ),

    REFRESH(
            "M20 7 A9 9 0 1 0 21 15 " +
                    "M20 2 V7 H15"
    ),

    CHECK(
            "M5 12 L10 17 L19 7"
    ),

    CLOSE(
            "M6 6 L18 18 M18 6 L6 18"
    ),

    INFO(
            "M22 12 A10 10 0 1 1 2 12 " +
                    "A10 10 0 1 1 22 12 " +
                    "M12 11 V17 M12 7 V8"
    ),

    USER(
            "M16 7 A4 4 0 1 1 8 7 " +
                    "A4 4 0 1 1 16 7 " +
                    "M4 21 V19 A5 5 0 0 1 9 14 H15 " +
                    "A5 5 0 0 1 20 19 V21"
    );

    private final String path;

    IconType (String path) {
        this.path = path;
    }

    public String getPath () {
        return path;
    }
}