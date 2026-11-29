package com.atakmap.android.otsadmin;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Saved OpenTAKServer connections, one per server or operation, with one
 * active. Plain data (pure Java on org.json, unit-tested): the plugin keeps
 * the list as JSON in ATAK's preferences and copies the active entry into the
 * three single-server settings ({@link OtsSession#PREF_URL} and friends) that
 * the connect code and the ATAK Settings screen already read. So nothing
 * about connecting changed; switching is just "save the slot, load another".
 *
 * <p>Passwords are kept per profile exactly as the single server's always
 * was: in ATAK's preferences, unencrypted (the settings dialog says so). A
 * profile holds no more than the one server setting did.
 */
public final class OtsProfiles {

    public static final class Profile {
        public final String id;
        public final String name;
        public final String url;
        public final String user;
        public final String password;

        public Profile(String id, String name, String url, String user, String password) {
            this.id = id == null || id.isEmpty() ? UUID.randomUUID().toString() : id;
            this.name = name == null ? "" : name.trim();
            this.url = url == null ? "" : url.trim();
            this.user = user == null ? "" : user.trim();
            this.password = password == null ? "" : password;
        }

        /** What the list shows: the name, or the host when unnamed. */
        public String label() {
            if (!name.isEmpty())
                return name;
            String h = host(url);
            return h.isEmpty() ? "(new server)" : h;
        }

        /** "ots.example.org, as alice". */
        public String detail() {
            String h = host(url);
            return (h.isEmpty() ? "no address yet" : h) + (user.isEmpty() ? "" : ", as " + user);
        }

        public Profile withName(String n) {
            return new Profile(id, n, url, user, password);
        }
    }

    private OtsProfiles() {
    }

    /** The host part of a URL ("https://ots.example.org:8443/x" -> "ots.example.org:8443"). */
    public static String host(String url) {
        if (url == null)
            return "";
        String u = url.trim();
        int scheme = u.indexOf("://");
        if (scheme >= 0)
            u = u.substring(scheme + 3);
        int slash = u.indexOf('/');
        if (slash >= 0)
            u = u.substring(0, slash);
        int at = u.lastIndexOf('@');   // never show credentials embedded in a URL
        if (at >= 0)
            u = u.substring(at + 1);
        return u;
    }

    public static String encode(List<Profile> list) {
        JSONArray a = new JSONArray();
        try {
            for (Profile p : list) {
                JSONObject o = new JSONObject();
                o.put("id", p.id);
                o.put("name", p.name);
                o.put("url", p.url);
                o.put("user", p.user);
                o.put("password", p.password);
                a.put(o);
            }
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        return a.toString();
    }

    /** The saved list; an unreadable value gives an empty list rather than a crash. */
    public static List<Profile> decode(String json) {
        List<Profile> out = new ArrayList<>();
        if (json == null || json.trim().isEmpty())
            return out;
        try {
            JSONArray a = new JSONArray(json);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null)
                    continue;
                out.add(new Profile(o.optString("id", ""), o.optString("name", ""), o.optString("url", ""),
                        o.optString("user", ""), o.optString("password", "")));
            }
        } catch (JSONException e) {
            return new ArrayList<>();
        }
        return out;
    }

    public static Profile find(List<Profile> list, String id) {
        if (id == null)
            return null;
        for (Profile p : list)
            if (p.id.equals(id))
                return p;
        return null;
    }

    /** A copy with {@code p} replacing the entry of the same id, or added at the end. */
    public static List<Profile> put(List<Profile> list, Profile p) {
        List<Profile> out = new ArrayList<>(list);
        for (int i = 0; i < out.size(); i++)
            if (out.get(i).id.equals(p.id)) {
                out.set(i, p);
                return out;
            }
        out.add(p);
        return out;
    }

    public static List<Profile> remove(List<Profile> list, String id) {
        List<Profile> out = new ArrayList<>();
        for (Profile p : list)
            if (!p.id.equals(id))
                out.add(p);
        return out;
    }

    /** Sorted by label for the picker; the stored order is left alone. */
    public static List<Profile> sorted(List<Profile> list) {
        List<Profile> out = new ArrayList<>(list);
        Collections.sort(out, (a, b) -> a.label().compareToIgnoreCase(b.label()));
        return out;
    }

    /** True when another profile (not {@code id}) already uses this label, ignoring case. */
    public static boolean nameTaken(List<Profile> list, String name, String id) {
        String n = name == null ? "" : name.trim();
        for (Profile p : list)
            if (!p.id.equals(id) && p.label().equalsIgnoreCase(n))
                return true;
        return false;
    }
}
