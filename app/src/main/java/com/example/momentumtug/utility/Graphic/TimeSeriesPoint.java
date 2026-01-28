package com.example.momentumtug.utility.Graphic;

import java.io.Serializable;

/**
 * Represents a single point in a time-series graph.
 */
public class TimeSeriesPoint implements Serializable {
    private final float time;
    private final float value;

    public TimeSeriesPoint(float time, float value) {
        this.time = time;
        this.value = value;
    }

    public float getTime() {
        return time;
    }

    public float getValue() {
        return value;
    }
}
