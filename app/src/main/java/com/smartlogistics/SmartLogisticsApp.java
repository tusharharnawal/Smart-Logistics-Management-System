package com.smartlogistics;

import android.app.Application;

import com.smartlogistics.data.LogisticsRepository;

public class SmartLogisticsApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // Pre-warm repository and all custom advanced data structures
        LogisticsRepository.getInstance(this);
    }
}
