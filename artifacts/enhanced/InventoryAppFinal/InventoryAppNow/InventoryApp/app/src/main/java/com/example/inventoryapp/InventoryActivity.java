package com.example.inventoryapp;

import android.os.Bundle;
import android.database.Cursor;
import android.content.Intent;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.appcompat.widget.SearchView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Comparator;
import java.util.HashMap;

public class InventoryActivity extends AppCompatActivity{
    //UI Components
    private RecyclerView recyclerView;
    private DatabaseHelper databaseHelper;
    private InventoryAdapter inventoryAdapter;
    private List<InventoryItem> inventoryItems; //Original list that stores the items returned from the database
    private List<InventoryItem> filteredItems;  //List that is returned from the searchview
    private Button addItemButton;
    private Button smsAlertsButton;
    private SearchView searchView;
    private Spinner sortSpinner;
    private HashMap<Integer, InventoryItem> inventoryMap;
    private int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inventory);

        //Retrieves the authenticated users ID
        userId = getIntent().getIntExtra("userId", -1);

        //Prevents access if a valid user ID was not provided
        if (userId <= 0) {
            Toast.makeText(this, "Invalid user session", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        //Prevents UI components from overlapping system bars
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.inventoryLayout), (v, insets) -> {
                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );
                    return insets;
                }
        );

        //Connecting to the UI components
        recyclerView = findViewById(R.id.recyclerView);
        addItemButton = findViewById(R.id.button7);
        smsAlertsButton = findViewById(R.id.button6);
        databaseHelper = new DatabaseHelper(this);
        inventoryItems = new ArrayList<>();
        searchView = findViewById(R.id.searchView);
        filteredItems = new ArrayList<>();
        sortSpinner = findViewById(R.id.sortSpinner);
        inventoryMap = new HashMap<>();

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        inventoryAdapter = new InventoryAdapter(filteredItems, databaseHelper, userId,
                deletedItem -> {
                                int itemId = deletedItem.getId();

                                //Find the item using its unique ID
                                InventoryItem item = inventoryMap.get(itemId);

                                if (item != null) {
                                    inventoryItems.remove(item);
                                    inventoryMap.remove(itemId);
                                }
                },
                //Automatically update quantity sorting
                () -> {
                    int selectedSort = sortSpinner.getSelectedItemPosition();

                    if (selectedSort == 3 || selectedSort == 4) {
                        sortInventory(selectedSort);
                    }
                });
        recyclerView.setAdapter(inventoryAdapter);

        //Sorting options
        String[] sortOptions = {
                "Default",
                "Name (A-Z)",
                "Name (Z-A)",
                "Quantity (Low-High)",
                "Quantity (High-Low)"
        };

        //Creates the dropdown adapter
        ArrayAdapter<String> sortAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                sortOptions
        );

        sortAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        sortSpinner.setAdapter(sortAdapter);

        //Filters the inventory as the user types
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                sortInventory(sortSpinner.getSelectedItemPosition());
                return true;
            }
        });

        //Sorts inventory when the user selects an option
        sortSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                        sortInventory(position);
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                        //No action needed
                    }
                }
        );

        //Opens the Add Item screen
        addItemButton.setOnClickListener(v -> {
            Intent intent = new Intent(InventoryActivity.this, AddItemActivity.class);
            intent.putExtra("userId", userId);
            startActivity(intent);
        });

        //Opens the SMS alerts screen
        smsAlertsButton.setOnClickListener(v -> {
            Intent intent = new Intent (
                    InventoryActivity.this,
                    SMSAlertsActivity.class);

            intent.putExtra("userId", userId);
            startActivity(intent);
        });


    }

    //Sorts the displayed inventory based on the selected option
    private void sortInventory(int sortOption) {
        //Rebuild the filtered list in original order before sorting
        String currentQuery = searchView.getQuery().toString().toLowerCase(Locale.ROOT).trim();

        filteredItems.clear();

        for (InventoryItem item : inventoryItems) {
            if (item.getName().toLowerCase(Locale.ROOT).contains(currentQuery)) {
                filteredItems.add(item);
            }
        }

        switch(sortOption) {
            case 1:
                //Sort by name A-Z
                filteredItems.sort(Comparator.comparing(InventoryItem::getName, String.CASE_INSENSITIVE_ORDER));
                break;

            case 2:
                //Sort by name Z-A
                filteredItems.sort(Comparator.comparing(InventoryItem::getName, String.CASE_INSENSITIVE_ORDER).reversed());
                break;

            case 3:
                //Sort by quantity Low-High
                filteredItems.sort(Comparator.comparingInt(InventoryItem::getQuantity));
                break;

            case 4:
                //Sort by quantity High-Low
                filteredItems.sort(Comparator.comparingInt(InventoryItem::getQuantity).reversed());
                break;

            default:
                //Keep the current filtered results in their original order
                break;
        }

        inventoryAdapter.notifyDataSetChanged();
    }

    //Refreshes inventory while preserving the current search
    protected void refreshInventory() {
        if (inventoryAdapter != null) {
            inventoryItems.clear();
            inventoryMap.clear();
            loadInventory();

            sortInventory(sortSpinner.getSelectedItemPosition());
        }
    }

    //Adds the new items to the inventory screen when going back to it
    @Override
    protected void onResume() {
        super.onResume();

        refreshInventory();
    }

    //Adds all the items to the inventory screen
    private void loadInventory() {
        //Closes the cursor if the program leaves the while loop for any reason
        try (Cursor cursor = databaseHelper.getAllItems(userId)) {
            //Runs until there are no more values in the cursor
            while (cursor.moveToNext()) {
                int id = cursor.getInt(
                        cursor.getColumnIndexOrThrow("id")
                );

                String name = cursor.getString(
                        cursor.getColumnIndexOrThrow("item_name")
                );

                int quantity = cursor.getInt(
                        cursor.getColumnIndexOrThrow("quantity")
                );

                InventoryItem item = new InventoryItem(id, name, quantity);

                inventoryItems.add(item);
                inventoryMap.put(id, item);
            }
        }
    }
}
