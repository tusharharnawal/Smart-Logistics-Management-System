package com.smartlogistics.model;

public class Warehouse {
    private String code;
    private String name;
    private String city;
    private int capacity;
    private int usedStock;
    private String managerName;
    private String phone;
    private float mapX; // Normalized 0.0 - 1.0 for graph rendering
    private float mapY;

    public Warehouse(String code, String name, String city, int capacity, int usedStock,
                     String managerName, String phone, float mapX, float mapY) {
        this.code = code;
        this.name = name;
        this.city = city;
        this.capacity = capacity;
        this.usedStock = usedStock;
        this.managerName = managerName;
        this.phone = phone;
        this.mapX = mapX;
        this.mapY = mapY;
    }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }

    public int getUsedStock() { return usedStock; }
    public void setUsedStock(int usedStock) { this.usedStock = usedStock; }

    public String getManagerName() { return managerName; }
    public void setManagerName(String managerName) { this.managerName = managerName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public float getMapX() { return mapX; }
    public void setMapX(float mapX) { this.mapX = mapX; }

    public float getMapY() { return mapY; }
    public void setMapY(float mapY) { this.mapY = mapY; }

    public int getUtilizationPercent() {
        if (capacity <= 0) return 0;
        return Math.min(100, Math.round((usedStock * 100f) / capacity));
    }

    @Override
    public String toString() {
        return code + " - " + city;
    }
}
