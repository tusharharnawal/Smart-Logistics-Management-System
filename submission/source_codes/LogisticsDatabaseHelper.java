package com.smartlogistics.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.smartlogistics.model.Customer;
import com.smartlogistics.model.Driver;
import com.smartlogistics.model.RouteEdge;
import com.smartlogistics.model.Shipment;
import com.smartlogistics.model.ShipmentEvent;
import com.smartlogistics.model.Warehouse;

import java.util.ArrayList;
import java.util.List;

/**
 * Local SQLite persistence mirroring the MySQL schema included in database/smart_logistics_mysql.sql.
 * Enables zero-setup offline execution directly inside Android Studio / Emulator.
 */
public class LogisticsDatabaseHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "smart_logistics.db";
    public static final int DB_VERSION = 1;

    private static final String TABLE_WAREHOUSES = "warehouses";
    private static final String TABLE_EDGES = "route_edges";
    private static final String TABLE_DRIVERS = "drivers";
    private static final String TABLE_CUSTOMERS = "customers";
    private static final String TABLE_SHIPMENTS = "shipments";
    private static final String TABLE_EVENTS = "shipment_events";

    public LogisticsDatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_WAREHOUSES + " (" +
                "code TEXT PRIMARY KEY," +
                "name TEXT NOT NULL," +
                "city TEXT NOT NULL," +
                "capacity INTEGER NOT NULL," +
                "used_stock INTEGER NOT NULL," +
                "manager_name TEXT," +
                "phone TEXT," +
                "map_x REAL NOT NULL," +
                "map_y REAL NOT NULL" +
                ")");

        db.execSQL("CREATE TABLE " + TABLE_EDGES + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "from_code TEXT NOT NULL," +
                "to_code TEXT NOT NULL," +
                "distance_km REAL NOT NULL," +
                "travel_hours REAL NOT NULL," +
                "traffic_level TEXT NOT NULL" +
                ")");

        db.execSQL("CREATE TABLE " + TABLE_DRIVERS + " (" +
                "id TEXT PRIMARY KEY," +
                "name TEXT NOT NULL," +
                "phone TEXT," +
                "vehicle_number TEXT," +
                "vehicle_type TEXT," +
                "status TEXT NOT NULL," +
                "current_city TEXT," +
                "completed_deliveries INTEGER NOT NULL DEFAULT 0" +
                ")");

        db.execSQL("CREATE TABLE " + TABLE_CUSTOMERS + " (" +
                "id TEXT PRIMARY KEY," +
                "name TEXT NOT NULL," +
                "email TEXT," +
                "phone TEXT," +
                "company TEXT," +
                "city TEXT" +
                ")");

        db.execSQL("CREATE TABLE " + TABLE_SHIPMENTS + " (" +
                "id TEXT PRIMARY KEY," +
                "customer_id TEXT," +
                "customer_name TEXT," +
                "origin_code TEXT NOT NULL," +
                "destination_code TEXT NOT NULL," +
                "status TEXT NOT NULL," +
                "priority INTEGER NOT NULL," +
                "weight_kg REAL NOT NULL," +
                "distance_km REAL NOT NULL," +
                "route_path TEXT," +
                "driver_id TEXT," +
                "driver_name TEXT," +
                "description TEXT," +
                "deadline_millis INTEGER NOT NULL," +
                "created_at_millis INTEGER NOT NULL," +
                "updated_at_millis INTEGER NOT NULL" +
                ")");

        db.execSQL("CREATE TABLE " + TABLE_EVENTS + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "shipment_id TEXT NOT NULL," +
                "status TEXT NOT NULL," +
                "location TEXT NOT NULL," +
                "note TEXT," +
                "timestamp_millis INTEGER NOT NULL" +
                ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_EVENTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_SHIPMENTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CUSTOMERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_DRIVERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_EDGES);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_WAREHOUSES);
        onCreate(db);
    }

    public boolean isEmpty() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_WAREHOUSES, null);
        try {
            if (c.moveToFirst()) return c.getInt(0) == 0;
            return true;
        } finally {
            c.close();
        }
    }

    // ---- Warehouses ----
    public void upsertWarehouse(Warehouse w) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("code", w.getCode().toUpperCase());
        cv.put("name", w.getName());
        cv.put("city", w.getCity());
        cv.put("capacity", w.getCapacity());
        cv.put("used_stock", w.getUsedStock());
        cv.put("manager_name", w.getManagerName());
        cv.put("phone", w.getPhone());
        cv.put("map_x", w.getMapX());
        cv.put("map_y", w.getMapY());
        db.insertWithOnConflict(TABLE_WAREHOUSES, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public List<Warehouse> getAllWarehouses() {
        List<Warehouse> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABLE_WAREHOUSES + " ORDER BY code ASC", null);
        try {
            while (c.moveToNext()) {
                list.add(new Warehouse(
                        c.getString(c.getColumnIndexOrThrow("code")),
                        c.getString(c.getColumnIndexOrThrow("name")),
                        c.getString(c.getColumnIndexOrThrow("city")),
                        c.getInt(c.getColumnIndexOrThrow("capacity")),
                        c.getInt(c.getColumnIndexOrThrow("used_stock")),
                        c.getString(c.getColumnIndexOrThrow("manager_name")),
                        c.getString(c.getColumnIndexOrThrow("phone")),
                        c.getFloat(c.getColumnIndexOrThrow("map_x")),
                        c.getFloat(c.getColumnIndexOrThrow("map_y"))
                ));
            }
        } finally {
            c.close();
        }
        return list;
    }

    // ---- Route Edges ----
    public long upsertEdge(RouteEdge edge) {
        SQLiteDatabase db = getWritableDatabase();
        String u = edge.getFromCode().toUpperCase();
        String v = edge.getToCode().toUpperCase();
        Cursor c = db.rawQuery(
                "SELECT id FROM " + TABLE_EDGES + " WHERE (from_code=? AND to_code=?) OR (from_code=? AND to_code=?)",
                new String[]{u, v, v, u});
        ContentValues cv = new ContentValues();
        cv.put("from_code", u);
        cv.put("to_code", v);
        cv.put("distance_km", edge.getDistanceKm());
        cv.put("travel_hours", edge.getTravelHours());
        cv.put("traffic_level", edge.getTrafficLevel());
        try {
            if (c.moveToFirst()) {
                long id = c.getLong(0);
                db.update(TABLE_EDGES, cv, "id=?", new String[]{String.valueOf(id)});
                return id;
            }
        } finally {
            c.close();
        }
        return db.insert(TABLE_EDGES, null, cv);
    }

    public List<RouteEdge> getAllEdges() {
        List<RouteEdge> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABLE_EDGES + " ORDER BY id ASC", null);
        try {
            while (c.moveToNext()) {
                list.add(new RouteEdge(
                        c.getLong(c.getColumnIndexOrThrow("id")),
                        c.getString(c.getColumnIndexOrThrow("from_code")),
                        c.getString(c.getColumnIndexOrThrow("to_code")),
                        c.getDouble(c.getColumnIndexOrThrow("distance_km")),
                        c.getDouble(c.getColumnIndexOrThrow("travel_hours")),
                        c.getString(c.getColumnIndexOrThrow("traffic_level"))
                ));
            }
        } finally {
            c.close();
        }
        return list;
    }

    // ---- Drivers ----
    public void upsertDriver(Driver d) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("id", d.getId());
        cv.put("name", d.getName());
        cv.put("phone", d.getPhone());
        cv.put("vehicle_number", d.getVehicleNumber());
        cv.put("vehicle_type", d.getVehicleType());
        cv.put("status", d.getStatus());
        cv.put("current_city", d.getCurrentCity());
        cv.put("completed_deliveries", d.getCompletedDeliveries());
        db.insertWithOnConflict(TABLE_DRIVERS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public List<Driver> getAllDrivers() {
        List<Driver> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABLE_DRIVERS + " ORDER BY name ASC", null);
        try {
            while (c.moveToNext()) {
                list.add(new Driver(
                        c.getString(c.getColumnIndexOrThrow("id")),
                        c.getString(c.getColumnIndexOrThrow("name")),
                        c.getString(c.getColumnIndexOrThrow("phone")),
                        c.getString(c.getColumnIndexOrThrow("vehicle_number")),
                        c.getString(c.getColumnIndexOrThrow("vehicle_type")),
                        c.getString(c.getColumnIndexOrThrow("status")),
                        c.getString(c.getColumnIndexOrThrow("current_city")),
                        c.getInt(c.getColumnIndexOrThrow("completed_deliveries"))
                ));
            }
        } finally {
            c.close();
        }
        return list;
    }

    // ---- Customers ----
    public void upsertCustomer(Customer customer) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("id", customer.getId());
        cv.put("name", customer.getName());
        cv.put("email", customer.getEmail());
        cv.put("phone", customer.getPhone());
        cv.put("company", customer.getCompany());
        cv.put("city", customer.getCity());
        db.insertWithOnConflict(TABLE_CUSTOMERS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public List<Customer> getAllCustomers() {
        List<Customer> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABLE_CUSTOMERS + " ORDER BY name ASC", null);
        try {
            while (c.moveToNext()) {
                list.add(new Customer(
                        c.getString(c.getColumnIndexOrThrow("id")),
                        c.getString(c.getColumnIndexOrThrow("name")),
                        c.getString(c.getColumnIndexOrThrow("email")),
                        c.getString(c.getColumnIndexOrThrow("phone")),
                        c.getString(c.getColumnIndexOrThrow("company")),
                        c.getString(c.getColumnIndexOrThrow("city"))
                ));
            }
        } finally {
            c.close();
        }
        return list;
    }

    // ---- Shipments ----
    public void upsertShipment(Shipment s) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("id", s.getId().toUpperCase());
        cv.put("customer_id", s.getCustomerId());
        cv.put("customer_name", s.getCustomerName());
        cv.put("origin_code", s.getOriginCode().toUpperCase());
        cv.put("destination_code", s.getDestinationCode().toUpperCase());
        cv.put("status", s.getStatus());
        cv.put("priority", s.getPriority());
        cv.put("weight_kg", s.getWeightKg());
        cv.put("distance_km", s.getDistanceKm());
        cv.put("route_path", s.getRoutePath());
        cv.put("driver_id", s.getDriverId());
        cv.put("driver_name", s.getDriverName());
        cv.put("description", s.getDescription());
        cv.put("deadline_millis", s.getDeadlineMillis());
        cv.put("created_at_millis", s.getCreatedAtMillis());
        cv.put("updated_at_millis", s.getUpdatedAtMillis());
        db.insertWithOnConflict(TABLE_SHIPMENTS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void deleteShipment(String id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_EVENTS, "shipment_id=?", new String[]{id.toUpperCase()});
        db.delete(TABLE_SHIPMENTS, "id=?", new String[]{id.toUpperCase()});
    }

    public List<Shipment> getAllShipments() {
        List<Shipment> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABLE_SHIPMENTS + " ORDER BY created_at_millis DESC", null);
        try {
            while (c.moveToNext()) {
                list.add(new Shipment(
                        c.getString(c.getColumnIndexOrThrow("id")),
                        c.getString(c.getColumnIndexOrThrow("customer_id")),
                        c.getString(c.getColumnIndexOrThrow("customer_name")),
                        c.getString(c.getColumnIndexOrThrow("origin_code")),
                        c.getString(c.getColumnIndexOrThrow("destination_code")),
                        c.getString(c.getColumnIndexOrThrow("status")),
                        c.getInt(c.getColumnIndexOrThrow("priority")),
                        c.getDouble(c.getColumnIndexOrThrow("weight_kg")),
                        c.getDouble(c.getColumnIndexOrThrow("distance_km")),
                        c.getString(c.getColumnIndexOrThrow("route_path")),
                        c.getString(c.getColumnIndexOrThrow("driver_id")),
                        c.getString(c.getColumnIndexOrThrow("driver_name")),
                        c.getString(c.getColumnIndexOrThrow("description")),
                        c.getLong(c.getColumnIndexOrThrow("deadline_millis")),
                        c.getLong(c.getColumnIndexOrThrow("created_at_millis")),
                        c.getLong(c.getColumnIndexOrThrow("updated_at_millis"))
                ));
            }
        } finally {
            c.close();
        }
        return list;
    }

    // ---- Events (History Linked List backing store) ----
    public long insertEvent(ShipmentEvent e) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("shipment_id", e.getShipmentId().toUpperCase());
        cv.put("status", e.getStatus());
        cv.put("location", e.getLocation());
        cv.put("note", e.getNote());
        cv.put("timestamp_millis", e.getTimestampMillis());
        return db.insert(TABLE_EVENTS, null, cv);
    }

    public List<ShipmentEvent> getEventsForShipment(String shipmentId) {
        List<ShipmentEvent> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT * FROM " + TABLE_EVENTS + " WHERE shipment_id=? ORDER BY timestamp_millis ASC, id ASC",
                new String[]{shipmentId.toUpperCase()});
        try {
            while (c.moveToNext()) {
                list.add(new ShipmentEvent(
                        c.getLong(c.getColumnIndexOrThrow("id")),
                        c.getString(c.getColumnIndexOrThrow("shipment_id")),
                        c.getString(c.getColumnIndexOrThrow("status")),
                        c.getString(c.getColumnIndexOrThrow("location")),
                        c.getString(c.getColumnIndexOrThrow("note")),
                        c.getLong(c.getColumnIndexOrThrow("timestamp_millis"))
                ));
            }
        } finally {
            c.close();
        }
        return list;
    }
}
