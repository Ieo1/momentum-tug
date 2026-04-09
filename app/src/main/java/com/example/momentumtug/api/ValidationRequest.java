package com.example.momentumtug.api;

public class ValidationRequest {
    private boolean hasAccelerometer;
    private boolean hasGyroscope;
    private String deviceModel;

    public ValidationRequest(boolean hasAccelerometer, boolean hasGyroscope, String deviceModel) {
        this.hasAccelerometer = hasAccelerometer;
        this.hasGyroscope = hasGyroscope;
        this.deviceModel = deviceModel;
    }

    // Getters and Setters
    public boolean isHasAccelerometer() { return hasAccelerometer; }
    public void setHasAccelerometer(boolean hasAccelerometer) { this.hasAccelerometer = hasAccelerometer; }
    public boolean isHasGyroscope() { return hasGyroscope; }
    public void setHasGyroscope(boolean hasGyroscope) { this.hasGyroscope = hasGyroscope; }
    public String getDeviceModel() { return deviceModel; }
    public void setDeviceModel(String deviceModel) { this.deviceModel = deviceModel; }
}
