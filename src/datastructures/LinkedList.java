package datastructures;

/**
 * A generic doubly linked list that maintains a current node
 * and supports bidirectional traversal.
 *
 * @param <T> the type of elements stored in the list
 */
public class LinkedList <T> implements List <T> {

    // ==================== 1. Fields and Constructor ====================

    private Node<T> head;
    private Node<T> current;
    private int size;

    /**
     * Constructs an empty doubly linked list.
     */
    public LinkedList () {
        head = current = null;
        size = 0;
    }


    // ==================== 2. State Operations ====================

    /**
     * @return true if the list contains no nodes
     */
    public boolean empty () {
        return head == null;
    }

    /**
     * Checks whether the current node is the last node.
     *
     * @return true if current has no next node
     */
    public boolean last () {
        return current.next == null;
    }

    /**
     * Checks whether the current node is the first node.
     *
     * @return true if current has no previous node
     */
    public boolean first () {
        return current.previous == null;
    }

    /**
     * @return false because the list is dynamically allocated
     */
    public boolean full () {
        return false;
    }


    // ==================== 3. Navigation Operations ====================

    /**
     * Moves current to the first node of the list.
     */
    public void findFirst () {
        current = head;
    }

    /**
     * Moves current to the previous node.
     */
    public void findPrevious () {
        current = current.previous;
    }

    /**
     * Moves current to the next node.
     */
    public void findNext () {
        current = current.next;
    }


    // ==================== 4. Data Access Operations ====================

    /**
     * Returns the data stored in the current node.
     *
     * @return the current node's data
     */
    public T retrieve () {
        return current.data;
    }

    /**
     * Replaces the data stored in the current node.
     *
     * @param val the new data
     */
    public void update (T val) {
        current.data = val;
    }


    // ==================== 5. Modification Operations ====================

    /**
     * Inserts a new node immediately after the current node.
     * If the list is empty, the new node becomes the head.
     * Updates current to the inserted node and increments size.
     *
     * @param val the data to insert
     */
    public void insert (T val) {
        Node<T> node = new Node<T>(val);
        if(empty()) {
            current = head = node;
        }
        else {
            node.next = current.next;
            node.previous = current;
            if(current.next != null)
                current.next.previous = node;
            current.next = node;
            current = node;
        }
        size++;
    }

    /**
     * Inserts a new node at the beginning of the list.
     * Updates head and current to the inserted node
     * and increments size.
     *
     * @param val the data to insert
     */
    public void insertFirst (T val) {
        Node<T> node = new Node<>(val);

        if (empty()) {
            head = current = node;
        } else {
            node.next = head;
            head.previous = node;
            head = node;
        }
        current = head;
        size++;
    }

    /**
     * Removes the current node and reconnects its neighboring nodes.
     * Moves current to the next node, or to head if the removed
     * node was the last node.
     * Decrements size after a successful removal.
     * Does nothing if the list is empty or current is null.
     */
    public void remove () {
        if (empty() || current == null)
            return;

        if (current == head) {
            head = head.next;

            if (head != null)
                head.previous = null;

        } else {
            current.previous.next = current.next;

            if (current.next != null)
                current.next.previous = current.previous;
        }

        if (current.next == null)
            current = head;
        else
            current = current.next;

        size--;
    }


    // ==================== 6. List Statistics ====================

    /**
     * Returns the maintained number of nodes without traversing
     * the list.
     *
     * @return the number of nodes in the list
     */
    public int size () {
        return size;
    }
}