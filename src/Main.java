import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

import datastructures.LinkedList;
import interfaces.*;
import model.DateTime;
import model.TimeSlot;
import model.persons.Rider;
import system.RideSharingSystem;

/**
 * Command-line menu of the ride-sharing system (Phase 2).
 * <p>
 * Loads riders_100.csv, drivers_30.csv, and rides_40.csv in order,
 * then shows the menu (options 1-12 and 0 to exit).
 * This is the only class that reads input or prints output.
 * </p>
 */
public class Main {

    private static final BufferedReader input = new BufferedReader(new InputStreamReader(System.in));
    private static final IRideSharingSystem system = new RideSharingSystem();

    /**
     * Entry point of the Ride-Sharing System application.
     *
     * Loads the initial CSV data and repeatedly displays the main
     * menu, processes user selections, and executes the corresponding
     * system operations until the user chooses to exit.
     *
     * @param args command-line arguments
     */
    public static void main (String[] args) {
        loadInitialData();

        while (true) {
            printMenu();
            try {
                int choose = readInt("-> Enter your choice (0-12): ", "[!] Invalid input: Please enter a valid integer (0-12).");

                switch (choose) {
                    case 0 -> {
                        System.out.println("Thank you for using the Ride-Sharing System. Goodbye!");
                        return;
                    }

                    case 1 -> {
                        System.out.println("\n[1] ALL REGISTERED RIDERS");

                        printList(system.getAllRiders(), "No results.");
                    }

                    case 2 -> {
                        System.out.println("\n[2] SEARCH RIDER BY ID");

                        int id = readInt("Enter rider ID: ", "[!] Invalid integer.");

                        IRider rider = system.searchRiderById(id);
                        int comparisons = system.nbKeyCompRiderById(id);

                        if (rider != null)
                            System.out.println(rider);
                        else
                            System.out.println("[!] Rider not found.");

                        System.out.println("Number of key comparisons: " + comparisons);
                    }

                    case 3 -> {
                        System.out.println("\n[3] SEARCH RIDERS BY HOME CITY");

                        String city = readLine("Enter home city to search: ");

                        printList(system.searchRidersByHomeCity(city), "No results.");
                    }

                    case 4 -> {
                        System.out.println("\n[4] ALL RIDES ALPHABETICALLY BY PICKUP LOCATION");

                        printList(system.getAllRidesAlphabetically(), "No results.");
                    }

                    case 5 -> {
                        System.out.println("\n[5] SHOW PERSON SCHEDULE");

                        showSchedule();
                    }

                    case 6 -> {
                        showIndexStatistics();
                    }

                    case 7 -> {
                        System.out.println("\n[7] ADD A RIDER");

                        addRider();
                    }

                    case 8 -> {
                        System.out.println("\n[8] SEARCH RIDES BY PICKUP TIME RANGE");

                        IDateTime from = readDateTime("Enter start date and time (MM/DD/YYYY HH:MM): ");
                        IDateTime to = readDateTime("Enter end date and time (MM/DD/YYYY HH:MM): ");

                        if (from.compareTo(to) > 0) {
                            System.out.println("[!] Invalid range: Start date/time must not be after end date/time.");
                        } else {
                            printList(system.searchRidesByPickupTimeRange(from, to), "No results.");
                        }
                    }

                    case 9 -> {
                        System.out.println("\n[9] FIND AVAILABLE DRIVERS");

                        VehicleType vehicleType = readVehicleType();
                        ITimeSlot timeSlot = readTimeSlot();

                        printList(system.findAvailableDrivers(timeSlot, vehicleType),
                                "No available drivers found.");
                    }

                    case 10 -> {
                        System.out.println("\n[10] ADD A RIDE");

                        addRide();
                    }

                    case 11 -> {
                        System.out.println("\n[11] CANCEL A RIDE");

                        int rideId = readInt("Enter ride ID: ", "[!] Invalid integer.");

                        if (system.cancelRide(rideId))
                            System.out.println("[+] Ride cancelled successfully.");
                        else
                            System.out.println("[!] Failed to cancel ride: Ride not found.");
                    }

                    case 12 -> {
                        System.out.println("\n[12] REMOVE A RIDER");

                        int riderId = readInt("Enter rider ID: ", "[!] Invalid integer.");

                        if (system.removeRider(riderId))
                            System.out.println("[+] Rider removed successfully.");
                        else
                            System.out.println("[!] Failed to remove rider: Rider not found.");
                    }

                    default -> System.out.println("[!] Invalid choice: Please enter a number between 0 and 12.");
                }

            } catch (Exception e) {
                System.out.println("[!] Error: " + e.getMessage());
            }
        }
    }

