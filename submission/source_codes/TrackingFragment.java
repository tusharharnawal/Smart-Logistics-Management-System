package com.smartlogistics.ui;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.smartlogistics.R;
import com.smartlogistics.data.LogisticsRepository;
import com.smartlogistics.ds.ShipmentHashMap;
import com.smartlogistics.ds.ShipmentHistoryLinkedList;
import com.smartlogistics.model.Shipment;
import com.smartlogistics.model.ShipmentEvent;
import com.smartlogistics.util.FormatUtils;

import java.util.List;
import java.util.Locale;

public class TrackingFragment extends Fragment implements LogisticsRepository.DataChangeListener {

    private static final String ARG_ID = "shipment_id";

    private LogisticsRepository repo;
    private TextInputEditText etTrackId;
    private TextView tvProof, tvId, tvStatus, tvRoute, tvDetails, tvTimelineTitle;
    private ProgressBar pbProgress;
    private MaterialCardView cardResult;
    private MaterialButton btnAdvance;
    private LinearLayout quickIdsContainer, timelineContainer;
    private String activeShipmentId = "SHP-1001";

    public static TrackingFragment newInstance(String shipmentId) {
        TrackingFragment f = new TrackingFragment();
        Bundle args = new Bundle();
        args.putString(ARG_ID, shipmentId);
        f.setArguments(args);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_tracking, container, false);
        repo = LogisticsRepository.getInstance(requireContext());

        etTrackId = v.findViewById(R.id.etTrackId);
        tvProof = v.findViewById(R.id.tvTrackProof);
        tvId = v.findViewById(R.id.tvTrackShipmentId);
        tvStatus = v.findViewById(R.id.tvTrackStatusBadge);
        tvRoute = v.findViewById(R.id.tvTrackRoute);
        tvDetails = v.findViewById(R.id.tvTrackDetails);
        tvTimelineTitle = v.findViewById(R.id.tvTimelineTitle);
        pbProgress = v.findViewById(R.id.pbTrackProgress);
        cardResult = v.findViewById(R.id.cardTrackResult);
        btnAdvance = v.findViewById(R.id.btnAdvanceStatus);
        quickIdsContainer = v.findViewById(R.id.quickIdsContainer);
        timelineContainer = v.findViewById(R.id.timelineContainer);

        if (getArguments() != null && getArguments().containsKey(ARG_ID)) {
            activeShipmentId = getArguments().getString(ARG_ID);
        }
        etTrackId.setText(activeShipmentId);

        v.findViewById(R.id.btnTrack).setOnClickListener(view -> {
            String entered = etTrackId.getText() == null ? "" : etTrackId.getText().toString().trim().toUpperCase();
            if (!entered.isEmpty()) {
                activeShipmentId = entered;
                performTrack(entered);
            }
        });

        btnAdvance.setOnClickListener(view -> advanceActiveShipment());

