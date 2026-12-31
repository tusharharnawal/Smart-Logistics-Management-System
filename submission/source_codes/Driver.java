package com.smartlogistics.model;

public class Driver {
    public static final String STATUS_AVAILABLE = "AVAILABLE";
    public static final String STATUS_ON_DELIVERY = "ON_DELIVERY";
    public static final String STATUS_OFF_DUTY = "OFF_DUTY";

    private String id;
    private String name;
    private String phone;
    private String vehicleNumber;
    private String vehicleType;
    private String status;
    private String currentCity;
    private int completedDeliveries;

    public Driver(String id, String name, String phone, String vehicleNumber,
                  String vehicleType, String status, String currentCity, int completedDeliveries) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.vehicleNumber = vehicleNumber;
        this.vehicleType = vehicleType;
        this.status = status;
        this.currentCity = currentCity;
        this.completedDeliveries = completedDeliveries;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getVehicleNumber() { return vehicleNumber; }
    public void setVehicleNumber(String vehicleNumber) { this.vehicleNumber = vehicleNumber; }

    public String getVehicleType() { return vehicleType; }
    public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCurrentCity() { return currentCity; }
    public void setCurrentCity(String currentCity) { this.currentCity = currentCity; }

    public int getCompletedDeliveries() { return completedDeliveries; }
    public void setCompletedDeliveries(int completedDeliveries) { this.completedDeliveries = completedDeliveries; }

    @Override
    public String toString() {
        return name + " (" + status.replace('_', ' ') + ")";
    }
}
