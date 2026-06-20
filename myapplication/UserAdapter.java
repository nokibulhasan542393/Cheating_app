package com.example.myapplication;

import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;

import de.hdodenhof.circleimageview.CircleImageView;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.UserViewHolder> {

    private Context context;
    private List<User> userList;
    private String myPicUrl; // 👈 নিজের ছবি চ্যাট অ্যাক্টিভিটিতে পাস করার জন্য ভেরিয়েবল

    // 👈 ৩টি প্যারামিটারসহ সংশোধিত কনস্ট্রাক্টর
    public UserAdapter(Context context, List<User> userList, String myPicUrl){
        this.context = context;
        this.userList = userList;
        this.myPicUrl = myPicUrl;
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_user, parent, false);
        return new UserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        User user = userList.get(position);
        holder.tvUserName.setText(user.getName());
        holder.tvPhone.setText(user.getPhone());

        Glide.with(context)
                .load(user.getProfilePicUrl())
                .placeholder(R.drawable.ic_person)
                .error(R.drawable.ic_person)
                .into(holder.civUserImage);

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, MainActivity.class);
            intent.putExtra("userName", user.getName());
            intent.putExtra("userPic", user.getProfilePicUrl());
            intent.putExtra("receiverUid", user.getUid());
            intent.putExtra("myPicUrl", myPicUrl); // 👈 নিজের প্রোফাইল পিকচারটি সঠিকভাবে পাঠানো হলো

            // 💡 ওএস ব্যাকগ্রাউন্ড থেকে প্রোসেস কিল করলেও যাতে স্টেট ঠিক থাকে তার গ্যারান্টি ফ্ল্যাগ
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return userList.size();
    }

    public class UserViewHolder extends RecyclerView.ViewHolder {
        CircleImageView civUserImage;
        TextView tvUserName, tvPhone;
        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            civUserImage = itemView.findViewById(R.id.civUserImage);
            tvUserName = itemView.findViewById(R.id.tvUserName);
            tvPhone = itemView.findViewById(R.id.tvPhone);
        }
    }
}