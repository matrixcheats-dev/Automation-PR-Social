package com.example

import com.example.domain.ValidationResult
import com.example.domain.ValidationUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationUtilsTest {

    @Test
    fun validateInstagramUsername_stripsAtPrefixAndAcceptsValidHandles() {
        val result = ValidationUtils.validateInstagramUsername("@creator_studio.24")
        assertTrue(result is ValidationResult.Valid)
        assertEquals("creator_studio.24", (result as ValidationResult.Valid).value)
        assertEquals("creator_studio.24", ValidationUtils.normalizeUsername("@Creator_Studio.24"))
    }

    @Test
    fun validateInstagramUsername_rejectsInvalidCharactersAndDots() {
        assertTrue(ValidationUtils.validateInstagramUsername("").isInvalid())
        assertTrue(ValidationUtils.validateInstagramUsername("bad handle!").isInvalid())
        assertTrue(ValidationUtils.validateInstagramUsername("double..dot").isInvalid())
        assertTrue(ValidationUtils.validateInstagramUsername("trailing.").isInvalid())
        assertTrue(ValidationUtils.validateInstagramUsername("a".repeat(31)).isInvalid())
    }

    @Test
    fun validateExternalUrl_allowsHttpHttpsAndBlocksDangerousSchemes() {
        assertTrue(ValidationUtils.validateExternalUrl("https://www.instagram.com/p/abc123/").isValid())
        assertTrue(ValidationUtils.validateExternalUrl("http://example.com/task").isValid())
        assertTrue(ValidationUtils.validateExternalUrl("javascript:alert(1)").isInvalid())
        assertTrue(ValidationUtils.validateExternalUrl("file:///etc/passwd").isInvalid())
        assertTrue(ValidationUtils.validateExternalUrl("data:text/html,hi").isInvalid())
        assertTrue(ValidationUtils.validateExternalUrl("not a url").isInvalid())
    }

    @Test
    fun validateSecureProxyUrl_enforcesHttpsAndBlocksPrivateOrLocalHosts() {
        assertTrue(ValidationUtils.validateSecureProxyUrl("").isValid())
        assertTrue(ValidationUtils.validateSecureProxyUrl("https://proxy.example.com/balance").isValid())
        assertTrue(ValidationUtils.validateSecureProxyUrl("http://proxy.example.com/balance").isInvalid())
        assertTrue(ValidationUtils.validateSecureProxyUrl("https://localhost/balance").isInvalid())
        assertTrue(ValidationUtils.validateSecureProxyUrl("https://127.0.0.1/balance").isInvalid())
        assertTrue(ValidationUtils.validateSecureProxyUrl("https://169.254.169.254/latest/meta-data").isInvalid())
        assertTrue(ValidationUtils.validateSecureProxyUrl("https://192.168.1.25/balance").isInvalid())
        assertTrue(ValidationUtils.validateSecureProxyUrl("https://10.0.0.5/balance").isInvalid())
        assertTrue(ValidationUtils.validateSecureProxyUrl("https://user:pass@proxy.example.com/balance").isInvalid())
    }

    @Test
    fun normalizeUrlForDeduplication_stripsWwwTrailingSlashAndCase() {
        val a = ValidationUtils.normalizeUrlForDeduplication("HTTPS://www.Instagram.com/p/XYZ123/")
        val b = ValidationUtils.normalizeUrlForDeduplication("https://instagram.com/p/XYZ123")
        assertEquals(a, b)
    }

    @Test
    fun extractFirstHttpUrl_findsLinkInSharedText() {
        val url = ValidationUtils.extractFirstHttpUrl("Check this task: https://www.instagram.com/p/test123/ please review.")
        assertEquals("https://www.instagram.com/p/test123/", url)
        assertNull(ValidationUtils.extractFirstHttpUrl("No links here"))
    }

    @Test
    fun safeCsvCell_neutralizesFormulaInjection() {
        assertEquals("\"'=CMD|' /C calc'!A0\"", ValidationUtils.safeCsvCell("=CMD|' /C calc'!A0"))
        assertEquals("\"normal \"\"text\"\"\"", ValidationUtils.safeCsvCell("normal \"text\""))
    }

    @Test
    fun maskUrlForDisplay_hidesPathDetails() {
        assertEquals("Not configured", ValidationUtils.maskUrlForDisplay(""))
        assertEquals("https://proxy.example.com/•••", ValidationUtils.maskUrlForDisplay("https://proxy.example.com/secret/path"))
    }

    private fun <T> ValidationResult<T>.isValid() = this is ValidationResult.Valid
    private fun <T> ValidationResult<T>.isInvalid() = this is ValidationResult.Invalid
}
