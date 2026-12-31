package com.smartlogistics.ds;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Custom generic array-based Binary Min-Heap.
 * Time Complexity:
 *  - insert(): O(log n)
 *  - extractMin(): O(log n)
 *  - peek(): O(1)
 *  - remove(): O(n) locate + O(log n) reheapify
 */
public class MinHeap<T extends Comparable<T>> {

    private Object[] heap;
    private int size;
    private int totalSiftOps;

    public MinHeap() {
        this(16);
    }

    public MinHeap(int initialCapacity) {
        this.heap = new Object[Math.max(4, initialCapacity)];
        this.size = 0;
        this.totalSiftOps = 0;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int getTotalSiftOps() {
        return totalSiftOps;
    }

    public void clear() {
        for (int i = 0; i < size; i++) {
            heap[i] = null;
        }
        size = 0;
    }

    public void insert(T item) {
        if (item == null) throw new IllegalArgumentException("Cannot insert null into MinHeap");
        ensureCapacity();
        heap[size] = item;
        siftUp(size);
        size++;
    }

    @SuppressWarnings("unchecked")
    public T peek() {
        if (size == 0) throw new NoSuchElementException("MinHeap is empty");
        return (T) heap[0];
    }

    @SuppressWarnings("unchecked")
    public T extractMin() {
        if (size == 0) throw new NoSuchElementException("MinHeap is empty");
        T min = (T) heap[0];
        size--;
        heap[0] = heap[size];
        heap[size] = null;
        if (size > 0) {
            siftDown(0);
        }
        return min;
    }

    @SuppressWarnings("unchecked")
    public boolean remove(T target) {
        if (target == null) return false;
        int index = -1;
        for (int i = 0; i < size; i++) {
            if (target.equals(heap[i])) {
                index = i;
                break;
            }
        }
        if (index == -1) return false;

        size--;
        if (index == size) {
            heap[index] = null;
            return true;
        }
        heap[index] = heap[size];
        heap[size] = null;
        int parent = (index - 1) / 2;
        if (index > 0 && ((T) heap[index]).compareTo((T) heap[parent]) < 0) {
            siftUp(index);
        } else {
            siftDown(index);
        }
        return true;
    }

    /**
     * Returns heap elements in backing-array level-order (for tree & array visualization).
     */
    @SuppressWarnings("unchecked")
    public List<T> toArraySnapshot() {
        List<T> snapshot = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            snapshot.add((T) heap[i]);
        }
        return snapshot;
    }

    /**
     * Returns a sorted copy by repeatedly extracting from a cloned MinHeap (Heap Sort).
     */
    public List<T> toSortedList() {
        MinHeap<T> copy = new MinHeap<>(Math.max(4, size));
        for (int i = 0; i < size; i++) {
            @SuppressWarnings("unchecked")
            T item = (T) heap[i];
            copy.insert(item);
        }
        List<T> sorted = new ArrayList<>(size);
        while (!copy.isEmpty()) {
            sorted.add(copy.extractMin());
        }
        return sorted;
    }

    @SuppressWarnings("unchecked")
    private void siftUp(int idx) {
        int current = idx;
        while (current > 0) {
            int parent = (current - 1) / 2;
            T currItem = (T) heap[current];
            T parentItem = (T) heap[parent];
            if (currItem.compareTo(parentItem) < 0) {
                swap(current, parent);
                current = parent;
                totalSiftOps++;
            } else {
                break;
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void siftDown(int idx) {
        int current = idx;
        while (true) {
            int left = 2 * current + 1;
            int right = 2 * current + 2;
            int smallest = current;

            if (left < size && ((T) heap[left]).compareTo((T) heap[smallest]) < 0) {
                smallest = left;
            }
            if (right < size && ((T) heap[right]).compareTo((T) heap[smallest]) < 0) {
                smallest = right;
            }
            if (smallest != current) {
                swap(current, smallest);
                current = smallest;
                totalSiftOps++;
            } else {
                break;
            }
        }
    }

    private void swap(int i, int j) {
        Object tmp = heap[i];
        heap[i] = heap[j];
        heap[j] = tmp;
    }

    private void ensureCapacity() {
        if (size == heap.length) {
            Object[] grown = new Object[heap.length * 2];
            System.arraycopy(heap, 0, grown, 0, size);
            heap = grown;
        }
    }
}
