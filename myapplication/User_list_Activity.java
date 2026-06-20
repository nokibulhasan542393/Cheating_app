package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import android.widget.PopupMenu;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

import de.hdodenhof.circleimageview.CircleImageView;

public class User_list_Activity extends AppCompatActivity {

    private CircleImageView userProfileImage;
    private ImageView btnMore;
    private String currentUserProfilePicUrl = ""; // 👈 কারেন্ট ইউজারের পিকচার সেভ রাখার জন্য গ্লোবাল ভেরিয়েবল

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_list);

        btnMore = findViewById(R.id.ivMore);
        userProfileImage = findViewById(R.id.userProfile);

        // ================ ইউজার লগ আউট মেনু হ্যান্ডলার =================
        btnMore.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(User_list_Activity.this, btnMore);
            popup.getMenuInflater().inflate(R.menu.popup_menu, popup.getMenu());

            popup.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == R.id.menu_logout) {
                    FirebaseAuth.getInstance().signOut();
                    Intent intent = new Intent(User_list_Activity.this, activity_account_manager.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                    return true;
                }
                return false;
            });
            popup.show();
        });

        // ফায়ারস্টোর থেকে বর্তমান ইউজারের প্রোফাইল ডাটা চেক ও ইমেজ লোড
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            String currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();

            FirebaseFirestore.getInstance().collection("users")
                    .document(currentUserId)
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String profilePicUrl = documentSnapshot.getString("profilePicUrl");
                            Log.d("FirestoreData", "URL পাওয়া গেছে: " + profilePicUrl);

                            if (profilePicUrl != null && !profilePicUrl.isEmpty()) {
                                currentUserProfilePicUrl = profilePicUrl; // 👈 এখানে ভেরিয়েবলে ডাটা সেভ রাখা হলো
                                String secureUrl = profilePicUrl.replace("http://", "https://");

                                Glide.with(User_list_Activity.this)
                                        .load(secureUrl)
                                        .placeholder(R.drawable.ic_person)
                                        .error(R.drawable.ic_person)
                                        .into(userProfileImage);
                            }

                            // 💡 কারেন্ট ইউজারের ডাটা নিশ্চিত হওয়ার পর অন্য ইউজারদের চ্যাট লিস্ট লোড করা নিরাপদ
                            loadOtherUsers(currentUserId);

                        } else {
                            Intent intent = new Intent(User_list_Activity.this, activity_profile_setup.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                            finish();
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e("FirestoreData", "ডেটা আনতে সমস্যা হয়েছে: " + e.getMessage());
                        loadOtherUsers(currentUserId); // ফেইল হলেও ব্যাকআপ লোড
                    });

        } else {
            Intent intent = new Intent(this, activity_login.class);
            startActivity(intent);
            finish();
        }
    }

    // চ্যাট লিস্ট লোড করার লজিক আলাদা মেথডে নেওয়া হলো এবং অ্যাডাপ্টারে নিজের পিকচার পাঠানো হলো
    private void loadOtherUsers(String currentUserId) {
        FirebaseFirestore.getInstance().collection("users")
                .whereNotEqualTo("uid", currentUserId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<User> userList = queryDocumentSnapshots.toObjects(User.class);

                    // 👈 এখানে ৩ নম্বর প্যারামিটার হিসেবে currentUserProfilePicUrl পাঠানো হলো
                    UserAdapter adapter = new UserAdapter(User_list_Activity.this, userList, currentUserProfilePicUrl);
                    RecyclerView rvUserList = findViewById(R.id.rvUserList);
                    rvUserList.setLayoutManager(new LinearLayoutManager(this));
                    rvUserList.setAdapter(adapter);
                });
    }
}