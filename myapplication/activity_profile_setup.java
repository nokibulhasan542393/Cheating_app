package com.example.myapplication;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

import de.hdodenhof.circleimageview.CircleImageView;

public class activity_profile_setup extends AppCompatActivity {
    private CircleImageView profileImage;
    private FloatingActionButton fabCamera;
    private EditText etFirstName, etLastName, etPhone;
    private Button btnSave;
    private ProgressBar progressBar;
    private Uri imageUri;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private String userId;

    private CircleImageView ivUserProfile;
    private TextView tvEmail;

    private final ActivityResultLauncher<String> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    imageUri = uri;
                    profileImage.setImageURI(uri);
                }
            });

    private final ActivityResultLauncher<Uri> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), success -> {
                if (success && imageUri != null) {
                    profileImage.setImageURI(imageUri);
                } else {
                    Toast.makeText(this, "ছবি তোলা হয়নি", Toast.LENGTH_SHORT).show();
                }
            });

    @SuppressLint("ResourceAsColor")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_setup);

        try {
            Map config = new HashMap();
            config.put("cloud_name", "dl4qe5m6m");
            config.put("api_key", "825789537551899");
            config.put("api_secret", "ZQR863cSeTg5AM6mZoRksZw614o");
            MediaManager.init(this, config);
        } catch (Exception e) {
            // Ignored
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            int imeHeight = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            int systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            v.setPadding(0, 0, 0, imeHeight > 0 ? imeHeight : systemBars);
            return insets;
        });

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        userId = mAuth.getCurrentUser().getUid();

        ivUserProfile = findViewById(R.id.ivUserProfile);
        profileImage = findViewById(R.id.profileImage);
        fabCamera = findViewById(R.id.fabCamera);
        etFirstName = findViewById(R.id.etFirstName);
        etLastName = findViewById(R.id.etLastName);
        etPhone = findViewById(R.id.etPhone);
        btnSave = findViewById(R.id.btnSave);
        progressBar = findViewById(R.id.progressBar);

        fabCamera.setOnClickListener(v -> {
            if (checkSelfPermission(android.Manifest.permission.CAMERA) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.CAMERA}, 1001);
            } else {
                showImagePickerDialog();
            }
        });

        btnSave.setOnClickListener(v -> startProfileSetupProcess());

        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            tvEmail = findViewById(R.id.tvEmail);
            if (tvEmail != null) {
                tvEmail.setText(user.getEmail());
                tvEmail.setTypeface(null, Typeface.BOLD_ITALIC);
            }
            if (user.getPhotoUrl() != null) {
                String photoUrl = user.getPhotoUrl().toString();
                com.bumptech.glide.Glide.with(this)
                        .load(photoUrl)
                        .placeholder(R.drawable.ic_person)
                        .into(ivUserProfile);
            }
        }
    }

    private void showImagePickerDialog() {
        final CharSequence[] options = {"ক্যামেরা থেকে তুলুন", "গ্যালারি থেকে নিন", "বাতিল"};
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("প্রোফাইল ছবি পরিবর্তন");
        builder.setItems(options, (dialog, item) -> {
            if (options[item].equals("ক্যামেরা থেকে তুলুন")) {
                imageUri = createTempImageUri();
                cameraLauncher.launch(imageUri);
            } else if (options[item].equals("গ্যালারি থেকে নিন")) {
                galleryLauncher.launch("image/*");
            } else {
                dialog.dismiss();
            }
        });
        builder.show();
    }

    private Uri createTempImageUri() {
        try {
            java.io.File photoFile = new java.io.File(getExternalCacheDir(), "profile_temp.jpg");
            return androidx.core.content.FileProvider.getUriForFile(this,
                    "com.example.myapplication.provider", photoFile);
        } catch (Exception e) {
            Toast.makeText(this, "ফাইল পাথ তৈরি করতে সমস্যা হয়েছে", Toast.LENGTH_SHORT).show();
            return null;
        }
    }

    // 🌟 ডাটা ভ্যালিডেশন এবং ইউনিক ফোন নম্বর চেক লজিক
    private void startProfileSetupProcess() {
        String firstName = etFirstName.getText().toString().trim();
        String lastName = etLastName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();

        if (imageUri == null) {
            Toast.makeText(this, "দয়া করে একটি প্রোফাইল ছবি দিন", Toast.LENGTH_SHORT).show();
            return;
        }
        if (firstName.isEmpty() || lastName.isEmpty()) {
            Toast.makeText(this, "নামের অংশগুলো খালি রাখা যাবে না", Toast.LENGTH_SHORT).show();
            return;
        }

        // মোবাইল নম্বর ক্লিন করা (স্পেস, ড্যাশ ইত্যাদি রিমুভ করা)
        phone = phone.replaceAll("[\\s\\-\\(\\)]", "");

        // 🌟 সমাধান ১: নিখুঁত ১১ ডিজিট ভ্যালিডেশন লজিক
        if (phone.length() != 11 || !phone.startsWith("01")) {
            Toast.makeText(this, "দয়া করে সঠিক ১১ ডিজিটের মোবাইল নম্বর দিন (যেমন: 01XXXXXXXXX)", Toast.LENGTH_LONG).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        btnSave.setEnabled(false);

        final String finalPhone = phone;
        final String fullName = firstName + " " + lastName;

        // 🌟 সমাধান ২: ফায়ারস্টোরে চেক করা হচ্ছে এই নম্বরটি আগে কেউ ব্যবহার করেছে কি না
        db.collection("users")
                .whereEqualTo("phone", finalPhone)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        // নম্বরটি ইতিমধ্যে ডাটাবেসে অন্য কোনো ডকুমেন্টে বিদ্যমান আছে
                        progressBar.setVisibility(View.GONE);
                        btnSave.setEnabled(true);
                        Toast.makeText(activity_profile_setup.this, "এই মোবাইল নম্বরটি ইতিমধ্যে অন্য একটি অ্যাকাউন্টে ব্যবহার করা হয়েছে!", Toast.LENGTH_LONG).show();
                    } else {
                        // নম্বরটি একদম নতুন, তাই সরাসরি আপলোড প্রসেস শুরু হবে
                        uploadToCloudinary(fullName, finalPhone);
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    btnSave.setEnabled(true);
                    Toast.makeText(activity_profile_setup.this, "সার্ভার চেক ব্যর্থ! আবার চেষ্টা করুন।", Toast.LENGTH_SHORT).show();
                });
    }

    // 🌟 ক্লাউডিনারিতে ইমেজ আপলোড
    private void uploadToCloudinary(String fullName, String phone) {
        MediaManager.get().upload(imageUri)
                .unsigned("my_app_preset")
                .callback(new UploadCallback() {
                    @Override
                    public void onStart(String requestId) {}

                    @Override
                    public void onProgress(String requestId, long bytes, long totalBytes) {}

                    @Override
                    public void onSuccess(String requestId, Map resultData) {
                        String cloudinaryUrl = resultData.get("url").toString().replace("http://", "https://");
                        saveToFirestore(cloudinaryUrl, fullName, phone);
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        progressBar.setVisibility(View.GONE);
                        btnSave.setEnabled(true);
                        Toast.makeText(activity_profile_setup.this, "ইমেজ আপলোড ব্যর্থ: " + error.getDescription(), Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onReschedule(String requestId, ErrorInfo error) {}
                }).dispatch();
    }

    // 🌟 ফায়ারস্টোর এবং লোকাল SharedPreferences-এ ডেটা সেভ
    private void saveToFirestore(String imageUrl, String fullName, String phone) {
        Map<String, Object> userMap = new HashMap<>();
        userMap.put("name", fullName);
        userMap.put("phone", phone);
        userMap.put("profilePicUrl", imageUrl);
        userMap.put("uid", userId);

        db.collection("users").document(userId).set(userMap)
                .addOnSuccessListener(aVoid -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "প্রোফাইল সফলভাবে তৈরি হয়েছে!", Toast.LENGTH_SHORT).show();

                    FirebaseUser currentUser = mAuth.getCurrentUser();
                    String email = (currentUser != null && currentUser.getEmail() != null) ? currentUser.getEmail() : "";

                    saveAccountLocally(fullName, email, phone, imageUrl, userId);

                    Intent intent = new Intent(this, User_list_Activity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    btnSave.setEnabled(true);
                    Toast.makeText(this, "ডাটাবেস সেভ ব্যর্থ!", Toast.LENGTH_SHORT).show();
                });
    }

    private void saveAccountLocally(String name, String email, String phone, String profilePicUrl, String uid) {
        SharedPreferences sharedPreferences = getSharedPreferences("SavedAccounts", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();

        String existingAccounts = sharedPreferences.getString("account_list", "");
        String newAccountData = email + "|" + name + "|" + phone + "|" + profilePicUrl + "|" + uid;

        if (!existingAccounts.contains(email)) {
            if (!existingAccounts.isEmpty()) {
                existingAccounts += ",," + newAccountData;
            } else {
                existingAccounts = newAccountData;
            }
            editor.putString("account_list", existingAccounts);
            editor.apply();
        }
    }

    @Override
    public void onBackPressed() {
        FirebaseAuth.getInstance().signOut();
        Intent intent = new Intent(activity_profile_setup.this, activity_login.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
        super.onBackPressed();
    }
}