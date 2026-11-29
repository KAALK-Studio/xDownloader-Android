package com.example.download

import java.io.ByteArrayInputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.CertificateExpiredException
import java.security.cert.CertificateFactory
import java.security.cert.CertificateNotYetValidException
import java.security.cert.X509Certificate
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManager
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.ConnectionSpec
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.Credentials
import okhttp3.Dispatcher
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

data class HttpTaskOverrides(
  val username: String? = null,
  val password: String? = null,
  val approvedCertHost: String? = null,
  val approvedCertSha256: String? = null,
  val allowInsecureRedirect: Boolean = false,
)

class HttpAuthRequiredException(
  val host: String,
  val realm: String?,
  val isProxy: Boolean,
  val wrongCredentials: Boolean,
  val previousUsername: String = "",
) : IOException("Authentication required for $host")

class UntrustedSslException(
  val host: String,
  val url: String,
  val reason: String,
  val certSha256: String?,
  val certSubject: String?,
  val certIssuer: String?,
  cause: Throwable? = null,
) : IOException("Unverified TLS certificate for $host: $reason", cause)

class InsecureRedirectException(
  val fromUrl: String,
  val toUrl: String,
  val targetHost: String,
) : IOException("Redirecting from HTTPS to insecure HTTP ($targetHost)")

class RemoteFileNotFoundException(
  val code: Int,
  override val message: String,
) : IOException(message)

class MultiSegmentRejectedException(
  val code: Int,
  override val message: String,
) : IOException(message)

/**
 * In-memory cookie jar scoped to HTTP transfers so download mirrors that set
 * session cookies before redirecting to the binary CDN succeed reliably.
 */
class SessionMemoryCookieJar : CookieJar {
  private val store = ConcurrentHashMap<String, MutableList<Cookie>>()

  override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
    if (cookies.isEmpty()) return
    val hostKey = url.host.lowercase(Locale.US)
    val now = System.currentTimeMillis()
    store.compute(hostKey) { _, existing ->
      val list = existing ?: mutableListOf()
      synchronized(list) {
        for (c in cookies) {
          list.removeAll { it.name == c.name && it.domain == c.domain && it.path == c.path }
          if (c.expiresAt > now) {
            list.add(c)
          }
        }
      }
      list
    }
  }

  override fun loadForRequest(url: HttpUrl): List<Cookie> {
    val now = System.currentTimeMillis()
    val out = mutableListOf<Cookie>()
    val iter = store.entries.iterator()
    while (iter.hasNext()) {
      val entry = iter.next()
      val list = entry.value
      synchronized(list) {
        list.removeAll { it.expiresAt <= now }
        for (c in list) {
          if (c.matches(url)) {
            out.add(c)
          }
        }
      }
    }
    return out
  }
}

/**
 * Handles:
 * - Automatic AIA (Authority Information Access) intermediate CA resolution for incomplete server chains
 *   while ALWAYS verifying augmented chains through the platform system X509TrustManager.
 * - Task-scoped certificate SHA-256 pinning when the user explicitly confirms an unverified certificate.
 * - Safe manual redirect traversal that intercepts HTTPS -> HTTP downgrades before following.
 * - HTTP Basic & Digest authentication challenges without failing the download.
 */
class HttpSecurityHelper {
  companion object {
    private const val MAX_REDIRECT_HOPS = 12
    private const val MAX_AIA_DEPTH = 3
    private const val MAX_AIA_BYTES = 512 * 1024
    private const val OID_AIA_EXT = "1.3.6.1.5.5.7.1.1"
    private const val OID_CA_ISSUERS = "1.3.6.1.5.5.7.48.2"
  }

  val cookieJar = SessionMemoryCookieJar()
  private val digestNonceCounter = AtomicInteger(1)
  private val cachedIntermediatesByHost = ConcurrentHashMap<String, List<X509Certificate>>()

  private val systemTrustManager: X509TrustManager by lazy {
    val factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
    factory.init(null as KeyStore?)
    factory.trustManagers.filterIsInstance<X509TrustManager>().firstOrNull()
      ?: throw IllegalStateException("System X509TrustManager unavailable")
  }

  private val defaultHostnameVerifier: HostnameVerifier by lazy {
    HttpsURLConnection.getDefaultHostnameVerifier()
  }

  private val aiaFetchClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(8, TimeUnit.SECONDS)
      .readTimeout(8, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(false)
      .build()
  }

