package datastructures;

public class Node<T> {
    public T data;
    public Node<T> next;
    public Node<T> previous;

    public Node () {
        next = previous = null;
        data = null;
    }

    public Node (T data) {
        this.data = data;
        next = previous = null;
    }
}
