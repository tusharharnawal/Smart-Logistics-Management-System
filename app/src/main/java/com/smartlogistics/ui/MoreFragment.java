package com.smartlogistics.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.ChipGroup;
import com.smartlogistics.MainActivity;
import com.smartlogistics.R;
import com.smartlogistics.data.LogisticsRepository;
import com.smartlogistics.model.Customer;
import com.smartlogistics.model.Driver;
import com.smartlogistics.model.Shipment;
import com.smartlogistics.model.Warehouse;
import com.smartlogistics.ui.view.AvlTreeCanvasView;
import com.smartlogistics.ui.view.BarChartView;
import com.smartlogistics.ui.view.DonutChartView;
import com.smartlogistics.ui.view.MinHeapCanvasView;
import com.smartlogistics.util.FormatUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Operations & MCA ADS Visualizer Hub hosting:
 *  - Priority Heap (Min-Heap Priority Queue + Dispatch Urgent + Binary Tree Canvas)
 *  - Warehouses (Inventory capacities & stock updates)
 *  - Drivers (Roster, availability toggle, add driver)
 *  - Customers (Directory & linked shipments)
 *  - Reports (Analytics charts + CSV export/share)
 *  - ADS Lab (Live AVL Tree Canvas + HashMap Buckets + FIFO Dispatch Queue)
 */
public class MoreFragment extends Fragment implements LogisticsRepository.DataChangeListener {