  fun createBaseClient(): OkHttpClient {
    val dispatcher =
      Dispatcher().apply {
        maxRequests = 256
        maxRequestsPerHost = 128
      }
    return OkHttpClient.Builder()
      .dispatcher(dispatcher)
      .connectionPool(ConnectionPool(64, 2, TimeUnit.MINUTES))
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .followRedirects(false)
      .followSslRedirects(false)
      .retryOnConnectionFailure(true)
      .cookieJar(cookieJar)
      .connectionSpecs(
        listOf(
          ConnectionSpec.MODERN_TLS,
          ConnectionSpec.COMPATIBLE_TLS,
          ConnectionSpec.CLEARTEXT,
        )
      )
      .build()
  }

  fun clientForTask(baseClient: OkHttpClient, overrides: HttpTaskOverrides): OkHttpClient {
    val trustManager = TaskAwareTrustManager(overrides)
    val sslContext = SSLContext.getInstance("TLS").apply {
      init(null, arrayOf<TrustManager>(trustManager), SecureRandom())
    }
    val verifier =
      HostnameVerifier { hostname, session ->
        if (defaultHostnameVerifier.verify(hostname, session)) {
          return@HostnameVerifier true
        }
        val approvedHost = overrides.approvedCertHost
        val approvedSha = overrides.approvedCertSha256
        if (approvedHost != null && approvedSha != null && hostsMatch(hostname, approvedHost)) {
          val leaf = runCatching { session.peerCertificates.firstOrNull() as? X509Certificate }.getOrNull()
          val leafSha = leaf?.let(::sha256Hex)
          return@HostnameVerifier leafSha != null && leafSha.equals(approvedSha, ignoreCase = true)
        }
        false
      }
    return baseClient
      .newBuilder()
      .sslSocketFactory(sslContext.socketFactory, trustManager)
      .hostnameVerifier(verifier)
      .build()
  }

  private inner class TaskAwareTrustManager(
    private val overrides: HttpTaskOverrides,
  ) : X509TrustManager {
    override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {
      systemTrustManager.checkClientTrusted(chain, authType)
    }

    override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
      if (chain.isNullOrEmpty()) {
        throw CertificateException("Empty server certificate chain")
      }
      val leaf = chain[0]
      val leafHostHint = extractDnsHint(leaf)
      val cachedExtras =
        if (leafHostHint != null) cachedIntermediatesByHost[leafHostHint.lowercase(Locale.US)]
        else null

      val augmented =
        if (!cachedExtras.isNullOrEmpty()) {
          val seen = HashSet<String>(chain.size + cachedExtras.size)
          val merged = ArrayList<X509Certificate>(chain.size + cachedExtras.size)
          for (c in chain) {
            if (seen.add(sha256Hex(c))) merged.add(c)
          }
          for (c in cachedExtras) {
            if (seen.add(sha256Hex(c))) merged.add(c)
          }
          merged.toTypedArray()
        } else {
          chain
        }

      try {
        systemTrustManager.checkServerTrusted(augmented, authType)
      } catch (ce: CertificateException) {
        val approvedSha = overrides.approvedCertSha256
        val leafSha = sha256Hex(leaf)
        if (approvedSha != null && leafSha.equals(approvedSha, ignoreCase = true)) {
          // Verified against the exact SHA-256 certificate fingerprint explicitly confirmed by the user.
          return
        }
        throw ce
      }
    }

