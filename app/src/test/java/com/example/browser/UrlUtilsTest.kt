package com.example.browser

import com.example.data.model.SearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlUtilsTest {
    @Test
    fun detectsDomainsAndUrlsAccurately() {
        assertTrue(UrlUtils.isLikelyUrl("https://duckduckgo.com"))
        assertTrue(UrlUtils.isLikelyUrl("http://example.org/path?q=1"))
        assertTrue(UrlUtils.isLikelyUrl("wikipedia.org"))
        assertTrue(UrlUtils.isLikelyUrl("localhost:8080/test"))
        assertTrue(UrlUtils.isLikelyUrl("192.168.1.1"))

        assertFalse(UrlUtils.isLikelyUrl("privacy browser android"))
        assertFalse(UrlUtils.isLikelyUrl("what is duckduckgo"))
        assertFalse(UrlUtils.isLikelyUrl("3.14"))
    }

    @Test
    fun resolvesQueriesToDefaultDuckDuckGoAndUrlsToHttps() {
        assertEquals(
            "https://duckduckgo.com/?q=tx+nova+browser",
            UrlUtils.resolveInputToUrl("tx nova browser", SearchEngine.DUCKDUCKGO),
        )
        assertEquals(
            "https://github.com/trending",
            UrlUtils.resolveInputToUrl("github.com/trending", SearchEngine.DUCKDUCKGO),
        )
        assertEquals(
            "https://search.brave.com/search?q=kotlin",
            UrlUtils.resolveInputToUrl("kotlin", SearchEngine.BRAVE),
        )
    }

    @Test
    fun extractsCleanHost() {
        assertEquals("duckduckgo.com", UrlUtils.extractDisplayHost("https://www.duckduckgo.com/?q=test"))
        assertEquals("developer.mozilla.org", UrlUtils.extractDisplayHost("https://developer.mozilla.org/en-US/"))
    }
}
