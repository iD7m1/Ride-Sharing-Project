package system;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import datastructures.BST;
import datastructures.LinkedList;
import interfaces.*;
import model.DateTime;
import model.TimeSlot;
import model.persons.Driver;
import model.persons.Rider;
import model.rides.PrivateRide;
import model.rides.SharedRide;

/**
 * The Ride-Sharing System (Phase 2).
 * <p>
 * Stores all data in the nine required BST indexes and maintains
 * person schedules and shared-ride participant BSTs.
 * RideSharingSystem must not print anything; all I/O belongs in Main.
 * </p>
 */
public class RideSharingSystem implements IRideSharingSystem {

    // Rider indexes
    private final IBST<Integer, IRider> ridersById;
    private final IBST<String, IBST<Integer, IRider>> ridersByName;
    private final IBST<String, IBST<Integer, IRider>> ridersByHomeCity;

    // Driver indexes
    private final IBST<Integer, IDriver> driversById;
    private final IBST<String, IDriver> driversByPlate;
    private final IBST<VehicleType, IBST<Integer, IDriver>> driversByVehicleType;

    // Ride indexes
    private final IBST<Integer, IRide> ridesById;
    private final IBST<String, IBST<Integer, IRide>> ridesByPickupLocation;
    private final IBST<IDateTime, IBST<Integer, IRide>> ridesByPickupTime;

    private int nextRideId;

    /**
     * Constructs an empty ride-sharing system with all nine BST indexes
     * and sets the initial ride ID to 1.
     */
    public RideSharingSystem () {
        this.ridersById = new BST<Integer, IRider>();
        this.ridersByName = new BST<String, IBST<Integer, IRider>>();
        this.ridersByHomeCity = new BST<String, IBST<Integer, IRider>>();

        this.driversById = new BST<Integer, IDriver>();
        this.driversByPlate = new BST<String, IDriver>();
        this.driversByVehicleType = new BST<VehicleType, IBST<Integer, IDriver>>();

        this.ridesById = new BST<Integer, IRide>();
        this.ridesByPickupLocation = new BST<String, IBST<Integer, IRide>>();
        this.ridesByPickupTime = new BST<IDateTime, IBST<Integer, IRide>>();

        this.nextRideId = 1;
    }

    // -------------------------------------------------------- internal helpers

    /**
     * Inserts a value into a non-unique (BST-inside-BST) index.
     * Creates a new inner BST if the outer key does not exist yet.
     *
     * @param outerIndex the outer BST mapping outerKey to an inner BST keyed by ID
     * @param outerKey   the non-unique key in the outer BST
     * @param innerKey   the unique object ID in the inner BST
     * @param value      the object to store
     */
    private <K extends Comparable<K>, V> void insertIntoNestedIndex (IBST<K, IBST<Integer, V>> outerIndex, K outerKey, int innerKey, V value) {
        if (outerIndex.findKey(outerKey)) {
            outerIndex.retrieve().insert(innerKey, value);
        } else {
            IBST<Integer, V> inner = new BST<Integer, V>();
            inner.insert(innerKey, value);
            outerIndex.insert(outerKey, inner);
        }
    }

    /**
     * Removes a value from a non-unique (BST-inside-BST) index.
     * If removing leaves the inner BST empty, its key is also removed from the outer BST.
     *
     * @param outerIndex the outer BST mapping outerKey to an inner BST keyed by ID
     * @param outerKey   the non-unique key in the outer BST
     * @param innerKey   the unique object ID in the inner BST
     */
    private <K extends Comparable<K>, V> void removeFromNestedIndex (IBST<K, IBST<Integer, V>> outerIndex, K outerKey, int innerKey) {
        if (outerIndex.findKey(outerKey)) {
            IBST<Integer, V> inner = outerIndex.retrieve();
            inner.removeKey(innerKey);
            if (inner.empty()) {
                outerIndex.removeKey(outerKey);
            }
        }
    }

