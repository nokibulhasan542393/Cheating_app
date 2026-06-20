package com.example.myapplication;

public class User {
    private  String  name, phone, profilePicUrl, uid;

    public User(){}
    public User(String name,String phone,String profilePicUrl,String uid){
        this.name=name;
        this.phone=phone;
        this.profilePicUrl=profilePicUrl;
        this.uid=uid;

    }
    public String getName(){return name;}
    public String getPhone(){return  phone;}
    public String getProfilePicUrl(){return profilePicUrl;}
    public String getUid(){return uid;}
}
