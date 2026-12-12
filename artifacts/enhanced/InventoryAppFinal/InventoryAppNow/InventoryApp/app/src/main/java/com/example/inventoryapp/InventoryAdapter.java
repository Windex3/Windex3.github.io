package com.example.inventoryapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class InventoryAdapter  extends RecyclerView.Adapter<InventoryAdapter.InventoryViewHolder>{
    //Holds the inventory items that will be displayed in the RecyclerView
    private List<InventoryItem> inventoryItems;
    //Provides access to the inventory database
    private DatabaseHelper databaseHelper;
    private OnItemDeletedListener onItemDeletedListener;
    private OnQuantityChangedListener onQuantityChangedListener;
    private int userId;

    //Receives the inventory data and database helper from InventoryActivity
    public InventoryAdapter(List<InventoryItem> inventoryItems, DatabaseHelper databaseHelper, int userId, OnItemDeletedListener onItemDeletedListener, OnQuantityChangedListener onQuantityChangedListener) {
        this.inventoryItems = inventoryItems;
        this.databaseHelper = databaseHelper;
        this.userId = userId;
        this.onItemDeletedListener = onItemDeletedListener;
        this.onQuantityChangedListener = onQuantityChangedListener;
    }

    public interface OnItemDeletedListener {
        void onItemDeleted(InventoryItem item);
    }

    public interface OnQuantityChangedListener{
        void onQuantityChanged();
    }

    public static class InventoryViewHolder extends RecyclerView.ViewHolder {
        //UI components
        TextView itemName;
        TextView quantity;
        Button decreaseButton;
        Button increaseButton;
        Button deleteButton;

        public InventoryViewHolder(@NonNull View itemView) {
            super(itemView);

            //Connects to the UI Components
            itemName = itemView.findViewById(R.id.textView3);
            quantity = itemView.findViewById(R.id.textView5);
            decreaseButton = itemView.findViewById(R.id.button3);
            increaseButton = itemView.findViewById(R.id.button5);
            deleteButton = itemView.findViewById(R.id.button);
        }
    }

    //Creates a new inventory item view using item_inventory.xml
    @NonNull
    @Override
    public InventoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_inventory, parent, false);

        return new InventoryViewHolder(view);
    }

    //Places inventory data into each item displayed by the RecyclerView
    @Override
    public void onBindViewHolder(@NonNull InventoryViewHolder holder, int position) {
        InventoryItem item = inventoryItems.get(position);

        //Displays items current information
        holder.itemName.setText(item.getName());
        holder.quantity.setText(String.valueOf(item.getQuantity()));

        //Increases quantity
        holder.increaseButton.setOnClickListener(v -> {
            //If the quantity exceeds the max value an Int can be it send a error message to the user
            if (item.getQuantity() == Integer.MAX_VALUE) {
                Toast.makeText(v.getContext(), "Maximum quantity reached", Toast.LENGTH_SHORT).show();
                return;
            }

            int newQuantity = item.getQuantity() + 1;

            if (databaseHelper.updateItemQuantity(item.getId(), newQuantity, userId)) {
                item.setQuantity(newQuantity);
                holder.quantity.setText(String.valueOf(newQuantity));

                if (onQuantityChangedListener != null) {
                    onQuantityChangedListener.onQuantityChanged();
                }
            }
        });

        //Decrease quantity
        holder.decreaseButton.setOnClickListener(v -> {
            if (item.getQuantity() > 0) {
               int newQuantity = item.getQuantity() - 1;

               if (databaseHelper.updateItemQuantity(item.getId(), newQuantity, userId)) {
                   item.setQuantity(newQuantity);
                   holder.quantity.setText(String.valueOf(newQuantity));

                   //Send an SMS alert when inventory reaches zero
                   if (newQuantity == 0) {
                       SMSAlertHelper.sendLowInventoryAlert(holder.itemView.getContext(), item, userId);
                   }

                   if (onQuantityChangedListener != null) {
                       onQuantityChangedListener.onQuantityChanged();
                   }
               }
            }
        });

        //Delete item
        holder.deleteButton.setOnClickListener(v -> {
            int currentPosition = holder.getBindingAdapterPosition();

            //Make sure the item position is valid
            if (currentPosition == RecyclerView.NO_POSITION) {
                return;
            }

            //verify that the position still belongs to this item
            if(inventoryItems.get(currentPosition).getId() != item.getId()) {
                return;
            }

            //Delete from the databse first
            if(databaseHelper.deleteItem(item.getId(), userId)) {
                inventoryItems.remove(currentPosition);
                notifyItemRemoved(currentPosition);

                //Notify InventoryActivity to update the original list
                if (onItemDeletedListener != null) {
                    onItemDeletedListener.onItemDeleted(item);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return inventoryItems.size();
    }
}
