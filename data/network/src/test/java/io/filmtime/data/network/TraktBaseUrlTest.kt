package io.filmtime.data.network

import io.filmtime.data.network.adapter.NetworkCallAdapterFactory
import io.filmtime.data.network.trakt.PollAccessTokenRequest
import io.filmtime.data.network.trakt.TraktClientIDRequest
import io.filmtime.data.network.trakt.TraktGetTokenRequest
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Test
import kotlin.test.assertEquals

class TraktBaseUrlTest {

  private val json = Json { ignoreUnknownKeys = true }
  private val requestedUrls = mutableListOf<String>()

  // Records the outgoing URL and answers locally so nothing reaches Trakt.
  private val client = OkHttpClient.Builder()
    .addInterceptor { chain ->
      requestedUrls += chain.request().url.toString()
      Response.Builder()
        .request(chain.request())
        .protocol(Protocol.HTTP_1_1)
        .code(204)
        .message("No Content")
        .body("".toResponseBody())
        .build()
    }
    .build()

  @Test
  fun `auth service requests go to auth trakt host`() = runTest {
    val service = NetworkModule.providesTraktAuthService(
      NetworkModule.providesTraktAuthRetrofit(json, NetworkCallAdapterFactory(), client),
    )

    service.getAccessToken(TraktGetTokenRequest("code", "id", "secret", "filmtime://trakt/auth", "authorization_code"))
    service.getDeviceCode(TraktClientIDRequest("id"))
    service.pollAccessToken(PollAccessTokenRequest("device", "id", "secret"))

    assertEquals(
      listOf(
        "https://auth.trakt.tv/oauth/token",
        "https://auth.trakt.tv/oauth/device/code",
        "https://auth.trakt.tv/oauth/device/token",
      ),
      requestedUrls,
    )
  }

  @Test
  fun `api retrofit stays on api trakt host`() {
    val retrofit = NetworkModule.providesTraktRetrofit(json, NetworkCallAdapterFactory(), client)

    assertEquals("https://api.trakt.tv/", retrofit.baseUrl().toString())
  }
}
