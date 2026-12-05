package datastructures;

import interfaces.IBST;

/**
 * A generic binary search tree that stores unique comparable keys
 * and their associated data.
 *
 * @param <K> the comparable key type
 * @param <T> the associated data type
 */
public class BST<K extends Comparable<K>, T> implements IBST<K, T> {

    // ==================== 1. Fields and Constructor ====================

    BSTNode<K, T> root, current;
    private int size;

    /**
     * Constructs an empty binary search tree.
     */
    public BST () {
        root = current = null;
        size = 0;
    }


    // ==================== 2. Basic Operations ====================

    /**
     * @return true if the tree contains no nodes
     */
    @Override
    public boolean empty () {
        return root == null;
    }

    /**
     * @return false because the tree is dynamically allocated
     */
    public boolean full () {
        return false;
    }

    /**
     * Returns the data associated with the current node.
     *
     * @return the current node's data
     */
    @Override
    public T retrieve () {
        return current.data;
    }


    // ==================== 3. Search Operations ====================

    /**
     * Searches for the specified key. If found, current points to
     * its node. Otherwise, in a nonempty tree, current points to
     * the prospective parent of the key.
     *
     * @param key the key to search for
     * @return true if the key exists
     */
    @Override
    public boolean findKey (K key) {
        BSTNode<K, T> p = root, q = root;

        if (key == null || empty())
            return false;

        while (p != null) {
            q = p;
            int cmp = key.compareTo(p.key);

            if (cmp == 0) {
                current = p;
                return true;
            } else if (cmp < 0)
                p = p.left;
            else
                p = p.right;
        }

        current = q;

        return false;
    }

    /**
     * Returns the data of all nodes whose keys fall within the
     * inclusive range [low, high], in increasing key order.
     * Time complexity: O(h + k), where k is the number of results.
     *
     * @param low the inclusive lower bound
     * @param high the inclusive upper bound
     * @return a sorted list of matching node data
     */
    @Override
    public LinkedList<T> rangeSearch (K low, K high) {
        LinkedList<T> result = new LinkedList<T>();
        if (low == null || high == null || low.compareTo(high) > 0)
            return result;
        rangeSearch(root, low, high, result);
        return result;
    }

    /**
     * Performs a restricted in-order traversal, visiting only
     * subtrees that may contain keys within the specified range.
     *
     * @param node the root of the subtree
     * @param low the inclusive lower bound
     * @param high the inclusive upper bound
     * @param result the list collecting matching node data
     */
    private void rangeSearch (BSTNode<K, T> node, K low, K high, LinkedList<T> result) {
        if (node == null)
            return;

        int cmpLow = low.compareTo(node.key);

        // If node.key < low <= high, only the right subtree can contain matching keys.
        if (cmpLow > 0) {
            rangeSearch(node.right, low, high, result);
            return;
        }

        // Explore the left subtree only if low < node.key.
        if (cmpLow < 0)
            rangeSearch(node.left, low, high, result);

        int cmpHigh = high.compareTo(node.key);

        // Include the node if low <= node.key <= high.
        if (cmpHigh >= 0)
            result.insert(node.data);

        // Explore the right subtree only if node.key < high.
        if (cmpHigh > 0)
            rangeSearch(node.right, low, high, result);
    }


    // ==================== 4. Modification Operations ====================

    /**
     * Inserts a unique key and its associated data into the tree.
     * A successful insertion updates current and increments size.
     *
     * @param k the key to insert
     * @param val the associated data
     * @return true if inserted, or false if the key already exists
     */
    @Override
    public boolean insert (K k, T val) {
        if (k == null)
            return false;

        BSTNode<K, T> p, q = current;

        if (findKey(k)) {
            current = q; // Restore the previous current node.
            return false;
        }

        p = new BSTNode<K, T>(k, val);

        if (empty()) {
            root = p;
        } else {
            // current points to the prospective parent.
            if (k.compareTo(current.key) < 0)
                current.left = p;
            else
                current.right = p;
        }

        current = p;
        size++;

        return true;
    }

    /**
     * Removes the specified key and its associated data.
     * A node with two children is replaced by its in-order successor.
     * A successful removal decrements size and resets current to root.
     *
     * @param k the key to remove
     * @return true if removed, or false if the key does not exist
     */
    @Override
    public boolean removeKey (K k) {
        if (k == null)
            return false;

        BSTNode<K, T> p = root;
        BSTNode<K, T> q = null; // Parent of p.
        boolean found = false;

        // Locate the node and its parent.
        while ((p != null) && (!found)) {
            int res = k.compareTo(p.key);
            if (res < 0) {
                q = p;
                p = p.left;
            } else if (res > 0) {
                q = p;
                p = p.right;
            } else
                found = true;
        }

        if (found) {
            if ((p.left != null) && (p.right != null)) {
                // Case 3: Find the in-order successor.
                BSTNode<K, T> min = p.right;
                q = p;
                while (min.left != null) {
                    q = min;
                    min = min.left;
                }

                // Replace the node's contents and remove the successor.
                p.key = min.key;
                p.data = min.data;
                deleteNode(min, q);
            } else
                // Cases 1 and 2: Zero or one child.
                deleteNode(p, q);
            current = root;
            size--;
            return true;
        }

        return false;
    }

