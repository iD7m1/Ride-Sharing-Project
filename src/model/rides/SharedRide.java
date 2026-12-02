package model.rides;

import datastructures.BST;
import datastructures.LinkedList;
import interfaces.IBST;
import interfaces.IDriver;
import interfaces.IRider;
import interfaces.ISharedRide;
import interfaces.ITimeSlot;

/**
 * Represents a shared ride in the ride-sharing system.
 *
 * <p>Participants are stored in a BST keyed by rider ID,
 * ensuring unique participant IDs and efficient search,
 * insertion, and removal operations.</p>
 *
 * <p>A shared ride must initially be scheduled with at least
 * two distinct riders, but may retain a single participant
 * after rider removal. These rules are enforced by the system.</p>
 */
public class SharedRide extends Ride implements ISharedRide {
    private final IBST<Integer, IRider> participants;

    /**
     * Constructs a shared ride with an initially empty
     * participant BST.
     *
     * @param rideId          the ride's unique identifier
     * @param pickupLocation  the pickup location
     * @param dropoffLocation the drop-off location
     * @param timeSlot        the scheduled time slot
     * @param driver          the assigned driver
     * @throws IllegalArgumentException if the inherited ride information is invalid
     */
    public SharedRide (int rideId, String pickupLocation, String dropoffLocation, ITimeSlot timeSlot, IDriver driver) {
        super(rideId, pickupLocation, dropoffLocation, timeSlot, driver);
        this.participants = new BST<Integer, IRider>();
    }

    /**
     * Checks whether a rider participates in this shared ride.
     * Time complexity: O(h).
     *
     * @param riderId the ID of the rider to search for
     * @return true if the rider is a participant, false otherwise
     */
    @Override
    public boolean hasRider (int riderId) {
        return participants.findKey(riderId);
    }

    /**
     * Returns the participants in ascending order of rider ID
     * using an in-order traversal of the participant BST.
     * Time complexity: O(p), where p is the number of participants.
     *
     * @return a new linked list containing the participants,
     *         or an empty list if there are none
     */
    @Override
    public LinkedList<IRider> getParticipants () {
        return participants.inOrder();
    }

    /**
     * Adds a rider to the participant BST using their ID as the key.
     * Duplicate rider IDs are not permitted.
     * Time complexity: O(h).
     *
     * @param rider the non-null rider to add
     * @return true if the rider was added, false if already a participant
     */
    @Override
    public boolean addParticipant (IRider rider) {
        if (rider == null)
            return false;
        return participants.insert(rider.getId(), rider);
    }

    /**
     * Removes a participant from this shared ride by rider ID.
     * Time complexity: O(h).
     *
     * @param riderId the ID of the participant to remove
     * @return true if the participant was removed, false if not found
     */
    @Override
    public boolean removeParticipantById (int riderId) {
        return participants.removeKey(riderId);
    }

    /**
     * Checks whether the participant BST is empty.
     * Time complexity: O(1).
     *
     * @return true if the ride has no participants
     */
    @Override
    public boolean isEmpty () {
        return participants.empty();
    }

    /**
     * Returns a formatted description of the shared ride,
     * including its inherited ride information and all
     * participants in ascending order of rider ID.
     *
     * @return the formatted ride description
     */
    @Override
    public String toString () {
        LinkedList<IRider> list = getParticipants();

        if (list.empty()) {
            return String.format("Shared, %s, Riders: None", super.toString());
        }

        StringBuilder riders = new StringBuilder("Riders: ");

        list.findFirst();

        while (true) {
            IRider rider = list.retrieve();

            riders.append(String.format("%s (ID %d)", rider.getName(), rider.getId()));

            if (list.last())
                break;

            riders.append(" | ");
            list.findNext();
        }

        return String.format("Shared, %s, %s", super.toString(), riders);
    }
}