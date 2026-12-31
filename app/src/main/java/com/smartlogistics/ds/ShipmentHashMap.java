package com.smartlogistics.ds;

import com.smartlogistics.model.Shipment;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom Hash Table using Separate Chaining (Linked List buckets)
 * with polynomial rolling hash and dynamic resizing at load factor 0.75.
 * Provides O(1) average-case lookup by Shipment ID.
 */
public class ShipmentHashMap {

    public static class EntryNode {
        public final String key;
        public Shipment value;
        public EntryNode next;

        public EntryNode(String key, Shipment value, EntryNode next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }

    public static class LookupResult {
        public final Shipment shipment;
        public final int bucketIndex;
        public final int steps;
        public final long elapsedMicros;

        public LookupResult(Shipment shipment, int bucketIndex, int steps, long elapsedMicros) {
            this.shipment = shipment;
            this.bucketIndex = bucketIndex;
            this.steps = steps;
            this.elapsedMicros = elapsedMicros;
        }
    }

    private static final float MAX_LOAD_FACTOR = 0.75f;
    private EntryNode[] buckets;
    private int size;
    private int collisions;
    private int resizeCount;

    public ShipmentHashMap() {
        this(16);
    }

    public ShipmentHashMap(int initialCapacity) {
        this.buckets = new EntryNode[Math.max(8, initialCapacity)];
        this.size = 0;
        this.collisions = 0;
        this.resizeCount = 0;
    }

    private int computeBucket(String key, int capacity) {
        // Polynomial rolling hash (base 31)
        int hash = 0;
        String norm = key.trim().toUpperCase();
        for (int i = 0; i < norm.length(); i++) {
            hash = 31 * hash + norm.charAt(i);
        }
        return (hash & 0x7fffffff) % capacity;
    }

    public void clear() {
        buckets = new EntryNode[16];
        size = 0;
        collisions = 0;
        resizeCount = 0;
    }

    public void put(String id, Shipment shipment) {
        if (id == null || shipment == null) return;
        String key = id.trim().toUpperCase();
        if ((float) (size + 1) / buckets.length > MAX_LOAD_FACTOR) {
            resize(buckets.length * 2);
        }

        int index = computeBucket(key, buckets.length);
        EntryNode head = buckets[index];
        EntryNode curr = head;
        while (curr != null) {
            if (curr.key.equals(key)) {
                curr.value = shipment;
                return;
            }
            curr = curr.next;
        }
        if (head != null) {
            collisions++;
        }
        buckets[index] = new EntryNode(key, shipment, head);
        size++;
    }

    public Shipment get(String id) {
        return lookupWithStats(id).shipment;
    }

    public LookupResult lookupWithStats(String id) {
        long startNs = System.nanoTime();
        if (id == null || id.trim().isEmpty()) {
            return new LookupResult(null, -1, 0, 0);
        }
        String key = id.trim().toUpperCase();
        int index = computeBucket(key, buckets.length);
        EntryNode curr = buckets[index];
        int steps = 0;
        while (curr != null) {
            steps++;
            if (curr.key.equals(key)) {
                long elapsedUs = Math.max(1, (System.nanoTime() - startNs) / 1000L);
                return new LookupResult(curr.value, index, steps, elapsedUs);
            }
            curr = curr.next;
        }
        long elapsedUs = Math.max(1, (System.nanoTime() - startNs) / 1000L);
        return new LookupResult(null, index, steps, elapsedUs);
    }

    public boolean remove(String id) {
        if (id == null) return false;
        String key = id.trim().toUpperCase();
        int index = computeBucket(key, buckets.length);
        EntryNode curr = buckets[index];
        EntryNode prev = null;
        while (curr != null) {
            if (curr.key.equals(key)) {
                if (prev == null) {
                    buckets[index] = curr.next;
                } else {
                    prev.next = curr.next;
                }
                size--;
                return true;
            }
            prev = curr;
            curr = curr.next;
        }
        return false;
    }

    private void resize(int newCapacity) {
        EntryNode[] oldBuckets = buckets;
        buckets = new EntryNode[newCapacity];
        collisions = 0;
        resizeCount++;
        for (EntryNode head : oldBuckets) {
            EntryNode curr = head;
            while (curr != null) {
                int newIdx = computeBucket(curr.key, newCapacity);
                if (buckets[newIdx] != null) {
                    collisions++;
                }
                buckets[newIdx] = new EntryNode(curr.key, curr.value, buckets[newIdx]);
                curr = curr.next;
            }
        }
    }

    public int size() { return size; }
    public int getCapacity() { return buckets.length; }
    public int getCollisions() { return collisions; }
    public int getResizeCount() { return resizeCount; }
    public float getLoadFactor() { return (float) size / buckets.length; }

    public int getOccupiedBuckets() {
        int count = 0;
        for (EntryNode head : buckets) {
            if (head != null) count++;
        }
        return count;
    }

    public List<List<String>> getBucketChainsSnapshot() {
        List<List<String>> snapshot = new ArrayList<>(buckets.length);
        for (EntryNode head : buckets) {
            List<String> chain = new ArrayList<>();
            EntryNode curr = head;
            while (curr != null) {
                chain.add(curr.key);
                curr = curr.next;
            }
            snapshot.add(chain);
        }
        return snapshot;
    }

    public List<Shipment> getAllValues() {
        List<Shipment> all = new ArrayList<>(size);
        for (EntryNode head : buckets) {
            EntryNode curr = head;
            while (curr != null) {
                all.add(curr.value);
                curr = curr.next;
            }
        }
        return all;
    }
}
