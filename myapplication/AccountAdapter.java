package com.example.myapplication;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.List;
import de.hdodenhof.circleimageview.CircleImageView;

public class AccountAdapter extends RecyclerView.Adapter<AccountAdapter.ViewHolder> {
    private Context context;
    private List<AccountModel> accountList;
    private OnAccountClickListener listener; // নতুন লিসেনার

    // ইন্টারফেস তৈরি
    public interface OnAccountClickListener {
        void onAccountClick(AccountModel account);
    }

    // কনস্ট্রাক্টর আপডেট
    public AccountAdapter(Context context, List<AccountModel> accountList, OnAccountClickListener listener) {
        this.context = context;
        this.accountList = accountList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_account, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AccountModel user = accountList.get(position);
        holder.userName.setText(user.getName());
        holder.userPhone.setText("Phone: " + user.getPhone());
        Glide.with(context).load(user.getProfilePicUrl()).placeholder(R.drawable.ic_person).into(holder.userProfile);

        // ক্লিক ইভেন্ট
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onAccountClick(user);
            }
        });
    }

    @Override
    public int getItemCount() { return accountList.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        CircleImageView userProfile;
        TextView userName, userPhone;
        public ViewHolder(View itemView) {
            super(itemView);
            userProfile = itemView.findViewById(R.id.userProfile);
            userName = itemView.findViewById(R.id.userName);
            userPhone = itemView.findViewById(R.id.userPhone);
        }
    }
}