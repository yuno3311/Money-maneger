package com.yunk.app.moneymanger;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {
    
    public interface OnTransactionLongClickListener {
        void onLongClick(Transaction tx);
    }

    private Context context;
    private List<Transaction> transactionList;
    private OnTransactionLongClickListener longClickListener;

    public TransactionAdapter(Context context, List<Transaction> transactionList) {
        this.context = context;
        this.transactionList = transactionList;
    }

    public void setOnTransactionLongClickListener(OnTransactionLongClickListener listener) {
        this.longClickListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_transaction, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Transaction tx = transactionList.get(position);
        
        holder.tvDesc.setText(tx.getDescription());
        holder.tvDate.setText(tx.getDate());
        
        if (tx.getType().equals("income")) {
            holder.tvAmount.setText("+ " + tx.getFormattedAmount());
            holder.tvAmount.setTextColor(Color.parseColor("#22C55E")); // Green
            holder.ivIcon.setImageResource(android.R.drawable.arrow_down_float);
        } else {
            holder.tvAmount.setText("- " + tx.getFormattedAmount());
            holder.tvAmount.setTextColor(Color.parseColor("#EF4444")); // Red
            holder.ivIcon.setImageResource(android.R.drawable.arrow_up_float);
        }
        
        // Percent placeholder as requested by UI style
        holder.tvPercent.setText(""); // Can be calculated if needed

        holder.itemView.setOnLongClickListener(v -> {
            if (longClickListener != null) {
                longClickListener.onLongClick(tx);
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return transactionList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        public TextView tvDesc, tvDate, tvAmount, tvPercent;
        public ImageView ivIcon;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDesc = itemView.findViewById(R.id.tv_item_desc);
            tvDate = itemView.findViewById(R.id.tv_item_date);
            tvAmount = itemView.findViewById(R.id.tv_item_amount);
            tvPercent = itemView.findViewById(R.id.tv_item_percent);
            ivIcon = itemView.findViewById(R.id.item_icon);
        }
    }
}