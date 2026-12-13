package com.anujith.outbox.upload;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Small REST client for the Blogger API v3 (HttpURLConnection + org.json, both built into Android).
 * Every call sends the OAuth access token as a Bearer header over HTTPS.
 */
public class BloggerClient {

    private static final String BASE = "https://www.googleapis.com/blogger/v3";
    private static final int TIMEOUT_MS = 30_000;

    public static class Blog {
        public String id, name, url;
    }

    public static class Post {
        public String id, url;
    }

    /** HTTP error from Blogger, keeps the status code so the UI can explain it. */
    public static class BloggerException extends IOException {
        public final int code;

        BloggerException(int code, String message) {
            super(message);
            this.code = code;
        }
    }

    private final String token;

    public BloggerClient(String accessToken) {
        this.token = accessToken;
    }

    /** Blogs owned by the signed-in Google account. */
    public List<Blog> listBlogs() throws IOException {
        JSONObject json = request("GET", BASE + "/users/self/blogs", null, false);
        List<Blog> blogs = new ArrayList<>();
        JSONArray items = json.optJSONArray("items");
        if (items == null) return blogs;
        for (int i = 0; i < items.length(); i++) {
            JSONObject o = items.optJSONObject(i);
            if (o == null) continue;
            Blog b = new Blog();
            b.id = o.optString("id");
            b.name = o.optString("name");
            b.url = o.optString("url");
            blogs.add(b);
        }
        return blogs;
    }

    /** Publishes a new post. */
    public Post insertPost(String blogId, String title, String html) throws IOException {
        JSONObject body = postBody(blogId, title, html);
        return toPost(request("POST", BASE + "/blogs/" + blogId + "/posts/", body, false));
    }

    /** Updates a post that was uploaded before (so edits don't create duplicates). */
    public Post updatePost(String blogId, String postId, String title, String html) throws IOException {
        JSONObject body = postBody(blogId, title, html);
        // HttpURLConnection has no PATCH, Google APIs accept POST + this override header
        return toPost(request("POST", BASE + "/blogs/" + blogId + "/posts/" + postId, body, true));
    }

    // ---- helpers ----

    private static JSONObject postBody(String blogId, String title, String html) throws IOException {
        try {
            JSONObject body = new JSONObject();
            body.put("kind", "blogger#post");
            body.put("blog", new JSONObject().put("id", blogId));
            body.put("title", title);
            body.put("content", html);
            return body;
        } catch (JSONException e) {
            throw new IOException(e);
        }
    }

    private static Post toPost(JSONObject json) {
        Post p = new Post();
        p.id = json.optString("id");
        p.url = json.optString("url");
        return p;
    }

    private JSONObject request(String method, String url, JSONObject body, boolean patch) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        try {
            conn.setRequestMethod(method);
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestProperty("Accept", "application/json");
            if (patch) conn.setRequestProperty("X-HTTP-Method-Override", "PATCH");

            if (body != null) {
                byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setFixedLengthStreamingMode(bytes.length);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(bytes);
                }
            }

            int code = conn.getResponseCode();
            String text = readAll(code >= 400 ? conn.getErrorStream() : conn.getInputStream());
            if (code >= 400) throw new BloggerException(code, errorMessage(text, code));
            return text.isEmpty() ? new JSONObject() : new JSONObject(text);
        } catch (JSONException e) {
            throw new IOException("Unexpected reply from Blogger", e);
        } finally {
            conn.disconnect();
        }
    }

    private static String errorMessage(String text, int code) {
        try {
            return new JSONObject(text).getJSONObject("error").optString("message", "HTTP " + code);
        } catch (JSONException e) {
            return "HTTP " + code;
        }
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) return "";
        try (InputStream input = in; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = input.read(buf)) != -1) out.write(buf, 0, n);
            return out.toString("UTF-8");
        }
    }
}
