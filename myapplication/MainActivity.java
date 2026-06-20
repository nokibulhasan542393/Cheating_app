package com.example.myapplication;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.SurfaceView;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import io.agora.rtc2.Constants;
import io.agora.rtc2.IRtcEngineEventHandler;
import io.agora.rtc2.RtcEngine;
import io.agora.rtc2.RtcEngineConfig;
import io.agora.rtc2.video.VideoCanvas;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import de.hdodenhof.circleimageview.CircleImageView;

public class MainActivity extends AppCompatActivity {

    private ImageButton btnBack, btnSend;
    private EditText messageEditText;
    private RecyclerView recyclerView;
    private ChatAdapter chatAdapter;
    private List<ChatMessage> chatList;

    private String receiverUid, myUid, myPicUrl;
    private String receiverName, receiverPic;

    private ImageButton btnAttachment, btnCamera, btnMic;
    private ImageButton btnAudioCall, btnVideoCall;
    private LinearLayout attachmentPanel;
    private LinearLayout layoutTextInput;
    private boolean isRecording = false;

    private Uri cameraImageUri;
    private boolean isCameraIntentActive = false;

    private ActivityResultLauncher<Intent> customCameraLauncher;
    private ActivityResultLauncher<Intent> galleryLauncher;
    private ActivityResultLauncher<String> requestPermissionLauncher;

    private MediaRecorder mediaRecorder;
    private String audioFilePath = null;
    private LinearLayout recordingPanel;
    private TextView txtRecordingTimer;
    private java.util.Timer recordingTimer;
    private int timerSeconds = 0;
    private ActivityResultLauncher<String> recordAudioPermissionLauncher;

    // 🚀 Agora এবং নতুন UI এর জন্য ভ্যারিয়েবলসমূহ
    private RtcEngine mRtcEngine;
    private final String AGORA_APP_ID = "556a5537206e45ca8a80b00ab8dd5b50";

    private RelativeLayout videoCallContainer;
    private TextView txtCallUserName, txtCallStatus;
    private ImageButton btnEndCall, btnMuteAudio, btnSwitchCamera;

