package com.sarbondhu.app.data.model;

/** Weather shown on the home screen header. */
public class Weather {

    private String location;
    private int rainProbability;

    public Weather() {
    }

    public Weather(String location, int rainProbability) {
        this.location = location;
        this.rainProbability = rainProbability;
    }

    /** Shown until a live weather source is added. */
    public static Weather defaultWeather() {
        return new Weather("ঢাকা", 20);
    }

    public String getLocation() {
        return location == null ? "" : location;
    }

    /** Chance of rain, 0–100. */
    public int getRainProbability() {
        return rainProbability;
    }
}
