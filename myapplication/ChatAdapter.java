package com.example.myapplication;

import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

import de.hdodenhof.circleimageview.CircleImageView;

public class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final List<ChatMessage> chatList;
    private final String myUid;

    private static final int MSG_TYPE_LEFT_TEXT_IMG = 0;
    private static final int MSG_TYPE_RIGHT_TEXT_IMG = 1;
    private static final int MSG_TYPE_LEFT_AUDIO = 2;
    private static final int MSG_TYPE_RIGHT_AUDIO = 3;

    private MediaPlayer mediaPlayer;
    private int currentlyPlayingPosition = -1;
    private RecyclerView.ViewHolder currentlyPlayingHolder = null;
    private final Handler seekBarHandler = new Handler(Looper.getMainLooper());
    private Runnable updateSeekBarRunnable;

    public ChatAdapter(List<ChatMessage> chatList, String myUid) {
        this.chatList = chatList;
        this.myUid = myUid;
    }

    @Override
    public int getItemViewType(int position) {
        ChatMessage msg = chatList.get(position);
        boolean isAudio = "audio".equals(msg.getType());

        if (msg.getSenderId().equals(myUid)) {
            return isAudio ? MSG_TYPE_RIGHT_AUDIO : MSG_TYPE_RIGHT_TEXT_IMG;
        } else {
            return isAudio ? MSG_TYPE_LEFT_AUDIO : MSG_TYPE_LEFT_TEXT_IMG;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == MSG_TYPE_RIGHT_TEXT_IMG || viewType == MSG_TYPE_RIGHT_AUDIO) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_right, parent, false);
            return new RightViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_left, parent, false);
            return new LeftViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ChatMessage msg = chatList.get(position);
        int viewType = getItemViewType(position);

        String time = "এখনই";
        if (msg.getTimestamp() != null) {
            time = new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(msg.getTimestamp());
        }

        if (holder instanceof RightViewHolder) {
            RightViewHolder rightHolder = (RightViewHolder) holder;
            rightHolder.txtTime.setText(time);
            ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) rightHolder.txtTime.getLayoutParams();

            if (viewType == MSG_TYPE_RIGHT_AUDIO) {
                rightHolder.layoutAudio.setVisibility(View.VISIBLE);
                rightHolder.txtMessage.setVisibility(View.GONE);
                rightHolder.imageContainerRight.setVisibility(View.GONE);

                params.topToBottom = rightHolder.layoutAudio.getId();
                rightHolder.txtTime.setLayoutParams(params);

                setupAudioPlayerLogic(rightHolder.btnPlayAudio, rightHolder.seekBarAudio, msg.getMessage(), position, rightHolder);
            } else {
                rightHolder.layoutAudio.setVisibility(View.GONE);
                boolean isImage = msg.getType() != null && ("image".equals(msg.getType()) || "local_image".equals(msg.getType()));
                boolean isLocal = "local_image".equals(msg.getType());

                if (isImage) {
                    rightHolder.txtMessage.setVisibility(View.GONE);
                    rightHolder.imageContainerRight.setVisibility(View.VISIBLE);
                    rightHolder.imgSent.setVisibility(View.VISIBLE);

                    params.topToBottom = rightHolder.imageContainerRight.getId();
                    rightHolder.txtTime.setLayoutParams(params);

                    if (isLocal) {
                        rightHolder.imgSent.setAlpha(0.4f);
                        rightHolder.progressUpload.setVisibility(View.VISIBLE);
                    } else {
                        rightHolder.imgSent.setAlpha(1.0f);
                        rightHolder.progressUpload.setVisibility(View.GONE);
                    }

                    Glide.with(rightHolder.itemView.getContext())
                            .load(msg.getMessage())
                            .placeholder(android.R.drawable.ic_menu_gallery)
                            .into(rightHolder.imgSent);
                } else {
                    rightHolder.imageContainerRight.setVisibility(View.GONE);
                    rightHolder.imgSent.setVisibility(View.GONE);
                    rightHolder.progressUpload.setVisibility(View.GONE);
                    rightHolder.txtMessage.setVisibility(View.VISIBLE);
                    rightHolder.txtMessage.setText(msg.getMessage());

                    params.topToBottom = rightHolder.txtMessage.getId();
                    rightHolder.txtTime.setLayoutParams(params);
                }
            }

        } else if (holder instanceof LeftViewHolder) {
            LeftViewHolder leftHolder = (LeftViewHolder) holder;
            leftHolder.txtTime.setText(time);
            ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) leftHolder.txtTime.getLayoutParams();

            String senderPic = msg.getSenderPic();
            if (senderPic != null && !senderPic.trim().isEmpty()) {
                Glide.with(leftHolder.itemView.getContext())
                        .load(senderPic.replace("http://", "https://"))
                        .placeholder(R.drawable.ic_person)
                        .error(R.drawable.ic_person)
                        .into(leftHolder.imgProfile);
            } else {
                leftHolder.imgProfile.setImageResource(R.drawable.ic_person);
            }

            if (viewType == MSG_TYPE_LEFT_AUDIO) {
                leftHolder.layoutAudio.setVisibility(View.VISIBLE);
                leftHolder.txtMessage.setVisibility(View.GONE);
                leftHolder.imgReceived.setVisibility(View.GONE);

                params.topToBottom = leftHolder.layoutAudio.getId();
                leftHolder.txtTime.setLayoutParams(params);

                setupAudioPlayerLogic(leftHolder.btnPlayAudio, leftHolder.seekBarAudio, msg.getMessage(), position, leftHolder);
            } else {
                leftHolder.layoutAudio.setVisibility(View.GONE);
                boolean isImage = msg.getType() != null && "image".equals(msg.getType());

                if (isImage) {
                    leftHolder.txtMessage.setVisibility(View.GONE);
                    leftHolder.imgReceived.setVisibility(View.VISIBLE);

                    params.topToBottom = leftHolder.imgReceived.getId();
                    leftHolder.txtTime.setLayoutParams(params);

                    Glide.with(leftHolder.itemView.getContext())
                            .load(msg.getMessage())
                            .placeholder(android.R.drawable.ic_menu_gallery)
                            .into(leftHolder.imgReceived);
                } else {
                    leftHolder.imgReceived.setVisibility(View.GONE);
                    leftHolder.txtMessage.setVisibility(View.VISIBLE);
                    leftHolder.txtMessage.setText(msg.getMessage());

                    params.topToBottom = leftHolder.txtMessage.getId();
                    leftHolder.txtTime.setLayoutParams(params);
                }
            }
        }
    }

    private void setupAudioPlayerLogic(ImageButton btnPlay, SeekBar seekBar, String audioUrl, int position, RecyclerView.ViewHolder holder) {
        if (currentlyPlayingPosition == position) {
            btnPlay.setImageResource(android.R.drawable.ic_media_pause);
            updateSeekBar(seekBar);
        } else {
            btnPlay.setImageResource(android.R.drawable.ic_media_play);
            seekBar.setProgress(0);
        }

        btnPlay.setOnClickListener(v -> {
            if (currentlyPlayingPosition == position) {
                if (mediaPlayer != null && mediaPlayer.isPlaying()) {
                    mediaPlayer.pause();
                    btnPlay.setImageResource(android.R.drawable.ic_media_play);
                } else if (mediaPlayer != null) {
                    mediaPlayer.start();
                    btnPlay.setImageResource(android.R.drawable.ic_media_pause);
                    updateSeekBar(seekBar);
                }
            } else {
                stopPlayingAudio();

                currentlyPlayingPosition = position;
                currentlyPlayingHolder = holder;
                btnPlay.setImageResource(android.R.drawable.ic_media_pause);

                mediaPlayer = new MediaPlayer();
                try {
                    mediaPlayer.setDataSource(audioUrl);
                    mediaPlayer.prepareAsync();
                    mediaPlayer.setOnPreparedListener(mp -> {
                        mp.start();
                        seekBar.setMax(mp.getDuration());
                        updateSeekBar(seekBar);
                    });

                    mediaPlayer.setOnCompletionListener(mp -> {
                        btnPlay.setImageResource(android.R.drawable.ic_media_play);
                        seekBar.setProgress(0);
                        stopPlayingAudio();
                    });
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && mediaPlayer != null && currentlyPlayingPosition == position) {
                    mediaPlayer.seekTo(progress);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void updateSeekBar(SeekBar seekBar) {
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            seekBar.setProgress(mediaPlayer.getCurrentPosition());
            updateSeekBarRunnable = () -> updateSeekBar(seekBar);
            seekBarHandler.postDelayed(updateSeekBarRunnable, 500);
        }
    }

    private void stopPlayingAudio() {
        seekBarHandler.removeCallbacks(updateSeekBarRunnable);
        if (mediaPlayer != null) {
            try {
                mediaPlayer.stop();
                mediaPlayer.release();
            } catch (Exception e) {
                e.printStackTrace();
            }
            mediaPlayer = null;
        }
        int oldPos = currentlyPlayingPosition;
        currentlyPlayingPosition = -1;
        if (oldPos != -1) {
            notifyItemChanged(oldPos);
        }
    }

    @Override
    public int getItemCount() {
        return chatList.size();
    }

    static class RightViewHolder extends RecyclerView.ViewHolder {
        TextView txtMessage, txtTime;
        ImageView imgSent;
        ProgressBar progressUpload;
        View imageContainerRight;

        LinearLayout layoutAudio;
        ImageButton btnPlayAudio;
        SeekBar seekBarAudio;

        RightViewHolder(View itemView) {
            super(itemView);
            txtMessage = itemView.findViewById(R.id.text_message_right);
            txtTime = itemView.findViewById(R.id.text_time_right);
            imgSent = itemView.findViewById(R.id.img_message_right);
            progressUpload = itemView.findViewById(R.id.progress_upload_right);
            imageContainerRight = itemView.findViewById(R.id.image_container_right);

            layoutAudio = itemView.findViewById(R.id.layout_audio_right);
            btnPlayAudio = itemView.findViewById(R.id.btn_play_audio_right);
            seekBarAudio = itemView.findViewById(R.id.seekbar_audio_right);
        }
    }

    static class LeftViewHolder extends RecyclerView.ViewHolder {
        TextView txtMessage, txtTime;
        CircleImageView imgProfile;
        ImageView imgReceived;

        LinearLayout layoutAudio;
        ImageButton btnPlayAudio;
        SeekBar seekBarAudio;

        LeftViewHolder(View itemView) {
            super(itemView);
            txtMessage = itemView.findViewById(R.id.text_message_left);
            txtTime = itemView.findViewById(R.id.text_time_left);
            imgProfile = itemView.findViewById(R.id.img_profile_left);
            imgReceived = itemView.findViewById(R.id.img_message_left);

            layoutAudio = itemView.findViewById(R.id.layout_audio_left);
            btnPlayAudio = itemView.findViewById(R.id.btn_play_audio_left);
            seekBarAudio = itemView.findViewById(R.id.seekbar_audio_left);
        }
    }
}