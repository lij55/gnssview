package com.example.mylocation;

public interface LocationUpdateController {
    void startNmeaUpdates();
    void stopNmeaUpdates();
    void startStatusUpdates();
    void stopStatusUpdates();
    void startLocationUpdatesListener();
    void stopLocationUpdatesListener();
    void startMeasurementsUpdates();
    void stopMeasurementsUpdates();
    void getLastKnownLocation();
}
