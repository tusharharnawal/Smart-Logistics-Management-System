package com.smartlogistics;

import com.smartlogistics.ds.AVLTree;
import com.smartlogistics.ds.DispatchQueue;
import com.smartlogistics.ds.MinHeap;
import com.smartlogistics.ds.ShipmentHashMap;
import com.smartlogistics.ds.ShipmentHistoryLinkedList;
import com.smartlogistics.ds.ShipmentPriorityQueue;
import com.smartlogistics.ds.WeightedGraph;
import com.smartlogistics.model.Shipment;
import com.smartlogistics.model.ShipmentEvent;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class DataStructuresTest {

    private Shipment makeShipment(String id, int priority, long deadline) {
        return new Shipment(id, "CUS-1", "Test Customer", "DEL", "BLR",
                Shipment.STATUS_PENDING, priority, 100, 1500, "DEL -> HYD -> BLR",
                null, "Unassigned", "Cargo", deadline, 0L, 0L);
    }

    @Test
    public void testWeightedGraphDijkstraShortestPath() {
        WeightedGraph graph = new WeightedGraph();
        graph.addUndirectedEdge("A", "B", 10, 1, "LOW");
        graph.addUndirectedEdge("B", "C", 10, 1, "LOW");
        graph.addUndirectedEdge("A", "C", 50, 4, "HIGH");
        graph.addUndirectedEdge("C", "D", 5, 0.5, "LOW");

        WeightedGraph.RouteResult result = graph.dijkstra("A", "D");
        assertTrue(result.found);
        assertEquals(25.0, result.totalDistanceKm, 0.001);
        assertEquals("A -> B -> C -> D", result.getPathString());
        assertFalse(result.steps.isEmpty());
    }

    @Test
    public void testMinHeapOrderingAndRemove() {
        MinHeap<Integer> heap = new MinHeap<>();
        heap.insert(40);
        heap.insert(10);
        heap.insert(30);
        heap.insert(5);
        heap.insert(20);

        assertEquals(Integer.valueOf(5), heap.peek());
        assertTrue(heap.remove(10));
        assertEquals(Integer.valueOf(5), heap.extractMin());
        assertEquals(Integer.valueOf(20), heap.extractMin());
        assertEquals(Integer.valueOf(30), heap.extractMin());
        assertEquals(Integer.valueOf(40), heap.extractMin());
        assertTrue(heap.isEmpty());
    }

    @Test
    public void testPriorityQueueOrdersByPriorityThenDeadline() {
        ShipmentPriorityQueue pq = new ShipmentPriorityQueue();
        pq.enqueue(makeShipment("SHP-3", Shipment.PRIORITY_LOW, 100));
        pq.enqueue(makeShipment("SHP-2", Shipment.PRIORITY_CRITICAL, 500));
        pq.enqueue(makeShipment("SHP-1", Shipment.PRIORITY_CRITICAL, 200));
        pq.enqueue(makeShipment("SHP-4", Shipment.PRIORITY_HIGH, 150));

        assertEquals("SHP-1", pq.dequeueUrgent().getId());
        assertEquals("SHP-2", pq.dequeueUrgent().getId());
        assertEquals("SHP-4", pq.dequeueUrgent().getId());
        assertEquals("SHP-3", pq.dequeueUrgent().getId());
        assertNull(pq.dequeueUrgent());
    }

    @Test
    public void testCustomHashMapResizeAndLookup() {
        ShipmentHashMap map = new ShipmentHashMap(8);
        for (int i = 1; i <= 20; i++) {
            String id = "SHP-" + (1000 + i);
            map.put(id, makeShipment(id, Shipment.PRIORITY_MEDIUM, i * 10L));
        }
        assertEquals(20, map.size());
        assertTrue(map.getCapacity() >= 32);
        assertTrue(map.getResizeCount() >= 1);

        ShipmentHashMap.LookupResult res = map.lookupWithStats("SHP-1015");
        assertNotNull(res.shipment);
        assertEquals("SHP-1015", res.shipment.getId());
        assertTrue(res.steps >= 1);

        assertTrue(map.remove("SHP-1015"));
        assertNull(map.get("SHP-1015"));
        assertEquals(19, map.size());
    }

    @Test
    public void testAvlTreeBalanceAndTraversals() {
        AVLTree tree = new AVLTree();
        // Ascending insertion triggers RR rotations
        for (int i = 1; i <= 10; i++) {
            String id = String.format("SHP-%04d", i);
            tree.insert(makeShipment(id, Shipment.PRIORITY_MEDIUM, i));
        }
        assertEquals(10, tree.size());
        assertTrue("AVL height must stay logarithmic", tree.getHeight() <= 4);
        assertFalse(tree.getRotationLog().isEmpty());

        List<Shipment> sorted = tree.inOrderTraversal();
        assertEquals("SHP-0001", sorted.get(0).getId());
        assertEquals("SHP-0010", sorted.get(9).getId());

        tree.delete("SHP-0004");
        assertEquals(9, tree.size());
        assertNull(tree.search("SHP-0004"));
        assertNotNull(tree.search("SHP-0007"));
    }

    @Test
    public void testHistoryLinkedListAndDispatchQueue() {
        ShipmentHistoryLinkedList history = new ShipmentHistoryLinkedList();
        history.append(new ShipmentEvent(1, "SHP-1", Shipment.STATUS_PENDING, "DEL", "Created", 100));
        history.append(new ShipmentEvent(2, "SHP-1", Shipment.STATUS_IN_TRANSIT, "HYD", "Departed", 200));
        history.append(new ShipmentEvent(3, "SHP-1", Shipment.STATUS_DELIVERED, "BLR", "Done", 300));
        assertEquals(3, history.size());
        assertEquals("DEL", history.getHead().event.getLocation());
        assertEquals("BLR", history.toList().get(2).getLocation());

        DispatchQueue q = new DispatchQueue();
        q.enqueue(makeShipment("SHP-A", 2, 100));
        q.enqueue(makeShipment("SHP-B", 1, 200));
        q.enqueue(makeShipment("SHP-C", 3, 300));
        assertEquals("SHP-A", q.dequeue().getId());
        assertTrue(q.removeById("SHP-C"));
        assertEquals("SHP-B", q.dequeue().getId());
        assertTrue(q.isEmpty());
    }
}
