package com.smartlogistics.ds;

import com.smartlogistics.model.ShipmentEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom Singly Linked List maintaining immutable-style chronological shipment history events.
 * Uses head & tail pointers for O(1) append.
 */
public class ShipmentHistoryLinkedList {

    public static class Node {
        public final ShipmentEvent event;
        public Node next;

        public Node(ShipmentEvent event) {
            this.event = event;
        }
    }

    private Node head;
    private Node tail;
    private int size;

    public void append(ShipmentEvent event) {
        if (event == null) return;
        Node node = new Node(event);
        if (head == null) {
            head = node;
            tail = node;
        } else {
            tail.next = node;
            tail = node;
        }
        size++;
    }

    public Node getHead() {
        return head;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {
        head = null;
        tail = null;
        size = 0;
    }

    public List<ShipmentEvent> toList() {
        List<ShipmentEvent> events = new ArrayList<>(size);
        Node curr = head;
        while (curr != null) {
            events.add(curr.event);
            curr = curr.next;
        }
        return events;
    }
}
