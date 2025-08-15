package com.example.bestnews;

import android.content.Context;

public class WeatherData {
    private String cityName;
    private String country;
    private double temperature;
    private double feelsLike;
    private double tempMin;
    private double tempMax;
    private int humidity;
    private double pressure;
    private String mainWeather;
    private String description;
    private String icon;
    private double windSpeed;
    private int windDirection;
    private int visibility;

    public WeatherData() {}

    // Getter and Setter methods
    public String getCityName() { return cityName; }
    public void setCityName(String cityName) { this.cityName = cityName; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public double getTemperature() { return temperature; }
    public void setTemperature(double temperature) { this.temperature = temperature; }

    public double getFeelsLike() { return feelsLike; }
    public void setFeelsLike(double feelsLike) { this.feelsLike = feelsLike; }

    public double getTempMin() { return tempMin; }
    public void setTempMin(double tempMin) { this.tempMin = tempMin; }

    public double getTempMax() { return tempMax; }
    public void setTempMax(double tempMax) { this.tempMax = tempMax; }

    public int getHumidity() { return humidity; }
    public void setHumidity(int humidity) { this.humidity = humidity; }

    public double getPressure() { return pressure; }
    public void setPressure(double pressure) { this.pressure = pressure; }

    public String getMainWeather() { return mainWeather; }
    public void setMainWeather(String mainWeather) { this.mainWeather = mainWeather; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    public double getWindSpeed() { return windSpeed; }
    public void setWindSpeed(double windSpeed) { this.windSpeed = windSpeed; }

    public int getWindDirection() { return windDirection; }
    public void setWindDirection(int windDirection) { this.windDirection = windDirection; }

    public int getVisibility() { return visibility; }
    public void setVisibility(int visibility) { this.visibility = visibility; }

    // Utility methods with Context for string resources
    public String getTemperatureString() {
        return String.format("%.0f°C", temperature);
    }

    public String getFeelsLikeString() {
        return String.format("Feels like %.0f°C", feelsLike);
    }

    public String getTempRangeString() {
        return String.format("%.0f°C - %.0f°C", tempMin, tempMax);
    }

    public String getHumidityString() {
        return humidity + "%";
    }

    public String getPressureString() {
        return String.format("%.0f hPa", pressure);
    }

    public String getWindString() {
        return String.format("%.1f m/s", windSpeed);
    }

    public String getVisibilityString() {
        return String.format("%.1f km", visibility / 1000.0);
    }

    // Get weather emoji icon
    public String getWeatherEmoji() {
        if (icon == null) return "🌤️";

        switch (icon.substring(0, 2)) {
            case "01": return "☀️";  // clear sky
            case "02": return "⛅";  // few clouds
            case "03": return "☁️";  // scattered clouds
            case "04": return "☁️";  // broken clouds
            case "09": return "🌧️";  // shower rain
            case "10": return "🌦️";  // rain
            case "11": return "⛈️";  // thunderstorm
            case "13": return "❄️";  // snow
            case "50": return "🌫️";  // mist
            default: return "🌤️";
        }
    }

    // Get wind direction with Context for localization
    public String getWindDirectionString() {
        if (windDirection < 0) return "None";

        String[] directions = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        int index = (int) Math.round(windDirection / 45.0) % 8;
        return directions[index];
    }
}