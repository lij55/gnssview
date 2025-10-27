package com.example.mylocation;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

public class ViewPagerAdapter extends FragmentStateAdapter {

    private NmeaFragment nmeaFragment;
    private SatelliteFragment satelliteFragment;
    private final LocationFragment locationFragment;
    private final MeasurementsFragment measurementsFragment;

    public ViewPagerAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
        nmeaFragment = new NmeaFragment();
        satelliteFragment = new SatelliteFragment();
        locationFragment = new LocationFragment();
        measurementsFragment = new MeasurementsFragment();
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 0:
                return nmeaFragment;
            case 1:
                return satelliteFragment;
            case 2:
                return locationFragment;
            case 3:
                return measurementsFragment;
            default:
                throw new IllegalStateException("Invalid position: " + position);
        }
    }

    @Override
    public int getItemCount() {
        return 4; // 我们有两个页面
    }

    // 提供获取 Fragment 实例的方法
    public NmeaFragment getNmeaFragment() { return nmeaFragment; }
    public SatelliteFragment getSatelliteFragment() { return satelliteFragment; }
    public LocationFragment getLocationFragment() { return locationFragment; }
    public MeasurementsFragment getMeasurementsFragment() { return measurementsFragment; }
}