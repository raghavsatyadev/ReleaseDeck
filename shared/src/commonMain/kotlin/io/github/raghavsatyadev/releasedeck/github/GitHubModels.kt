package io.github.raghavsatyadev.releasedeck.github

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ReleaseDto(
  @SerialName("tag_name") val tag: String,
  val name: String? = null,
  val body: String? = null,
  val draft: Boolean = false,
  val prerelease: Boolean = false,
  @SerialName("published_at") val publishedAt: String? = null,
  @SerialName("html_url") val url: String = "",
  val assets: List<AssetDto> = emptyList(),
)

@Serializable
data class AssetDto(
  val name: String,
  val size: Long = 0,
  @SerialName("browser_download_url") val url: String,
  /** "sha256:…"; GitHub fills it for files uploaded since mid 2025. */
  val digest: String? = null,
) {
  val sha256: String?
    get() = digest?.takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:")
}

@Serializable
data class RepoDto(
  @SerialName("full_name") val fullName: String,
  val description: String? = null,
  @SerialName("stargazers_count") val stars: Int = 0,
  val archived: Boolean = false,
)

@Serializable data class RepoSearchDto(val items: List<RepoDto> = emptyList())

/** A failed GitHub request; [message] is written for the user. */
sealed class GitHubException(message: String) : Exception(message) {
  /** [resetAt] is epoch milliseconds. */
  class RateLimited(val resetAt: Long) : GitHubException("GitHub's hourly limit is used up")

  class NotFound : GitHubException("Repository not found, or it is private")

  class BadToken : GitHubException("GitHub rejected the token. Check it in Settings")

  class Offline : GitHubException("Could not reach GitHub")

  class Http(val code: Int) : GitHubException("GitHub answered with error $code")
}

interface GitHubApi {
  /** Newest first as GitHub sorts them, drafts included. Throws [GitHubException]. */
  suspend fun releases(repo: String, token: String?): List<ReleaseDto>

  suspend fun searchRepos(query: String, token: String?): List<RepoDto>

  /** Verifies that [token] is accepted by GitHub. Throws [GitHubException] on invalid token or network failure. */
  suspend fun verifyToken(token: String)
}

private val slug = Regex("[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?/[A-Za-z0-9._-]+")
private val link = Regex("^(?:https?://)?(?:www\\.)?github\\.com/", RegexOption.IGNORE_CASE)

/** `owner/name` from what the user typed or pasted, or null when it is not a repository. */
fun parseRepo(input: String): String? {
  val text = input.trim()
  val path = text.replace(link, "")
  if (path == text && text.contains("://")) return null
  val parts = path.substringBefore('?').substringBefore('#').split('/').filter { it.isNotEmpty() }
  if (parts.size < 2 || (path == text && parts.size != 2)) return null
  val repo = "${parts[0]}/${parts[1].removeSuffix(".git")}"
  return repo.takeIf { slug.matches(it) }
}
