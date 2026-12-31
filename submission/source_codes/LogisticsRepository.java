package com.smartlogistics.data;

import android.content.Context;

import com.smartlogistics.ds.AVLTree;
import com.smartlogistics.ds.DispatchQueue;
import com.smartlogistics.ds.ShipmentHashMap;
import com.smartlogistics.ds.ShipmentHistoryLinkedList;
import com.smartlogistics.ds.ShipmentPriorityQueue;
import com.smartlogistics.ds.WeightedGraph;
import com.smartlogistics.model.Customer;
import com.smartlogistics.model.Driver;
import com.smartlogistics.model.RouteEdge;
import com.smartlogistics.model.Shipment;
import com.smartlogistics.model.ShipmentEvent;
import com.smartlogistics.model.Warehouse;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Single source of truth synchronizing SQLite persistence with ALL custom
 * Advanced Data Structures:
 *  - WeightedGraph + Dijkstra's Algorithm
 *  - ShipmentHashMap (custom separate-chaining hash table)
 *  - AVLTree (self-balancing sorted shipment records)
 *  - ShipmentPriorityQueue (backed by custom binary MinHeap)
 *  - DispatchQueue (custom FIFO linked-node queue)
 *  - ShipmentHistoryLinkedList (per-shipment event audit chain)
 */
public class LogisticsRepository {

    public interface DataChangeListener {
        void onDataChanged();
    }

    private static LogisticsRepository instance;

    private final LogisticsDatabaseHelper dbHelper;
    private final WeightedGraph graph = new WeightedGraph();
    private final ShipmentHashMap shipmentHashMap = new ShipmentHashMap();
    private final AVLTree avlTree = new AVLTree();
    private final ShipmentPriorityQueue priorityQueue = new ShipmentPriorityQueue();
    private final DispatchQueue dispatchQueue = new DispatchQueue();
    private final Map<String, ShipmentHistoryLinkedList> historyMap = new HashMap<>();

    private final List<Warehouse> warehouses = new ArrayList<>();
    private final List<RouteEdge> routeEdges = new ArrayList<>();
    private final List<Driver> drivers = new ArrayList<>();
    private final List<Customer> customers = new ArrayList<>();
    private final List<DataChangeListener> listeners = new ArrayList<>();

    private int nextShipmentSeq = 1011;
    private int nextDriverSeq = 107;
    private int nextCustomerSeq = 207;

    private LogisticsRepository(Context context) {
        this.dbHelper = new LogisticsDatabaseHelper(context.getApplicationContext());
        if (dbHelper.isEmpty()) {
            seedDatabase();
        }
        reloadAllFromDb();
    }

    public static synchronized LogisticsRepository getInstance(Context context) {
        if (instance == null) {
            instance = new LogisticsRepository(context);
        }
        return instance;
    }

