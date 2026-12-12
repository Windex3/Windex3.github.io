package com.example.inventoryapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.security.GeneralSecurityException;


public class DatabaseHelper  extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "InventoryApp.db";
    private static final int DATABASE_VERSION = 4;

    //These values are for the users table
    private static final String USERS_TABLE = "users";
    private static final String USER_ID = "id";
    private static final String USERNAME = "username";
    private static final String PASSWORD_HASH = "password_hash";
    private static final String PASSWORD_SALT = "password_salt";

    //These values are for the inventory table
    private static final String INVENTORY_TABLE = "inventory";
    private static final String ITEM_ID = "id";
    private static final String ITEM_NAME = "item_name";
    private static final String ITEM_QUANTITY = "quantity";
    private static final String ITEM_USER_ID = "user_id";


    //Constructor
    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        //Assigns the users table to createUsersTable
        String createUsersTable =
                "CREATE TABLE " + USERS_TABLE + " (" +
                        USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        USERNAME + " TEXT UNIQUE NOT NULL, " +
                        PASSWORD_HASH + " TEXT NOT NULL, " +
                        PASSWORD_SALT + " TEXT NOT NULL)";

        //Assigns the inventory table to createInventoryTable
        String createInventoryTable =
                "CREATE TABLE " + INVENTORY_TABLE + " (" +
                        ITEM_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        ITEM_USER_ID + " INTEGER NOT NULL, " +
                        ITEM_NAME + " TEXT NOT NULL, " +
                        ITEM_QUANTITY + " INTEGER NOT NULL CHECK (" +
                        ITEM_QUANTITY + " >= 0), " +
                        "FOREIGN KEY (" + ITEM_USER_ID + ") REFERENCES " +
                        USERS_TABLE + "(" + USER_ID + ") ON DELETE CASCADE)";

        //Creates the tables
        db.execSQL(createUsersTable);
        db.execSQL(createInventoryTable);

        //Creates an index to improve user specific inventory queries
        db.execSQL("CREATE INDEX idx_inventory_user_id ON " + INVENTORY_TABLE + "(" + ITEM_USER_ID + ")");

        //Creates a composite index for user specific item name queries
        db.execSQL("CREATE INDEX idx_inventory_user_name ON "
                    + INVENTORY_TABLE + "(" + ITEM_USER_ID
                    + ", " + ITEM_NAME + ")");
    }

    //This method is run if the version is upgraded
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 3) {
            throw new IllegalStateException("Unsupported legacy database version: " + oldVersion);
        }

        if (oldVersion < 4) {
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_inventory_user_name ON "
                        + INVENTORY_TABLE + "(" + ITEM_USER_ID
                        + ", " + ITEM_NAME + ")");
        }
    }

    //Adds a new user account to the users table
    public boolean addUser(String username, String password) {
        SQLiteDatabase db = this.getWritableDatabase();

        try {
            //Generates a unique salt and hashes the password
            String salt = PasswordHelper.generateSalt();
            String hashedPassword = PasswordHelper.hashPassword(password, salt);

            ContentValues values = new ContentValues();
            values.put(USERNAME, username);
            values.put(PASSWORD_HASH, hashedPassword);
            values.put(PASSWORD_SALT, salt);

            long result = db.insert(USERS_TABLE, null, values);

            return result != -1;
        }catch (GeneralSecurityException e) {
            return false;
        }
    }


    //Verifies the user's password and returns their unique ID
    public int checkUser(String username, String password) {
        SQLiteDatabase db = this.getReadableDatabase();

        String selection = USERNAME + " = ?";
        String[] selectionArgs = {username};

        try (Cursor cursor = db.query(
                USERS_TABLE,
                new String[]{USER_ID, PASSWORD_HASH, PASSWORD_SALT},
                selection,
                selectionArgs,
                null,
                null,
                null
        )) {
            if (cursor.moveToFirst()) {
                String storedHash = cursor.getString(
                        cursor.getColumnIndexOrThrow(PASSWORD_HASH));

                String salt = cursor.getString(
                        cursor.getColumnIndexOrThrow(PASSWORD_SALT));

                //Verifies the entered password against the stored hash
                if (PasswordHelper.verifyPassword(password, salt, storedHash)) {
                    return cursor.getInt(
                            cursor.getColumnIndexOrThrow(USER_ID));
                }
            }
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return -1;
        }

        return -1;
    }

    //Adds a new item to the inventory table(Create)
    public boolean addItem(String itemName, int quantity, int userId) {
        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(ITEM_NAME, itemName);
        values.put(ITEM_QUANTITY, quantity);
        values.put(ITEM_USER_ID, userId);

        long result = db.insert(INVENTORY_TABLE, null, values);

        return result != -1;
    }

    //Returns all inventory items(Read)
    public Cursor getAllItems(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();

        String selection = ITEM_USER_ID + " = ?";
        String[] selectionArgs = {String.valueOf(userId)};

        return db.query(
                INVENTORY_TABLE,
                null,
                selection,
                selectionArgs,
                null,
                null,
                null
        );
    }

    //Updates the quantity of an existing inventory item(Update)
    public boolean updateItemQuantity(int itemId, int newQuantity, int userId) {
        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(ITEM_QUANTITY, newQuantity);

        String selection = ITEM_ID + " = ? AND " + ITEM_USER_ID + " = ?";
        String[] selectionArgs = {String.valueOf(itemId), String.valueOf(userId)};

        int rowsUpdated = db.update(
                INVENTORY_TABLE,
                values,
                selection,
                selectionArgs
        );

        return rowsUpdated > 0;
    }

    //Deletes an inventory item(Delete)
    public boolean deleteItem(int itemId, int userId) {
        SQLiteDatabase db = this.getWritableDatabase();

        String selection = ITEM_ID + " = ? AND " + ITEM_USER_ID + " = ?";
        String[] selectionArgs = {String.valueOf(itemId), String.valueOf(userId)};

        int rowsDeleted = db.delete(
                INVENTORY_TABLE,
                selection,
                selectionArgs
        );

        return rowsDeleted > 0;
    }
}
