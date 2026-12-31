package com.smartlogistics.ds;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Custom Weighted Adjacency-List Graph representing warehouses and highway corridors.
 * Implements Dijkstra's Shortest Path Algorithm using our custom MinHeap<NodeState>.
 */
public class WeightedGraph {

    public static class Edge {
        public final String to;
        public final double distanceKm;
        public final double travelHours;
        public final String trafficLevel;

        public Edge(String to, double distanceKm, double travelHours, String trafficLevel) {
            this.to = to;
            this.distanceKm = distanceKm;
            this.travelHours = travelHours;
            this.trafficLevel = trafficLevel;
        }
    }

    public static class NodeState implements Comparable<NodeState> {
        public final String node;
        public final double distance;

        public NodeState(String node, double distance) {
            this.node = node;
            this.distance = distance;
        }

        @Override
        public int compareTo(NodeState other) {
            return Double.compare(this.distance, other.distance);
        }
    }

    public static class RouteResult {
        public final List<String> path;
        public final double totalDistanceKm;
        public final double totalHours;
        public final List<String> steps;
        public final int relaxedEdges;
        public final boolean found;

        public RouteResult(List<String> path, double totalDistanceKm, double totalHours,
                           List<String> steps, int relaxedEdges, boolean found) {
            this.path = path;
            this.totalDistanceKm = totalDistanceKm;
            this.totalHours = totalHours;
            this.steps = steps;
            this.relaxedEdges = relaxedEdges;
            this.found = found;
        }

        public String getPathString() {
            if (!found || path.isEmpty()) return "No route found";
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < path.size(); i++) {
                if (i > 0) sb.append(" -> ");
                sb.append(path.get(i));
            }
            return sb.toString();
        }
    }

    private final Map<String, List<Edge>> adjacencyList = new HashMap<>();

    public void clear() {
        adjacencyList.clear();
    }

    public void addVertex(String code) {
        if (code == null) return;
        String key = code.trim().toUpperCase();
        if (!adjacencyList.containsKey(key)) {
            adjacencyList.put(key, new ArrayList<>());
        }
    }

    /**
     * Adds or updates an undirected road edge between two warehouse hubs.
     */
    public void addUndirectedEdge(String from, String to, double distanceKm,
                                  double travelHours, String trafficLevel) {
        String u = from.trim().toUpperCase();
        String v = to.trim().toUpperCase();
        if (u.equals(v)) return;
        addVertex(u);
        addVertex(v);
        upsertEdge(u, v, distanceKm, travelHours, trafficLevel);
        upsertEdge(v, u, distanceKm, travelHours, trafficLevel);
    }

    private void upsertEdge(String u, String v, double distanceKm,
                            double travelHours, String trafficLevel) {
        List<Edge> edges = adjacencyList.get(u);
        for (int i = 0; i < edges.size(); i++) {
            if (edges.get(i).to.equals(v)) {
                edges.set(i, new Edge(v, distanceKm, travelHours, trafficLevel));
                return;
            }
        }
        edges.add(new Edge(v, distanceKm, travelHours, trafficLevel));
    }

    public Set<String> getVertices() {
        return Collections.unmodifiableSet(adjacencyList.keySet());
    }

    public List<Edge> getNeighbors(String code) {
        List<Edge> list = adjacencyList.get(code.toUpperCase());
        return list == null ? Collections.emptyList() : Collections.unmodifiableList(list);
    }

    public int getVertexCount() {
        return adjacencyList.size();
    }

    public int getEdgeCount() {
        int sum = 0;
        for (List<Edge> list : adjacencyList.values()) {
            sum += list.size();
        }
        return sum / 2; // undirected
    }

    /**
     * Dijkstra's Shortest Path Algorithm backed by our custom MinHeap.
     * Records a human-readable relaxation trace for MCA ADS demonstration.
     */
    public RouteResult dijkstra(String sourceCode, String targetCode) {
        List<String> trace = new ArrayList<>();
        if (sourceCode == null || targetCode == null) {
            return new RouteResult(Collections.emptyList(), 0, 0, trace, 0, false);
        }

        String src = sourceCode.trim().toUpperCase();
        String dst = targetCode.trim().toUpperCase();

        if (!adjacencyList.containsKey(src) || !adjacencyList.containsKey(dst)) {
            trace.add("ERROR: Source or destination hub not present in graph.");
            return new RouteResult(Collections.emptyList(), 0, 0, trace, 0, false);
        }

        if (src.equals(dst)) {
            trace.add("Source equals destination (" + src + "). Total distance = 0 km.");
            List<String> single = new ArrayList<>();
            single.add(src);
            return new RouteResult(single, 0, 0, trace, 0, true);
        }

        Map<String, Double> dist = new HashMap<>();
        Map<String, Double> hours = new HashMap<>();
        Map<String, String> prev = new HashMap<>();
        Set<String> visited = new HashSet<>();

        for (String v : adjacencyList.keySet()) {
            dist.put(v, Double.POSITIVE_INFINITY);
            hours.put(v, Double.POSITIVE_INFINITY);
        }
        dist.put(src, 0.0);
        hours.put(src, 0.0);

        MinHeap<NodeState> minHeap = new MinHeap<>();
        minHeap.insert(new NodeState(src, 0.0));
        trace.add("INIT: Push (" + src + ", 0 km) into Min-Heap.");

        int relaxedCount = 0;
        while (!minHeap.isEmpty()) {
            NodeState current = minHeap.extractMin();
            String u = current.node;
            if (visited.contains(u)) continue;
            visited.add(u);

            trace.add(String.format("POP: %s (dist=%.0f km)", u, current.distance));
            if (u.equals(dst)) {
                trace.add("TARGET REACHED: " + dst);
                break;
            }

            List<Edge> neighbors = adjacencyList.get(u);
            if (neighbors == null) continue;
            for (Edge edge : neighbors) {
                if (visited.contains(edge.to)) continue;
                double altDist = dist.get(u) + edge.distanceKm;
                double altHours = hours.get(u) + edge.travelHours;
                if (altDist < dist.get(edge.to)) {
                    double oldDist = dist.get(edge.to);
                    dist.put(edge.to, altDist);
                    hours.put(edge.to, altHours);
                    prev.put(edge.to, u);
                    minHeap.insert(new NodeState(edge.to, altDist));
                    relaxedCount++;
                    String oldText = Double.isInfinite(oldDist) ? "∞" : String.format("%.0f", oldDist);
                    trace.add(String.format("  RELAX %s -> %s: %s -> %.0f km (+%.0f km)",
                            u, edge.to, oldText, altDist, edge.distanceKm));
                }
            }
        }

        if (Double.isInfinite(dist.get(dst))) {
            trace.add("UNREACHABLE: No connecting path from " + src + " to " + dst);
            return new RouteResult(Collections.emptyList(), 0, 0, trace, relaxedCount, false);
        }

        List<String> path = new ArrayList<>();
        String step = dst;
        while (step != null) {
            path.add(step);
            step = prev.get(step);
        }
        Collections.reverse(path);

        return new RouteResult(path, dist.get(dst), hours.get(dst), trace, relaxedCount, true);
    }
}
