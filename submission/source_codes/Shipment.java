package com.smartlogistics.model;

public class Shipment implements Comparable<Shipment> {
    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_SCHEDULED = "SCHEDULED";
    public static final String STATUS_IN_TRANSIT = "IN_TRANSIT";
    public static final String STATUS_OUT_FOR_DELIVERY = "OUT_FOR_DELIVERY";
    public static final String STATUS_DELIVERED = "DELIVERED";

    public static final int PRIORITY_CRITICAL = 1;
    public static final int PRIORITY_HIGH = 2;
    public static final int PRIORITY_MEDIUM = 3;
    public static final int PRIORITY_LOW = 4;

    private String id;
    private String customerId;
    private String customerName;
    private String originCode;
    private String destinationCode;
    private String status;
    private int priority; // 1 = Critical (highest urgency), 4 = Low
    private double weightKg;
    private double distanceKm;
    private String routePath;
    private String driverId;
    private String driverName;
    private String description;
    private long deadlineMillis;
    private long createdAtMillis;
    private long updatedAtMillis;

    public Shipment(String id, String customerId, String customerName, String originCode,
                    String destinationCode, String status, int priority, double weightKg,
                    double distanceKm, String routePath, String driverId, String driverName,
                    String description, long deadlineMillis, long createdAtMillis, long updatedAtMillis) {
        this.id = id;
        this.customerId = customerId;
        this.customerName = customerName;
        this.originCode = originCode;
        this.destinationCode = destinationCode;
        this.status = status;
        this.priority = priority;
        this.weightKg = weightKg;
        this.distanceKm = distanceKm;
        this.routePath = routePath;
        this.driverId = driverId;
        this.driverName = driverName;
        this.description = description;
        this.deadlineMillis = deadlineMillis;
        this.createdAtMillis = createdAtMillis;
        this.updatedAtMillis = updatedAtMillis;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getOriginCode() { return originCode; }
    public void setOriginCode(String originCode) { this.originCode = originCode; }

    public String getDestinationCode() { return destinationCode; }
    public void setDestinationCode(String destinationCode) { this.destinationCode = destinationCode; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getPriority() { return priority; }
    public void setPriority(int priority) { this.priority = priority; }

    public double getWeightKg() { return weightKg; }
    public void setWeightKg(double weightKg) { this.weightKg = weightKg; }

    public double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(double distanceKm) { this.distanceKm = distanceKm; }

    public String getRoutePath() { return routePath; }
    public void setRoutePath(String routePath) { this.routePath = routePath; }

    public String getDriverId() { return driverId; }
    public void setDriverId(String driverId) { this.driverId = driverId; }

    public String getDriverName() { return driverName; }
    public void setDriverName(String driverName) { this.driverName = driverName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public long getDeadlineMillis() { return deadlineMillis; }
    public void setDeadlineMillis(long deadlineMillis) { this.deadlineMillis = deadlineMillis; }

    public long getCreatedAtMillis() { return createdAtMillis; }
    public void setCreatedAtMillis(long createdAtMillis) { this.createdAtMillis = createdAtMillis; }

    public long getUpdatedAtMillis() { return updatedAtMillis; }
    public void setUpdatedAtMillis(long updatedAtMillis) { this.updatedAtMillis = updatedAtMillis; }

    public String getPriorityLabel() {
        return priorityLabelFor(priority);
    }

    public static String priorityLabelFor(int p) {
        switch (p) {
            case PRIORITY_CRITICAL: return "CRITICAL";
            case PRIORITY_HIGH: return "HIGH";
            case PRIORITY_MEDIUM: return "MEDIUM";
            default: return "LOW";
        }
    }

    public static String statusLabelFor(String status) {
        if (status == null) return "Unknown";
        switch (status) {
            case STATUS_PENDING: return "Pending";
            case STATUS_SCHEDULED: return "Scheduled";
            case STATUS_IN_TRANSIT: return "In Transit";
            case STATUS_OUT_FOR_DELIVERY: return "Out for Delivery";
            case STATUS_DELIVERED: return "Delivered";
            default: return status;
        }
    }

    public int getProgressPercent() {
        switch (status) {
            case STATUS_PENDING: return 15;
            case STATUS_SCHEDULED: return 35;
            case STATUS_IN_TRANSIT: return 65;
            case STATUS_OUT_FOR_DELIVERY: return 85;
            case STATUS_DELIVERED: return 100;
            default: return 10;
        }
    }

    /**
     * Natural priority ordering for Min-Heap / Priority Queue:
     * lower priority integer = higher urgency, then earlier deadline, then ID.
     */
    @Override
    public int compareTo(Shipment other) {
        if (this.priority != other.priority) {
            return Integer.compare(this.priority, other.priority);
        }
        int deadlineCmp = Long.compare(this.deadlineMillis, other.deadlineMillis);
        if (deadlineCmp != 0) {
            return deadlineCmp;
        }
        return this.id.compareTo(other.id);
    }
}
