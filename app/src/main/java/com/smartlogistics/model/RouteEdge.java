package com.smartlogistics.model;

public class RouteEdge {
    private long id;
    private String fromCode;
    private String toCode;
    private double distanceKm;
    private double travelHours;
    private String trafficLevel; // LOW, MODERATE, HIGH

    public RouteEdge(long id, String fromCode, String toCode, double distanceKm,
                     double travelHours, String trafficLevel) {
        this.id = id;
        this.fromCode = fromCode;
        this.toCode = toCode;
        this.distanceKm = distanceKm;
        this.travelHours = travelHours;
        this.trafficLevel = trafficLevel;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getFromCode() { return fromCode; }
    public void setFromCode(String fromCode) { this.fromCode = fromCode; }

    public String getToCode() { return toCode; }
    public void setToCode(String toCode) { this.toCode = toCode; }

    public double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(double distanceKm) { this.distanceKm = distanceKm; }

    public double getTravelHours() { return travelHours; }
    public void setTravelHours(double travelHours) { this.travelHours = travelHours; }

    public String getTrafficLevel() { return trafficLevel; }
    public void setTrafficLevel(String trafficLevel) { this.trafficLevel = trafficLevel; }
}