    private LogisticsRepository repo;
    private ChipGroup tabChips;
    private LinearLayout content;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_more, container, false);
        repo = LogisticsRepository.getInstance(requireContext());

        tabChips = v.findViewById(R.id.moreTabChips);
        content = v.findViewById(R.id.moreContentContainer);

        tabChips.setOnCheckedStateChangeListener((group, checkedIds) -> renderSelectedTab());
        renderSelectedTab();
        return v;
    }

    @Override
    public void onStart() {
        super.onStart();
        repo.addListener(this);
        renderSelectedTab();
    }

    @Override
    public void onStop() {
        super.onStop();
        repo.removeListener(this);
    }

    @Override
    public void onDataChanged() {
        if (isAdded()) renderSelectedTab();
    }

    private void renderSelectedTab() {
        content.removeAllViews();
        int id = tabChips.getCheckedChipId();
        if (id == R.id.tabWarehouses) {
            renderWarehouses();
        } else if (id == R.id.tabDrivers) {
            renderDrivers();
        } else if (id == R.id.tabCustomers) {
            renderCustomers();
        } else if (id == R.id.tabReports) {
            renderReports();
        } else if (id == R.id.tabAdsLab) {
            renderAdsLab();
        } else {
            renderPriorityHeap();
        }
    }

    // ---- 1. PRIORITY QUEUE & MIN-HEAP ----
    private void renderPriorityHeap() {
        LinearLayout topCard = addCard();
        addTitle(topCard, "Min-Heap Priority Queue");
        addBody(topCard, "Urgent shipments bubble to index [0] via binary Min-Heap sift-up. "
                + "Ties break by earliest delivery deadline.");

        List<Shipment> heapArray = repo.getPriorityQueue().getHeapArraySnapshot();
        MinHeapCanvasView heapView = new MinHeapCanvasView(requireContext());
        heapView.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, FormatUtils.dp(requireContext(), 210)));
        heapView.setHeapSnapshot(heapArray);
        topCard.addView(heapView);

        StringBuilder arrStr = new StringBuilder("Backing Array: ");
        for (int i = 0; i < heapArray.size(); i++) {
            if (i > 0) arrStr.append(" | ");
            arrStr.append("[").append(i).append("] P").append(heapArray.get(i).getPriority())
                    .append(" ").append(heapArray.get(i).getId());
        }
        addMono(topCard, heapArray.isEmpty() ? "Heap empty" : arrStr.toString());

        MaterialButton btnDispatch = makePrimaryButton("Extract-Min & Dispatch Most Urgent");
        btnDispatch.setOnClickListener(v -> {
            Shipment popped = repo.dispatchNextUrgent();
            if (popped != null) {
                Toast.makeText(requireContext(),
                        "Dispatched " + popped.getId() + " (" + popped.getPriorityLabel() + ")",
                        Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(requireContext(), "Priority Queue is empty!", Toast.LENGTH_SHORT).show();
            }
        });
        topCard.addView(btnDispatch);

        addSectionHeader("Prioritized Dispatch Order (Heap Sort)");
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (Shipment s : repo.getPriorityQueue().getPrioritizedList()) {
            content.addView(UiHelpers.inflateShipmentCard(inflater, s,
                    v -> UiHelpers.showShipmentActionsDialog(requireContext(), repo, s, id -> {
                        if (getActivity() instanceof MainActivity) {
                            ((MainActivity) getActivity()).openTrackingForShipment(id);
                        }
                    })));
        }
    }

    // ---- 2. WAREHOUSES ----
    private void renderWarehouses() {
        addSectionHeader("Warehouse Inventory Hubs (" + repo.getWarehouses().size() + ")");
        for (Warehouse w : repo.getWarehouses()) {
            LinearLayout card = addCard();
            int pct = w.getUtilizationPercent();
            addTitle(card, w.getCode() + " · " + w.getName());
            addBody(card, w.getCity() + "  ·  Manager: " + w.getManagerName() + " (" + w.getPhone() + ")");

            ProgressBar pb = new ProgressBar(requireContext(), null, android.R.attr.progressBarStyleHorizontal);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, FormatUtils.dp(requireContext(), 10));
            lp.topMargin = FormatUtils.dp(requireContext(), 8);
            pb.setLayoutParams(lp);
            pb.setMax(100);
            pb.setProgress(pct);
            int barColor = pct >= 85 ? Color.parseColor("#DC2626")
                    : (pct >= 65 ? Color.parseColor("#D97706") : Color.parseColor("#059669"));
            pb.getProgressDrawable().setTint(barColor);
            card.addView(pb);

            addBody(card, String.format(Locale.getDefault(),
                    "Stock: %,d / %,d units (%d%% utilized)", w.getUsedStock(), w.getCapacity(), pct));

            MaterialButton btnUpdate = makeOutlinedButton("Update Stock Level");
            btnUpdate.setOnClickListener(v -> showUpdateStockDialog(w));
            card.addView(btnUpdate);
        }
    }

    private void showUpdateStockDialog(Warehouse w) {
        EditText et = new EditText(requireContext());
        et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        et.setText(String.valueOf(w.getUsedStock()));
        et.setPadding(40, 24, 40, 24);
        new AlertDialog.Builder(requireContext())
                .setTitle("Update Stock · " + w.getCode())
                .setMessage("Max capacity: " + w.getCapacity() + " units")
                .setView(et)
                .setPositiveButton("Save", (d, which) -> {
                    try {
                        int val = Integer.parseInt(et.getText().toString().trim());
                        w.setUsedStock(Math.max(0, Math.min(w.getCapacity(), val)));
                        repo.addOrUpdateWarehouse(w);
                        Toast.makeText(requireContext(), "Updated " + w.getCode() + " inventory", Toast.LENGTH_SHORT).show();
                    } catch (Exception ignored) {}
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ---- 3. DRIVERS ----
    private void renderDrivers() {
        MaterialButton btnAdd = makePrimaryButton("+ Add New Driver");
        btnAdd.setOnClickListener(v -> showAddDriverDialog());
        content.addView(btnAdd);

        addSectionHeader("Fleet Drivers (" + repo.getDrivers().size() + ")");
        for (Driver d : repo.getDrivers()) {
            LinearLayout card = addCard();
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            TextView tvName = new TextView(requireContext());
            tvName.setText(d.getName());
            tvName.setTextSize(15f);
            tvName.setTypeface(null, Typeface.BOLD);
            tvName.setTextColor(Color.parseColor("#0F172A"));
            tvName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(tvName);

            TextView badge = new TextView(requireContext());
            badge.setText(d.getStatus().replace('_', ' '));
            badge.setTextSize(10f);
            badge.setTypeface(null, Typeface.BOLD);
            badge.setPadding(FormatUtils.dp(requireContext(), 9), FormatUtils.dp(requireContext(), 3),
                    FormatUtils.dp(requireContext(), 9), FormatUtils.dp(requireContext(), 3));
            badge.setTextColor(FormatUtils.driverStatusColor(d.getStatus()));
            badge.setBackground(UiHelpers.makePill(FormatUtils.driverStatusBgColor(d.getStatus())));
            row.addView(badge);
            card.addView(row);

            addBody(card, String.format(Locale.getDefault(),
                    "%s · %s (%s)\nCity: %s · Phone: %s · Completed: %d deliveries",
                    d.getId(), d.getVehicleType(), d.getVehicleNumber(),
                    d.getCurrentCity(), d.getPhone(), d.getCompletedDeliveries()));

            MaterialButton btnStatus = makeOutlinedButton("Change Availability");
            btnStatus.setOnClickListener(v -> {
                String[] opts = {Driver.STATUS_AVAILABLE, Driver.STATUS_ON_DELIVERY, Driver.STATUS_OFF_DUTY};
                new AlertDialog.Builder(requireContext())
                        .setTitle("Status for " + d.getName())
                        .setItems(opts, (dlg, which) -> repo.updateDriverStatus(d, opts[which]))
                        .show();
            });
            card.addView(btnStatus);
        }
    }

    private void showAddDriverDialog() {
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(44, 24, 44, 8);
        EditText etName = addDialogInput(box, "Driver Name");
        EditText etPhone = addDialogInput(box, "Phone Number");
        EditText etVeh = addDialogInput(box, "Vehicle Number (e.g. KA-01-XY-1234)");
        EditText etType = addDialogInput(box, "Vehicle Type (e.g. Express Van)");
        EditText etCity = addDialogInput(box, "Base City Code (e.g. BLR)");

        new AlertDialog.Builder(requireContext())
                .setTitle("Add Driver")
                .setView(box)
                .setPositiveButton("Add", (d, w) -> {
                    String name = etName.getText().toString().trim();
                    if (name.isEmpty()) return;
                    repo.addDriver(name, etPhone.getText().toString().trim(),
                            etVeh.getText().toString().trim(), etType.getText().toString().trim(),
                            etCity.getText().toString().trim().toUpperCase());
                    Toast.makeText(requireContext(), "Added driver " + name, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ---- 4. CUSTOMERS ----
    private void renderCustomers() {
        MaterialButton btnAdd = makePrimaryButton("+ Add New Customer");
        btnAdd.setOnClickListener(v -> showAddCustomerDialog());
        content.addView(btnAdd);

        addSectionHeader("Customers (" + repo.getCustomers().size() + ")");
        for (Customer c : repo.getCustomers()) {
            LinearLayout card = addCard();
            List<Shipment> orders = repo.getShipmentsForCustomer(c.getId());
            addTitle(card, c.getName() + " · " + c.getCompany());
            addBody(card, String.format(Locale.getDefault(),
                    "%s · %s\n%s · %s\nTotal Shipments: %d",
                    c.getId(), c.getCity(), c.getEmail(), c.getPhone(), orders.size()));
            if (!orders.isEmpty()) {
                StringBuilder ids = new StringBuilder("Orders: ");
                for (int i = 0; i < orders.size(); i++) {
                    if (i > 0) ids.append(", ");
                    ids.append(orders.get(i).getId());
                }
                addMono(card, ids.toString());
            }
        }
    }

    private void showAddCustomerDialog() {
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(44, 24, 44, 8);
        EditText etName = addDialogInput(box, "Contact Name");
        EditText etCompany = addDialogInput(box, "Company Name");
        EditText etEmail = addDialogInput(box, "Email");
        EditText etPhone = addDialogInput(box, "Phone");
        EditText etCity = addDialogInput(box, "City");

        new AlertDialog.Builder(requireContext())
                .setTitle("Add Customer")
                .setView(box)
                .setPositiveButton("Add", (d, w) -> {
                    String name = etName.getText().toString().trim();
                    if (name.isEmpty()) return;
                    repo.addCustomer(name, etEmail.getText().toString().trim(),
                            etPhone.getText().toString().trim(),
                            etCompany.getText().toString().trim(),
                            etCity.getText().toString().trim());
                    Toast.makeText(requireContext(), "Added customer " + name, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ---- 5. REPORTS & ANALYTICS ----
    private void renderReports() {
        LinearLayout summaryCard = addCard();
        addTitle(summaryCard, "Executive Logistics Report");
        int total = repo.getShipmentHashMap().size();
        int delivered = repo.countByStatus(Shipment.STATUS_DELIVERED);
        int rate = total == 0 ? 0 : Math.round((delivered * 100f) / total);
        addBody(summaryCard, String.format(Locale.getDefault(),
                "Total Shipments: %d\nCompleted Deliveries: %d (%d%% completion rate)\n" +
                "Total Network Distance: %s\nActive Hubs: %d  ·  Highway Edges: %d\n" +
                "Available Drivers: %d / %d",
                total, delivered, rate, FormatUtils.formatDistance(repo.getTotalDistanceKm()),
                repo.getWarehouses().size(), repo.getRouteEdges().size(),
                repo.countAvailableDrivers(), repo.getDrivers().size()));

        MaterialButton btnShare = makePrimaryButton("Export & Share CSV Report");
        btnShare.setOnClickListener(v -> {
            String csv = repo.buildCsvReport();
            Intent sendIntent = new Intent(Intent.ACTION_SEND);
            sendIntent.setType("text/plain");
            sendIntent.putExtra(Intent.EXTRA_SUBJECT, "Smart Logistics Shipment Report (CSV)");
            sendIntent.putExtra(Intent.EXTRA_TEXT, csv);
            startActivity(Intent.createChooser(sendIntent, "Share CSV Report"));
        });
        summaryCard.addView(btnShare);

        LinearLayout whCard = addCard();
        addTitle(whCard, "Warehouse Utilization (%)");
        BarChartView whChart = new BarChartView(requireContext());
        whChart.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, FormatUtils.dp(requireContext(), 190)));
        List<BarChartView.BarEntry> bars = new ArrayList<>();
        for (Warehouse w : repo.getWarehouses()) {
            int p = w.getUtilizationPercent();
            int col = p >= 85 ? Color.parseColor("#DC2626")
                    : (p >= 65 ? Color.parseColor("#D97706") : Color.parseColor("#2563EB"));
            bars.add(new BarChartView.BarEntry(w.getCode(), p, col));
        }
        whChart.setData(bars, "%");
        whCard.addView(whChart);

        LinearLayout statusCard = addCard();
        addTitle(statusCard, "Delivery Completion Split");
        DonutChartView donut = new DonutChartView(requireContext());
        donut.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, FormatUtils.dp(requireContext(), 160)));
        List<DonutChartView.Slice> slices = new ArrayList<>();
        slices.add(new DonutChartView.Slice("Delivered", delivered, Color.parseColor("#059669")));
        slices.add(new DonutChartView.Slice("Active", total - delivered, Color.parseColor("#2563EB")));
        donut.setData(slices, rate + "%", "Done");
        statusCard.addView(donut);
    }

    // ---- 6. MCA ADS VISUALIZER LAB ----
    private void renderAdsLab() {
        // AVL Tree Card
        LinearLayout avlCard = addCard();
        addTitle(avlCard, "1. Self-Balancing AVL Tree");
        addBody(avlCard, String.format(Locale.getDefault(),
                "Nodes: %d  ·  Height: %d  ·  Sorted In-Order O(n) / Search O(log n)",
                repo.getAvlTree().size(), repo.getAvlTree().getHeight()));

        AvlTreeCanvasView avlView = new AvlTreeCanvasView(requireContext());
        avlView.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, FormatUtils.dp(requireContext(), 230)));
        avlView.setAvlTree(repo.getAvlTree());
        avlCard.addView(avlView);

        StringBuilder rotText = new StringBuilder("Rotation Log (LL / RR / LR / RL):\n");
        List<String> rotLog = repo.getAvlTree().getRotationLog();
        if (rotLog.isEmpty()) {
            rotText.append("(No rotations recorded yet)");
        } else {
            int start = Math.max(0, rotLog.size() - 6);
            for (int i = start; i < rotLog.size(); i++) {
                rotText.append("• ").append(rotLog.get(i)).append("\n");
            }
        }
        addMono(avlCard, rotText.toString().trim());

        // HashMap Buckets Card
        LinearLayout hmCard = addCard();
        addTitle(hmCard, "2. Custom HashMap (Separate Chaining)");
        addBody(hmCard, String.format(Locale.getDefault(),
                "Size: %d  ·  Capacity: %d  ·  Load Factor: %.2f  ·  Collisions: %d  ·  Resizes: %d",
                repo.getShipmentHashMap().size(),
                repo.getShipmentHashMap().getCapacity(),
                repo.getShipmentHashMap().getLoadFactor(),
                repo.getShipmentHashMap().getCollisions(),
                repo.getShipmentHashMap().getResizeCount()));

        StringBuilder bucketsSb = new StringBuilder();
        List<List<String>> buckets = repo.getShipmentHashMap().getBucketChainsSnapshot();
        for (int i = 0; i < buckets.size(); i++) {
            List<String> chain = buckets.get(i);
            bucketsSb.append(String.format(Locale.getDefault(), "[%02d] -> ", i));
            if (chain.isEmpty()) {
                bucketsSb.append("NULL");
            } else {
                for (int j = 0; j < chain.size(); j++) {
                    bucketsSb.append(chain.get(j)).append(" -> ");
                }
                bucketsSb.append("NULL");
            }
            if (i < buckets.size() - 1) bucketsSb.append("\n");
        }
        addMono(hmCard, bucketsSb.toString());

        // FIFO Dispatch Queue Card
        LinearLayout qCard = addCard();
        addTitle(qCard, "3. FIFO Dispatch Queue (Linked Nodes)");
        List<Shipment> qList = repo.getDispatchQueue().toList();
        if (qList.isEmpty()) {
            addMono(qCard, "FRONT -> NULL (Queue empty)");
        } else {
            StringBuilder qSb = new StringBuilder("FRONT -> ");
            for (Shipment s : qList) {
                qSb.append("[").append(s.getId()).append("] -> ");
            }
            qSb.append("REAR (NULL)");
            addMono(qCard, qSb.toString());
        }
    }

    // ---- Small UI Builder Helpers ----
    private LinearLayout addCard() {
        MaterialCardView card = new MaterialCardView(requireContext());
        card.setCardBackgroundColor(Color.WHITE);
        card.setRadius(FormatUtils.dp(requireContext(), 14));
        card.setCardElevation(FormatUtils.dp(requireContext(), 1));
        card.setStrokeColor(Color.parseColor("#E2E8F0"));
        card.setStrokeWidth(FormatUtils.dp(requireContext(), 1));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.bottomMargin = FormatUtils.dp(requireContext(), 12);
        card.setLayoutParams(cardLp);

        LinearLayout inner = new LinearLayout(requireContext());
        inner.setOrientation(LinearLayout.VERTICAL);
        int pad = FormatUtils.dp(requireContext(), 14);
        inner.setPadding(pad, pad, pad, pad);
        card.addView(inner);
        content.addView(card);
        return inner;
    }

    private void addSectionHeader(String text) {
        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextSize(14.5f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(Color.parseColor("#0F172A"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = FormatUtils.dp(requireContext(), 6);
        lp.bottomMargin = FormatUtils.dp(requireContext(), 8);
        tv.setLayoutParams(lp);
        content.addView(tv);
    }

    private void addTitle(LinearLayout parent, String text) {
        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextSize(15f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(Color.parseColor("#0F172A"));
        parent.addView(tv);
    }

    private void addBody(LinearLayout parent, String text) {
        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextSize(12.2f);
        tv.setTextColor(Color.parseColor("#475569"));
        tv.setLineSpacing(4f, 1f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = FormatUtils.dp(requireContext(), 4);
        tv.setLayoutParams(lp);
        parent.addView(tv);
    }

    private void addMono(LinearLayout parent, String text) {
        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextSize(10.5f);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextColor(Color.parseColor("#1E293B"));
        tv.setBackgroundColor(Color.parseColor("#F8FAFC"));
        int p = FormatUtils.dp(requireContext(), 10);
        tv.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = FormatUtils.dp(requireContext(), 8);
        tv.setLayoutParams(lp);
        parent.addView(tv);
    }

    private MaterialButton makePrimaryButton(String text) {
        MaterialButton b = new MaterialButton(requireContext());
        b.setText(text);
        b.setAllCaps(false);
        b.setCornerRadius(FormatUtils.dp(requireContext(), 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = FormatUtils.dp(requireContext(), 10);
        lp.bottomMargin = FormatUtils.dp(requireContext(), 4);
        b.setLayoutParams(lp);
        return b;
    }

    private MaterialButton makeOutlinedButton(String text) {
        MaterialButton b = new MaterialButton(requireContext(), null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        b.setText(text);
        b.setAllCaps(false);
        b.setCornerRadius(FormatUtils.dp(requireContext(), 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = FormatUtils.dp(requireContext(), 8);
        b.setLayoutParams(lp);
        return b;
    }

    private EditText addDialogInput(LinearLayout box, String hint) {
        EditText et = new EditText(requireContext());
        et.setHint(hint);
        box.addView(et);
        return et;
    }
}
