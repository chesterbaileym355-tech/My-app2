package com.example

import com.example.data.parser.QuestionNormalizer
import com.example.domain.model.QuestionSource
import org.junit.Assert.assertEquals
import org.junit.Test

class QuestionNormalizerTest {

    @Test
    fun `parses blank CSV template cleanly`() {
        val csv = QuestionNormalizer.buildBlankCsvTemplate()
        val parsed = QuestionNormalizer.parseCsvQuestions(csv, mapOf("the receptors" to 1))
        assertEquals(1, parsed.size)
        assertEquals(1, parsed[0].sectionId)
        assertEquals(0, parsed[0].correctIndex)
        assertEquals(QuestionSource.CLUB, parsed[0].source)
    }

    @Test
    fun `parses multi-row RFC4180 quoted CSV accurately`() {
        val csv = """
            Section,Question,OptionA,OptionB,OptionC,OptionD,CorrectLetter,Explanation
            "Acid-Base Balance","A patient has pH 7.28, PaCO2 52 mmHg. What is this?","Metabolic acidosis","Respiratory acidosis","Metabolic alkalosis","Respiratory alkalosis","B","Elevated PaCO2 with low pH indicates respiratory acidosis."
            "2","Which ion is mainly intracellular?","Na+","K+","Cl-","Ca2+","B","K+ is the major intracellular cation."
        """.trimIndent()
        val parsed = QuestionNormalizer.parseCsvQuestions(csv, mapOf("acid-base balance" to 3))
        assertEquals(2, parsed.size)
        assertEquals(3, parsed[0].sectionId)
        assertEquals(1, parsed[0].correctIndex)
        assertEquals(2, parsed[1].sectionId)
        assertEquals("K+", parsed[1].options[1])
    }
}
