package com.smartlogistics.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.smartlogistics.MainActivity;
import com.smartlogistics.R;
import com.smartlogistics.data.LogisticsRepository;
import com.smartlogistics.ds.ShipmentHashMap;
import com.smartlogistics.model.Shipment;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ShipmentsFragment extends Fragment implements LogisticsRepository.DataChangeListener {

    private LogisticsRepository repo;
    private TextInputEditText etSearch;
    private TextView tvLookupStats;
    private ChipGroup chipGroup;
    private LinearLayout listContainer;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_shipments, container, false);
        repo = LogisticsRepository.getInstance(requireContext());

        etSearch = v.findViewById(R.id.etSearchShipment);
        tvLookupStats = v.findViewById(R.id.tvLookupStats);
        chipGroup = v.findViewById(R.id.chipGroupFilters);
        listContainer = v.findViewById(R.id.shipmentListContainer);

        v.findViewById(R.id.fabAddShipment).setOnClickListener(view ->
                UiHelpers.showCreateShipmentDialog(requireContext(), repo));

        v.findViewById(R.id.btnHashLookup).setOnClickListener(view -> runExactHashLookup());

        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> renderList());

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderList();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        renderList();
        return v;
    }

    @Override
    public void onStart() {
        super.onStart();
        repo.addListener(this);
        renderList();
    }

    @Override
    public void onStop() {
        super.onStop();
        repo.removeListener(this);
    }

    @Override
    public void onDataChanged() {
        if (isAdded()) renderList();
    }

    private void runExactHashLookup() {
        String query = etSearch.getText() == null ? "" : etSearch.getText().toString().trim().toUpperCase();
        if (query.isEmpty()) {
            tvLookupStats.setText("Enter a shipment ID (e.g. SHP-1001) for O(1) HashMap lookup.");
            return;
        }
        ShipmentHashMap.LookupResult res = repo.findShipmentFast(query);
        listContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        if (res.shipment != null) {
            tvLookupStats.setText(String.format(Locale.getDefault(),
                    "FOUND via HashMap: bucket[%d], chain steps=%d, time=%d µs (avg O(1))",
                    res.bucketIndex, res.steps, res.elapsedMicros));
            listContainer.addView(UiHelpers.inflateShipmentCard(inflater, res.shipment,
                    view -> openActions(res.shipment)));
        } else {
            tvLookupStats.setText(String.format(Locale.getDefault(),
                    "NOT FOUND in HashMap bucket[%d] (%d steps, %d µs)",
                    res.bucketIndex, res.steps, res.elapsedMicros));
            renderEmpty("No shipment with exact ID: " + query);
        }
    }

    private void renderList() {
        String q = etSearch.getText() == null ? "" : etSearch.getText().toString().trim().toLowerCase(Locale.getDefault());
        int checkedId = chipGroup.getCheckedChipId();

        List<Shipment> source;
        if (checkedId == R.id.chipPriority) {
            source = repo.getPriorityQueue().getPrioritizedList();
            tvLookupStats.setText("Ordering: Min-Heap Priority Queue (" + source.size() + " active)");
        } else {
            source = repo.getAllShipmentsSortedByAvl();
            tvLookupStats.setText("Ordering: AVL Tree In-Order (" + source.size() + " nodes, height="
                    + repo.getAvlTree().getHeight() + ")");
        }

        List<Shipment> filtered = new ArrayList<>();
        for (Shipment s : source) {
            if (checkedId == R.id.chipPending && !Shipment.STATUS_PENDING.equals(s.getStatus())) continue;
            if (checkedId == R.id.chipTransit && !Shipment.STATUS_IN_TRANSIT.equals(s.getStatus())
                    && !Shipment.STATUS_OUT_FOR_DELIVERY.equals(s.getStatus())) continue;
            if (checkedId == R.id.chipDelivered && !Shipment.STATUS_DELIVERED.equals(s.getStatus())) continue;

            if (!q.isEmpty()) {
                boolean match = s.getId().toLowerCase(Locale.getDefault()).contains(q)
                        || s.getCustomerName().toLowerCase(Locale.getDefault()).contains(q)
                        || s.getOriginCode().toLowerCase(Locale.getDefault()).contains(q)
                        || s.getDestinationCode().toLowerCase(Locale.getDefault()).contains(q)
                        || s.getRoutePath().toLowerCase(Locale.getDefault()).contains(q);
                if (!match) continue;
            }
            filtered.add(s);
        }

        listContainer.removeAllViews();
        if (filtered.isEmpty()) {
            renderEmpty("No shipments match your filter.");
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (Shipment s : filtered) {
            listContainer.addView(UiHelpers.inflateShipmentCard(inflater, s,
                    view -> openActions(s)));
        }
    }

    private void openActions(Shipment s) {
        UiHelpers.showShipmentActionsDialog(requireContext(), repo, s, id -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openTrackingForShipment(id);
            }
        });
    }

    private void renderEmpty(String msg) {
        TextView tv = new TextView(requireContext());
        tv.setText(msg);
        tv.setPadding(24, 48, 24, 48);
        tv.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        listContainer.addView(tv);
    }
}