    public void addListener(DataChangeListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(DataChangeListener listener) {
        listeners.remove(listener);
    }

    private void notifyListeners() {
        for (DataChangeListener l : new ArrayList<>(listeners)) {
            l.onDataChanged();
        }
    }

    private void reloadAllFromDb() {
        warehouses.clear();
        warehouses.addAll(dbHelper.getAllWarehouses());

        routeEdges.clear();
        routeEdges.addAll(dbHelper.getAllEdges());

        drivers.clear();
        drivers.addAll(dbHelper.getAllDrivers());

        customers.clear();
        customers.addAll(dbHelper.getAllCustomers());

        // Rebuild Graph
        graph.clear();
        for (Warehouse w : warehouses) {
            graph.addVertex(w.getCode());
        }
        for (RouteEdge e : routeEdges) {
            graph.addUndirectedEdge(e.getFromCode(), e.getToCode(),
                    e.getDistanceKm(), e.getTravelHours(), e.getTrafficLevel());
        }

        // Rebuild HashMap, AVLTree, MinHeap PQ, FIFO DispatchQueue, History Linked Lists
        shipmentHashMap.clear();
        avlTree.clear();
        priorityQueue.clear();
        dispatchQueue.clear();
        historyMap.clear();

        List<Shipment> shipments = dbHelper.getAllShipments();
        int maxSeq = 1010;
        for (Shipment s : shipments) {
            shipmentHashMap.put(s.getId(), s);
            avlTree.insert(s);
            if (!Shipment.STATUS_DELIVERED.equals(s.getStatus())) {
                priorityQueue.enqueue(s);
                if (Shipment.STATUS_PENDING.equals(s.getStatus())
                        || Shipment.STATUS_SCHEDULED.equals(s.getStatus())) {
                    dispatchQueue.enqueue(s);
                }
            }
            ShipmentHistoryLinkedList history = new ShipmentHistoryLinkedList();
            for (ShipmentEvent ev : dbHelper.getEventsForShipment(s.getId())) {
                history.append(ev);
            }
            historyMap.put(s.getId().toUpperCase(), history);

            try {
                if (s.getId().startsWith("SHP-")) {
                    maxSeq = Math.max(maxSeq, Integer.parseInt(s.getId().substring(4)));
                }
            } catch (NumberFormatException ignored) {
            }
        }
        nextShipmentSeq = maxSeq + 1;

        int maxDrv = 100;
        for (Driver d : drivers) {
            try {
                if (d.getId().startsWith("DRV-")) {
                    maxDrv = Math.max(maxDrv, Integer.parseInt(d.getId().substring(4)));
                }
            } catch (NumberFormatException ignored) {
            }
        }
        nextDriverSeq = maxDrv + 1;

        int maxCust = 200;
        for (Customer c : customers) {
            try {
                if (c.getId().startsWith("CUS-")) {
                    maxCust = Math.max(maxCust, Integer.parseInt(c.getId().substring(4)));
                }
            } catch (NumberFormatException ignored) {
            }
        }
        nextCustomerSeq = maxCust + 1;
    }

    // ---- Accessors for Data Structures ----
    public WeightedGraph getGraph() { return graph; }
    public ShipmentHashMap getShipmentHashMap() { return shipmentHashMap; }
    public AVLTree getAvlTree() { return avlTree; }
    public ShipmentPriorityQueue getPriorityQueue() { return priorityQueue; }
    public DispatchQueue getDispatchQueue() { return dispatchQueue; }

    public ShipmentHistoryLinkedList getHistoryForShipment(String shipmentId) {
        if (shipmentId == null) return new ShipmentHistoryLinkedList();
        ShipmentHistoryLinkedList list = historyMap.get(shipmentId.trim().toUpperCase());
        return list == null ? new ShipmentHistoryLinkedList() : list;
    }

    // ---- Entity Lists ----
    public List<Warehouse> getWarehouses() { return new ArrayList<>(warehouses); }
    public List<RouteEdge> getRouteEdges() { return new ArrayList<>(routeEdges); }
    public List<Driver> getDrivers() { return new ArrayList<>(drivers); }
    public List<Customer> getCustomers() { return new ArrayList<>(customers); }
    public List<Shipment> getAllShipmentsSortedByAvl() { return avlTree.inOrderTraversal(); }
    public List<Shipment> getAllShipments() { return dbHelper.getAllShipments(); }

    public Warehouse getWarehouseByCode(String code) {
        if (code == null) return null;
        for (Warehouse w : warehouses) {
            if (w.getCode().equalsIgnoreCase(code.trim())) return w;
        }
        return null;
    }

    public Driver getDriverById(String id) {
        if (id == null) return null;
        for (Driver d : drivers) {
            if (d.getId().equalsIgnoreCase(id)) return d;
        }
        return null;
    }

    public Customer getCustomerById(String id) {
        if (id == null) return null;
        for (Customer c : customers) {
            if (c.getId().equalsIgnoreCase(id)) return c;
        }
        return null;
    }

    public List<Shipment> getShipmentsForCustomer(String customerId) {
        List<Shipment> result = new ArrayList<>();
        for (Shipment s : avlTree.inOrderTraversal()) {
            if (customerId != null && customerId.equals(s.getCustomerId())) {
                result.add(s);
            }
        }
        return result;
    }

    // ---- Mutating Operations ----
    public String generateShipmentId() {
        return "SHP-" + (nextShipmentSeq++);
    }

    public ShipmentHashMap.LookupResult findShipmentFast(String id) {
        return shipmentHashMap.lookupWithStats(id);
    }

    public WeightedGraph.RouteResult findShortestRoute(String fromCode, String toCode) {
        return graph.dijkstra(fromCode, toCode);
    }

    public Shipment createShipment(Customer customer, String originCode, String destCode,
                                   int priority, double weightKg, String description,
                                   Driver driver, int deadlineHours) {
        String id = generateShipmentId();
        WeightedGraph.RouteResult route = graph.dijkstra(originCode, destCode);
        long now = System.currentTimeMillis();
        long deadline = now + (deadlineHours * 3600_000L);
        String status = (driver != null) ? Shipment.STATUS_SCHEDULED : Shipment.STATUS_PENDING;

        Shipment s = new Shipment(
                id,
                customer != null ? customer.getId() : "CUS-201",
                customer != null ? customer.getName() : "Walk-in Client",
                originCode.toUpperCase(),
                destCode.toUpperCase(),
                status,
                priority,
                weightKg,
                route.found ? route.totalDistanceKm : 0,
                route.found ? route.getPathString() : originCode + " -> " + destCode,
                driver != null ? driver.getId() : null,
                driver != null ? driver.getName() : "Unassigned",
                description,
                deadline,
                now,
                now
        );

        dbHelper.upsertShipment(s);
        shipmentHashMap.put(s.getId(), s);
        avlTree.insert(s);
        priorityQueue.enqueue(s);
        dispatchQueue.enqueue(s);

        ShipmentHistoryLinkedList history = new ShipmentHistoryLinkedList();
        historyMap.put(s.getId(), history);
        appendEventInternal(s.getId(), Shipment.STATUS_PENDING, originCode,
                "Shipment created. Route via Dijkstra: " + s.getRoutePath(), now);

        if (driver != null) {
            appendEventInternal(s.getId(), Shipment.STATUS_SCHEDULED, originCode,
                    "Assigned to driver " + driver.getName() + " (" + driver.getVehicleNumber() + ")", now + 1000);
            driver.setStatus(Driver.STATUS_ON_DELIVERY);
            dbHelper.upsertDriver(driver);
        }

        notifyListeners();
        return s;
    }

    public void updateShipmentStatus(String shipmentId, String newStatus, String location, String note) {
        Shipment s = shipmentHashMap.get(shipmentId);
        if (s == null) return;
        long now = System.currentTimeMillis();
        s.setStatus(newStatus);
        s.setUpdatedAtMillis(now);
        dbHelper.upsertShipment(s);
        shipmentHashMap.put(s.getId(), s);
        avlTree.insert(s);

        if (Shipment.STATUS_DELIVERED.equals(newStatus)) {
            priorityQueue.removeById(s.getId());
            dispatchQueue.removeById(s.getId());
            if (s.getDriverId() != null) {
                Driver d = getDriverById(s.getDriverId());
                if (d != null) {
                    d.setStatus(Driver.STATUS_AVAILABLE);
                    d.setCompletedDeliveries(d.getCompletedDeliveries() + 1);
                    d.setCurrentCity(location);
                    dbHelper.upsertDriver(d);
                }
            }
        } else {
            priorityQueue.enqueue(s);
            if (Shipment.STATUS_IN_TRANSIT.equals(newStatus)
                    || Shipment.STATUS_OUT_FOR_DELIVERY.equals(newStatus)) {
                dispatchQueue.removeById(s.getId());
            } else {
                dispatchQueue.enqueue(s);
            }
        }

        appendEventInternal(s.getId(), newStatus, location, note, now);
        notifyListeners();
    }

    public void updateShipmentPriority(String shipmentId, int newPriority) {
        Shipment s = shipmentHashMap.get(shipmentId);
        if (s == null) return;
        s.setPriority(newPriority);
        s.setUpdatedAtMillis(System.currentTimeMillis());
        dbHelper.upsertShipment(s);
        shipmentHashMap.put(s.getId(), s);
        avlTree.insert(s);
        if (!Shipment.STATUS_DELIVERED.equals(s.getStatus())) {
            priorityQueue.enqueue(s);
        }
        appendEventInternal(s.getId(), s.getStatus(), s.getOriginCode(),
                "Priority updated to " + Shipment.priorityLabelFor(newPriority), System.currentTimeMillis());
        notifyListeners();
    }

    public void assignDriverToShipment(String shipmentId, Driver driver) {
        Shipment s = shipmentHashMap.get(shipmentId);
        if (s == null || driver == null) return;
        s.setDriverId(driver.getId());
        s.setDriverName(driver.getName());
        if (Shipment.STATUS_PENDING.equals(s.getStatus())) {
            s.setStatus(Shipment.STATUS_SCHEDULED);
        }
        s.setUpdatedAtMillis(System.currentTimeMillis());
        dbHelper.upsertShipment(s);
        driver.setStatus(Driver.STATUS_ON_DELIVERY);
        dbHelper.upsertDriver(driver);
        shipmentHashMap.put(s.getId(), s);
        avlTree.insert(s);
        if (!Shipment.STATUS_DELIVERED.equals(s.getStatus())) {
            priorityQueue.enqueue(s);
        }
        appendEventInternal(s.getId(), s.getStatus(), s.getOriginCode(),
                "Assigned driver " + driver.getName() + " (" + driver.getVehicleNumber() + ")",
                System.currentTimeMillis());
        notifyListeners();
    }

    /**
     * Pops the most urgent shipment from our MinHeap-backed Priority Queue
     * and dispatches it into IN_TRANSIT status.
     */
    public Shipment dispatchNextUrgent() {
        Shipment urgent = priorityQueue.dequeueUrgent();
        if (urgent == null) return null;
        if (Shipment.STATUS_DELIVERED.equals(urgent.getStatus())) {
            return dispatchNextUrgent();
        }
        dispatchQueue.removeById(urgent.getId());
        urgent.setStatus(Shipment.STATUS_IN_TRANSIT);
        urgent.setUpdatedAtMillis(System.currentTimeMillis());
        dbHelper.upsertShipment(urgent);
        shipmentHashMap.put(urgent.getId(), urgent);
        avlTree.insert(urgent);
        appendEventInternal(urgent.getId(), Shipment.STATUS_IN_TRANSIT, urgent.getOriginCode(),
                "Dispatched via Min-Heap Priority Queue (extractMin)", System.currentTimeMillis());
        notifyListeners();
        return urgent;
    }

    public void deleteShipment(String shipmentId) {
        dbHelper.deleteShipment(shipmentId);
        shipmentHashMap.remove(shipmentId);
        avlTree.delete(shipmentId);
        priorityQueue.removeById(shipmentId);
        dispatchQueue.removeById(shipmentId);
        historyMap.remove(shipmentId.toUpperCase());
        notifyListeners();
    }

    public void addOrUpdateWarehouse(Warehouse w) {
        dbHelper.upsertWarehouse(w);
        reloadWarehousesAndGraphOnly();
        notifyListeners();
    }

    public void addOrUpdateEdge(String fromCode, String toCode, double distanceKm,
                                double travelHours, String trafficLevel) {
        RouteEdge edge = new RouteEdge(0, fromCode.toUpperCase(), toCode.toUpperCase(),
                distanceKm, travelHours, trafficLevel);
        dbHelper.upsertEdge(edge);
        reloadWarehousesAndGraphOnly();
        notifyListeners();
    }

    public void addDriver(String name, String phone, String vehicleNo, String vehicleType, String city) {
        String id = "DRV-" + (nextDriverSeq++);
        Driver d = new Driver(id, name, phone, vehicleNo, vehicleType,
                Driver.STATUS_AVAILABLE, city, 0);
        dbHelper.upsertDriver(d);
        drivers.clear();
        drivers.addAll(dbHelper.getAllDrivers());
        notifyListeners();
    }

    public void updateDriverStatus(Driver driver, String newStatus) {
        driver.setStatus(newStatus);
        dbHelper.upsertDriver(driver);
        drivers.clear();
        drivers.addAll(dbHelper.getAllDrivers());
        notifyListeners();
    }

    public void addCustomer(String name, String email, String phone, String company, String city) {
        String id = "CUS-" + (nextCustomerSeq++);
        Customer c = new Customer(id, name, email, phone, company, city);
        dbHelper.upsertCustomer(c);
        customers.clear();
        customers.addAll(dbHelper.getAllCustomers());
        notifyListeners();
    }

    private void reloadWarehousesAndGraphOnly() {
        warehouses.clear();
        warehouses.addAll(dbHelper.getAllWarehouses());
        routeEdges.clear();
        routeEdges.addAll(dbHelper.getAllEdges());
        graph.clear();
        for (Warehouse w : warehouses) {
            graph.addVertex(w.getCode());
        }
        for (RouteEdge e : routeEdges) {
            graph.addUndirectedEdge(e.getFromCode(), e.getToCode(),
                    e.getDistanceKm(), e.getTravelHours(), e.getTrafficLevel());
        }
    }

    private void appendEventInternal(String shipmentId, String status, String location,
                                     String note, long timestampMillis) {
        ShipmentEvent ev = new ShipmentEvent(0, shipmentId.toUpperCase(), status, location, note, timestampMillis);
        long rowId = dbHelper.insertEvent(ev);
        ev.setId(rowId);
        ShipmentHistoryLinkedList list = historyMap.get(shipmentId.toUpperCase());
        if (list == null) {
            list = new ShipmentHistoryLinkedList();
            historyMap.put(shipmentId.toUpperCase(), list);
        }
        list.append(ev);
    }

    // ---- Dashboard Statistics ----
    public int countByStatus(String status) {
        int count = 0;
        for (Shipment s : shipmentHashMap.getAllValues()) {
            if (status.equals(s.getStatus())) count++;
        }
        return count;
    }

    public int countByPriority(int priority) {
        int count = 0;
        for (Shipment s : shipmentHashMap.getAllValues()) {
            if (s.getPriority() == priority) count++;
        }
        return count;
    }

    public int countAvailableDrivers() {
        int count = 0;
        for (Driver d : drivers) {
            if (Driver.STATUS_AVAILABLE.equals(d.getStatus())) count++;
        }
        return count;
    }

    public double getTotalDistanceKm() {
        double sum = 0;
        for (Shipment s : shipmentHashMap.getAllValues()) {
            sum += s.getDistanceKm();
        }
        return sum;
    }

    public String buildCsvReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("ShipmentID,Customer,Origin,Destination,Route,DistanceKM,WeightKG,Priority,Status,Driver\n");
        for (Shipment s : avlTree.inOrderTraversal()) {
            sb.append(s.getId()).append(",")
                    .append(escapeCsv(s.getCustomerName())).append(",")
                    .append(s.getOriginCode()).append(",")
                    .append(s.getDestinationCode()).append(",")
                    .append(escapeCsv(s.getRoutePath())).append(",")
                    .append(String.format("%.0f", s.getDistanceKm())).append(",")
                    .append(String.format("%.1f", s.getWeightKg())).append(",")
                    .append(s.getPriorityLabel()).append(",")
                    .append(s.getStatus()).append(",")
                    .append(escapeCsv(s.getDriverName()))
                    .append("\n");
        }
        return sb.toString();
    }

