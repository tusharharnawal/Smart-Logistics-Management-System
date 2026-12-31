package com.smartlogistics.model;

public class ShipmentEvent {
    private long id;
    private String shipmentId;
    private String status;
    private String location;
    private String note;
    private long timestampMillis;

    public ShipmentEvent(long id, String shipmentId, String status, String location,
                         String note, long timestampMillis) {
        this.id = id;
        this.shipmentId = shipmentId;
        this.status = status;
        this.location = location;
        this.note = note;
        this.timestampMillis = timestampMillis;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getShipmentId() { return shipmentId; }
    public void setShipmentId(String shipmentId) { this.shipmentId = shipmentId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public long getTimestampMillis() { return timestampMillis; }
    public void setTimestampMillis(long timestampMillis) { this.timestampMillis = timestampMillis; }
}
