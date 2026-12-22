package com.rider.aidesk.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentTextToolsTest {
    @Test
    fun smallDocumentIsReturnedWithoutChanges() {
        val source = "[Page 1]\nA short document."
        assertEquals(source, DocumentTextTools.relevantContext(source, "short"))
    }

    @Test
    fun largePdfRetrievalKeepsMatchingPageMarker() {
        val source = "[Page 1]\n" + "unrelated material ".repeat(1_200) +
            "\n[Page 2]\nThe contract penalty clause is twelve percent."
        val result = DocumentTextTools.relevantContext(source, "contract penalty clause")

        assertTrue(result.startsWith("[Page 2]"))
        assertTrue(result.contains("contract penalty clause"))
        assertFalse(result.contains("[Page 1]"))
        assertTrue(result.length <= DocumentTextTools.MAX_CONTEXT_CHARS)
    }

    @Test
    fun longSinglePageRetrievalKeepsMatchNearEndOfPage() {
        val source = "[Page 4]\\n" + "ordinary text ".repeat(1_500) +
            "unique late keyword appears near the end."
        val result = DocumentTextTools.relevantContext(source, "unique late keyword")

        assertTrue(result.startsWith("[Page 4]"))
        assertTrue(result.contains("unique late keyword"))
        assertTrue(result.length <= DocumentTextTools.MAX_CONTEXT_CHARS)
    }

    @Test
    fun emptySearchReturnsNoMatches() {
        assertTrue(DocumentTextTools.findMatches("Some document text", "   ").isEmpty())
    }

    @Test
    fun searchIsCaseInsensitiveAndIncludesPageReference() {
        val result = DocumentTextTools.findMatches("[Page 7]\nThe Project Budget is approved.", "project budget")

        assertEquals(1, result.size)
        assertTrue(result.single().startsWith("[Page 7]"))
        assertTrue(result.single().contains("Project Budget"))
    }

    @Test
    fun searchReturnsAtMostThirtyMatches() {
        val source = "[Page 1] " + List(45) { "target" }.joinToString(" ")
        assertEquals(30, DocumentTextTools.findMatches(source, "target").size)
    }

    @Test
    fun contextWithoutMatchingTermsIsBounded() {
        val source = "x".repeat(20_000)
        val result = DocumentTextTools.relevantContext(source, "not-present")

        assertEquals(DocumentTextTools.MAX_CONTEXT_CHARS, result.length)
    }
}
