package com.example.myapplication;

import com.google.firebase.Timestamp;
import java.util.Date;

public class ChatMessage {
    private String message, senderId, receiverId, senderPic;
    private Date timestamp; // Date ব্যবহার করা হচ্ছে
    private String type;

    // Firebase-এর জন্য খালি কনস্ট্রাক্টর (আবশ্যক)
    public ChatMessage() {}

    // পূর্ণাঙ্গ কনস্ট্রাক্টর
    public ChatMessage(String message, String senderId, String receiverId, String senderPic, Date timestamp) {
        this.message = message;
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.senderPic = senderPic;
        this.timestamp = timestamp;

    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }
    // Getter মেথডসমূহ
    public String getMessage() { return message; }
    public String getSenderId() { return senderId; }
    public String getReceiverId() { return receiverId; }
    public String getSenderPic() { return senderPic; }
    public Date getTimestamp() { return timestamp; }

    // Setter মেথডসমূহ
    public void setMessage(String message) { this.message = message; }
    public void setSenderId(String senderId) { this.senderId = senderId; }
    public void setReceiverId(String receiverId) { this.receiverId = receiverId; }
    public void setSenderPic(String senderPic) { this.senderPic = senderPic; }

    // সংশোধিত Setter মেথড (Firestore থেকে ডেটা পাওয়ার সময় এটি কার্যকর হবে)
    public void setTimestamp(Object timestamp) {
        if (timestamp instanceof Timestamp) {
            // Firestore থেকে আসলে Timestamp এ কনভার্ট করুন
            this.timestamp = ((Timestamp) timestamp).toDate();
        } else if (timestamp instanceof Date) {
            // সরাসরি Date অবজেক্ট হলে সেটি সেট করুন
            this.timestamp = (Date) timestamp;
        }
    }
}