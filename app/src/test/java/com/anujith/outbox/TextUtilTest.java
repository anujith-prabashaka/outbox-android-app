package com.anujith.outbox;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.anujith.outbox.util.TextUtil;

import org.junit.Test;

public class TextUtilTest {

    @Test
    public void wordCount() {
        assertEquals(0, TextUtil.wordCount("   "));
        assertEquals(1, TextUtil.wordCount("Kottu"));
        assertEquals(8, TextUtil.wordCount("The train pulls out before\nthe light does."));
    }

    @Test
    public void snippetKeepsShortBodiesWhole() {
        assertEquals("Rain came in sideways", TextUtil.snippet("Rain came in sideways", "rain", 28));
    }

    @Test
    public void snippetCutsToTheMatch() {
        String body = "Half the kite sellers have left and the green is empty again. The monsoon flags are still up.";
        String s = TextUtil.snippet(body, "monsoon", 28);
        assertTrue(s.startsWith("…"));
        assertTrue(s.contains("The monsoon flags"));
    }

    @Test
    public void likeWildcardsAreEscaped() {
        assertEquals("100\\% \\_done", TextUtil.escapeLike("100% _done"));
    }
}
