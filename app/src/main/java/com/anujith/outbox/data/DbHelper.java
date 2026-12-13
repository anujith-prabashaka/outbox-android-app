package com.anujith.outbox.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * Creates the local SQLite database (outbox.db).
 * Two tables: users (local sign-in) and messages (the blog posts).
 */
public class DbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "outbox.db";
    private static final int DB_VERSION = 1;

    // users table
    public static final String T_USERS = "users";
    public static final String U_ID = "id";
    public static final String U_NAME = "name";
    public static final String U_EMAIL = "email";
    public static final String U_PASSWORD_HASH = "password_hash";
    public static final String U_SALT = "salt";
    public static final String U_QUESTION = "security_question";
    public static final String U_ANSWER_HASH = "answer_hash";
    public static final String U_ANSWER_SALT = "answer_salt";
    public static final String U_CREATED = "created_at";

    // messages table
    public static final String T_MESSAGES = "messages";
    public static final String M_ID = "id";
    public static final String M_USER = "user_id";
    public static final String M_TITLE = "title";
    public static final String M_BODY = "body";
    public static final String M_IMAGE = "image_path";
    public static final String M_IMAGE_SOURCE = "image_source";
    public static final String M_STATUS = "status";
    public static final String M_REMOTE_ID = "remote_post_id";
    public static final String M_REMOTE_URL = "remote_url";
    public static final String M_CREATED = "created_at";
    public static final String M_UPDATED = "updated_at";
    public static final String M_PUBLISHED = "published_at";

    private static DbHelper instance;

    // single instance for the whole app
    public static synchronized DbHelper get(Context context) {
        if (instance == null) {
            instance = new DbHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + T_USERS + " ("
                + U_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + U_NAME + " TEXT NOT NULL, "
                + U_EMAIL + " TEXT NOT NULL UNIQUE COLLATE NOCASE, "
                + U_PASSWORD_HASH + " TEXT NOT NULL, "
                + U_SALT + " TEXT NOT NULL, "
                + U_QUESTION + " TEXT NOT NULL, "
                + U_ANSWER_HASH + " TEXT NOT NULL, "
                + U_ANSWER_SALT + " TEXT NOT NULL, "
                + U_CREATED + " INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE " + T_MESSAGES + " ("
                + M_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + M_USER + " INTEGER NOT NULL REFERENCES " + T_USERS + "(" + U_ID + ") ON DELETE CASCADE, "
                + M_TITLE + " TEXT NOT NULL DEFAULT '', "
                + M_BODY + " TEXT NOT NULL DEFAULT '', "
                + M_IMAGE + " TEXT, "
                + M_IMAGE_SOURCE + " TEXT, "
                + M_STATUS + " TEXT NOT NULL DEFAULT '" + Message.STATUS_OUTBOX + "', "
                + M_REMOTE_ID + " TEXT, "
                + M_REMOTE_URL + " TEXT, "
                + M_CREATED + " INTEGER NOT NULL, "
                + M_UPDATED + " INTEGER NOT NULL, "
                + M_PUBLISHED + " INTEGER)");

        db.execSQL("CREATE INDEX idx_messages_user ON " + T_MESSAGES
                + "(" + M_USER + ", " + M_UPDATED + " DESC)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Only version 1 exists so far. A real release would migrate instead of dropping.
        db.execSQL("DROP TABLE IF EXISTS " + T_MESSAGES);
        db.execSQL("DROP TABLE IF EXISTS " + T_USERS);
        onCreate(db);
    }
}