    private boolean isMuted = false;
    private boolean isVideoCallPending = false;
    private ActivityResultLauncher<String[]> callPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // সিস্টেম ইনসেট হ্যান্ডল
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            int imeHeight = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.ime()).bottom;
            int systemBars = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars()).bottom;
            v.setPadding(0, systemBars, 0, imeHeight > 0 ? imeHeight : systemBars);
            return insets;
        });

        // ভিউগুলো ইনিশিয়ালাইজ করা
        recyclerView = findViewById(R.id.chatRecyclerView);
        messageEditText = findViewById(R.id.messageEditText);
        btnSend = findViewById(R.id.btnSend);
        btnBack = findViewById(R.id.btnBack);
        CircleImageView civUserImage = findViewById(R.id.civUserImage);
        TextView usernameTextView = findViewById(R.id.usernameTextView);

        btnAttachment = findViewById(R.id.btnAttachment);
        btnCamera = findViewById(R.id.btnCamera);
        btnMic = findViewById(R.id.btnMic);
        btnAudioCall = findViewById(R.id.btnAudioCall);
        btnVideoCall = findViewById(R.id.btnVideoCall);

        attachmentPanel = findViewById(R.id.attachmentPanel);
        layoutTextInput = findViewById(R.id.layoutTextInput);

        // 🚀 নতুন কলিং ওভারলে ভিউ ইনিশিয়ালাইজেশন
        videoCallContainer = findViewById(R.id.videoCallContainer);
        txtCallUserName = findViewById(R.id.txtCallUserName);
        txtCallStatus = findViewById(R.id.txtCallStatus);
        btnEndCall = findViewById(R.id.btnEndCall);
        btnMuteAudio = findViewById(R.id.btnMuteAudio);
        btnSwitchCamera = findViewById(R.id.btnSwitchCamera);

        //====================== ভয়েস রেকর্ডিং ইনিশিয়ালাইজেশন =======================
        recordingPanel = findViewById(R.id.recordingPanel);
        txtRecordingTimer = findViewById(R.id.txtRecordingTimer);

        recordAudioPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) { startRecordingLogic(); }
                    else { Toast.makeText(this, "অডিও পারমিশন প্রয়োজন!", Toast.LENGTH_SHORT).show(); }
                });

        btnMic.setOnClickListener(v -> {
            if (!isRecording) {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    startRecordingLogic();
                } else {
                    recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
                }
            } else {
                stopRecordingLogic();
            }
        });

        //====================== 📞 কল রানটাইম পারমিশন হ্যান্ডলার =======================
        callPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    boolean allGranted = true;
                    for (Boolean isGranted : result.values()) {
                        if (!isGranted) { allGranted = false; break; }
                    }
                    if (allGranted) {
                        startCallLogic(isVideoCallPending);
                    } else {
                        Toast.makeText(this, "কল করার জন্য সব পারমিশন প্রয়োজন!", Toast.LENGTH_LONG).show();
                    }
                });

        // মেমোরি রিস্টোর লজিক
        if (savedInstanceState != null) {
            receiverUid = savedInstanceState.getString("receiverUid");
            receiverName = savedInstanceState.getString("userName");
            receiverPic = savedInstanceState.getString("userPic");
            myPicUrl = savedInstanceState.getString("myPicUrl");
            isCameraIntentActive = savedInstanceState.getBoolean("isCameraIntentActive", false);
            String savedUriString = savedInstanceState.getString("cameraImageUri");
            if (savedUriString != null) cameraImageUri = Uri.parse(savedUriString);
        }

        if (receiverUid == null || receiverUid.isEmpty()) {
            if (getIntent() != null) {
                receiverUid = getIntent().getStringExtra("receiverUid");
                receiverName = getIntent().getStringExtra("userName");
                receiverPic = getIntent().getStringExtra("userPic");
                myPicUrl = getIntent().getStringExtra("myPicUrl");
            }
        }

        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            myUid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        } else {
            finish();
            return;
        }

        if (receiverUid == null || receiverUid.isEmpty()) {
            Toast.makeText(this, "ইউজার কানেকশন লস্ট!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Agora সার্ভিস সেটআপ
        initializeAgoraEngine();

        // কল বাটন ক্লীক শ্রোতা
        btnAudioCall.setOnClickListener(v -> checkCallPermissionsAndStart(false));
        btnVideoCall.setOnClickListener(v -> checkCallPermissionsAndStart(true));

        // কল কন্ট্রোল অ্যাকশন সমূহ
        btnEndCall.setOnClickListener(v -> leaveChannel());
        btnMuteAudio.setOnClickListener(v -> {
            isMuted = !isMuted;
            mRtcEngine.muteLocalAudioStream(isMuted);
            btnMuteAudio.setBackgroundTintList(android.content.res.ColorStateList.valueOf(isMuted ? 0xFFE53935 : 0x55FFFFFF));
        });
        btnSwitchCamera.setOnClickListener(v -> {
            if (mRtcEngine != null) mRtcEngine.switchCamera();
        });

        if (myPicUrl == null || myPicUrl.isEmpty()) {
            FirebaseFirestore.getInstance().collection("users").document(myUid).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) myPicUrl = documentSnapshot.getString("profilePicUrl");
                    });
        }

        messageEditText.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.toString().trim().length() > 0) {
                    btnSend.setVisibility(View.VISIBLE);
                    btnMic.setVisibility(View.GONE);
                } else {
                    btnSend.setVisibility(View.GONE);
                    btnMic.setVisibility(View.VISIBLE);
                }
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        btnAttachment.setOnClickListener(v -> attachmentPanel.setVisibility(attachmentPanel.getVisibility() == View.GONE ? View.VISIBLE : View.GONE));

        // ক্যামেরা ও গ্যালারি লঞ্চার লজিক অবিকৃত রাখা হলো...
        setupMediaLaunchers();

        if (usernameTextView != null) usernameTextView.setText(receiverName);
        if (civUserImage != null && receiverPic != null) {
            Glide.with(this).load(receiverPic).placeholder(R.drawable.ic_person).into(civUserImage);
        }

        chatList = new ArrayList<>();
        chatAdapter = new ChatAdapter(chatList, myUid);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(chatAdapter);

        loadMessages();
        btnBack.setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        btnSend.setOnClickListener(v -> {
            String messageText = messageEditText.getText().toString().trim();
            if (!messageText.isEmpty()) {
                sendMessage(messageText);
                messageEditText.setText("");
            }
        });
    }

    // ====================== 🚀 Agora ও কলিং UI লজিক ======================
    private void initializeAgoraEngine() {
        try {
            RtcEngineConfig config = new RtcEngineConfig();
            config.mContext = getApplicationContext();
            config.mAppId = AGORA_APP_ID;
            config.mEventHandler = mRtcEventHandler;
            mRtcEngine = RtcEngine.create(config);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private final IRtcEngineEventHandler mRtcEventHandler = new IRtcEngineEventHandler() {
        @Override
        public void onUserJoined(int uid, int elapsed) {
            runOnUiThread(() -> {
                txtCallStatus.setText("Connected");
                setupRemoteVideo(uid);
            });
        }

        @Override
        public void onUserOffline(int uid, int reason) {
            runOnUiThread(() -> {
                Toast.makeText(MainActivity.this, "ইউজার কল কেটে দিয়েছেন", Toast.LENGTH_SHORT).show();
                leaveChannel();
            });
        }

        @Override
        public void onJoinChannelSuccess(String channel, int uid, int elapsed) {
            runOnUiThread(() -> txtCallStatus.setText("Ringing..."));
        }
    };

    private void checkCallPermissionsAndStart(boolean isVideoCall) {
        isVideoCallPending = isVideoCall;
        String[] permissions = isVideoCall ?
                new String[]{Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA} :
                new String[]{Manifest.permission.RECORD_AUDIO};

        boolean allGranted = true;
        for (String perm : permissions) {
            if (ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED) {
                allGranted = false; break;
            }
        }

        if (allGranted) {
            startCallLogic(isVideoCall);
        } else {
            callPermissionLauncher.launch(permissions);
        }
    }

    private void startCallLogic(boolean isVideoCall) {
        if (mRtcEngine == null) return;

        toggleCallLayout(true); // হোয়াটসঅ্যাপ স্টাইল লেআউট অন করা হলো
        txtCallUserName.setText(receiverName);

        if (isVideoCall) {
            mRtcEngine.enableVideo();
            setupLocalVideo();
            btnSwitchCamera.setVisibility(View.VISIBLE);
        } else {
            mRtcEngine.enableAudio();
            btnSwitchCamera.setVisibility(View.GONE);
        }

        mRtcEngine.joinChannel(null, receiverUid, "", 0);
    }

    private void toggleCallLayout(boolean isActive) {
        if (isActive) {
            videoCallContainer.setVisibility(View.VISIBLE);
        } else {
            videoCallContainer.setVisibility(View.GONE);
        }
    }

    private void setupLocalVideo() {
        FrameLayout container = findViewById(R.id.local_video_view_container);
        if (container == null) return;
        SurfaceView surfaceView = new SurfaceView(getBaseContext());
        container.removeAllViews();
        container.addView(surfaceView);
        mRtcEngine.setupLocalVideo(new VideoCanvas(surfaceView, VideoCanvas.RENDER_MODE_HIDDEN, 0));
    }

    private void setupRemoteVideo(int uid) {
        FrameLayout container = findViewById(R.id.remote_video_view_container);
        if (container == null) return;
        SurfaceView surfaceView = new SurfaceView(getBaseContext());
        container.removeAllViews();
        container.addView(surfaceView);
        mRtcEngine.setupRemoteVideo(new VideoCanvas(surfaceView, VideoCanvas.RENDER_MODE_HIDDEN, uid));
    }

    private void leaveChannel() {
        if (mRtcEngine != null) {
            mRtcEngine.leaveChannel();
        }
        toggleCallLayout(false); // কল শেষ হলে চ্যাট স্ক্রিন ফেরত আসবে
    }

    // ====================== মিডিয়া এবং অন্যান্য মেথডসমূহ ======================
    private void setupMediaLaunchers() {
        customCameraLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            isCameraIntentActive = false;
            if (result.getResultCode() == RESULT_OK && cameraImageUri != null) {
                appendLocalImageMessage(cameraImageUri);
            }
        });

        galleryLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                Uri selected = result.getData().getData();
                if (selected != null) appendLocalImageMessage(selected);
            }
        });

        requestPermissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
            if (isGranted) openCamera();
        });
    }

    private void appendLocalImageMessage(Uri uri) {
        ChatMessage localTempMsg = new ChatMessage();
        localTempMsg.setSenderId(myUid);
        localTempMsg.setReceiverId(receiverUid);
        localTempMsg.setMessage(uri.toString());
        localTempMsg.setType("local_image");
        localTempMsg.setTimestamp(new java.util.Date());
        localTempMsg.setSenderPic(myPicUrl != null ? myPicUrl : "");
        chatList.add(localTempMsg);
        chatAdapter.notifyItemInserted(chatList.size() - 1);
        recyclerView.scrollToPosition(chatList.size() - 1);
        uploadChatImageToCloudinary(uri, chatList.size() - 1);
    }

    private void openCamera() {
        try {
            File photoFile = new File(getExternalCacheDir(), "chat_temp_camera_image.jpg");
            if (photoFile.exists()) photoFile.delete();
            photoFile.createNewFile();
            cameraImageUri = androidx.core.content.FileProvider.getUriForFile(MainActivity.this, getPackageName() + ".provider", photoFile);
            Intent cameraIntent = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
            cameraIntent.putExtra(android.provider.MediaStore.EXTRA_OUTPUT, cameraImageUri);
            isCameraIntentActive = true;
            customCameraLauncher.launch(cameraIntent);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void startRecordingLogic() {
        try {
            isRecording = true;
            File audioFile = new File(getExternalCacheDir(), "chat_voice_" + System.currentTimeMillis() + ".m4a");
            audioFilePath = audioFile.getAbsolutePath();
            mediaRecorder = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) ? new MediaRecorder(this) : new MediaRecorder();
            mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            mediaRecorder.setOutputFile(audioFilePath);
            mediaRecorder.prepare();
            mediaRecorder.start();

            if (layoutTextInput != null) layoutTextInput.setVisibility(View.GONE);
            if (recordingPanel != null) recordingPanel.setVisibility(View.VISIBLE);
            if (attachmentPanel != null) attachmentPanel.setVisibility(View.GONE);

            timerSeconds = 0;
            recordingTimer = new java.util.Timer();
            recordingTimer.scheduleAtFixedRate(new java.util.TimerTask() {
                @Override public void run() {
                    runOnUiThread(() -> {
                        timerSeconds++;
                        if (txtRecordingTimer != null) txtRecordingTimer.setText(String.format("%02d:%02d", timerSeconds / 60, timerSeconds % 60));
                    });
                }
            }, 1000, 1000);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void stopRecordingLogic() {
        try {
            isRecording = false;
            if (mediaRecorder != null) {
                mediaRecorder.stop(); mediaRecorder.release(); mediaRecorder = null;
            }
            if (recordingTimer != null) recordingTimer.cancel();
            if (recordingPanel != null) recordingPanel.setVisibility(View.GONE);
            if (layoutTextInput != null) layoutTextInput.setVisibility(View.VISIBLE);

            if (audioFilePath != null) {
                File file = new File(audioFilePath);
                if (file.exists()) uploadAudioToCloudinary(Uri.fromFile(file));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void uploadAudioToCloudinary(Uri audioUri) {
        if (audioFilePath == null) return;
        MediaManager.get().upload(audioFilePath).unsigned("my_app_preset").option("resource_type", "video")
                .callback(new UploadCallback() {
                    @Override public void onStart(String requestId) {}
                    @Override public void onProgress(String requestId, long bytes, long totalBytes) {}
                    @Override public void onSuccess(String requestId, Map resultData) {
                        if (resultData != null && resultData.get("secure_url") != null) {
                            sendAudioMessage(resultData.get("secure_url").toString());
                        }
                    }
                    @Override public void onError(String requestId, ErrorInfo error) {}
                    @Override public void onReschedule(String requestId, ErrorInfo error) {}
                }).dispatch();
    }

    private void sendAudioMessage(String audioUrl) {
        if (receiverUid == null || myUid == null) return;
        String chatId = (myUid.compareTo(receiverUid) < 0) ? (myUid + "_" + receiverUid) : (receiverUid + "_" + myUid);
        Map<String, Object> messageMap = new HashMap<>();
        messageMap.put("senderId", myUid);
        messageMap.put("receiverId", receiverUid);
        messageMap.put("message", audioUrl);
        messageMap.put("type", "audio");
        messageMap.put("timestamp", new java.util.Date());
        FirebaseFirestore.getInstance().collection("chats").document(chatId).collection("messages").add(messageMap);
    }

    private void uploadChatImageToCloudinary(Uri imageUri, int position) {
        MediaManager.get().upload(imageUri).unsigned("my_app_preset").callback(new UploadCallback() {
            @Override public void onStart(String requestId) {}
            @Override public void onProgress(String requestId, long bytes, long totalBytes) {}
            @Override public void onSuccess(String requestId, Map resultData) {
                if (resultData != null && resultData.get("secure_url") != null) {
                    sendImageMessage(resultData.get("secure_url").toString());
                    if (position < chatList.size()) { chatList.remove(position); chatAdapter.notifyItemRemoved(position); }
                }
            }
            @Override public void onError(String requestId, ErrorInfo error) {}
            @Override public void onReschedule(String requestId, ErrorInfo error) {}
        }).dispatch();
    }

    private void sendImageMessage(String imageUrl) {
        if (receiverUid == null || myUid == null) return;
        String chatId = (myUid.compareTo(receiverUid) < 0) ? (myUid + "_" + receiverUid) : (receiverUid + "_" + myUid);
        Map<String, Object> messageMap = new HashMap<>();
        messageMap.put("senderId", myUid);
        messageMap.put("receiverId", receiverUid);
        messageMap.put("message", imageUrl);
        messageMap.put("type", "image");
        messageMap.put("timestamp", new java.util.Date());
        FirebaseFirestore.getInstance().collection("chats").document(chatId).collection("messages").add(messageMap);
    }

    private void sendMessage(String messageText) {
        if (receiverUid == null || myUid == null) return;
        String chatId = (myUid.compareTo(receiverUid) < 0) ? (myUid + "_" + receiverUid) : (receiverUid + "_" + myUid);
        Map<String, Object> messageMap = new HashMap<>();
        messageMap.put("senderId", myUid);
        messageMap.put("receiverId", receiverUid);
        messageMap.put("message", messageText);
        messageMap.put("type", "text");
        messageMap.put("timestamp", new java.util.Date());
        FirebaseFirestore.getInstance().collection("chats").document(chatId).collection("messages").add(messageMap);
    }

    private void loadMessages() {
        if (receiverUid == null || myUid == null) return;
        String chatId = (myUid.compareTo(receiverUid) < 0) ? (myUid + "_" + receiverUid) : (receiverUid + "_" + myUid);
        FirebaseFirestore.getInstance().collection("chats").document(chatId).collection("messages").orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener((value, error) -> {
                    if (value != null) {
                        for (DocumentChange dc : value.getDocumentChanges()) {
                            if (dc.getType() == DocumentChange.Type.ADDED) {
                                ChatMessage msg = dc.getDocument().toObject(ChatMessage.class);
                                chatList.add(msg);
                                chatAdapter.notifyItemInserted(chatList.size() - 1);
                                recyclerView.scrollToPosition(chatList.size() - 1);
                            }
                        }
                    }
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        leaveChannel();
        if (mRtcEngine != null) { RtcEngine.destroy(); mRtcEngine = null; }
    }
}