    override fun getAcceptedIssuers(): Array<X509Certificate> = systemTrustManager.acceptedIssuers
  }

  /**
   * Executes an HTTP request with:
   * - AIA auto-resolution + retry when a server omits intermediate CAs
   * - Manual redirect following with HTTPS -> HTTP downgrade confirmation prompt
   * - 401/407 Basic & Digest auth retry / interactive credentials prompt
   */
  fun executeGuarded(
    baseClient: OkHttpClient,
    initialRequest: Request,
    overrides: HttpTaskOverrides,
    onCallCreated: (Call) -> Unit,
  ): Response {
    var client = clientForTask(baseClient, overrides)
    var currentReq = initialRequest
    var triedCredentials = false
    var attemptedAiaForHost: String? = null

    var hop = 0
    while (true) {
      val response: Response =
        try {
          val call = client.newCall(currentReq)
          onCallCreated(call)
          call.execute()
        } catch (sslEx: IOException) {
          if (isTlsFailure(sslEx)) {
            val host = currentReq.url.host
            val port = currentReq.url.port
            val inspected = inspectPeerCertificates(host, port)
            val leaf = inspected.chain.firstOrNull()
            val leafSha = leaf?.let(::sha256Hex)

            val alreadyApproved =
              overrides.approvedCertHost != null &&
                overrides.approvedCertSha256 != null &&
                hostsMatch(host, overrides.approvedCertHost) &&
                leafSha != null &&
                leafSha.equals(overrides.approvedCertSha256, ignoreCase = true)

            if (!alreadyApproved && attemptedAiaForHost != host && inspected.chain.isNotEmpty()) {
              attemptedAiaForHost = host
              if (tryResolveAiaChain(host, inspected.chain)) {
                client = clientForTask(baseClient, overrides)
                continue
              }
            }

            if (alreadyApproved) {
              throw sslEx
            }

            throw UntrustedSslException(
              host = host,
              url = currentReq.url.toString(),
              reason = classifySslReason(sslEx, inspected.failure ?: sslEx, leaf),
              certSha256 = leafSha,
              certSubject = leaf?.subjectX500Principal?.name,
              certIssuer = leaf?.issuerX500Principal?.name,
              cause = sslEx,
            )
          }
          throw sslEx
        }

      val code = response.code
      if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
        val location = response.header("Location")
        response.close()
        if (location.isNullOrBlank()) {
          throw IOException("HTTP $code redirect missing Location header")
        }
        val nextUrl = currentReq.url.resolve(location)
          ?: throw IOException("Invalid redirect target: $location")

        if (hop >= MAX_REDIRECT_HOPS) {
          throw IOException("Too many redirects ($MAX_REDIRECT_HOPS)")
        }

        // Ask the user before downgrading from HTTPS to an unencrypted HTTP destination
        if (currentReq.url.isHttps && !nextUrl.isHttps && !overrides.allowInsecureRedirect) {
          throw InsecureRedirectException(
            fromUrl = currentReq.url.toString(),
            toUrl = nextUrl.toString(),
            targetHost = nextUrl.host,
          )
        }

        val sameOrigin =
          currentReq.url.scheme == nextUrl.scheme &&
            currentReq.url.host.equals(nextUrl.host, ignoreCase = true) &&
            currentReq.url.port == nextUrl.port

        val nextMethod =
          when {
            code == 303 && currentReq.method != "HEAD" -> "GET"
            (code == 301 || code == 302) && currentReq.method !in listOf("GET", "HEAD") -> "GET"
            else -> currentReq.method
          }

        val reqBuilder =
          currentReq
            .newBuilder()
            .url(nextUrl)
            .method(nextMethod, if (nextMethod == "GET" || nextMethod == "HEAD") null else currentReq.body)
            .header("Referer", currentReq.url.toString())

        if (!sameOrigin) {
          reqBuilder.removeHeader("Authorization")
          reqBuilder.removeHeader("Proxy-Authorization")
        }
        currentReq = reqBuilder.build()
        hop++
        continue
      }

      if (code == 401 || code == 407) {
        val isProxy = code == 407
        val challengeHeader =
          response.header(if (isProxy) "Proxy-Authenticate" else "WWW-Authenticate")
        val realm = parseAuthParam(challengeHeader, "realm")
        response.close()

        val user = overrides.username
        val pass = overrides.password
        if (!triedCredentials && (!user.isNullOrEmpty() || !pass.isNullOrEmpty())) {
          triedCredentials = true
          val authValue =
            buildAuthHeader(
              challengeHeader = challengeHeader,
              username = user.orEmpty(),
              password = pass.orEmpty(),
              method = currentReq.method,
              uriPath = currentReq.url.encodedPath.ifEmpty { "/" } +
                (currentReq.url.encodedQuery?.let { "?$it" } ?: ""),
            )
          if (authValue != null) {
            val headerName = if (isProxy) "Proxy-Authorization" else "Authorization"
            currentReq = currentReq.newBuilder().header(headerName, authValue).build()
            continue
          }
        }

        throw HttpAuthRequiredException(
          host = currentReq.url.host,
          realm = realm,
          isProxy = isProxy,
          wrongCredentials = triedCredentials,
          previousUsername = user.orEmpty(),
        )
      }

      return response
    }
  }

  private data class PeerInspection(
    val chain: List<X509Certificate>,
    val failure: Throwable?,
  )

  private fun inspectPeerCertificates(host: String, port: Int): PeerInspection {
    var captured: List<X509Certificate> = emptyList()
    var failure: Throwable? = null

    val capturingTrust =
      object : X509TrustManager {
        override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {
          systemTrustManager.checkClientTrusted(chain, authType)
        }

        override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
          if (!chain.isNullOrEmpty()) {
            captured = chain.toList()
          }
          try {
            systemTrustManager.checkServerTrusted(chain, authType)
          } catch (ce: CertificateException) {
            failure = ce
            throw ce
          }
        }

        override fun getAcceptedIssuers(): Array<X509Certificate> =
          systemTrustManager.acceptedIssuers
      }

    var socket: SSLSocket? = null
    try {
      val ctx = SSLContext.getInstance("TLS").apply {
        init(null, arrayOf<TrustManager>(capturingTrust), SecureRandom())
      }
      socket = ctx.socketFactory.createSocket() as SSLSocket
      socket.soTimeout = 10_000
      runCatching {
        val sniClass = Class.forName("javax.net.ssl.SNIHostName")
        val sni = sniClass.getConstructor(String::class.java).newInstance(host)
        val params = socket.sslParameters
        params.serverNames = listOf(sni as javax.net.ssl.SNIServerName)
        socket.sslParameters = params
      }
      socket.connect(InetSocketAddress(host, port), 10_000)
      socket.startHandshake()
      if (captured.isEmpty()) {
        captured = socket.session.peerCertificates.filterIsInstance<X509Certificate>()
      }
    } catch (t: Throwable) {
      if (failure == null) failure = t
    } finally {
      runCatching { socket?.close() }
    }
    return PeerInspection(chain = captured, failure = failure)
  }

  /**
   * Attempts to complete an incomplete TLS certificate chain by resolving
   * AuthorityInformationAccess (id-ad-caIssuers) URLs and validating the augmented chain
   * through the platform's real system X509TrustManager.
   */
  private fun tryResolveAiaChain(host: String, initialChain: List<X509Certificate>): Boolean {
    if (initialChain.isEmpty()) return false
    val accumulated = initialChain.toMutableList()
    val fetched = mutableListOf<X509Certificate>()
    val seenSha = accumulated.mapTo(HashSet()) { sha256Hex(it) }

    var frontier: List<X509Certificate> = listOf(initialChain.last())
    repeat(MAX_AIA_DEPTH) {
      val nextFrontier = mutableListOf<X509Certificate>()
      for (cert in frontier) {
        val urls = extractAiaCaIssuerUrls(cert)
        for (url in urls) {
          val downloaded = fetchCertificatesFromUrl(url)
          for (candidate in downloaded) {
            if (seenSha.add(sha256Hex(candidate))) {
              accumulated.add(candidate)
              fetched.add(candidate)
              nextFrontier.add(candidate)
            }
          }
        }
      }
      if (nextFrontier.isEmpty()) return@repeat

      val validNow =
        runCatching {
          systemTrustManager.checkServerTrusted(accumulated.toTypedArray(), "RSA")
          true
        }.getOrDefault(false)

      if (validNow) {
        val leafHostHint = extractDnsHint(initialChain.first())
        cachedIntermediatesByHost[host.lowercase(Locale.US)] = fetched.toList()
        if (!leafHostHint.isNullOrBlank()) {
          cachedIntermediatesByHost[leafHostHint.lowercase(Locale.US)] = fetched.toList()
        }
        return true
      }
      frontier = nextFrontier
    }
    return false
  }

  private fun fetchCertificatesFromUrl(rawUrl: String): List<X509Certificate> {
    val parsed = rawUrl.toHttpUrlOrNull() ?: return emptyList()
    if (parsed.scheme != "http" && parsed.scheme != "https") return emptyList()
    return runCatching {
      val req = Request.Builder().url(parsed).get().build()
      aiaFetchClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return emptyList()
        val body = resp.body ?: return emptyList()
        if (body.contentLength() > MAX_AIA_BYTES) return emptyList()
        val bytes = body.bytes()
        if (bytes.size > MAX_AIA_BYTES) return emptyList()
        val cf = CertificateFactory.getInstance("X.509")
        cf.generateCertificates(ByteArrayInputStream(bytes)).filterIsInstance<X509Certificate>()
      }
    }.getOrDefault(emptyList())
  }

  private fun extractAiaCaIssuerUrls(cert: X509Certificate): List<String> {
    val extValue = cert.getExtensionValue(OID_AIA_EXT) ?: return emptyList()
    val urls = mutableListOf<String>()
    runCatching {
      val outerOctet = unwrapDerTlv(extValue, 0, extValue.size) ?: return@runCatching
      if (outerOctet.tag != 0x04) return@runCatching
      val seq = unwrapDerTlv(outerOctet.bytes, outerOctet.contentStart, outerOctet.contentEnd)
        ?: return@runCatching
      if (seq.tag != 0x30) return@runCatching

      var pos = seq.contentStart
      while (pos < seq.contentEnd) {
        val accessDesc = unwrapDerTlv(seq.bytes, pos, seq.contentEnd) ?: break
        pos = accessDesc.contentEnd
        if (accessDesc.tag != 0x30) continue
        val oidTlv = unwrapDerTlv(accessDesc.bytes, accessDesc.contentStart, accessDesc.contentEnd)
          ?: continue
        if (oidTlv.tag != 0x06) continue
        val oid = decodeDerOid(oidTlv.bytes, oidTlv.contentStart, oidTlv.contentEnd)
        if (oid != OID_CA_ISSUERS) continue
        val nameTlv = unwrapDerTlv(accessDesc.bytes, oidTlv.contentEnd, accessDesc.contentEnd)
          ?: continue
        // Context-specific primitive [6] uniformResourceIdentifier (IA5String)
        if (nameTlv.tag == 0x86) {
          val uri =
            String(
              nameTlv.bytes,
              nameTlv.contentStart,
              nameTlv.contentEnd - nameTlv.contentStart,
              StandardCharsets.US_ASCII,
            ).trim()
          if (uri.startsWith("http://", ignoreCase = true) || uri.startsWith("https://", ignoreCase = true)) {
            urls.add(uri)
          }
        }
      }
    }
    return urls
  }

  private data class DerTlv(
    val bytes: ByteArray,
    val tag: Int,
    val contentStart: Int,
    val contentEnd: Int,
  )

  private fun unwrapDerTlv(bytes: ByteArray, offset: Int, limit: Int): DerTlv? {
    if (offset >= limit || offset < 0 || limit > bytes.size) return null
    val tag = bytes[offset].toInt() and 0xFF
    var idx = offset + 1
    if (idx >= limit) return null
    val lenByte = bytes[idx++].toInt() and 0xFF
    val length =
      if ((lenByte and 0x80) == 0) {
        lenByte
      } else {
        val count = lenByte and 0x7F
        if (count == 0 || count > 4 || idx + count > limit) return null
        var acc = 0
        repeat(count) {
          acc = (acc shl 8) or (bytes[idx++].toInt() and 0xFF)
        }
        acc
      }
    if (length < 0 || idx + length > limit) return null
    return DerTlv(bytes, tag, idx, idx + length)
  }

  private fun decodeDerOid(bytes: ByteArray, start: Int, end: Int): String {
    if (start >= end) return ""
    val sb = StringBuilder()
    val first = bytes[start].toInt() and 0xFF
    sb.append(first / 40).append('.').append(first % 40)
    var value = 0L
    for (i in (start + 1) until end) {
      val b = bytes[i].toInt() and 0xFF
      value = (value shl 7) or (b and 0x7F).toLong()
      if ((b and 0x80) == 0) {
        sb.append('.').append(value)
        value = 0L
      }
    }
    return sb.toString()
  }

  private fun extractDnsHint(cert: X509Certificate): String? =
    runCatching {
      cert.subjectAlternativeNames
        ?.firstOrNull { (it.getOrNull(0) as? Int) == 2 }
        ?.getOrNull(1) as? String
    }.getOrNull()

  private fun isTlsFailure(t: Throwable): Boolean {
    var cur: Throwable? = t
    var depth = 0
    while (cur != null && depth < 12) {
      if (
        cur is SSLHandshakeException ||
          cur is SSLPeerUnverifiedException ||
          cur is CertificateException ||
          cur.javaClass.name.contains("CertPathValidatorException")
      ) {
        return true
      }
      cur = cur.cause
      depth++
    }
    return false
  }

  private fun classifySslReason(
    primary: Throwable,
    detail: Throwable,
    leaf: X509Certificate?,
  ): String {
    if (leaf != null) {
      runCatching { leaf.checkValidity() }.exceptionOrNull()?.let { validityErr ->
        when (validityErr) {
          is CertificateExpiredException -> return "Server certificate has expired"
          is CertificateNotYetValidException -> return "Server certificate is not valid yet"
        }
      }
    }
    if (primary is SSLPeerUnverifiedException) {
      return "Certificate hostname does not match this server"
    }
    val msg = (detail.message ?: primary.message).orEmpty()
    return when {
      msg.contains("Trust anchor", ignoreCase = true) ->
        "Certificate issuer is not trusted by Android"
      msg.contains("self signed", ignoreCase = true) ->
        "Server uses a self-signed certificate"
      msg.contains("Hostname", ignoreCase = true) ->
        "Certificate hostname mismatch"
      msg.isNotBlank() -> msg
      else -> "Unverified SSL/TLS certificate"
    }
  }

  private fun hostsMatch(a: String, b: String): Boolean =
    a.trimEnd('.').equals(b.trimEnd('.'), ignoreCase = true)

  private fun sha256Hex(cert: X509Certificate): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
    return digest.joinToString(":") { b -> "%02X".format(b.toInt() and 0xFF) }
  }

  private fun parseAuthParam(header: String?, key: String): String? {
    if (header.isNullOrBlank()) return null
    val quoted = Regex("""$key\s*=\s*"([^"]*)"""", RegexOption.IGNORE_CASE).find(header)
    if (quoted != null) return quoted.groupValues[1]
    val unquoted = Regex("""$key\s*=\s*([^\s,]+)""", RegexOption.IGNORE_CASE).find(header)
    return unquoted?.groupValues?.getOrNull(1)
  }

  private fun buildAuthHeader(
    challengeHeader: String?,
    username: String,
    password: String,
    method: String,
    uriPath: String,
  ): String? {
    if (challengeHeader == null || challengeHeader.startsWith("Basic", ignoreCase = true)) {
      return Credentials.basic(username, password, StandardCharsets.UTF_8)
    }
    if (challengeHeader.startsWith("Digest", ignoreCase = true)) {
      val realm = parseAuthParam(challengeHeader, "realm") ?: return null
      val nonce = parseAuthParam(challengeHeader, "nonce") ?: return null
      val qop = parseAuthParam(challengeHeader, "qop")
      val opaque = parseAuthParam(challengeHeader, "opaque")
      val algorithm = parseAuthParam(challengeHeader, "algorithm") ?: "MD5"
      if (!algorithm.startsWith("MD5", ignoreCase = true)) {
        return Credentials.basic(username, password, StandardCharsets.UTF_8)
      }
      val cnonce = "%08x".format(digestNonceCounter.getAndIncrement() * 2654435761L.toInt())
      val nc = "00000001"
      val ha1Base = md5Hex("$username:$realm:$password")
      val ha1 =
        if (algorithm.equals("MD5-sess", ignoreCase = true)) md5Hex("$ha1Base:$nonce:$cnonce")
        else ha1Base
      val ha2 = md5Hex("$method:$uriPath")
      val responseDigest =
        if (qop != null && qop.split(',').any { it.trim().equals("auth", ignoreCase = true) }) {
          md5Hex("$ha1:$nonce:$nc:$cnonce:auth:$ha2")
        } else {
          md5Hex("$ha1:$nonce:$ha2")
        }
      return buildString {
        append("Digest username=\"").append(username).append("\", ")
        append("realm=\"").append(realm).append("\", ")
        append("nonce=\"").append(nonce).append("\", ")
        append("uri=\"").append(uriPath).append("\", ")
        append("response=\"").append(responseDigest).append('"')
        if (qop != null && qop.split(',').any { it.trim().equals("auth", ignoreCase = true) }) {
          append(", qop=auth, nc=").append(nc).append(", cnonce=\"").append(cnonce).append('"')
        }
        if (opaque != null) {
          append(", opaque=\"").append(opaque).append('"')
        }
      }
    }
    return Credentials.basic(username, password, StandardCharsets.UTF_8)
  }

  private fun md5Hex(input: String): String {
    val bytes = MessageDigest.getInstance("MD5").digest(input.toByteArray(StandardCharsets.UTF_8))
    return bytes.joinToString("") { b -> "%02x".format(b.toInt() and 0xFF) }
  }
}
