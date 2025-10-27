package com.example.mylocation;

import android.location.Location;

public interface LocationUpdateController {
    void startNmeaUpdates();
    void stopNmeaUpdates();
    void startStatusUpdates();
    void stopStatusUpdates();
    void startLocationUpdatesListener();
    void stopLocationUpdatesListener();
    void startMeasurementsUpdates();
    void stopMeasurementsUpdates();
    void clearNmeaContent();
    void clearStatusContent();
    void clearLocationContent();
    void clearMeasurementsContent();
    Location getLastKnownLocation();
}
