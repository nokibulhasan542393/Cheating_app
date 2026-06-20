package com.example.myapplication;

public class AccountModel {
    private String name, phone, profilePicUrl, email, uid;

    public AccountModel() {} // Firebase এর জন্য খালি কনস্ট্রাক্টর

    public AccountModel(String name, String phone, String profilePicUrl, String email, String uid) {
        this.name = name;
        this.phone = phone;
        this.profilePicUrl = profilePicUrl;
        this.email = email;
        this.uid = uid;
    }
    // গেটার মেথডগুলো যোগ করুন
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getProfilePicUrl() { return profilePicUrl; }

    public String getEmail() { return email; }
    public String getUid() { return uid; }
}