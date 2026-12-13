package com.ohadsam.specialevents.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateRedirectTest {
    @Test
    fun longSignedStorageRedirectIsAllowed() {
        // GitHub redirects release downloads to a storage URL with a long signed query; rejecting it made every update check fail as "network".
        val signed = "https://release-assets.githubusercontent.com/github-production-release-asset/1/2?" + "sp=r&sig=" + "A".repeat(900)
        assertTrue(signed.length > 400)
        assertTrue(UpdateMath.validUrl(signed))
    }

    @Test
    fun absurdLengthOrForeignHostStillRejected() {
        assertFalse(UpdateMath.validUrl("https://github.com/" + "a".repeat(3000)))
        assertFalse(UpdateMath.validUrl("https://evil.example/" + "a".repeat(900)))
    }
}