    // -------------------------------------------------------- CSV Loading
    /**
     * Loads a CSV file by attempting multiple possible file paths.
     *
     * <p>Paths are checked in order: the local CSV directory,
     * the parent CSV directory, and the current working directory.
     * The first successful load determines the result.</p>
     *
     * @param fileName the name of the CSV file
     * @param type     the record type: "riders", "drivers", or "rides"
     * @return the number of successfully loaded records,
     *         or -1 if all loading attempts fail
     */
    private static int loadWithFallback (String fileName, String type) {
        String[] paths = { "csv/" + fileName, "../csv/" + fileName, fileName };

        for (String path : paths) {
            int count = switch (type) {
                case "riders" -> system.loadRidersFromCSV(path);
                case "drivers" -> system.loadDriversFromCSV(path);
                default -> system.loadRidesFromCSV(path);
            };

            // Stop at the first successful loading attempt
            if (count != -1) return count;
        }
        return -1;
    }

    /**
     * Loads the initial CSV data in the required order:
     * riders, drivers, and then rides.
     *
     * Displays the number of successfully loaded records
     * or an error message if a file cannot be loaded.
     */
    private static void loadInitialData () {
        System.out.println("\n========== LOADING INITIAL DATA ==========");

        int riders = loadWithFallback("riders_100.csv", "riders");
        int drivers = loadWithFallback("drivers_30.csv", "drivers");
        int rides = loadWithFallback("rides_40.csv", "rides");

        if (riders != -1)
            System.out.printf("[+] Riders loaded:  %d%n", riders);
        else
            System.out.println("[!] Failed to load riders.");

        if (drivers != -1)
            System.out.printf("[+] Drivers loaded: %d%n", drivers);
        else
            System.out.println("[!] Failed to load drivers.");

        if (rides != -1)
            System.out.printf("[+] Rides loaded:   %d%n", rides);
        else
            System.out.println("[!] Failed to load rides.");

        System.out.println("==========================================");
    }

    // -------------------------------------------------------- Print
    /**
     * Displays the Phase 2 main menu.
     */
    private static void printMenu () {
        System.out.println();
        System.out.println("╔══════════════════════════════════════════════════════════════════════╗");
        System.out.println("║                   RIDE-SHARING MANAGEMENT SYSTEM                     ║");
        System.out.println("║                         Main Control Panel                           ║");
        System.out.println("╠══════════════════════════════════════════════════════════════════════╣");
        System.out.println("║ SEARCH & LISTING                                                     ║");
        System.out.println("║──────────────────────────────────────────────────────────────────────║");
        System.out.println("║  [1]  List all riders                                                ║");
        System.out.println("║  [2]  Search for a rider by ID (with key comparisons)                ║");
        System.out.println("║  [3]  Search for riders by home city                                 ║");
        System.out.println("║  [4]  List all rides alphabetically by pickup location               ║");
        System.out.println("║──────────────────────────────────────────────────────────────────────║");
        System.out.println("║ SCHEDULE & INDEX STATISTICS                                          ║");
        System.out.println("║──────────────────────────────────────────────────────────────────────║");
        System.out.println("║  [5]  Show the schedule of a rider or a driver                       ║");
        System.out.println("║  [6]  Show size, height, and minimum height of each index            ║");
        System.out.println("║──────────────────────────────────────────────────────────────────────║");
        System.out.println("║ RIDER & RIDE MANAGEMENT                                              ║");
        System.out.println("║──────────────────────────────────────────────────────────────────────║");
        System.out.println("║  [7]  Add a rider                                                    ║");
        System.out.println("║  [8]  List rides within a pickup time range                          ║");
        System.out.println("║  [9]  Find available drivers by vehicle type and time slot           ║");
        System.out.println("║ [10]  Add a ride                                                     ║");
        System.out.println("║ [11]  Cancel a ride                                                  ║");
        System.out.println("║ [12]  Remove a rider (with cascade deletion)                         ║");
        System.out.println("╠══════════════════════════════════════════════════════════════════════╣");
        System.out.println("║  [0]  Exit Application                                               ║");
        System.out.println("╚══════════════════════════════════════════════════════════════════════╝");
    }

