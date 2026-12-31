package io.filmtime.data.network.trakt

import io.filmtime.data.network.adapter.NetworkCallAdapterFactory
import io.filmtime.data.network.adapter.NetworkResponse
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlin.test.assertEquals
import kotlin.test.assertIs

class TraktAuthServiceTest {

  private val json = Json { ignoreUnknownKeys = true }
  private lateinit var server: MockWebServer
  private lateinit var service: TraktAuthService

  @Before
  fun setUp() {
    server = MockWebServer()
    server.start()
    service = Retrofit.Builder()
      .baseUrl(server.url("/"))
      .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
      .addCallAdapterFactory(NetworkCallAdapterFactory())
      .build()
      .create(TraktAuthService::class.java)
  }

  @After
  fun tearDown() {
    server.shutdown()
  }

  @Test
  fun `authorization code exchange posts to oauth token`() = runTest {
    server.enqueue(MockResponse().setBody(TOKEN_RESPONSE))

    val result = service.getAccessToken(
      TraktGetTokenRequest(
        code = "auth-code",
        clientID = "client-id",
        clientSecret = "client-secret",
        redirectURI = "filmtime://trakt/auth",
        grantType = "authorization_code",
      ),
    )

    val request = server.takeRequest()
    assertEquals("POST", request.method)
    assertEquals("/oauth/token", request.path)
    val body = json.parseToJsonElement(request.body.readUtf8()).jsonObject
    assertEquals("auth-code", body["code"]?.jsonPrimitive?.content)
    assertEquals("authorization_code", body["grant_type"]?.jsonPrimitive?.content)
    assertEquals("filmtime://trakt/auth", body["redirect_uri"]?.jsonPrimitive?.content)
    val success = assertIs<NetworkResponse.Success<TraktAccessTokenResponse>>(result)
    assertEquals("refresh", success.body?.refreshToken)
  }

  @Test
  fun `device code request posts to oauth device code and keeps verification url`() = runTest {
    server.enqueue(
      MockResponse().setBody(
        """
        {
          "device_code": "device",
          "user_code": "ABCD1234",
          "verification_url": "https://trakt.tv/activate/custom",
          "expires_in": 600,
          "interval": 5
        }
        """.trimIndent(),
      ),
    )

    val result = service.getDeviceCode(TraktClientIDRequest(clientId = "client-id"))

    val request = server.takeRequest()
    assertEquals("POST", request.method)
    assertEquals("/oauth/device/code", request.path)
    val success = assertIs<NetworkResponse.Success<TraktDeviceCodeResponse>>(result)
    assertEquals("https://trakt.tv/activate/custom", success.body?.verificationURL)
  }

  @Test
  fun `device token poll posts to oauth device token`() = runTest {
    server.enqueue(MockResponse().setBody(TOKEN_RESPONSE))

    val result = service.pollAccessToken(
      PollAccessTokenRequest(code = "device", clientID = "client-id", clientSecret = "client-secret"),
    )

    val request = server.takeRequest()
    assertEquals("POST", request.method)
    assertEquals("/oauth/device/token", request.path)
    val body = json.parseToJsonElement(request.body.readUtf8()).jsonObject
    assertEquals("device", body["code"]?.jsonPrimitive?.content)
    assertIs<NetworkResponse.Success<TraktAccessTokenResponse>>(result)
  }

  @Test
  fun `pending device authorization maps to api error`() = runTest {
    server.enqueue(
      MockResponse()
        .setResponseCode(400)
        .setBody("""{"error":"authorization_pending","error_description":"pending"}"""),
    )

    val result = service.pollAccessToken(
      PollAccessTokenRequest(code = "device", clientID = "client-id", clientSecret = "client-secret"),
    )

    val error = assertIs<NetworkResponse.ApiError<TraktErrorResponse>>(result)
    assertEquals(400, error.code)
    assertEquals("authorization_pending", error.body.error)
  }

  private companion object {
    val TOKEN_RESPONSE = """
      {
        "access_token": "access",
        "token_type": "bearer",
        "expires_in": 7200,
        "refresh_token": "refresh",
        "scope": "public",
        "created_at": 1767225600
      }
    """.trimIndent()
  }
}
