package com.anujith.outbox.data;

/** A local account row from the users table. */
public class User {
    public long id;
    public String name;
    public String email;
    public String passwordHash;
    public String salt;
    public String securityQuestion;
    public String answerHash;
    public String answerSalt;
    public long createdAt;
}
