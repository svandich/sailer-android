package cl.erz.sailer.report

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class BugReportTest {

    private val trace = "java.lang.IllegalStateException: Ana Pérez\n" + (1..30).joinToString("\n") { "\tat cl.erz.sailer.A.b$it(A.kt:$it)" }

    @Test
    fun `the subject says what kind of error it was, not its message`() {
        assertEquals("Sailer 1.1.3: crash, IllegalStateException", BugReport.subject("1.1.3", trace))
        assertEquals("Sailer 1.1.3: bug", BugReport.subject("1.1.3", null))
    }

    @Test
    fun `the comment goes first, then the phone and the address`() {
        assertEquals("No carga\n\n---\nSailer 1.1.3\nhttps://www.u-cursos.cl/x", BugReport.body(" No carga ", "https://www.u-cursos.cl/x", null, "Sailer 1.1.3"))
    }

    @Test
    fun `without a comment or an address there are no gaps`() {
        assertEquals("---\nSailer 1.1.3", BugReport.body("  ", null, null, "Sailer 1.1.3"))
    }

    @Test
    fun `only the start of a crash is in the text`() {
        val body = BugReport.body("", null, trace, "Sailer 1.1.3")
        assertEquals(true, "IllegalStateException" in body && "b11(" in body)
        assertFalse("b12(" in body)
    }
}
