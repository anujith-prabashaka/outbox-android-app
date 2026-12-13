package com.anujith.outbox.upload;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Remembers which Blogger blog each local account uploads to.
 * Only the blog id/name/url are stored - the Google access token is never saved.
 */
public class BlogPrefs {

    private static final String PREFS = "blogger";

    private final SharedPreferences prefs;
    private final long userId;

    public BlogPrefs(Context context, long userId) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.userId = userId;
    }

    private String key(String name) {
        return name + "_" + userId;
    }

    public boolean isConnected() {
        return getBlogId() != null;
    }

    public String getBlogId() {
        return prefs.getString(key("blog_id"), null);
    }

    public String getBlogName() {
        return prefs.getString(key("blog_name"), "");
    }

    public String getBlogUrl() {
        return prefs.getString(key("blog_url"), "");
    }

    public void save(BloggerClient.Blog blog) {
        prefs.edit()
                .putString(key("blog_id"), blog.id)
                .putString(key("blog_name"), blog.name)
                .putString(key("blog_url"), blog.url)
                .apply();
    }

    public void unlink() {
        prefs.edit().remove(key("blog_id")).remove(key("blog_name")).remove(key("blog_url")).apply();
    }

    /** "anujith.blogspot.com" without the https:// part, for display. */
    public String displayUrl() {
        return getBlogUrl().replaceFirst("^https?://", "").replaceAll("/$", "");
    }
}