    /**
     * Prints the elements of a list in their existing order,
     * followed by the total number of results.
     *
     * Each element is numbered and displayed using its string
     * representation. If the list is null or empty, the specified
     * empty message is displayed instead.
     *
     * @param <T>          the type of elements in the list
     * @param list         the list to print
     * @param emptyMessage the message displayed when no results exist
     */
    private static <T> void printList (LinkedList<T> list, String emptyMessage) {
        if (list == null || list.empty()) {
            System.out.println(emptyMessage);
            return;
        }

        int i = 1;
        list.findFirst();
        while (true) {
            System.out.printf("[%02d] - %s%n", i++, list.retrieve());
            if (list.last()) break;
            list.findNext();
        }
        System.out.printf("%d %s found%n", list.size(), list.size() == 1 ? "result" : "results");
    }

    /**
     * Displays the size, actual height, and minimum possible
     * height of all nine system indexes.
     *
     * For nested BST indexes, the statistics describe
     * only the outer BST.
     */
    private static void showIndexStatistics () {
        System.out.println();
        System.out.println("╔══════════════════════════════════════════════════════════════╗");
        System.out.println("║                     BST INDEX STATISTICS                     ║");
        System.out.println("╠══════════════════════════════╦════════╦════════╦═════════════╣");
        System.out.printf(" ║ %-28s ║ %6s ║ %6s ║ %11s ║%n", "Index", "Size", "Height", "Min. Height");
        System.out.println("╠══════════════════════════════╬════════╬════════╬═════════════╣");

        for (IndexName index : IndexName.values()) {
            int size = system.indexSize(index);
            int height = system.indexHeight(index);
            int minHeight = minimumHeight(size);

            System.out.printf("║ %-28s ║ %6d ║ %6d ║ %11d ║%n", index.name(), size, height, minHeight);
        }

        System.out.println("╚══════════════════════════════╩════════╩════════╩═════════════╝");
    }

    /**
     * Displays the schedule of a specified rider or driver
     * in chronological order.
     *
     * Prompts the user to select the person type and enter
     * their ID. Displays an appropriate message if the person
     * does not exist or has no scheduled rides.
     */
    private static void showSchedule () {
        System.out.println("Select the person type:");
        System.out.println("[1] Rider");
        System.out.println("[2] Driver");

        int personType;
        while (true) {
            personType = readInt("Enter person type (1-2): ", "[!] Invalid integer.");
            if (personType == 1 || personType == 2) break;
            System.out.println("[!] Please enter 1 for Rider or 2 for Driver.");
        }

        int id = readInt("Enter " + (personType == 1 ? "rider" : "driver") + " ID: ", "[!] Invalid integer.");

        IPerson person = personType == 1 ? system.searchRiderById(id) : system.searchDriverById(id);

        if (person == null) {
            System.out.println("[!] Person not found.");
            return;
        }

        System.out.println("\nSchedule of " + person.getName() + ":");
        printList(person.getSchedule().inOrder(), "[!] No scheduled rides.");
    }

