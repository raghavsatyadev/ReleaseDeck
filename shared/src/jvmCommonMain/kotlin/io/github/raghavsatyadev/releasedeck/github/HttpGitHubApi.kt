package io.github.raghavsatyadev.releasedeck.github

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** GitHub's REST API. The token is only ever sent to api.github.com, and redirects drop it. */
class HttpGitHubApi(private val userAgent: String, private val now: () -> Long = System::currentTimeMillis) :
  GitHubApi {
  private val json = Json { ignoreUnknownKeys = true }

  override suspend fun releases(repo: String, token: String?): List<ReleaseDto> {
    require(parseRepo(repo) == repo) { "Not a repository: $repo" }
    return json.decodeFromString(get("/repos/$repo/releases?per_page=15", token))
  }

  override suspend fun searchRepos(query: String, token: String?): List<RepoDto> {
    val q = URLEncoder.encode("$query in:name fork:false", "UTF-8")
    return json.decodeFromString<RepoSearchDto>(get("/search/repositories?q=$q&per_page=8", token)).items
  }

  override suspend fun verifyToken(token: String) {
    val trimmed = token.trim()
    if (trimmed.isEmpty()) throw GitHubException.BadToken()
    // /rate_limit works for every PAT including zero-permission fine-grained tokens,
    // and returns 401 when the token is invalid, expired, or revoked.
    get("/rate_limit", trimmed)
  }

  private suspend fun get(path: String, token: String?): String =
    withContext(Dispatchers.IO) {
      try {
        request(API + path, token)
      } catch (_: IOException) {
        throw GitHubException.Offline()
      }
    }

  private fun request(url: String, token: String?, hops: Int = 0): String {
    val connection = URI(url).toURL().openConnection() as HttpURLConnection
    try {
      connection.connectTimeout = TIMEOUT_MS
      connection.readTimeout = TIMEOUT_MS
      connection.instanceFollowRedirects = false
      connection.setRequestProperty("Accept", "application/vnd.github+json")
      connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
      connection.setRequestProperty("User-Agent", userAgent)
      if (!token.isNullOrBlank()) connection.setRequestProperty("Authorization", "Bearer $token")
      val code = connection.responseCode
      if (code in 200..299) return connection.inputStream.bufferedReader().use { it.readText() }
      // A renamed repository answers with a redirect to its id.
      val target = connection.getHeaderField("Location")
      if (code in redirects && target != null && hops < 3 && target.startsWith("$API/")) {
        return request(target, token, hops + 1)
      }
      throw failure(connection, code)
    } finally {
      connection.disconnect()
    }
  }

  private fun failure(connection: HttpURLConnection, code: Int): GitHubException {
    val retryAfter = connection.getHeaderField("Retry-After")?.toLongOrNull()
    val spent = connection.getHeaderField("X-RateLimit-Remaining") == "0"
    return when {
      code == 401 -> GitHubException.BadToken()
      code == 404 || code == 451 -> GitHubException.NotFound()
      (code == 403 || code == 429) && (spent || retryAfter != null || code == 429) -> {
        val reset = connection.getHeaderField("X-RateLimit-Reset")?.toLongOrNull()?.times(1000)
        val at =
          when {
            retryAfter != null -> now() + retryAfter * 1000
            spent && reset != null -> reset
            else -> now() + 60_000
          }
        GitHubException.RateLimited(at)
      }
      else -> GitHubException.Http(code)
    }
  }

  private companion object {
    const val API = "https://api.github.com"
    const val TIMEOUT_MS = 20_000
    val redirects = setOf(301, 302, 307, 308)
  }
}
