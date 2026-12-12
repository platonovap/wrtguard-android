package com.wrtguard.android.data.remote

import com.wrtguard.android.domain.model.UntrustedCertInfo
import java.security.KeyStore
import java.security.MessageDigest
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManager
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

class UntrustedRouterCertificateException(
    val certInfo: UntrustedCertInfo,
    cause: Throwable? = null,
) : CertificateException("Untrusted router certificate: ${certInfo.sha256}", cause)

object SslTrustHelper {

    fun sha256Fingerprint(cert: X509Certificate): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
        return digest.joinToString(":") { "%02X".format(it) }
    }

    fun createSslSocketFactory(
        trustSelfSigned: Boolean,
        pinnedSha256: String?,
    ): Pair<SSLSocketFactory, X509TrustManager> {
        val tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        tmf.init(null as KeyStore?)
        val systemTm = tmf.trustManagers.filterIsInstance<X509TrustManager>().first()

        val customTm = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                systemTm.checkClientTrusted(chain, authType)
            }

            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                val leaf = chain?.firstOrNull()
                try {
                    systemTm.checkServerTrusted(chain, authType)
                } catch (ex: CertificateException) {
                    if (leaf == null) throw ex
                    val fp = sha256Fingerprint(leaf)
                    val pinned = pinnedSha256?.takeIf { it.isNotBlank() }
                    val accepted = when {
                        pinned != null -> fp.equals(pinned, ignoreCase = true)
                        trustSelfSigned -> true
                        else -> false
                    }
                    if (!accepted) {
                        throw UntrustedRouterCertificateException(
                            UntrustedCertInfo(
                                sha256 = fp,
                                subject = leaf.subjectX500Principal.name,
                                issuer = leaf.issuerX500Principal.name,
                            ),
                            ex,
                        )
                    }
                }
            }

            override fun getAcceptedIssuers(): Array<X509Certificate> = systemTm.acceptedIssuers
        }

        val sslContext = SSLContext.getInstance("TLS")
        sslContext.init(null, arrayOf<TrustManager>(customTm), null)
        return sslContext.socketFactory to customTm
    }
}
