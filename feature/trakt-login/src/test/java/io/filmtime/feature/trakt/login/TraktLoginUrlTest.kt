package io.filmtime.feature.trakt.login

import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TraktLoginUrlTest {

  @Test
  fun `authorize url uses auth trakt host`() {
    assertTrue(TRAKT_LOGIN_URL.startsWith("https://auth.trakt.tv/oauth/authorize?"))
    assertFalse(TRAKT_LOGIN_URL.contains("api.trakt.tv"))
  }

  @Test
  fun `authorize url keeps code flow and redirect uri`() {
    assertTrue(TRAKT_LOGIN_URL.contains("response_type=code"))
    assertTrue(TRAKT_LOGIN_URL.endsWith("&redirect_uri=filmtime://trakt/auth"))
  }
}
