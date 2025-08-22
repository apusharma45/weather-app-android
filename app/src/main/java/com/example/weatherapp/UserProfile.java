package com.example.weatherapp;

public class UserProfile {
    private String name;
    String phone;
    private String dob;

    public UserProfile() {}

    public UserProfile(String name,String phone, String dob) {
        this.name = name;
        this.phone = phone;
        this.dob = dob;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public String getDob() {
        return dob;
    }
}