    /**
     * Returns the outer BST corresponding to the given IndexName.
     *
     * @param index the index identifier
     * @return the corresponding IBST
     */
    private IBST<?, ?> getIndex (IndexName index) {
        if (index == null) {
            throw new IllegalArgumentException("Index name cannot be null.");
        }
        return switch (index) {
            case RIDERS_BY_ID -> ridersById;
            case RIDERS_BY_NAME -> ridersByName;
            case RIDERS_BY_HOME_CITY -> ridersByHomeCity;
            case DRIVERS_BY_ID -> driversById;
            case DRIVERS_BY_PLATE -> driversByPlate;
            case DRIVERS_BY_VEHICLE_TYPE -> driversByVehicleType;
            case RIDES_BY_ID -> ridesById;
            case RIDES_BY_PICKUP_LOCATION -> ridesByPickupLocation;
            case RIDES_BY_PICKUP_TIME -> ridesByPickupTime;
        };
    }

    /**
     * Converts a formatted date-time string (MM/DD/YYYY HH:MM) into an IDateTime object.
     *
     * @param dateTimeStr the date-time string to parse
     * @return an IDateTime object representing the specified date and time
     * @throws IllegalArgumentException if the date-time format or value is invalid
     */
    private IDateTime parseDateTime (String dateTimeStr) {
        if (dateTimeStr == null) {
            throw new IllegalArgumentException("Date/time string cannot be null.");
        }
        String[] parts = dateTimeStr.trim().split("\\s+");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid date/time format: " + dateTimeStr);
        }
        String[] dateParts = parts[0].split("/");
        String[] timeParts = parts[1].split(":");
        if (dateParts.length != 3 || timeParts.length != 2) {
            throw new IllegalArgumentException("Invalid date/time format: " + dateTimeStr);
        }

        int month = Integer.parseInt(dateParts[0]);
        int day = Integer.parseInt(dateParts[1]);
        int year = Integer.parseInt(dateParts[2]);
        int hour = Integer.parseInt(timeParts[0]);
        int minute = Integer.parseInt(timeParts[1]);

