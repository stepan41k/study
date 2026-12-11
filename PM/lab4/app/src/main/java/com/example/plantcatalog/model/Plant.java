package com.example.plantcatalog.model;

import java.util.Objects;

public class Plant {
    private long id;
    private String name;
    private String species;
    private String light;
    private int wateringDays;
    private String wateringNotes;
    private String temperature;
    private String notes;
    private String imagePath;
    private long calendarEventId;
    private long createdAt;

    public Plant() {
        this.calendarEventId = -1L;
        this.wateringDays = 3;
        this.createdAt = System.currentTimeMillis();
    }

    public Plant(long id, String name, String species, String light, int wateringDays,
                 String wateringNotes, String temperature, String notes,
                 String imagePath, long calendarEventId, long createdAt) {
        this.id = id;
        this.name = name;
        this.species = species;
        this.light = light;
        this.wateringDays = wateringDays;
        this.wateringNotes = wateringNotes;
        this.temperature = temperature;
        this.notes = notes;
        this.imagePath = imagePath;
        this.calendarEventId = calendarEventId;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSpecies() {
        return species;
    }

    public void setSpecies(String species) {
        this.species = species;
    }

    public String getLight() {
        return light;
    }

    public void setLight(String light) {
        this.light = light;
    }

    public int getWateringDays() {
        return wateringDays;
    }

    public void setWateringDays(int wateringDays) {
        this.wateringDays = wateringDays;
    }

    public String getWateringNotes() {
        return wateringNotes;
    }

    public void setWateringNotes(String wateringNotes) {
        this.wateringNotes = wateringNotes;
    }

    public String getTemperature() {
        return temperature;
    }

    public void setTemperature(String temperature) {
        this.temperature = temperature;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public long getCalendarEventId() {
        return calendarEventId;
    }

    public void setCalendarEventId(long calendarEventId) {
        this.calendarEventId = calendarEventId;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public boolean hasCalendarEvent() {
        return calendarEventId > 0;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Plant)) return false;
        Plant plant = (Plant) o;
        return id == plant.id
                && wateringDays == plant.wateringDays
                && calendarEventId == plant.calendarEventId
                && createdAt == plant.createdAt
                && Objects.equals(name, plant.name)
                && Objects.equals(species, plant.species)
                && Objects.equals(light, plant.light)
                && Objects.equals(wateringNotes, plant.wateringNotes)
                && Objects.equals(temperature, plant.temperature)
                && Objects.equals(notes, plant.notes)
                && Objects.equals(imagePath, plant.imagePath);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, species, light, wateringDays, wateringNotes,
                temperature, notes, imagePath, calendarEventId, createdAt);
    }
}
