package br.com.marinato.mesadesom.download
import org.junit.Assert.*
import org.junit.Test
class YouTubeLinksTest {
    @Test fun acceptsAndNormalizes() {
        assertEquals("https://www.youtube.com/watch?v=abcdefghijk", YouTubeLinks.canonical("https://youtu.be/abcdefghijk?si=test"))
        assertEquals("https://www.youtube.com/watch?v=abcdefghijk", YouTubeLinks.canonical("https://m.youtube.com/shorts/abcdefghijk"))
    }
    @Test fun rejectsUnsupportedLinks() {
        listOf("https://youtube.com.evil.test/watch?v=abcdefghijk","https://youtube.com@evil.test/watch?v=abcdefghijk","http://youtu.be/abcdefghijk","https://youtube.com/playlist?list=abc","https://youtu.be/short").forEach { assertNull(YouTubeLinks.canonical(it)) }
    }
    @Test fun deduplicatesSharedText() {
        assertEquals(1, YouTubeLinks.extract("Veja https://youtu.be/abcdefghijk e https://www.youtube.com/watch?v=abcdefghijk").size)
    }
}
