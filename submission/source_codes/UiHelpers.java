package com.smartlogistics.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.smartlogistics.R;
import com.smartlogistics.data.LogisticsRepository;
import com.smartlogistics.model.Customer;
import com.smartlogistics.model.Driver;
import com.smartlogistics.model.Shipment;
import com.smartlogistics.model.Warehouse;
import com.smartlogistics.util.FormatUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared UI helpers for rendering styled shipment cards and presenting
 * shipment creation / management dialogs across fragments.
 */
public class UiHelpers {

    public interface OnTrackRequestedListener {
        void onTrackShipment(String shipmentId);
    }

    public static View inflateShipmentCard(LayoutInflater inflater, Shipment s,
                                           View.OnClickListener onClick) {
        View card = inflater.inflate(R.layout.item_shipment, null, false);
        TextView tvId = card.findViewById(R.id.tvShipmentId);
        TextView tvPriority = card.findViewById(R.id.tvPriorityBadge);
        TextView tvStatus = card.findViewById(R.id.tvStatusBadge);
        TextView tvRoute = card.findViewById(R.id.tvRoutePath);
        TextView tvMeta = card.findViewById(R.id.tvMetaLine);
        TextView tvDriver = card.findViewById(R.id.tvDriverLine);

        tvId.setText(s.getId());
        tvPriority.setText(s.getPriorityLabel());
        tvPriority.setTextColor(FormatUtils.priorityColor(s.getPriority()));
        tvPriority.setBackground(makePill(FormatUtils.priorityBgColor(s.getPriority())));

        tvStatus.setText(Shipment.statusLabelFor(s.getStatus()).toUpperCase());
        tvStatus.setTextColor(FormatUtils.statusColor(s.getStatus()));
        tvStatus.setBackground(makePill(FormatUtils.statusBgColor(s.getStatus())));

        tvRoute.setText(s.getRoutePath());
        tvMeta.setText(String.format("%s · %.0f km · %.1f kg",
                s.getCustomerName(), s.getDistanceKm(), s.getWeightKg()));
        tvDriver.setText("Driver: " + (s.getDriverName() == null ? "Unassigned" : s.getDriverName())
                + " · " + s.getDescription());

        card.setOnClickListener(onClick);
        return card;
    }

