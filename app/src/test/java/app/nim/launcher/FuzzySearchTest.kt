package app.nim.launcher

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FuzzySearchTest {
    @Test
    fun `ggl matches google chrome`() {
        assertNotNull(FuzzySearch.score("ggl", "googlechrome"))
    }

    @Test
    fun `unrelated query does not match`() {
        assertNull(FuzzySearch.score("xyz", "googlechrome"))
    }

    @Test
    fun `prefix ranks above subsequence`() {
        val prefix = FuzzySearch.score("goo", "googlechrome")!!
        val subsequence = FuzzySearch.score("ggl", "googlechrome")!!
        assertTrue(prefix > subsequence)
    }
}
