package com.example.projectmanager.dto;

public class ProjectMonthlyCountResponse {

    private int year;
    private int month;
    private long count;

    public ProjectMonthlyCountResponse() {
    }

    public ProjectMonthlyCountResponse(int year, int month, long count) {
        this.year = year;
        this.month = month;
        this.count = count;
    }

    public int getYear() {
        return year;
    }

    public int getMonth() {
        return month;
    }

    public long getCount() {
        return count;
    }

    public void setYear(int year) {
        this.year = year;
    }

    public void setMonth(int month) {
        this.month = month;
    }

    public void setCount(long count) {
        this.count = count;
    }
}