        buildQuickChips();
        performTrack(activeShipmentId);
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
            buildQuickChips();
            performTrack(activeShipmentId);
        }
    }

    private void buildQuickChips() {
        quickIdsContainer.removeAllViews();
        List<Shipment> list = repo.getAllShipmentsSortedByAvl();
        int max = Math.min(8, list.size());
        for (int i = 0; i < max; i++) {
            final String id = list.get(i).getId();
            TextView pill = new TextView(requireContext());
            pill.setText(id);
            pill.setTextSize(11f);
            pill.setPadding(FormatUtils.dp(requireContext(), 10), FormatUtils.dp(requireContext(), 5),
                    FormatUtils.dp(requireContext(), 10), FormatUtils.dp(requireContext(), 5));
            pill.setTextColor(FormatUtils.statusColor(list.get(i).getStatus()));
            pill.setBackground(UiHelpers.makePill(FormatUtils.statusBgColor(list.get(i).getStatus())));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(FormatUtils.dp(requireContext(), 6));
            pill.setLayoutParams(lp);
            pill.setOnClickListener(v -> {
                etTrackId.setText(id);
                activeShipmentId = id;
                performTrack(id);
            });
            quickIdsContainer.addView(pill);
        }
    }

    private void performTrack(String id) {
        ShipmentHashMap.LookupResult res = repo.findShipmentFast(id);
        timelineContainer.removeAllViews();

        if (res.shipment == null) {
            cardResult.setVisibility(View.GONE);
            tvProof.setText(String.format(Locale.getDefault(),
                    "HashMap miss at bucket[%d] after %d step(s) (%d µs)",
                    res.bucketIndex, res.steps, res.elapsedMicros));
            tvTimelineTitle.setText("Shipment Not Found");
            return;
        }

        Shipment s = res.shipment;
        cardResult.setVisibility(View.VISIBLE);
        tvProof.setText(String.format(Locale.getDefault(),
                "HashMap HIT: bucket[%d] · steps=%d · %d µs (avg O(1))",
                res.bucketIndex, res.steps, res.elapsedMicros));

        tvId.setText(s.getId());
        tvStatus.setText(Shipment.statusLabelFor(s.getStatus()).toUpperCase());
        tvStatus.setTextColor(FormatUtils.statusColor(s.getStatus()));
        tvStatus.setBackground(UiHelpers.makePill(FormatUtils.statusBgColor(s.getStatus())));

        tvRoute.setText(s.getRoutePath());
        pbProgress.setProgress(s.getProgressPercent());

        String details = String.format(Locale.getDefault(),
                "Customer: %s\nPriority: %s (P%d)\nDistance: %.0f km · Weight: %.1f kg\nDriver: %s\nCargo: %s\nDeadline: %s",
                s.getCustomerName(), s.getPriorityLabel(), s.getPriority(),
                s.getDistanceKm(), s.getWeightKg(),
                s.getDriverName() == null ? "Unassigned" : s.getDriverName(),
                s.getDescription(), FormatUtils.formatDateTime(s.getDeadlineMillis()));
        tvDetails.setText(details);

        btnAdvance.setEnabled(!Shipment.STATUS_DELIVERED.equals(s.getStatus()));
        btnAdvance.setText(Shipment.STATUS_DELIVERED.equals(s.getStatus())
                ? "Shipment Delivered (Chain Complete)"
                : "Advance Status (Append Linked List Node)");

        // Render custom singly Linked List timeline
        ShipmentHistoryLinkedList history = repo.getHistoryForShipment(s.getId());
        tvTimelineTitle.setText("Shipment History Linked List (" + history.size() + " nodes)");

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        ShipmentHistoryLinkedList.Node curr = history.getHead();
        int idx = 0;
        while (curr != null) {
            ShipmentEvent ev = curr.event;
            View nodeView = inflater.inflate(R.layout.item_timeline_event, timelineContainer, false);
            View dot = nodeView.findViewById(R.id.timelineDot);
            View line = nodeView.findViewById(R.id.timelineLine);
            TextView tvNodeIdx = nodeView.findViewById(R.id.tvNodeIndex);
            TextView tvEvStatus = nodeView.findViewById(R.id.tvEventStatus);
            TextView tvEvTime = nodeView.findViewById(R.id.tvEventTime);
            TextView tvEvLoc = nodeView.findViewById(R.id.tvEventLocation);
            TextView tvEvNote = nodeView.findViewById(R.id.tvEventNote);
            TextView tvNextPtr = nodeView.findViewById(R.id.tvNextPointer);

            GradientDrawable dotBg = new GradientDrawable();
            dotBg.setShape(GradientDrawable.OVAL);
            dotBg.setColor(FormatUtils.statusColor(ev.getStatus()));
            dot.setBackground(dotBg);

            tvNodeIdx.setText("NODE " + idx);
            tvEvStatus.setText(Shipment.statusLabelFor(ev.getStatus()));
            tvEvTime.setText(FormatUtils.formatDateTime(ev.getTimestampMillis()));
            tvEvLoc.setText("Hub: " + ev.getLocation());
            tvEvNote.setText(ev.getNote());

            if (curr.next != null) {
                tvNextPtr.setText("next -> NODE " + (idx + 1));
                line.setVisibility(View.VISIBLE);
            } else {
                tvNextPtr.setText("next -> NULL (tail)");
                line.setVisibility(View.INVISIBLE);
            }

            timelineContainer.addView(nodeView);
            curr = curr.next;
            idx++;
        }
    }

    private void advanceActiveShipment() {
        Shipment s = repo.getShipmentHashMap().get(activeShipmentId);
        if (s == null) return;
        String nextStatus;
        String loc = s.getOriginCode();
        String note;
        switch (s.getStatus()) {
            case Shipment.STATUS_PENDING:
                nextStatus = Shipment.STATUS_SCHEDULED;
                note = "Scheduled for dispatch from origin warehouse";
                break;
            case Shipment.STATUS_SCHEDULED:
                nextStatus = Shipment.STATUS_IN_TRANSIT;
                note = "Departed hub along Dijkstra shortest route";
                break;
            case Shipment.STATUS_IN_TRANSIT:
                nextStatus = Shipment.STATUS_OUT_FOR_DELIVERY;
                loc = s.getDestinationCode();
                note = "Reached destination hub; out for last-mile delivery";
                break;
            case Shipment.STATUS_OUT_FOR_DELIVERY:
                nextStatus = Shipment.STATUS_DELIVERED;
                loc = s.getDestinationCode();
                note = "Delivered safely and confirmed";
                break;
            default:
                return;
        }
        repo.updateShipmentStatus(s.getId(), nextStatus, loc, note);
        Toast.makeText(requireContext(),
                "Appended Linked List node: " + Shipment.statusLabelFor(nextStatus),
                Toast.LENGTH_SHORT).show();
    }
}
