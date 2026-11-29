package com.atakmap.android.otsadmin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** Saved servers: a fixed point through JSON, safe on bad input, and labelled sensibly. */
public class OtsProfilesTest {

    private static OtsProfiles.Profile p(String name, String url, String user) {
        return new OtsProfiles.Profile(null, name, url, user, "pw-" + user);
    }

    @Test
    public void writeThenReadIsAFixedPoint() {
        List<OtsProfiles.Profile> list = new ArrayList<>();
        list = OtsProfiles.put(list, p("Field ops", "https://ots.example.org:8443", "alice"));
        list = OtsProfiles.put(list, p("", "https://inter.example.net", "bob"));
        String once = OtsProfiles.encode(list);
        List<OtsProfiles.Profile> back = OtsProfiles.decode(once);
        assertEquals(2, back.size());
        assertEquals(list.get(0).id, back.get(0).id);
        assertEquals("pw-alice", back.get(0).password);
        assertEquals("https://inter.example.net", back.get(1).url);
        // Three cycles change nothing: an id that drifted would orphan the active choice.
        assertEquals(once, OtsProfiles.encode(OtsProfiles.decode(OtsProfiles.encode(back))));
    }

    @Test
    public void unreadableStorageIsAnEmptyListNotACrash() {
        assertTrue(OtsProfiles.decode(null).isEmpty());
        assertTrue(OtsProfiles.decode("").isEmpty());
        assertTrue(OtsProfiles.decode("{not json").isEmpty());
        assertTrue(OtsProfiles.decode("{\"a\":1}").isEmpty());
        assertEquals(1, OtsProfiles.decode("[null, 3, {\"url\":\"https://x\"}]").size());
    }

    @Test
    public void labelsFallBackToTheHostAndNeverShowCredentials() {
        assertEquals("Field ops", p("Field ops", "https://a.example:8443/", "u").label());
        assertEquals("a.example:8443", p("", "https://a.example:8443/api", "u").label());
        assertEquals("a.example", OtsProfiles.host("https://user:secret@a.example/x"));
        assertEquals("(new server)", p("", "", "").label());
        assertEquals("a.example, as u", p("", "https://a.example", "u").detail());
        assertEquals("no address yet", p("", "", "").detail());
    }

    @Test
    public void putReplacesByIdAndRemoveForgets() {
        OtsProfiles.Profile a = p("A", "https://a", "x");
        List<OtsProfiles.Profile> list = OtsProfiles.put(new ArrayList<>(), a);
        list = OtsProfiles.put(list, a.withName("A renamed"));
        assertEquals(1, list.size());
        assertEquals("A renamed", OtsProfiles.find(list, a.id).name);
        assertTrue(OtsProfiles.remove(list, a.id).isEmpty());
        assertNull(OtsProfiles.find(list, "nope"));
        assertNull(OtsProfiles.find(list, null));
    }

    @Test
    public void namesAreUniqueIgnoringCaseAndTheListSortsByLabel() {
        OtsProfiles.Profile a = p("Bravo", "https://b", "x"), b = p("alpha", "https://a", "y");
        List<OtsProfiles.Profile> list = OtsProfiles.put(OtsProfiles.put(new ArrayList<>(), a), b);
        assertTrue(OtsProfiles.nameTaken(list, "BRAVO", b.id));
        assertFalse(OtsProfiles.nameTaken(list, "Bravo", a.id));   // renaming itself is fine
        assertEquals("alpha", OtsProfiles.sorted(list).get(0).name);
        assertEquals("Bravo", list.get(0).name);                   // stored order untouched
    }
}
