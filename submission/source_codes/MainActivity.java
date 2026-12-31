package com.smartlogistics;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.smartlogistics.ui.DashboardFragment;
import com.smartlogistics.ui.MoreFragment;
import com.smartlogistics.ui.RoutesFragment;
import com.smartlogistics.ui.ShipmentsFragment;
import com.smartlogistics.ui.TrackingFragment;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNav;
    private MaterialToolbar topToolbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        topToolbar = findViewById(R.id.topToolbar);
        bottomNav = findViewById(R.id.bottomNav);

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                topToolbar.setTitle("Smart Logistics");
                topToolbar.setSubtitle("Command Center · Live Analytics");
                showFragment(new DashboardFragment());
                return true;
            } else if (id == R.id.nav_shipments) {
                topToolbar.setTitle("Shipments");
                topToolbar.setSubtitle("HashMap O(1) · AVL Tree Sorted");
                showFragment(new ShipmentsFragment());
                return true;
            } else if (id == R.id.nav_routes) {
                topToolbar.setTitle("Route Optimization");
                topToolbar.setSubtitle("Weighted Graph · Dijkstra's Algorithm");
                showFragment(new RoutesFragment());
                return true;
            } else if (id == R.id.nav_tracking) {
                topToolbar.setTitle("Shipment Tracking");
                topToolbar.setSubtitle("HashMap Lookup · Linked List History");
                showFragment(new TrackingFragment());
                return true;
            } else if (id == R.id.nav_more) {
                topToolbar.setTitle("Operations & ADS Lab");
                topToolbar.setSubtitle("Heap · Warehouses · Drivers · Reports");
                showFragment(new MoreFragment());
                return true;
            }
            return false;
        });

        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_dashboard);
        }
    }

    public void openTrackingForShipment(String shipmentId) {
        bottomNav.getMenu().findItem(R.id.nav_tracking).setChecked(true);
        topToolbar.setTitle("Shipment Tracking");
        topToolbar.setSubtitle("HashMap Lookup · Linked List History");
        TrackingFragment f = TrackingFragment.newInstance(shipmentId);
        showFragment(f);
    }

    private void showFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
}