    // -------------------------------------------------------- Add records
    /**
     * Prompts the user for rider information and attempts to
     * register a new rider in the system.
     *
     * Displays a success message if the rider is added,
     * or an error message if the ID already exists or
     * the supplied information is invalid.
     */
    private static void addRider () {
        int id = readInt("Enter rider ID: ", "Please enter a valid whole number.");
        String name = readLine("Enter full name: ");
        String email = readLine("Enter email: ");
        String phone = readLine("Enter phone number (10 digits): ");
        String city = readLine("Enter home city: ");

        try {
            if (system.addRider(new Rider(id, name, email, phone, city)))
                System.out.println("[+] Rider added successfully.");
            else
                System.out.println("[!] Failed to add rider: A rider with this ID already exists.");
        } catch (IllegalArgumentException e) {
            System.out.println("[!] Failed to add rider: " + e.getMessage());
        }
    }

    /**
     * Prompts the user to schedule either a private or shared ride.
     *
     * Collects the pickup and drop-off locations, date-times,
     * driver ID, and the required rider IDs. Shared rides require
     * at least two participants.
     *
     * Displays the assigned ride ID upon successful scheduling,
     * or an error message if validation or scheduling fails.
     */
    private static void addRide () {
        System.out.println("Select the ride type:");
        System.out.println("[1] Private Ride");
        System.out.println("[2] Shared Ride");

        int rideType;
        while (true) {
            rideType = readInt("Enter ride type (1-2): ", "[!] Invalid input. Please enter a valid integer.");
            if (rideType == 1 || rideType == 2) break;
            System.out.println("[!] Invalid ride type. Please enter 1 for Private or 2 for Shared.");
        }

        String pickupLocation = readLine("Enter pickup location: ");
        IDateTime pickupTime = readDateTime("Enter pickup date and time (MM/DD/YYYY HH:MM): ");
        String dropOffLocation = readLine("Enter drop-off location: ");
        IDateTime dropOffTime = readDateTime("Enter drop-off date and time (MM/DD/YYYY HH:MM): ");
        int driverId = readInt("Enter driver ID: ", "Please enter a valid whole number.");

        try {
            ITimeSlot timeSlot = new TimeSlot(pickupTime, dropOffTime);

            if (rideType == 1) {
                int riderId = readInt("Enter rider ID: ", "Please enter a valid whole number.");
                int rideId = system.schedulePrivateRide(pickupLocation, dropOffLocation, timeSlot, riderId, driverId);
                if (rideId != -1)
                    System.out.println("[+] Private ride scheduled successfully. Ride ID: " + rideId);
                else
                    System.out.println("[!] Failed to schedule private ride.");
            } else {
                int numberOfParticipants;
                while (true) {
                    numberOfParticipants = readInt("Enter the number of participants: ", "Please enter a valid whole number.");
                    if (numberOfParticipants >= 2) break;
                    System.out.println("[!] Please enter at least 2 participants.");
                }

                int[] riderIds = new int[numberOfParticipants];
                for (int i = 0; i < numberOfParticipants; i++) {
                    riderIds[i] = readInt(String.format("Enter rider ID for participant (%d): ", i + 1), "Please enter a valid whole number.");
                }

                int rideId = system.scheduleSharedRide(pickupLocation, dropOffLocation, timeSlot, riderIds, driverId);
                if (rideId != -1)
                    System.out.println("[+] Shared ride scheduled successfully. Ride ID: " + rideId);
                else
                    System.out.println("[!] Failed to schedule shared ride.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("[!] Failed to schedule ride: " + e.getMessage());
        }
    }

    // -------------------------------------------------------- Read inputs
    /**
     * Displays a prompt and reads a trimmed line from the console.
     *
     * Terminates the program if the input stream ends
     * or an I/O error occurs.
     *
     * @param prompt the message displayed before reading input
     * @return the trimmed input string
     */
    private static String readLine (String prompt) {
        System.out.print(prompt);
        try {
            String line = input.readLine();
            if (line == null) {
                System.out.println("\nInput ended. Goodbye!");
                System.exit(0);
            }
            return line.trim();
        } catch (IOException e) {
            System.out.println("Could not read input. Goodbye!");
            System.exit(1);
            return "";
        }
    }

    /**
     * Prompts the user repeatedly until a valid integer is entered.
     *
     * @param prompt         the message displayed before reading input
     * @param invalidMessage the message displayed for invalid input
     * @return the validated integer
     */
    private static int readInt (String prompt, String invalidMessage) {
        while (true) {
            String text = readLine(prompt);
            try {
                return Integer.parseInt(text);
            } catch (NumberFormatException e) {
                System.out.println(invalidMessage);
            }
        }
    }

    /**
     * Prompts the user repeatedly until a valid vehicle type is entered.
     *
     * Accepts case-insensitive input and converts whitespace
     * into underscores before matching the enumeration values.
     *
     * @return the selected vehicle type
     */
    private static VehicleType readVehicleType () {
        while (true) {
            String text = readLine("Enter vehicle type (SEDAN, LUXURY_SEDAN, SUV, VAN): ");
            try {
                return VehicleType.valueOf(text.toUpperCase().replaceAll("\\s+", "_"));
            } catch (IllegalArgumentException e) {
                System.out.println("[!] Invalid vehicle type. Please choose from the listed options.");
            }
        }
    }

    /**
     * Prompts the user repeatedly until a valid date and time
     * are entered in MM/DD/YYYY HH:MM format.
     *
     * Calendar and time validation is performed by the DateTime
     * constructor.
     *
     * @param prompt the message displayed before reading input
     * @return the validated date-time object
     */
    private static IDateTime readDateTime (String prompt) {
        while (true) {
            String text = readLine(prompt);
            try {
                String[] parts = text.split("\\s+");
                if (parts.length != 2) throw new IllegalArgumentException();

                String[] date = parts[0].split("/", -1);
                String[] time = parts[1].split(":", -1);
                if (date.length != 3 || time.length != 2) throw new IllegalArgumentException();

                int month = Integer.parseInt(date[0]);
                int day = Integer.parseInt(date[1]);
                int year = Integer.parseInt(date[2]);
                int hour = Integer.parseInt(time[0]);
                int minute = Integer.parseInt(time[1]);

                return new DateTime(year, month, day, hour, minute);
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid date/time. Use the format MM/DD/YYYY HH:MM (e.g., 03/15/2026 14:30).");
            }
        }
    }

    /**
     * Prompts the user to enter the start and end date-times
     * of a time slot.
     *
     * Repeats the input process if the start date-time is
     * not strictly before the end date-time.
     *
     * @return a valid time slot
     */
    private static ITimeSlot readTimeSlot () {
        while (true) {
            IDateTime start = readDateTime("Enter start date and time (MM/DD/YYYY HH:MM): ");
            IDateTime end = readDateTime("Enter end date and time (MM/DD/YYYY HH:MM): ");

            try {
                return new TimeSlot(start, end);
            } catch (IllegalArgumentException e) {
                System.out.println("[!] Invalid time slot: " + e.getMessage());
            }
        }
    }

    // -------------------------------------------------------- Other
    /**
     * Calculates the minimum possible height of a BST
     * containing the specified number of nodes.
     *
     * @param size the number of nodes in the BST
     * @return the minimum possible height, or 0 if empty
     */
    private static int minimumHeight (int size) {
        return (int) Math.ceil(Math.log(size + 1.0) / Math.log(2));
    }
}
