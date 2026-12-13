package com.majasociet.nafusitemobileapp.features.legal.presentation.content

import com.majasociet.nafusitemobileapp.features.support.presentation.content.SupportContent
import org.junit.Assert.assertTrue
import org.junit.Test

class LegalContentTest {
    private val documents = listOf(LegalContent.terms, LegalContent.privacy)

    @Test
    fun `every document has a title, a date and sections with text`() {
        documents.forEach { doc ->
            assertTrue(doc.title.isNotBlank())
            assertTrue(doc.lastUpdated.isNotBlank())
            assertTrue(doc.sections.isNotEmpty())
            doc.sections.forEach {
                assertTrue(it.heading.isNotBlank())
                assertTrue(it.body.isNotBlank())
            }
        }
    }

    @Test
    fun `documents are marked as drafts`() {
        assertTrue(LegalContent.DRAFT_NOTICE.contains("Sample"))
        documents.forEach { assertTrue(it.lastUpdated.startsWith("Draft")) }
    }

    @Test
    fun `help questions are filled in and contact details are clearly examples`() {
        SupportContent.faqs.forEach {
            assertTrue(it.question.isNotBlank())
            assertTrue(it.answer.isNotBlank())
        }
        assertTrue(SupportContent.EMAIL.endsWith(".example"))
    }
}
