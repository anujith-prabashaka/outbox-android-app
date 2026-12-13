package com.anujith.outbox;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.anujith.outbox.upload.PostHtml;

import org.junit.Test;

public class PostHtmlTest {

    @Test
    public void paragraphsAndLineBreaks() {
        String html = PostHtml.build("Kottu", "Line one\nline two\n\nSecond para", null);
        assertTrue(html.contains("<p>Line one<br />line two</p>"));
        assertTrue(html.contains("<p>Second para</p>"));
        assertFalse(html.contains("<img"));
    }

    @Test
    public void textIsEscaped() {
        String html = PostHtml.build("x", "<script>alert(1)</script> & more", null);
        assertFalse(html.contains("<script>"));
        assertTrue(html.contains("&lt;script&gt;"));
        assertTrue(html.contains("&amp; more"));
    }

    @Test
    public void imageIsEmbeddedFirst() {
        String html = PostHtml.build("Ella \"train\"", "Body", "QUJD");
        assertTrue(html.startsWith("<p><img src=\"data:image/jpeg;base64,QUJD\""));
        assertTrue(html.contains("alt=\"Ella &quot;train&quot;\""));
    }
}
