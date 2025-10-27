package com.example.mylocation;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.GnssMeasurement;
import android.location.GnssMeasurementsEvent;
import android.location.GnssStatus;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.location.OnNmeaMessageListener;
import android.os.Build;
import android.os.Bundle;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import java.util.Locale;



public class MainActivity extends AppCompatActivity implements LocationUpdateController {
    private static final String TAG = "MainActivity";
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 101;
    private LocationManager locationManager;
    private ViewPagerAdapter viewPagerAdapter;
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;

    // 四个监听器
    private OnNmeaMessageListener nmeaListener;
    private GnssStatus.Callback gnssStatusCallback;
    private LocationListener locationListener;
    private GnssMeasurementsEvent.Callback measurementsCallback;

    private int currentPagePosition = 0;
    // 新增：用于跟踪每个监听器的活动状态
    private boolean isNmeaListenerActive = false;
    private boolean isStatusListenerActive = false;
    private boolean isLocationListenerActive = false;
    private boolean isMeasurementsListenerActive = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ViewPager2 viewPager = findViewById(R.id.view_pager);
        TabLayout tabLayout = findViewById(R.id.tab_layout);
        viewPagerAdapter = new ViewPagerAdapter(this);
        viewPager.setAdapter(viewPagerAdapter);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // 更新TabLayout以包含四个标签
        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            switch (position) {
                case 0:
                    tab.setText("NMEA");
                    break;
                case 1:
                    tab.setText("Satellites");
                    break;
                case 2:
                    tab.setText("Location");
                    break;
                case 3:
                    tab.setText("Measurements");
                    break;
            }
        }).attach();
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                // 当页面切换时，停止上一个页面的数据捕获
                stopUpdatesForFragment(currentPagePosition);
                // !! 新增：清空上一个页面的内容
                clearContentForFragment(currentPagePosition);
                currentPagePosition = position;
            }
        });
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        initializeListeners();
    }

    private boolean isGmsAvailable() {
        return GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(this) == ConnectionResult.SUCCESS;
    }

    public void stopUpdatesForFragment(int position) {
        switch (position) {
            case 0:
                if (isNmeaListenerActive) viewPagerAdapter.getNmeaFragment().stopDataCapture();
                break;
            case 1:
                if (isStatusListenerActive) viewPagerAdapter.getSatelliteFragment().stopDataCapture();
                break;
            case 2:
                if (isLocationListenerActive) viewPagerAdapter.getLocationFragment().stopDataCapture();
                break;
            case 3:
                if (isMeasurementsListenerActive) viewPagerAdapter.getMeasurementsFragment().stopDataCapture();
                break;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkPermissionAndStartMasterUpdates();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // 停止所有监听，包括主开关
        stopAllUpdates();
    }

    private void checkPermissionAndStartMasterUpdates() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST_CODE);
        } else {
            startMasterLocationUpdates();
        }
    }

    // 启动硬件的主开关 (仅 requestLocationUpdates)
    private void startMasterLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return;
        try {
            Log.i(TAG, "Starting master location updates (hardware trigger)...");
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 100, 1, locationListener);
        } catch (Exception e) {
            Log.e(TAG, "Error starting master location updates", e);
        }
    }

    // 停止所有监听，在 onPause 时调用
    private void stopAllUpdates() {
        Log.i(TAG, "Stopping all location updates...");
        locationManager.removeUpdates(locationListener);
        if (isGmsAvailable()) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
        if (isNmeaListenerActive) stopNmeaUpdates();
        if (isStatusListenerActive) stopStatusUpdates();
        if (isLocationListenerActive) stopLocationUpdatesListener(); // 确保也停止这个
        if (isMeasurementsListenerActive) stopMeasurementsUpdates();
    }



    public void startNmeaUpdates() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED || isNmeaListenerActive) return;
        Log.d(TAG, "Registering NMEA listener.");
        locationManager.addNmeaListener(nmeaListener, null);
        isNmeaListenerActive = true;
    }


    public void stopNmeaUpdates() {
        if (!isNmeaListenerActive) return;
        Log.d(TAG, "Unregistering NMEA listener.");
        locationManager.removeNmeaListener(nmeaListener);
        isNmeaListenerActive = false;
    }

    // ... 为 Status, Location, Measurements 实现类似的方法 ...

    public void startStatusUpdates() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED || isStatusListenerActive) return;
        Log.d(TAG, "Registering Status callback.");
        locationManager.registerGnssStatusCallback(gnssStatusCallback, null);
        isStatusListenerActive = true;
    }


    public void stopStatusUpdates() {
        if (!isStatusListenerActive) return;
        Log.d(TAG, "Unregistering Status callback.");
        locationManager.unregisterGnssStatusCallback(gnssStatusCallback);
        isStatusListenerActive = false;
    }


    public void startLocationUpdatesListener() {
        if (isLocationListenerActive) return;
        Log.d(TAG, "Location listener is now considered active for UI.");
        isLocationListenerActive = true;
        if (isGmsAvailable()) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                return;
            }
            LocationRequest locationRequest = LocationRequest.create();
            locationRequest.setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);
            locationRequest.setInterval(100);
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
        } else {
            // 注意：我们不需要再次调用 requestLocationUpdates，因为它已经被主开关调用了
        }
    }


    public void stopLocationUpdatesListener() {
        if (!isLocationListenerActive) return;
        Log.d(TAG, "Location listener is now considered inactive for UI.");
        isLocationListenerActive = false;
        if (isGmsAvailable()) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
    }


    public void startMeasurementsUpdates() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N || ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED || isMeasurementsListenerActive) return;
        Log.d(TAG, "Registering Measurements callback.");
        locationManager.registerGnssMeasurementsCallback(measurementsCallback, null);
        isMeasurementsListenerActive = true;
    }


    public void stopMeasurementsUpdates() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N || !isMeasurementsListenerActive) return;
        Log.d(TAG, "Unregistering Measurements callback.");
        locationManager.unregisterGnssMeasurementsCallback(measurementsCallback);
        isMeasurementsListenerActive = false;
    }
    private void initializeListeners() {
        Log.d(TAG, "Initializing listeners...");

        // 1. NMEA 监听器 (已有)
        nmeaListener = (message, timestamp) -> {
//            Log.d(TAG, "onNmeaMessage received: " + message.trim());
            if (viewPagerAdapter.getNmeaFragment() != null) {
                viewPagerAdapter.getNmeaFragment().appendNmeaData(message.trim());
            }
        };

        // 2. 卫星状态监听器 (已有)
        gnssStatusCallback = new GnssStatus.Callback() {
            @Override
            public void onSatelliteStatusChanged(@NonNull GnssStatus status) {
                super.onSatelliteStatusChanged(status);
//                Log.d(TAG, "onSatelliteStatusChanged triggered. Satellite count: " + status.getSatelliteCount());
                if (viewPagerAdapter.getSatelliteFragment() != null) {
                    String formattedStatus = formatGnssStatus(status);
                    viewPagerAdapter.getSatelliteFragment().updateSatelliteData(formattedStatus);
                }
            }
        };

        // 3. Location 监听器 (新增)
        locationListener = new LocationListener() {
            @Override
            public void onLocationChanged(@NonNull Location location) {
//                Log.i(TAG, "onLocationChanged received: " + location.toString());
                if (viewPagerAdapter.getLocationFragment() != null) {
                    String formattedLocation = formatLocation(location);
                    viewPagerAdapter.getLocationFragment().updateLocationData(formattedLocation, "gps");
                }
            }
            @Override
            public void onProviderDisabled(@NonNull String provider) {
                Log.w(TAG, "Provider disabled: " + provider);
            }
            @Override
            public void onProviderEnabled(@NonNull String provider) {
                Log.i(TAG, "Provider enabled: " + provider);
            }
        };

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                if (locationResult == null) {
                    return;
                }
                for (Location location : locationResult.getLocations()) {
                    if (viewPagerAdapter.getLocationFragment() != null) {
                        String formattedLocation = formatLocation(location);
                        viewPagerAdapter.getLocationFragment().updateLocationData(formattedLocation, "fused");
                    }
                }
            }
        };

        // 4. GNSS Measurements 监听器 (新增)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            measurementsCallback = new GnssMeasurementsEvent.Callback() {
                @Override
                public void onGnssMeasurementsReceived(GnssMeasurementsEvent eventArgs) {
                    super.onGnssMeasurementsReceived(eventArgs);
                    Log.d(TAG, "onGnssMeasurementsReceived triggered. Measurement count: " + eventArgs.getMeasurements().size());
                    if (viewPagerAdapter.getMeasurementsFragment() != null) {
                        String formattedMeasurements = formatGnssMeasurements(eventArgs);
                        viewPagerAdapter.getMeasurementsFragment().updateMeasurementsData(formattedMeasurements);
                    }
                }
            };
        }
        Log.d(TAG, "Listeners initialized.");
    }

    // !! 新增：一个根据位置清空 Fragment 内容的辅助方法
    public void clearContentForFragment(int position) {
        switch (position) {
            case 0:
                viewPagerAdapter.getNmeaFragment().clearContent();
                break;
            case 1:
                viewPagerAdapter.getSatelliteFragment().clearContent();
                break;
            case 2:
                viewPagerAdapter.getLocationFragment().clearContent();
                break;
            case 3:
                viewPagerAdapter.getMeasurementsFragment().clearContent();
                break;
        }
    }

    // --- 实现 LocationUpdateController 接口的新方法 ---
    // 这些方法只是一个桥梁，实际的清空逻辑在 Fragment 中

    @Override
    public void clearNmeaContent() {
        if (viewPagerAdapter.getNmeaFragment() != null) {
            viewPagerAdapter.getNmeaFragment().clearContent();
        }
    }

    @Override
    public void clearStatusContent() {
        if (viewPagerAdapter.getSatelliteFragment() != null) {
            viewPagerAdapter.getSatelliteFragment().clearContent();
        }
    }

    @Override
    public void clearLocationContent() {
        if (viewPagerAdapter.getLocationFragment() != null) {
            viewPagerAdapter.getLocationFragment().clearContent();
        }
    }

    @Override
    public void clearMeasurementsContent() {
        if (viewPagerAdapter.getMeasurementsFragment() != null) {
            viewPagerAdapter.getMeasurementsFragment().clearContent();
        }
    }

    @Override
    public Location getLastKnownLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return null;
        }
        if (isGmsAvailable()) {
            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(this, location -> {
                        if (location != null) {
                            if (viewPagerAdapter.getLocationFragment() != null) {
                                String formattedLocation = formatLocation(location);
                                viewPagerAdapter.getLocationFragment().updateLocationData(formattedLocation, "fused");
                            }
                        }
                    });
        }
        Location gpsLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        if (gpsLocation != null) {
            String formattedLocation = formatLocation(gpsLocation);
            viewPagerAdapter.getLocationFragment().updateLocationData(formattedLocation, "gps");
        }
        return null;
    }

    private void startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "startLocationUpdates called without permission.");
            return;
        }
        try {
            Log.i(TAG, "Registering all listeners...");
            // 注册所有监听器
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, locationListener);
            locationManager.addNmeaListener(nmeaListener, null);
            locationManager.registerGnssStatusCallback(gnssStatusCallback, null);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                locationManager.registerGnssMeasurementsCallback(measurementsCallback, null);
            }
            Log.i(TAG, "All listeners registered successfully.");
        } catch (Exception e) {
            Log.e(TAG, "Error registering listeners", e);
        }
    }

    private void stopLocationUpdates() {
        if (locationManager != null) {
            Log.i(TAG, "Unregistering all listeners...");
            // 注销所有监听器
            locationManager.removeUpdates(locationListener);
            locationManager.removeNmeaListener(nmeaListener);
            locationManager.unregisterGnssStatusCallback(gnssStatusCallback);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && measurementsCallback != null) {
                locationManager.unregisterGnssMeasurementsCallback(measurementsCallback);
            }
            Log.i(TAG, "All listeners unregistered.");
        }
    }



    private void checkPermissionAndStartUpdates() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST_CODE);
        } else {
            startLocationUpdates();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Log.i(TAG, "Permission GRANTED.");
                startLocationUpdates();
            } else {
                Log.w(TAG, "Permission DENIED.");
                Toast.makeText(this, "Permission denied. Cannot get location data.", Toast.LENGTH_LONG).show();
            }
        }
    }

    // ------------------- 辅助格式化方法 -------------------

    private String formatLocation(Location location) {
        String provider = location.getProvider();
        if (isGmsAvailable()) {
            if (!"gps".equals(provider)) {
                provider = "fused";
            }
        }
        return String.format(Locale.US,
                "Latitude: %.6f\n" +
                        "Longitude: %.6f\n" +
                        "Altitude: %.2f m\n" +
                        "Accuracy: %.2f m\n" +
                        "Speed: %.2f m/s\n" +
                        "Bearing: %.2f degrees\n" +
                        "Provider: %s\n" +
                        "Time: %s",
                location.getLatitude(),
                location.getLongitude(),
                location.getAltitude(),
                location.getAccuracy(),
                location.getSpeed(),
                location.getBearing(),
                provider,
                new java.util.Date(location.getTime()).toString()
        );
    }

    private String formatGnssMeasurements(GnssMeasurementsEvent event) {
        StringBuilder sb = new StringBuilder();
        sb.append("Clock Info:\n").append(event.getClock().toString()).append("\n\n");
        sb.append("Measurements:\n");
        sb.append(String.format("%-4s|%-12s|%-10s|%-8s|%s\n", "SVID", "CONSTELL", "STATE", "C/N0", "ADR_STATE"));
        sb.append("--------------------------------------------------\n");
        for (GnssMeasurement measurement : event.getMeasurements()) {
            sb.append(String.format(Locale.US, "%-4d|%-12s|%-10s|%-8.2f|%s\n",
                    measurement.getSvid(),
                    getConstellationName(measurement.getConstellationType()),
                    getMeasurementStateString(measurement.getState()),
                    measurement.getCn0DbHz(),
                    getAdrStateString(measurement.getAccumulatedDeltaRangeState())
            ));
        }
        return sb.toString();
    }

    // 辅助方法：格式化卫星信息
    private String formatGnssStatus(GnssStatus status) {
        StringBuilder sb = new StringBuilder();
        int satelliteCount = status.getSatelliteCount();
        int usedInFixCount = 0;

        for (int i = 0; i < satelliteCount; i++) {
            if (status.usedInFix(i)) {
                usedInFixCount++;
            }
        }

        sb.append("Total Satellites: ").append(satelliteCount).append("\n");
        sb.append("Used in Fix: ").append(usedInFixCount).append("\n\n");
        sb.append("------------------------------------------\n");
        sb.append(String.format("%-4s | %-12s | %-5s | %-5s | %-5s | %s\n", "SVID", "CONSTELLATION", "SNR", "AZI", "ELEV", "USED"));
        sb.append("------------------------------------------\n");


        for (int i = 0; i < satelliteCount; i++) {
            String constellation = getConstellationName(status.getConstellationType(i));
            sb.append(String.format("%-4d | %-12s | %-5.1f | %-5.0f | %-5.0f | %s\n",
                    status.getSvid(i),
                    constellation,
                    status.getCn0DbHz(i), // 信噪比
                    status.getAzimuthDegrees(i), // 方位角
                    status.getElevationDegrees(i), // 高度角
                    status.usedInFix(i) ? "Yes" : "No"
            ));
        }
        return sb.toString();
    }

    private String getConstellationName(int constellationType) {
        switch (constellationType) {
            case GnssStatus.CONSTELLATION_GPS:
                return "GPS";
            case GnssStatus.CONSTELLATION_GLONASS:
                return "GLONASS";
            case GnssStatus.CONSTELLATION_BEIDOU:
                return "BeiDou";
            case GnssStatus.CONSTELLATION_GALILEO:
                return "Galileo";
            case GnssStatus.CONSTELLATION_QZSS:
                return "QZSS";
            case GnssStatus.CONSTELLATION_SBAS:
                return "SBAS";
            case GnssStatus.CONSTELLATION_IRNSS:
                return "NavIC";
            default:
                return "Unknown";
        }
    }

    private String getMeasurementStateString(int state) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return "N/A";

        StringBuilder builder = new StringBuilder();
        if ((state & GnssMeasurement.STATE_CODE_LOCK) != 0) builder.append("CODE_LOCK ");
        if ((state & GnssMeasurement.STATE_BIT_SYNC) != 0) builder.append("BIT_SYNC ");
        if ((state & GnssMeasurement.STATE_SUBFRAME_SYNC) != 0) builder.append("SUBFRAME_SYNC ");
        if ((state & GnssMeasurement.STATE_TOW_DECODED) != 0) builder.append("TOW_DECODED ");
        if ((state & GnssMeasurement.STATE_MSEC_AMBIGUOUS) != 0) builder.append("MSEC_AMBIGUOUS ");
        if (builder.length() == 0) return "UNKNOWN";
        return builder.toString().trim();
    }

    private String getAdrStateString(int adrState) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return "N/A";

        StringBuilder builder = new StringBuilder();
        if ((adrState & GnssMeasurement.ADR_STATE_VALID) != 0) builder.append("VALID ");
        if ((adrState & GnssMeasurement.ADR_STATE_RESET) != 0) builder.append("RESET ");
        if ((adrState & GnssMeasurement.ADR_STATE_CYCLE_SLIP) != 0) builder.append("CYCLE_SLIP ");
        if (builder.length() == 0) return "UNKNOWN";
        return builder.toString().trim();
    }
}