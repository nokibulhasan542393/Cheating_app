package com.example.myapplication;

import android.app.Application;
import com.cloudinary.android.MediaManager;
import java.util.HashMap;
import java.util.Map;

public class MyApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();

        // অ্যাপ চালু হওয়ামাত্র বা ব্যাকগ্রাউন্ড থেকে রিস্টার্ট হওয়ামাত্র ক্লাউডিনারি ইনিশিয়ালাইজ হবে
        Map<String, String> config = new HashMap<>();
        config.put("cloud_name", "dl4qe5m6m");// 👈 আপনার Cloudinary Cloud Name এখানে বসান
        MediaManager.init(this, config);
    }
}