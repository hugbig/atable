package fr.atable.menus.data

import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Runs the parser on real menus kept in the git-ignored `prive/` folder, when there are any.
 * Skipped everywhere else, including on CI: real menus never enter the repository.
 */
class PrivateMenusTest {
    @Test
    fun `real menus are accepted without warnings`() {
        val files = File("../prive").listFiles { file -> file.extension == "json" }.orEmpty()
        assumeTrue("no private menu to check", files.isNotEmpty())
        files.forEach { file ->
            val result = parseMenu(file.readText())
            assertTrue("${file.name}: $result".take(300), result is ParseResult.Success && result.warnings.isEmpty())
        }
    }
}
