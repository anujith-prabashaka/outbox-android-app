package com.anujith.outbox.data;

import static com.anujith.outbox.data.DbHelper.*;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.anujith.outbox.auth.PasswordUtil;

/** SQL for the users table: register, look up, change password. */
public class UserDao {

    private final DbHelper helper;

    public UserDao(Context context) {
        helper = DbHelper.get(context);
    }

    /** Creates the account and returns its new id. */
    public long register(String name, String email, String password, String question, String answer) {
        String salt = PasswordUtil.newSalt();
        String answerSalt = PasswordUtil.newSalt();

        ContentValues values = new ContentValues();
        values.put(U_NAME, name.trim());
        values.put(U_EMAIL, email.trim());
        values.put(U_PASSWORD_HASH, PasswordUtil.hash(password, salt));
        values.put(U_SALT, salt);
        values.put(U_QUESTION, question);
        values.put(U_ANSWER_HASH, PasswordUtil.hash(PasswordUtil.normaliseAnswer(answer), answerSalt));
        values.put(U_ANSWER_SALT, answerSalt);
        values.put(U_CREATED, System.currentTimeMillis());
        return helper.getWritableDatabase().insertOrThrow(T_USERS, null, values);
    }

    public boolean emailExists(String email) {
        return findByEmail(email) != null;
    }

    public User findByEmail(String email) {
        return findOne(U_EMAIL + " = ?", email.trim());
    }

    public User findById(long id) {
        return findOne(U_ID + " = ?", String.valueOf(id));
    }

    /** Returns the user if the email + password are correct, otherwise null. */
    public User login(String email, String password) {
        User user = findByEmail(email);
        if (user == null) return null;
        return PasswordUtil.verify(password, user.salt, user.passwordHash) ? user : null;
    }

    public boolean checkAnswer(User user, String answer) {
        return PasswordUtil.verify(PasswordUtil.normaliseAnswer(answer), user.answerSalt, user.answerHash);
    }

    public void updatePassword(long userId, String newPassword) {
        String salt = PasswordUtil.newSalt();
        ContentValues values = new ContentValues();
        values.put(U_PASSWORD_HASH, PasswordUtil.hash(newPassword, salt));
        values.put(U_SALT, salt);
        helper.getWritableDatabase().update(T_USERS, values, U_ID + " = ?",
                new String[]{String.valueOf(userId)});
    }

    private User findOne(String where, String arg) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(T_USERS, null, where, new String[]{arg}, null, null, null, "1")) {
            if (!c.moveToFirst()) return null;
            User u = new User();
            u.id = c.getLong(c.getColumnIndexOrThrow(U_ID));
            u.name = c.getString(c.getColumnIndexOrThrow(U_NAME));
            u.email = c.getString(c.getColumnIndexOrThrow(U_EMAIL));
            u.passwordHash = c.getString(c.getColumnIndexOrThrow(U_PASSWORD_HASH));
            u.salt = c.getString(c.getColumnIndexOrThrow(U_SALT));
            u.securityQuestion = c.getString(c.getColumnIndexOrThrow(U_QUESTION));
            u.answerHash = c.getString(c.getColumnIndexOrThrow(U_ANSWER_HASH));
            u.answerSalt = c.getString(c.getColumnIndexOrThrow(U_ANSWER_SALT));
            u.createdAt = c.getLong(c.getColumnIndexOrThrow(U_CREATED));
            return u;
        }
    }
}