    public static GradientDrawable makePill(int color) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(color);
        gd.setCornerRadius(999f);
        return gd;
    }

    public static void showCreateShipmentDialog(Context context, LogisticsRepository repo) {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_create_shipment, null, false);

        Spinner spCustomer = view.findViewById(R.id.dlgSpCustomer);
        Spinner spOrigin = view.findViewById(R.id.dlgSpOrigin);
        Spinner spDest = view.findViewById(R.id.dlgSpDest);
        Spinner spPriority = view.findViewById(R.id.dlgSpPriority);
        Spinner spDriver = view.findViewById(R.id.dlgSpDriver);
        EditText etWeight = view.findViewById(R.id.dlgEtWeight);
        EditText etDeadline = view.findViewById(R.id.dlgEtDeadline);
        EditText etDesc = view.findViewById(R.id.dlgEtDesc);

        List<Customer> customers = repo.getCustomers();
        spCustomer.setAdapter(new ArrayAdapter<>(context, android.R.layout.simple_spinner_dropdown_item, customers));

        List<Warehouse> warehouses = repo.getWarehouses();
        ArrayAdapter<Warehouse> whAdapter = new ArrayAdapter<>(context, android.R.layout.simple_spinner_dropdown_item, warehouses);
        spOrigin.setAdapter(whAdapter);
        spDest.setAdapter(whAdapter);
        if (warehouses.size() > 1) spDest.setSelection(1);

        String[] priorities = {"CRITICAL (P1 - Highest)", "HIGH (P2)", "MEDIUM (P3)", "LOW (P4)"};
        spPriority.setAdapter(new ArrayAdapter<>(context, android.R.layout.simple_spinner_dropdown_item, priorities));

        List<String> driverLabels = new ArrayList<>();
        driverLabels.add("Unassigned (Assign later)");
        List<Driver> drivers = repo.getDrivers();
        for (Driver d : drivers) {
            driverLabels.add(d.toString());
        }
        spDriver.setAdapter(new ArrayAdapter<>(context, android.R.layout.simple_spinner_dropdown_item, driverLabels));

        new AlertDialog.Builder(context)
                .setTitle("Create New Shipment")
                .setView(view)
                .setPositiveButton("Create & Optimize Route", (dialog, which) -> {
                    if (warehouses.isEmpty() || customers.isEmpty()) return;
                    Warehouse orig = (Warehouse) spOrigin.getSelectedItem();
                    Warehouse dest = (Warehouse) spDest.getSelectedItem();
                    if (orig.getCode().equals(dest.getCode())) {
                        Toast.makeText(context, "Origin and destination must differ", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Customer cust = (Customer) spCustomer.getSelectedItem();
                    int priority = spPriority.getSelectedItemPosition() + 1;
                    int drvPos = spDriver.getSelectedItemPosition();
                    Driver driver = (drvPos > 0) ? drivers.get(drvPos - 1) : null;

                    double weight = 100;
                    int deadlineHrs = 24;
                    try { weight = Double.parseDouble(etWeight.getText().toString().trim()); } catch (Exception ignored) {}
                    try { deadlineHrs = Integer.parseInt(etDeadline.getText().toString().trim()); } catch (Exception ignored) {}
                    String desc = etDesc.getText().toString().trim();
                    if (desc.isEmpty()) desc = "General freight";

                    Shipment created = repo.createShipment(cust, orig.getCode(), dest.getCode(),
                            priority, Math.max(1, weight), desc, driver, Math.max(1, deadlineHrs));
                    Toast.makeText(context,
                            "Created " + created.getId() + " (" + created.getRoutePath() + ")",
                            Toast.LENGTH_LONG).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    public static void showShipmentActionsDialog(Context context, LogisticsRepository repo,
                                                 Shipment s, OnTrackRequestedListener trackListener) {
        String[] options = {
                "Track Timeline (Linked List)",
                "Update Status",
                "Assign Driver",
                "Change Priority (Min-Heap)",
                "Delete Shipment"
        };

        new AlertDialog.Builder(context)
                .setTitle(s.getId() + " · " + s.getOriginCode() + " -> " + s.getDestinationCode())
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            if (trackListener != null) trackListener.onTrackShipment(s.getId());
                            break;
                        case 1:
                            showUpdateStatusDialog(context, repo, s);
                            break;
                        case 2:
                            showAssignDriverDialog(context, repo, s);
                            break;
                        case 3:
                            showUpdatePriorityDialog(context, repo, s);
                            break;
                        case 4:
                            new AlertDialog.Builder(context)
                                    .setTitle("Delete " + s.getId() + "?")
                                    .setMessage("Removes shipment from SQLite, HashMap, AVL Tree, Min-Heap, and History Linked List.")
                                    .setPositiveButton("Delete", (d, w) -> {
                                        repo.deleteShipment(s.getId());
                                        Toast.makeText(context, "Deleted " + s.getId(), Toast.LENGTH_SHORT).show();
                                    })
                                    .setNegativeButton("Cancel", null)
                                    .show();
                            break;
                    }
                })
                .show();
    }

    private static void showUpdateStatusDialog(Context context, LogisticsRepository repo, Shipment s) {
        String[] statuses = {
                Shipment.STATUS_PENDING,
                Shipment.STATUS_SCHEDULED,
                Shipment.STATUS_IN_TRANSIT,
                Shipment.STATUS_OUT_FOR_DELIVERY,
                Shipment.STATUS_DELIVERED
        };
        new AlertDialog.Builder(context)
                .setTitle("Set Status for " + s.getId())
                .setItems(statuses, (d, which) -> {
                    String newSt = statuses[which];
                    String loc = Shipment.STATUS_DELIVERED.equals(newSt)
                            || Shipment.STATUS_OUT_FOR_DELIVERY.equals(newSt)
                            ? s.getDestinationCode() : s.getOriginCode();
                    repo.updateShipmentStatus(s.getId(), newSt, loc,
                            "Status manually updated to " + Shipment.statusLabelFor(newSt));
                    Toast.makeText(context, s.getId() + " -> " + Shipment.statusLabelFor(newSt), Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private static void showAssignDriverDialog(Context context, LogisticsRepository repo, Shipment s) {
        List<Driver> drivers = repo.getDrivers();
        String[] names = new String[drivers.size()];
        for (int i = 0; i < drivers.size(); i++) {
            names[i] = drivers.get(i).toString() + " · " + drivers.get(i).getCurrentCity();
        }
        new AlertDialog.Builder(context)
                .setTitle("Assign Driver to " + s.getId())
                .setItems(names, (d, which) -> {
                    Driver chosen = drivers.get(which);
                    repo.assignDriverToShipment(s.getId(), chosen);
                    Toast.makeText(context, "Assigned " + chosen.getName(), Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private static void showUpdatePriorityDialog(Context context, LogisticsRepository repo, Shipment s) {
        String[] labels = {"CRITICAL (P1)", "HIGH (P2)", "MEDIUM (P3)", "LOW (P4)"};
        new AlertDialog.Builder(context)
                .setTitle("Set Priority for " + s.getId())
                .setItems(labels, (d, which) -> {
                    repo.updateShipmentPriority(s.getId(), which + 1);
                    Toast.makeText(context, "Re-heapified with " + labels[which], Toast.LENGTH_SHORT).show();
                })
                .show();
    }
}