    private String escapeCsv(String v) {
        if (v == null) return "";
        if (v.contains(",") || v.contains("\"")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }

    // ---- Realistic Initial Seed Data ----
    private void seedDatabase() {
        // 8 major Indian logistics hubs with clean normalized coordinates for graph display
        dbHelper.upsertWarehouse(new Warehouse("DEL", "North Central Hub", "Delhi", 5000, 3920, "Rajesh Sharma", "+91-98110-10011", 0.45f, 0.14f));
        dbHelper.upsertWarehouse(new Warehouse("JAI", "Rajputana Depot", "Jaipur", 2500, 1480, "Priya Verma", "+91-98290-20022", 0.31f, 0.27f));
        dbHelper.upsertWarehouse(new Warehouse("AMD", "Gujarat Gateway", "Ahmedabad", 3600, 2610, "Karan Patel", "+91-98250-30033", 0.18f, 0.42f));
        dbHelper.upsertWarehouse(new Warehouse("KOL", "Eastern Port Hub", "Kolkata", 4200, 3150, "Ananya Bose", "+91-98300-40044", 0.84f, 0.41f));
        dbHelper.upsertWarehouse(new Warehouse("MUM", "West Coast Terminal", "Mumbai", 5500, 4480, "Vikram Deshmukh", "+91-98200-50055", 0.22f, 0.60f));
        dbHelper.upsertWarehouse(new Warehouse("HYD", "Deccan Freight Hub", "Hyderabad", 3800, 2490, "Suresh Reddy", "+91-98490-60066", 0.50f, 0.65f));
        dbHelper.upsertWarehouse(new Warehouse("BLR", "Silicon Valley Hub", "Bengaluru", 4500, 3420, "Meera Nair", "+91-98450-70077", 0.39f, 0.85f));
        dbHelper.upsertWarehouse(new Warehouse("CHN", "Coromandel Port", "Chennai", 4000, 2900, "Arjun Iyer", "+91-98400-80088", 0.63f, 0.83f));

        // Highway network edges (undirected)
        dbHelper.upsertEdge(new RouteEdge(0, "DEL", "JAI", 280, 5.0, "LOW"));
        dbHelper.upsertEdge(new RouteEdge(0, "DEL", "KOL", 1530, 24.0, "HIGH"));
        dbHelper.upsertEdge(new RouteEdge(0, "DEL", "HYD", 1570, 25.0, "MODERATE"));
        dbHelper.upsertEdge(new RouteEdge(0, "JAI", "AMD", 670, 11.0, "LOW"));
        dbHelper.upsertEdge(new RouteEdge(0, "AMD", "MUM", 525, 9.0, "MODERATE"));
        dbHelper.upsertEdge(new RouteEdge(0, "MUM", "HYD", 710, 12.5, "HIGH"));
        dbHelper.upsertEdge(new RouteEdge(0, "MUM", "BLR", 985, 16.5, "MODERATE"));
        dbHelper.upsertEdge(new RouteEdge(0, "HYD", "KOL", 1490, 23.5, "LOW"));
        dbHelper.upsertEdge(new RouteEdge(0, "HYD", "BLR", 570, 9.5, "LOW"));
        dbHelper.upsertEdge(new RouteEdge(0, "HYD", "CHN", 630, 10.5, "MODERATE"));
        dbHelper.upsertEdge(new RouteEdge(0, "BLR", "CHN", 345, 6.0, "MODERATE"));
        dbHelper.upsertEdge(new RouteEdge(0, "KOL", "CHN", 1670, 27.0, "LOW"));

        // Drivers
        dbHelper.upsertDriver(new Driver("DRV-101", "Rohan Kulkarni", "+91-98100-11111", "MH-12-TR-4421", "Heavy Truck", Driver.STATUS_ON_DELIVERY, "MUM", 48));
        dbHelper.upsertDriver(new Driver("DRV-102", "Amit Singh", "+91-98100-22222", "DL-01-LG-7890", "Express Van", Driver.STATUS_ON_DELIVERY, "DEL", 62));
        dbHelper.upsertDriver(new Driver("DRV-103", "Deepak Rao", "+91-98100-33333", "KA-05-FR-3102", "Reefer Truck", Driver.STATUS_AVAILABLE, "BLR", 39));
        dbHelper.upsertDriver(new Driver("DRV-104", "Farhan Khan", "+91-98100-44444", "TS-09-HL-5588", "Container", Driver.STATUS_ON_DELIVERY, "HYD", 54));
        dbHelper.upsertDriver(new Driver("DRV-105", "Santosh Kumar", "+91-98100-55555", "WB-02-CM-9012", "Cargo Van", Driver.STATUS_AVAILABLE, "KOL", 27));
        dbHelper.upsertDriver(new Driver("DRV-106", "Nikhil Joshi", "+91-98100-66666", "GJ-01-EX-2244", "Heavy Truck", Driver.STATUS_OFF_DUTY, "AMD", 71));

        // Customers
        dbHelper.upsertCustomer(new Customer("CUS-201", "Aarav Mehta", "aarav@medcore.in", "+91-99001-11223", "MedCore Pharma", "Mumbai"));
        dbHelper.upsertCustomer(new Customer("CUS-202", "Sneha Kapoor", "sneha@novatech.in", "+91-99002-22334", "NovaTech Electronics", "Bengaluru"));
        dbHelper.upsertCustomer(new Customer("CUS-203", "Ritu Agarwal", "ritu@freshkart.in", "+91-99003-33445", "FreshKart Retail", "Delhi"));
        dbHelper.upsertCustomer(new Customer("CUS-204", "Siddharth Jain", "sid@bharatsteels.in", "+91-99004-44556", "Bharat Steels", "Ahmedabad"));
        dbHelper.upsertCustomer(new Customer("CUS-205", "Kavya Menon", "kavya@apexauto.in", "+91-99005-55667", "Apex Auto Parts", "Chennai"));
        dbHelper.upsertCustomer(new Customer("CUS-206", "Manish Tiwari", "manish@eastbay.in", "+91-99006-66778", "EastBay Exports", "Kolkata"));

        // Temporary graph for computing real Dijkstra routes during seed
        WeightedGraph temp = new WeightedGraph();
        for (RouteEdge e : dbHelper.getAllEdges()) {
            temp.addUndirectedEdge(e.getFromCode(), e.getToCode(), e.getDistanceKm(), e.getTravelHours(), e.getTrafficLevel());
        }

        long now = System.currentTimeMillis();
        long hr = 3600_000L;

        seedShipment(temp, "SHP-1001", "CUS-201", "Aarav Mehta", "MUM", "BLR", Shipment.STATUS_IN_TRANSIT, Shipment.PRIORITY_CRITICAL, 420.5, "DRV-101", "Rohan Kulkarni", "Cold-chain vaccines", now + 8 * hr, now - 14 * hr);
        seedShipment(temp, "SHP-1002", "CUS-202", "Sneha Kapoor", "DEL", "CHN", Shipment.STATUS_SCHEDULED, Shipment.PRIORITY_HIGH, 880.0, "DRV-102", "Amit Singh", "Server rack hardware", now + 26 * hr, now - 10 * hr);
        seedShipment(temp, "SHP-1003", "CUS-203", "Ritu Agarwal", "JAI", "MUM", Shipment.STATUS_PENDING, Shipment.PRIORITY_CRITICAL, 310.0, null, "Unassigned", "Urgent perishables", now + 6 * hr, now - 3 * hr);
        seedShipment(temp, "SHP-1004", "CUS-204", "Siddharth Jain", "AMD", "KOL", Shipment.STATUS_IN_TRANSIT, Shipment.PRIORITY_MEDIUM, 1450.0, "DRV-104", "Farhan Khan", "Industrial steel coils", now + 48 * hr, now - 20 * hr);
        seedShipment(temp, "SHP-1005", "CUS-205", "Kavya Menon", "CHN", "DEL", Shipment.STATUS_DELIVERED, Shipment.PRIORITY_HIGH, 610.0, "DRV-103", "Deepak Rao", "Automotive ECU kits", now - 4 * hr, now - 48 * hr);
        seedShipment(temp, "SHP-1006", "CUS-206", "Manish Tiwari", "KOL", "BLR", Shipment.STATUS_OUT_FOR_DELIVERY, Shipment.PRIORITY_HIGH, 290.5, "DRV-105", "Santosh Kumar", "Export textiles", now + 3 * hr, now - 30 * hr);
        seedShipment(temp, "SHP-1007", "CUS-201", "Aarav Mehta", "HYD", "MUM", Shipment.STATUS_DELIVERED, Shipment.PRIORITY_LOW, 185.0, "DRV-101", "Rohan Kulkarni", "Surgical disposables", now - 12 * hr, now - 54 * hr);
        seedShipment(temp, "SHP-1008", "CUS-202", "Sneha Kapoor", "BLR", "JAI", Shipment.STATUS_PENDING, Shipment.PRIORITY_HIGH, 540.0, null, "Unassigned", "IoT sensor modules", now + 18 * hr, now - 2 * hr);
        seedShipment(temp, "SHP-1009", "CUS-204", "Siddharth Jain", "DEL", "AMD", Shipment.STATUS_SCHEDULED, Shipment.PRIORITY_LOW, 760.0, "DRV-102", "Amit Singh", "Packaging machinery", now + 60 * hr, now - 6 * hr);
        seedShipment(temp, "SHP-1010", "CUS-205", "Kavya Menon", "MUM", "CHN", Shipment.STATUS_DELIVERED, Shipment.PRIORITY_MEDIUM, 495.0, "DRV-104", "Farhan Khan", "Precision bearings", now - 18 * hr, now - 72 * hr);
    }

    private void seedShipment(WeightedGraph g, String id, String custId, String custName,
                              String origin, String dest, String status, int priority,
                              double weight, String driverId, String driverName,
                              String desc, long deadline, long createdAt) {
        WeightedGraph.RouteResult r = g.dijkstra(origin, dest);
        String routeStr = r.found ? r.getPathString() : origin + " -> " + dest;
        double dist = r.found ? r.totalDistanceKm : 0;
        long updated = createdAt + 3600_000L * 4;
        dbHelper.upsertShipment(new Shipment(id, custId, custName, origin, dest, status, priority,
                weight, dist, routeStr, driverId, driverName, desc, deadline, createdAt, updated));

        dbHelper.insertEvent(new ShipmentEvent(0, id, Shipment.STATUS_PENDING, origin,
                "Order registered. Dijkstra route: " + routeStr, createdAt));
        if (!Shipment.STATUS_PENDING.equals(status)) {
            dbHelper.insertEvent(new ShipmentEvent(0, id, Shipment.STATUS_SCHEDULED, origin,
                    "Assigned to " + driverName + " and queued for dispatch", createdAt + 7200_000L));
        }
        if (Shipment.STATUS_IN_TRANSIT.equals(status)
                || Shipment.STATUS_OUT_FOR_DELIVERY.equals(status)
                || Shipment.STATUS_DELIVERED.equals(status)) {
            String mid = (r.path.size() >= 3) ? r.path.get(1) : origin;
            dbHelper.insertEvent(new ShipmentEvent(0, id, Shipment.STATUS_IN_TRANSIT, mid,
                    "Departed hub and cleared transit checkpoint", createdAt + 14400_000L));
        }
        if (Shipment.STATUS_OUT_FOR_DELIVERY.equals(status) || Shipment.STATUS_DELIVERED.equals(status)) {
            dbHelper.insertEvent(new ShipmentEvent(0, id, Shipment.STATUS_OUT_FOR_DELIVERY, dest,
                    "Arrived at destination hub for last-mile delivery", createdAt + 28800_000L));
        }
        if (Shipment.STATUS_DELIVERED.equals(status)) {
            dbHelper.insertEvent(new ShipmentEvent(0, id, Shipment.STATUS_DELIVERED, dest,
                    "Delivered and signed by recipient", createdAt + 36000_000L));
        }
    }
}