    /**
     * Removes a node that has at most one child by reconnecting
     * its parent to its remaining child, if any.
     *
     * @param n the node to remove
     * @param parent the node's parent, or null if n is the root
     */
    private void deleteNode (BSTNode<K, T> n, BSTNode<K, T> parent) {
        BSTNode<K, T> child;
        if (n.left != null)
            child = n.left;
        else
            child = n.right;
        if (parent == null) {
            root = child;
        } else if (parent.left == n) {
            parent.left = child;
        } else {
            parent.right = child;
        }
    }


    // ==================== 5. Traversal Operations ====================

    /**
     * Returns the data of all nodes in increasing key order.
     * Time complexity: O(n).
     *
     * @return a sorted list of all node data
     */
    @Override
    public LinkedList<T> inOrder () {
        LinkedList<T> result = new LinkedList<T>();
        inOrder(root, result);
        return result;
    }

    /**
     * Recursively traverses a subtree in left-root-right order.
     *
     * @param node the root of the subtree
     * @param result the list collecting the node data
     */
    private void inOrder (BSTNode<K, T> node, LinkedList<T> result) {
        if (node == null)
            return;
        inOrder(node.left, result);

        // The list's current node is its last node, allowing O(1) insertion.
        result.insert(node.data);

        inOrder(node.right, result);
    }


    // ==================== 6. Tree Statistics ====================

    /**
     * Returns the maintained number of nodes without traversing the tree.
     *
     * @return the number of keys in the tree
     */
    @Override
    public int size () {
        return size;
    }

    /**
     * Returns the number of nodes on the longest root-to-leaf path.
     * An empty tree has height 0.
     *
     * @return the height of the tree
     */
    @Override
    public int height () {
        return height(root);
    }

    /**
     * Recursively calculates the height of a subtree.
     *
     * @param node the root of the subtree
     * @return the subtree height
     */
    private int height (BSTNode<K, T> node) {
        if (node == null)
            return 0;
        int leftHeight = height(node.left);
        int rightHeight = height(node.right);
        if (leftHeight > rightHeight)
            return leftHeight + 1;
        else
            return rightHeight + 1;
    }

    /**
     * Counts the nodes visited during a search for the specified key,
     * without modifying the tree or its current node.
     * Each visited node contributes exactly one key comparison.
     *
     * @param key the key to search for
     * @return the number of key comparisons
     */
    @Override
    public int nbKeyComp (K key) {
        int count = 0;
        if (key == null)
            return count;
        BSTNode<K, T> p = root;
        while (p != null) {
            count++;
            int cmp = key.compareTo(p.key);
            if (cmp == 0)
                return count;
            else if (cmp < 0)
                p = p.left;
            else
                p = p.right;
        }
        return count;
    }


    // ==================== 7. Balancing Operations (Bonus) ====================

    /**
     * Rebuilds the BST using median-first insertion to achieve
     * the minimum possible height while preserving all keys and data.
     */
    public void balance () {
        if (size <= 1)
            return;

        BSTNode<K, T>[] nodes = (BSTNode<K, T>[]) new BSTNode<?, ?>[size];

        collectNodes(root, nodes, 0);

        root = current = null;
        size = 0;

        insertBalanced(nodes, 0, nodes.length - 1);
    }

    /**
     * Collects all nodes of the subtree in ascending key order
     * using an in-order traversal.
     *
     * @param node  the root of the current subtree
     * @param nodes the array in which the nodes are stored
     * @param index the next available position in the array
     * @return the next available position after collecting the nodes
     */
    private int collectNodes (BSTNode<K, T> node, BSTNode<K, T>[] nodes, int index) {
        if (node == null)
            return index;

        index = collectNodes(node.left, nodes, index);
        nodes[index++] = node;

        return collectNodes(node.right, nodes, index);
    }

    /**
     * Inserts nodes in median-first order to construct
     * a balanced BST.
     *
     * @param nodes the array of nodes sorted by key
     * @param low   the starting index of the current range
     * @param high  the ending index of the current range
     */
    private void insertBalanced (BSTNode<K, T>[] nodes, int low, int high) {
        if (low > high)
            return;

        int mid = low + (high - low) / 2;

        insert(nodes[mid].key, nodes[mid].data);

        insertBalanced(nodes, low, mid - 1);
        insertBalanced(nodes, mid + 1, high);
    }
}