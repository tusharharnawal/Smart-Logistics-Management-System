package com.smartlogistics.ds;

import com.smartlogistics.model.Shipment;

import java.util.List;

/**
 * Priority Queue backed by our custom binary MinHeap.
 * Prioritizes urgent shipments (CRITICAL=1 > HIGH=2 > MEDIUM=3 > LOW=4),
 * breaking ties by earliest deadline and shipment ID.
 */
public class ShipmentPriorityQueue {

    private final MinHeap<Shipment> minHeap = new MinHeap<>();

    public void enqueue(Shipment shipment) {
        if (shipment == null) return;
        removeById(shipment.getId());
        minHeap.insert(shipment);
    }

    public Shipment dequeueUrgent() {
        return minHeap.isEmpty() ? null : minHeap.extractMin();
    }

    public Shipment peekUrgent() {
        return minHeap.isEmpty() ? null : minHeap.peek();
    }

    public boolean removeById(String shipmentId) {
        if (shipmentId == null) return false;
        List<Shipment> items = minHeap.toArraySnapshot();
        for (Shipment s : items) {
            if (s.getId().equalsIgnoreCase(shipmentId)) {
                return minHeap.remove(s);
            }
        }
        return false;
    }

    public void clear() {
        minHeap.clear();
    }

    public int size() {
        return minHeap.size();
    }

    public boolean isEmpty() {
        return minHeap.isEmpty();
    }

    public List<Shipment> getHeapArraySnapshot() {
        return minHeap.toArraySnapshot();
    }

    public List<Shipment> getPrioritizedList() {
        return minHeap.toSortedList();
    }

    public int getTotalSiftOps() {
        return minHeap.getTotalSiftOps();
    }
}