        return new DateTime(year, month, day, hour, minute);
    }

    // ------------------------------------------------------------- CSV loading

    /**
     * Loads riders from a CSV file and inserts valid records
     * into the rider indexes.
     *
     * Invalid records and duplicate rider IDs are skipped.
     *
     * @param ridersFilePath the path to the riders CSV file
     * @return the number of riders successfully added,
     *         or -1 if the file cannot be opened or read
     */
    @Override
    public int loadRidersFromCSV (String ridersFilePath) {
        if (ridersFilePath == null) return -1;
        int added = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(ridersFilePath))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                try {
                    String[] tokens = line.split(",", -1);
                    if (tokens.length != 5) continue;

                    int id = Integer.parseInt(tokens[0].trim());
                    String name = tokens[1].trim();
                    String email = tokens[2].trim();
                    String phone = tokens[3].trim();
                    String homeCity = tokens[4].trim();

                    IRider rider = new Rider(id, name, email, phone, homeCity);
                    if (addRider(rider)) {
                        added++;
                    }
                } catch (IllegalArgumentException e) {
                    // Skip lines that cannot be parsed or validated
                }
            }
            return added;
        } catch (IOException e) {
            return -1;
        }
    }

    /**
     * Loads drivers from a CSV file and inserts valid records
     * into the driver indexes.
     *
     * Invalid records, duplicate driver IDs, and duplicate
     * vehicle plates are skipped.
     *
     * @param driversFilePath the path to the drivers CSV file
     * @return the number of drivers successfully added,
     *         or -1 if the file cannot be opened or read
     */
    @Override
    public int loadDriversFromCSV (String driversFilePath) {
        if (driversFilePath == null) return -1;
        int added = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(driversFilePath))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                try {
                    String[] tokens = line.split(",", -1);
                    if (tokens.length != 5) continue;

                    int id = Integer.parseInt(tokens[0].trim());
                    String name = tokens[1].trim();
                    String phone = tokens[2].trim();
                    String plate = tokens[3].trim();
                    VehicleType vehicleType = VehicleType.valueOf(tokens[4].trim());

                    IDriver driver = new Driver(id, name, phone, plate, vehicleType);
                    if (addDriver(driver)) {
                        added++;
                    }
                } catch (IllegalArgumentException e) {
                    // Skip lines that cannot be parsed or validated
                }
            }
            return added;
        } catch (IOException e) {
            return -1;
        }
    }

    /**
     * Loads and schedules private and shared rides from a CSV
     * file in file order.
     *
     * Each ride is processed through the corresponding scheduling
     * method to enforce participant, driver, and schedule constraints.
     * Invalid records and unsuccessful scheduling attempts are skipped.
     *
     * @param ridesFilePath the path to the rides CSV file
     * @return the number of rides successfully scheduled,
     *         or -1 if the file cannot be opened or read
     */
    @Override
    public int loadRidesFromCSV (String ridesFilePath) {
        if (ridesFilePath == null) return -1;
        int added = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(ridesFilePath))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                try {
                    String[] tokens = line.split(",", -1);
                    if (tokens.length != 7) continue;

                    String rideType = tokens[0].trim();
                    String pickupLocation = tokens[1].trim();
                    IDateTime pickupTime = parseDateTime(tokens[2]);
                    IDateTime dropoffTime = parseDateTime(tokens[3]);
                    String dropoffLocation = tokens[4].trim();
                    int driverId = Integer.parseInt(tokens[5].trim());

                    ITimeSlot timeSlot = new TimeSlot(pickupTime, dropoffTime);

                    if (rideType.equalsIgnoreCase("PRIVATE")) {
                        int riderId = Integer.parseInt(tokens[6].trim());
                        if (schedulePrivateRide(pickupLocation, dropoffLocation, timeSlot, riderId, driverId) != -1) {
                            added++;
                        }
                    } else if (rideType.equalsIgnoreCase("SHARED")) {
                        String[] idStrs = tokens[6].trim().split(";", -1);
                        int[] riderIds = new int[idStrs.length];
                        for (int i = 0; i < idStrs.length; i++) {
                            riderIds[i] = Integer.parseInt(idStrs[i].trim());
                        }
                        if (scheduleSharedRide(pickupLocation, dropoffLocation, timeSlot, riderIds, driverId) != -1) {
                            added++;
                        }
                    }
                } catch (IllegalArgumentException e) {
                    // Skip lines that cannot be parsed or validated
                }
            }
            return added;
        } catch (IOException e) {
            return -1;
        }
    }

    // ------------------------------------------------------------------ riders

    /**
     * Adds a rider to all three rider indexes after validating
     * the rider and checking ID uniqueness.
     *
     * The same rider object is stored in each index.
     *
     * @param rider the rider to add
     * @return true if the rider was added, false if invalid
     *         or a rider with the same ID already exists
     */
    @Override
    public boolean addRider (IRider rider) {
        if (rider == null || rider.getName() == null || rider.getHomeCity() == null) {
            return false;
        }
        // Check uniqueness first so a rejected rider is never left in any index
        if (ridersById.findKey(rider.getId())) {
            return false;
        }

        ridersById.insert(rider.getId(), rider);
        insertIntoNestedIndex(ridersByName, rider.getName(), rider.getId(), rider);
        insertIntoNestedIndex(ridersByHomeCity, rider.getHomeCity(), rider.getId(), rider);
        return true;
    }

    /**
     * Searches for a rider using the unique rider ID index.
     *
     * @param riderId the ID of the rider to search for
     * @return the matching rider, or null if not found
     */
    @Override
    public IRider searchRiderById (int riderId) {
        if (ridersById.findKey(riderId)) {
            return ridersById.retrieve();
        }
        return null;
    }

    /**
     * Searches for all riders whose full name exactly matches
     * the specified name.
     *
     * @param fullName the full name to search for
     * @return a linked list of matching riders in ascending
     *         ID order, or an empty list if none are found
     */
    @Override
    public LinkedList<IRider> searchRidersByName (String fullName) {
        if (fullName == null || !ridersByName.findKey(fullName)) {
            return new LinkedList<IRider>();
        }
        return ridersByName.retrieve().inOrder();
    }

    /**
     * Searches for all riders from the specified home city.
     *
     * @param homeCity the home city to search for
     * @return a linked list of matching riders in ascending
     *         ID order, or an empty list if none are found
     */
    @Override
    public LinkedList<IRider> searchRidersByHomeCity (String homeCity) {
        if (homeCity == null || !ridersByHomeCity.findKey(homeCity)) {
            return new LinkedList<IRider>();
        }
        return ridersByHomeCity.retrieve().inOrder();
    }

    /**
     * Returns all riders using an in-order traversal
     * of the rider ID index.
     *
     * @return a linked list of all riders in ascending ID order
     */
    @Override
    public LinkedList<IRider> getAllRiders () {
        return ridersById.inOrder();
    }

    /**
     * Removes a rider from all rider indexes and performs
     * cascade deletion of associated rides.
     *
     * <p>Private rides involving the rider are cancelled.
     * For shared rides, the rider is removed from the participant
     * BST, and rides left with no participants are cancelled.</p>
     *
     * @param riderId the ID of the rider to remove
     * @return true if the rider was removed, false if not found
     */
    @Override
    public boolean removeRider (int riderId) {
        if (!ridersById.findKey(riderId)) {
            return false;
        }
        IRider rider = ridersById.retrieve();

        // Snapshot the rider's rides before mutating schedules
        LinkedList<IRide> riderRides = rider.getSchedule().inOrder();
        if (!riderRides.empty()) {
            riderRides.findFirst();
            while (true) {
                IRide ride = riderRides.retrieve();
                if (ride instanceof IPrivateRide) {
                    cancelRide(ride.getRideId());
                } else if (ride instanceof ISharedRide) {
                    ISharedRide sharedRide = (ISharedRide) ride;
                    sharedRide.removeParticipantById(riderId);
                    rider.getSchedule().removeKey(ride.getTimeSlot());
                    if (sharedRide.isEmpty()) {
                        cancelRide(ride.getRideId());
                    }
                }
                if (riderRides.last()) break;
                riderRides.findNext();
            }
        }

        // Remove the rider from all three rider indexes
        ridersById.removeKey(riderId);
        removeFromNestedIndex(ridersByName, rider.getName(), riderId);
        removeFromNestedIndex(ridersByHomeCity, rider.getHomeCity(), riderId);
        return true;
    }

    // ----------------------------------------------------------------- drivers

    /**
     * Adds a driver to the three driver indexes.
     * <p>
     * Uniqueness of the ID and of the vehicle plate is checked before
     * anything is inserted, so a rejected driver is never left behind
     * in some of the indexes.
     * </p>
     *
     * @param driver the driver to add
     * @return true if the driver was added; false if the driver is invalid,
     *         or a driver with the same ID or vehicle plate already exists
     */
    @Override
    public boolean addDriver (IDriver driver) {
        if (driver == null)
            return false;

        int id = driver.getId();
        String plate = driver.getVehiclePlate();
        VehicleType vehicleType = driver.getVehicleType();

        // The plate and the vehicle type are BST keys, so they cannot be missing
        if (plate == null || vehicleType == null)
            return false;

        // Check uniqueness first: nothing is inserted if the driver is rejected
        if (driversById.findKey(id) || driversByPlate.findKey(plate))
            return false;

        // Unique-key indexes: each key maps directly to the driver
        driversById.insert(id, driver);
        driversByPlate.insert(plate, driver);

        // Non-unique-key index: each vehicle type maps to an inner BST
        // holding all the drivers of that type, keyed by driver ID
        if (driversByVehicleType.findKey(vehicleType)) {
            driversByVehicleType.retrieve().insert(id, driver);
        } else {
            IBST<Integer, IDriver> sameTypeDrivers = new BST<Integer, IDriver>();
            sameTypeDrivers.insert(id, driver);
            driversByVehicleType.insert(vehicleType, sameTypeDrivers);
        }
        return true;
    }

    /**
     * Searches the driver-ID index for a driver.
     *
     * @param driverId the ID of the driver to search for
     * @return the driver with this ID, or null if not found
     */
    @Override
    public IDriver searchDriverById (int driverId) {
        if (driversById.findKey(driverId))
            return driversById.retrieve();
        return null;
    }

    /**
     * Returns the drivers of a vehicle type, sorted by ID.
     * <p>
     * The inner BST of the vehicle type is keyed by driver ID, so its
     * in-order traversal is already sorted and no sorting is needed.
     * </p>
     *
     * @param vehicleType the vehicle type to search for
     * @return a list of the matching drivers, or an empty list if there are none
     */
    @Override
    public LinkedList<IDriver> searchDriversByVehicleType (VehicleType vehicleType) {
        if (vehicleType != null && driversByVehicleType.findKey(vehicleType))
            return driversByVehicleType.retrieve().inOrder();
        return new LinkedList<IDriver>();
    }

    /**
     * Returns all drivers, sorted by ID, using an in-order traversal
     * of the driver-ID index.
     *
     * @return a list of all drivers, or an empty list if there are none
     */
    @Override
    public LinkedList<IDriver> getAllDrivers () {
        return driversById.inOrder();
    }

    /**
     * Removes a driver from all driver indexes and cancels
     * every ride assigned to that driver.
     *
     * All cancelled rides are removed from their indexes
     * and from the schedules of the driver and riders.
     *
     * @param driverId the ID of the driver to remove
     * @return true if the driver was removed, false if not found
     */

    @Override
    public boolean removeDriver (int driverId) {
        if (!driversById.findKey(driverId)) {
            return false;
        }
        IDriver driver = driversById.retrieve();

        // Snapshot the driver's rides before mutating schedules
        LinkedList<IRide> driverRides = driver.getSchedule().inOrder();
        if (!driverRides.empty()) {
            driverRides.findFirst();
            while (true) {
                IRide ride = driverRides.retrieve();
                cancelRide(ride.getRideId());

                if (driverRides.last()) break;
                driverRides.findNext();
            }
        }

        // Remove the driver from all three driver indexes
        driversById.removeKey(driverId);
        driversByPlate.removeKey(driver.getVehiclePlate());
        removeFromNestedIndex(driversByVehicleType, driver.getVehicleType(), driverId);
        return true;
    }

    // ------------------------------------------------------------------- rides

    /**
     * Inserts a ride into all three ride indexes.
     *
     * The same ride object is stored in each index.
     * The pickup location and pickup time indexes use nested BSTs.
     *
     * @param ride the ride to insert
     */
    private void insertRideIntoIndexes (IRide ride) {
        if (ride == null)
            return;

        int id = ride.getRideId();

        ridesById.insert(id, ride);
        insertIntoNestedIndex(ridesByPickupLocation, ride.getPickupLocation(), id, ride);
        insertIntoNestedIndex(ridesByPickupTime, ride.getTimeSlot().getStart(), id, ride);
    }

    /**
     * Removes a ride from all three ride indexes.
     *
     * Outer keys of nested indexes are removed when their
     * corresponding inner BSTs become empty.
     *
     * @param ride the ride to remove
     */
    private void removeRideFromIndexes (IRide ride) {
        if (ride == null)
            return;

        int id = ride.getRideId();

        ridesById.removeKey(id);
        removeFromNestedIndex(ridesByPickupLocation, ride.getPickupLocation(), id);
        removeFromNestedIndex(ridesByPickupTime, ride.getTimeSlot().getStart(), id);
    }

    /**
     * Schedules a private ride for the specified rider and driver.
     *
     * Both must exist and have no overlapping rides in their schedules.
     * A successful ride is inserted into all ride indexes and both
     * schedules, and is assigned a new unique ride ID.
     *
     * @param pickupLocation  the pickup location
     * @param dropoffLocation the drop-off location
     * @param timeSlot        the requested time slot
     * @param riderId         the ID of the rider
     * @param driverId        the ID of the driver
     * @return the new ride ID, or -1 if scheduling fails
     */
    @Override
    public int schedulePrivateRide (String pickupLocation, String dropoffLocation, ITimeSlot timeSlot, int riderId, int driverId) {
        if (pickupLocation == null || dropoffLocation == null || timeSlot == null)
            return -1;

        IDriver driver = searchDriverById(driverId);
        IRider rider = searchRiderById(riderId);

        if (driver == null || rider == null)
            return -1;

        // Check both schedules for overlapping time slots
        if (driver.getSchedule().findKey(timeSlot) || rider.getSchedule().findKey(timeSlot))
            return -1;

        IPrivateRide ride = new PrivateRide(nextRideId, pickupLocation, dropoffLocation, timeSlot, rider, driver);

        insertRideIntoIndexes(ride);

        driver.getSchedule().insert(timeSlot, ride);
        rider.getSchedule().insert(timeSlot, ride);

        return nextRideId++;
    }

    /**
     * Schedules a shared ride involving at least two distinct riders
     * and one driver.
     *
     * <p>All participants and the driver must exist and have no
     * overlapping rides in their schedules. All validation is
     * completed before modifying the system's indexes or schedules.</p>
     *
     * @param pickupLocation  the pickup location
     * @param dropoffLocation the drop-off location
     * @param timeSlot        the requested time slot
     * @param riderIds        the IDs of the participating riders
     * @param driverId        the ID of the driver
     * @return the new ride ID, or -1 if scheduling fails
     */
    @Override
    public int scheduleSharedRide (String pickupLocation, String dropoffLocation, ITimeSlot timeSlot, int[] riderIds, int driverId) {
        if (pickupLocation == null || dropoffLocation == null || timeSlot == null || riderIds == null || riderIds.length < 2)
            return -1;

        IDriver driver = searchDriverById(driverId);

        if (driver == null || driver.getSchedule().findKey(timeSlot))
            return -1;

        ISharedRide ride = new SharedRide(nextRideId,pickupLocation,dropoffLocation,timeSlot,driver);

        // Validate all participants before registering the ride
        for (int id: riderIds) {
            IRider rider = searchRiderById(id);

            if (rider == null || rider.getSchedule().findKey(timeSlot))
                return -1;

            // Reject duplicate participant IDs
            if (!ride.addParticipant(rider))
                return -1;
        }

        // Register the ride only after all validation succeeds
        insertRideIntoIndexes(ride);
        driver.getSchedule().insert(timeSlot,ride);

        LinkedList<IRider> riders = ride.getParticipants();

        riders.findFirst();

        // Insert the ride into every participant's schedule
        while (true) {
            IRider rider = riders.retrieve();

            rider.getSchedule().insert(timeSlot,ride);

            if (riders.last()) break;

            riders.findNext();
        }

        return nextRideId++;
    }

    /**
     * Cancels a ride and removes it from all ride indexes
     * and associated schedules.
     *
     * Supports both private and shared rides, including shared
     * rides left with no participants during rider removal.
     *
     * @param rideId the ID of the ride to cancel
     * @return true if the ride was cancelled, false if not found
     */
    @Override
    public boolean cancelRide (int rideId) {
        if (!ridesById.findKey(rideId))
            return false;

        IRide ride = ridesById.retrieve();
        ITimeSlot timeSlot = ride.getTimeSlot();

        // Remove the ride from the driver's schedule
        ride.getDriver().getSchedule().removeKey(timeSlot);

        // Remove the ride from the associated rider schedules
        if (ride instanceof IPrivateRide) {
            ((IPrivateRide) ride).getRider().getSchedule().removeKey(timeSlot);

        } else if (ride instanceof ISharedRide) {
            LinkedList<IRider> riders = ((ISharedRide) ride).getParticipants();

            if (!riders.empty()) {
                riders.findFirst();

                while (true) {
                    riders.retrieve().getSchedule().removeKey(timeSlot);

                    if (riders.last()) break;

                    riders.findNext();
                }
            }
        }

        removeRideFromIndexes(ride);

        return true;
    }

    /**
     * Searches for all rides whose pickup location exactly
     * matches the specified location.
     *
     * @param pickupLocation the pickup location to search for
     * @return a list of matching rides in ascending ride ID order,
     *         or an empty list if none are found
     */
    @Override
    public LinkedList<IRide> searchRidesByPickupLocation (String pickupLocation) {
        if (pickupLocation == null || !ridesByPickupLocation.findKey(pickupLocation))
            return new LinkedList<IRide>();

        return ridesByPickupLocation.retrieve().inOrder();
    }

    /**
     * Searches for all rides involving riders whose full name
     * exactly matches the specified name.
     *
     * <p>Matching rides are obtained through the riders' schedules.
     * A temporary BST keyed by ride ID eliminates duplicate rides
     * and produces the results in ascending ride ID order.</p>
     *
     * @param riderName the full name of the riders to search for
     * @return a list of distinct matching rides sorted by ride ID,
     *         or an empty list if none are found
     */
    @Override
    public LinkedList<IRide> searchRidesByRiderName (String riderName) {
        LinkedList<IRider> riders = searchRidersByName(riderName);

        if (riders.empty())
            return new LinkedList<IRide>();

        BST<Integer, IRide> result = new BST<>();

        riders.findFirst();

        while (true) {
            LinkedList<IRide> rides = riders.retrieve().getSchedule().inOrder();

            if (!rides.empty()) {
                rides.findFirst();

                while (true) {
                    IRide ride = rides.retrieve();

                    // Duplicate ride IDs are automatically rejected
                    result.insert(ride.getRideId(), ride);

                    if (rides.last()) break;

                    rides.findNext();
                }
            }

            if (riders.last()) break;

            riders.findNext();
        }

        return result.inOrder();
    }

    /**
     * Returns the participants of the shared ride identified
     * by the specified ride ID.
     *
     * @param rideId the ID of the shared ride
     * @return a list of participants sorted by rider ID,
     *         or an empty list if the ride does not exist
     *         or is not a shared ride
     */
    @Override
    public LinkedList<IRider> getSharedRideParticipants (int rideId) {
        if (ridesById.findKey(rideId)) {
            IRide ride = ridesById.retrieve();

            if (ride instanceof ISharedRide)
                return ((ISharedRide) ride).getParticipants();
        }

        return new LinkedList<>();
    }

    /**
     * Returns all rides alphabetically by pickup location,
     * with rides sharing the same location ordered by ride ID.
     *
     * Uses nested in-order traversals of the pickup location
     * index without performing any additional sorting.
     *
     * @return a list of all rides in the required order,
     *         or an empty list if there are none
     */
    @Override
    public LinkedList<IRide> getAllRidesAlphabetically () {
        LinkedList<IRide> result = new LinkedList<>();
        LinkedList<IBST<Integer, IRide>> ridesTree = ridesByPickupLocation.inOrder();

        if (ridesTree.empty())
            return result;

        ridesTree.findFirst();

        // Traverse pickup locations in alphabetical order
        while (true) {
            LinkedList<IRide> rides = ridesTree.retrieve().inOrder();

            rides.findFirst();

            // Append rides of the current location in ride ID order
            while (true) {
                result.insert(rides.retrieve());

                if (rides.last()) break;

                rides.findNext();
            }

            if (ridesTree.last()) break;

            ridesTree.findNext();
        }

        return result;
    }

    /**
     * Searches for rides whose pickup date/time falls within
     * the specified inclusive range.
     *
     * Uses a range search on the outer pickup time BST,
     * followed by in-order traversals of the matching inner BSTs.
     *
     * @param from the inclusive lower date/time bound
     * @param to   the inclusive upper date/time bound
     * @return a list of matching rides sorted by pickup date/time
     *         and then by ride ID, or an empty list if the range
     *         is invalid or no rides match
     */
    @Override
    public LinkedList<IRide> searchRidesByPickupTimeRange (IDateTime from, IDateTime to) {
        LinkedList<IRide> result = new LinkedList<>();

        if (from == null || to == null || from.compareTo(to) > 0)
            return result;

        LinkedList<IBST<Integer, IRide>> ridesTree =
                ridesByPickupTime.rangeSearch(from, to);

        if (ridesTree.empty())
            return result;

        ridesTree.findFirst();

        // Traverse matching pickup times in chronological order
        while (true) {
            LinkedList<IRide> rides = ridesTree.retrieve().inOrder();

            rides.findFirst();

            // Append rides sharing the current pickup time in ID order
            while (true) {
                result.insert(rides.retrieve());

                if (rides.last()) break;

                rides.findNext();
            }

            if (ridesTree.last()) break;

            ridesTree.findNext();
        }

        return result;
    }

    /**
     * Returns the drivers of a vehicle type that have no ride overlapping
     * the time slot, sorted by ID.
     * <p>
     * Two time slots compare as equal when they overlap, so a single
     * search of a driver's schedule tells whether the driver is busy.
     * </p>
     *
     * @param timeSlot    the time slot the drivers must be free in
     * @param vehicleType the vehicle type of the drivers
     * @return a list of the available drivers, or an empty list if there are none
     */
    @Override
    public LinkedList<IDriver> findAvailableDrivers (ITimeSlot timeSlot, VehicleType vehicleType) {
        LinkedList<IDriver> available = new LinkedList<IDriver>();
        if (timeSlot == null)
            return available;

        // Drivers of the requested type, already sorted by ID
        LinkedList<IDriver> candidates = searchDriversByVehicleType(vehicleType);
        if (candidates.empty())
            return available;

        candidates.findFirst();
        while (true) {
            IDriver driver = candidates.retrieve();
            // findKey returns true only if a ride of the schedule overlaps the slot
            if (!driver.getSchedule().findKey(timeSlot))
                available.insert(driver);
            if (candidates.last())
                break;
            candidates.findNext();
        }
        return available;
    }

    // --------------------------------------------------------- tree statistics

    /**
     * Returns the number of key comparisons required to search
     * for the specified rider ID in the rider-ID index.
     *
     * Does not modify the tree or its current node.
     *
     * @param riderId the rider ID to search for
     * @return the number of BST nodes visited during the search
     */
    @Override
    public int nbKeyCompRiderById (int riderId) {
        return ridersById.nbKeyComp(riderId);
    }

    /**
     * Returns the number of keys in the specified index.
     *
     * For nested BST indexes, only the outer BST keys are counted.
     *
     * @param index the index identifier
     * @return the number of keys in the outer BST
     * @throws IllegalArgumentException if index is null
     */
    @Override
    public int indexSize (IndexName index) {
        return getIndex(index).size();
    }

    /**
     * Returns the height of the specified index, measured as
     * the number of nodes on its longest root-to-leaf path.
     *
     * For nested BST indexes, only the outer BST height is returned.
     *
     * @param index the index identifier
     * @return the height of the outer BST, or 0 if empty
     * @throws IllegalArgumentException if index is null
     */
    @Override
    public int indexHeight (IndexName index) {
        return getIndex(index).height();
    }
}
