package com.smartlogistics.ui;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.smartlogistics.R;
import com.smartlogistics.data.LogisticsRepository;
import com.smartlogistics.ds.WeightedGraph;
import com.smartlogistics.model.Warehouse;
import com.smartlogistics.ui.view.RouteGraphView;
import com.smartlogistics.util.FormatUtils;

import java.util.List;
import java.util.Locale;

public class RoutesFragment extends Fragment implements LogisticsRepository.DataChangeListener {

    private LogisticsRepository repo;
    private RouteGraphView graphView;
    private Spinner spOrigin, spDest;
    private TextView tvGraphStats, tvRoutePath, tvRouteMetrics, tvTrace;
    private List<Warehouse> hubs;
    private boolean nextTapSetsOrigin = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_routes, container, false);
        repo = LogisticsRepository.getInstance(requireContext());

        graphView = v.findViewById(R.id.routeGraphView);
        spOrigin = v.findViewById(R.id.spOrigin);
        spDest = v.findViewById(R.id.spDestination);
        tvGraphStats = v.findViewById(R.id.tvGraphStats);
        tvRoutePath = v.findViewById(R.id.tvRoutePath);
        tvRouteMetrics = v.findViewById(R.id.tvRouteMetrics);
        tvTrace = v.findViewById(R.id.tvDijkstraTrace);

        refreshGraphAndSpinners();

        graphView.setOnNodeClickListener(code -> {
            int pos = findHubIndex(code);
            if (pos < 0) return;
            if (nextTapSetsOrigin) {
                spOrigin.setSelection(pos);
                Toast.makeText(requireContext(), "Origin set to " + code, Toast.LENGTH_SHORT).show();
            } else {
                spDest.setSelection(pos);
                Toast.makeText(requireContext(), "Destination set to " + code, Toast.LENGTH_SHORT).show();
            }
            nextTapSetsOrigin = !nextTapSetsOrigin;
            runDijkstra();
        });

        v.findViewById(R.id.btnFindRoute).setOnClickListener(view -> runDijkstra());
        v.findViewById(R.id.btnAddEdge).setOnClickListener(view -> showAddEdgeDialog());

        // Pre-select an interesting multi-hop route on open (DEL -> CHN or MUM -> KOL)
        int delIdx = findHubIndex("DEL");
        int chnIdx = findHubIndex("CHN");
        if (delIdx >= 0) spOrigin.setSelection(delIdx);
        if (chnIdx >= 0) spDest.setSelection(chnIdx);
        runDijkstra();

        return v;
    }

    @Override
    public void onStart() {
        super.onStart();
        repo.addListener(this);
    }

    @Override
    public void onStop() {
        super.onStop();
        repo.removeListener(this);
    }

    @Override
    public void onDataChanged() {
        if (isAdded()) {
            refreshGraphAndSpinners();
            runDijkstra();
        }
    }

    private void refreshGraphAndSpinners() {
        hubs = repo.getWarehouses();
        int prevOrig = spOrigin.getSelectedItemPosition();
        int prevDest = spDest.getSelectedItemPosition();
        ArrayAdapter<Warehouse> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, hubs);
        spOrigin.setAdapter(adapter);
        spDest.setAdapter(adapter);
        if (prevOrig >= 0 && prevOrig < hubs.size()) spOrigin.setSelection(prevOrig);
        if (prevDest >= 0 && prevDest < hubs.size()) spDest.setSelection(prevDest);

        graphView.setGraphData(hubs, repo.getRouteEdges());
        tvGraphStats.setText(repo.getGraph().getVertexCount() + " Hubs · "
                + repo.getGraph().getEdgeCount() + " Edges");
    }

    private int findHubIndex(String code) {
        if (hubs == null) return -1;
        for (int i = 0; i < hubs.size(); i++) {
            if (hubs.get(i).getCode().equalsIgnoreCase(code)) return i;
        }
        return -1;
    }

    private void runDijkstra() {
        if (hubs == null || hubs.isEmpty()) return;
        Warehouse orig = (Warehouse) spOrigin.getSelectedItem();
        Warehouse dest = (Warehouse) spDest.getSelectedItem();
        if (orig == null || dest == null) return;

        WeightedGraph.RouteResult res = repo.findShortestRoute(orig.getCode(), dest.getCode());
        graphView.setHighlightedRoute(orig.getCode(), dest.getCode(), res.path);

        if (res.found) {
            tvRoutePath.setText(res.getPathString());
            tvRouteMetrics.setText(String.format(Locale.getDefault(),
                    "Distance: %s  ·  ETA: %s  ·  Relaxed edges: %d",
                    FormatUtils.formatDistance(res.totalDistanceKm),
                    FormatUtils.formatHours(res.totalHours),
                    res.relaxedEdges));
        } else {
            tvRoutePath.setText("No route found between " + orig.getCode() + " and " + dest.getCode());
            tvRouteMetrics.setText("Try adding a connecting road edge.");
        }

        StringBuilder sb = new StringBuilder();
        for (String line : res.steps) {
            sb.append(line).append("\n");
        }
        tvTrace.setText(sb.toString().trim());
    }

    private void showAddEdgeDialog() {
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_edge, null, false);
        Spinner spFrom = view.findViewById(R.id.dlgEdgeFrom);
        Spinner spTo = view.findViewById(R.id.dlgEdgeTo);
        EditText etDist = view.findViewById(R.id.dlgEdgeDist);
        EditText etHours = view.findViewById(R.id.dlgEdgeHours);
        Spinner spTraffic = view.findViewById(R.id.dlgEdgeTraffic);

        ArrayAdapter<Warehouse> whAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, hubs);
        spFrom.setAdapter(whAdapter);
        spTo.setAdapter(whAdapter);
        if (hubs.size() > 1) spTo.setSelection(1);

        String[] levels = {"LOW", "MODERATE", "HIGH"};
        spTraffic.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, levels));

        new AlertDialog.Builder(requireContext())
                .setTitle("Add / Update Highway Edge")
                .setView(view)
                .setPositiveButton("Save Edge", (d, w) -> {
                    Warehouse from = (Warehouse) spFrom.getSelectedItem();
                    Warehouse to = (Warehouse) spTo.getSelectedItem();
                    if (from == null || to == null || from.getCode().equals(to.getCode())) {
                        Toast.makeText(requireContext(), "Pick two different hubs", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    double dist = 400;
                    double hrs = 7;
                    try { dist = Double.parseDouble(etDist.getText().toString().trim()); } catch (Exception ignored) {}
                    try { hrs = Double.parseDouble(etHours.getText().toString().trim()); } catch (Exception ignored) {}
                    String traffic = (String) spTraffic.getSelectedItem();
                    repo.addOrUpdateEdge(from.getCode(), to.getCode(), Math.max(1, dist), Math.max(0.5, hrs), traffic);
                    Toast.makeText(requireContext(),
                            "Updated edge " + from.getCode() + " <-> " + to.getCode() + " (" + dist + " km)",
                            Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
