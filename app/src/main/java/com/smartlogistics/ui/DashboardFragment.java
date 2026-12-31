package com.smartlogistics.ui;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.smartlogistics.MainActivity;
import com.smartlogistics.R;
import com.smartlogistics.data.LogisticsRepository;
import com.smartlogistics.model.Shipment;
import com.smartlogistics.ui.view.BarChartView;
import com.smartlogistics.ui.view.DonutChartView;
import com.smartlogistics.util.FormatUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DashboardFragment extends Fragment implements LogisticsRepository.DataChangeListener {

    private LogisticsRepository repo;
    private TextView kpiTotal, kpiTransit, kpiDelivered, kpiUrgent, kpiDistance, kpiDrivers, tvDsTelemetry;
    private BarChartView chartStatus;
    private DonutChartView chartPriority;
    private LinearLayout recentContainer;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_dashboard, container, false);
        repo = LogisticsRepository.getInstance(requireContext());

        kpiTotal = v.findViewById(R.id.kpiTotal);
        kpiTransit = v.findViewById(R.id.kpiTransit);
        kpiDelivered = v.findViewById(R.id.kpiDelivered);
        kpiUrgent = v.findViewById(R.id.kpiUrgent);
        kpiDistance = v.findViewById(R.id.kpiDistance);
        kpiDrivers = v.findViewById(R.id.kpiDrivers);
        tvDsTelemetry = v.findViewById(R.id.tvDsTelemetry);
        chartStatus = v.findViewById(R.id.chartStatus);
        chartPriority = v.findViewById(R.id.chartPriority);
        recentContainer = v.findViewById(R.id.recentShipmentsContainer);

        v.findViewById(R.id.btnQuickCreate).setOnClickListener(view ->
                UiHelpers.showCreateShipmentDialog(requireContext(), repo));

        v.findViewById(R.id.btnQuickDispatch).setOnClickListener(view -> {
            Shipment popped = repo.dispatchNextUrgent();
            if (popped != null) {
                Toast.makeText(requireContext(),
                        "Dispatched urgent " + popped.getId() + " (" + popped.getPriorityLabel() + ")",
                        Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(requireContext(), "No pending shipments in Min-Heap", Toast.LENGTH_SHORT).show();
            }
        });

        bindDashboard();
        return v;
    }

    @Override
    public void onStart() {
        super.onStart();
        repo.addListener(this);
        bindDashboard();
    }

    @Override
    public void onStop() {
        super.onStop();
        repo.removeListener(this);
    }

    @Override
    public void onDataChanged() {
        if (isAdded()) bindDashboard();
    }

    private void bindDashboard() {
        int total = repo.getShipmentHashMap().size();
        int pending = repo.countByStatus(Shipment.STATUS_PENDING);
        int scheduled = repo.countByStatus(Shipment.STATUS_SCHEDULED);
        int transit = repo.countByStatus(Shipment.STATUS_IN_TRANSIT);
        int out = repo.countByStatus(Shipment.STATUS_OUT_FOR_DELIVERY);
        int delivered = repo.countByStatus(Shipment.STATUS_DELIVERED);
        int urgentCount = repo.getPriorityQueue().size();

        kpiTotal.setText(String.valueOf(total));
        kpiTransit.setText(String.valueOf(transit + out));
        kpiDelivered.setText(String.valueOf(delivered));
        kpiUrgent.setText(String.valueOf(urgentCount));
        kpiDistance.setText(FormatUtils.formatDistance(repo.getTotalDistanceKm()) + " total");
        kpiDrivers.setText(repo.countAvailableDrivers() + " drivers free");

        // Status Bar Chart
        List<BarChartView.BarEntry> bars = new ArrayList<>();
        bars.add(new BarChartView.BarEntry("Pending", pending, Color.parseColor("#DC2626")));
        bars.add(new BarChartView.BarEntry("Sched.", scheduled, Color.parseColor("#D97706")));
        bars.add(new BarChartView.BarEntry("Transit", transit, Color.parseColor("#2563EB")));
        bars.add(new BarChartView.BarEntry("Out", out, Color.parseColor("#7C3AED")));
        bars.add(new BarChartView.BarEntry("Done", delivered, Color.parseColor("#059669")));
        chartStatus.setData(bars, "");

        // Priority Donut Chart
        List<DonutChartView.Slice> slices = new ArrayList<>();
        slices.add(new DonutChartView.Slice("Critical P1", repo.countByPriority(1), Color.parseColor("#DC2626")));
        slices.add(new DonutChartView.Slice("High P2", repo.countByPriority(2), Color.parseColor("#EA580C")));
        slices.add(new DonutChartView.Slice("Medium P3", repo.countByPriority(3), Color.parseColor("#2563EB")));
        slices.add(new DonutChartView.Slice("Low P4", repo.countByPriority(4), Color.parseColor("#059669")));
        chartPriority.setData(slices, String.valueOf(total), "Shipments");

        // Live DS Telemetry
        String telemetry = String.format(Locale.getDefault(),
                "• Graph (Dijkstra): %d hubs, %d highway edges\n" +
                "• HashMap: %d/%d buckets used, load=%.2f, collisions=%d\n" +
                "• AVL Tree: %d sorted nodes, height=%d, rotations=%d\n" +
                "• Min-Heap PQ: %d active, sift ops=%d\n" +
                "• FIFO Dispatch Queue: %d awaiting dispatch",
                repo.getGraph().getVertexCount(),
                repo.getGraph().getEdgeCount(),
                repo.getShipmentHashMap().getOccupiedBuckets(),
                repo.getShipmentHashMap().getCapacity(),
                repo.getShipmentHashMap().getLoadFactor(),
                repo.getShipmentHashMap().getCollisions(),
                repo.getAvlTree().size(),
                repo.getAvlTree().getHeight(),
                repo.getAvlTree().getRotationLog().size(),
                repo.getPriorityQueue().size(),
                repo.getPriorityQueue().getTotalSiftOps(),
                repo.getDispatchQueue().size()
        );
        tvDsTelemetry.setText(telemetry);

        // Next 3 urgent shipments from Min-Heap
        recentContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        List<Shipment> topUrgent = repo.getPriorityQueue().getPrioritizedList();
        int limit = Math.min(3, topUrgent.size());
        if (limit == 0) {
            TextView tv = new TextView(requireContext());
            tv.setText("All shipments delivered!");
            tv.setPadding(8, 12, 8, 12);
            recentContainer.addView(tv);
        } else {
            for (int i = 0; i < limit; i++) {
                Shipment s = topUrgent.get(i);
                View card = UiHelpers.inflateShipmentCard(inflater, s,
                        v -> UiHelpers.showShipmentActionsDialog(requireContext(), repo, s, id -> {
                            if (getActivity() instanceof MainActivity) {
                                ((MainActivity) getActivity()).openTrackingForShipment(id);
                            }
                        }));
                recentContainer.addView(card);
            }
        }
    }
}
