package com.example.alarmfa;

public class AlarmData {
    public int id, year, month, day, hour, minute;
    public String title, soundUri, note;
    public boolean enabled, repeatDaily, repeatWeekly;
    public AlarmData(int id, int year, int month, int day, int hour, int minute, String title, String soundUri, boolean enabled, boolean repeatDaily, boolean repeatWeekly, String note) {
        this.id=id; this.year=year; this.month=month; this.day=day; this.hour=hour; this.minute=minute;
        this.title=title; this.soundUri=soundUri; this.enabled=enabled; this.repeatDaily=repeatDaily; this.repeatWeekly=repeatWeekly; this.note=note == null ? "" : note;
    }
}
