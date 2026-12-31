package com.smartlogistics.ds;

import com.smartlogistics.model.Shipment;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom FIFO Queue implemented with linked nodes for standard shipment dispatch ordering.
 * Time Complexity: enqueue O(1), dequeue O(1), peek O(1).
 */
public class DispatchQueue {

    private static class Node {
        final Shipment data;
        Node next;

        Node(Shipment data) {
            this.data = data;
        }
    }

    private Node front;
    private Node rear;
    private int size;

    public void enqueue(Shipment shipment) {
        if (shipment == null) return;
        removeById(shipment.getId());
        Node node = new Node(shipment);
        if (rear == null) {
            front = node;
            rear = node;
        } else {
            rear.next = node;
            rear = node;
        }
        size++;
    }

    public Shipment dequeue() {
        if (front == null) return null;
        Shipment val = front.data;
        front = front.next;
        if (front == null) rear = null;
        size--;
        return val;
    }

    public Shipment peek() {
        return front == null ? null : front.data;
    }

    public boolean removeById(String shipmentId) {
        if (shipmentId == null || front == null) return false;
        Node curr = front;
        Node prev = null;
        while (curr != null) {
            if (curr.data.getId().equalsIgnoreCase(shipmentId)) {
                if (prev == null) {
                    front = curr.next;
                } else {
                    prev.next = curr.next;
                }
                if (curr == rear) {
                    rear = prev;
                }
                size--;
                return true;
            }
            prev = curr;
            curr = curr.next;
        }
        return false;
    }

    public void clear() {
        front = null;
        rear = null;
        size = 0;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public List<Shipment> toList() {
        List<Shipment> list = new ArrayList<>(size);
        Node curr = front;
        while (curr != null) {
            list.add(curr.data);
            curr = curr.next;
        }
        return list;
    }
}
