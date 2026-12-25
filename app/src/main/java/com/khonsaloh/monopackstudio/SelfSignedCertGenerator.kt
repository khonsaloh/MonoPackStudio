package com.khonsaloh.monopackstudio

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.security.KeyPair
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object SelfSignedCertGenerator {
    fun generate(kp: KeyPair): X509Certificate {
        val now = Date()
        val end = Date(now.time + 3650L * 24 * 3600 * 1000)
        val serial = derInteger(BigInteger.valueOf(now.time / 1000))
        val sigAlg = derSequence(derOid(byteArrayOf(0x2a, 0x86.toByte(), 0x48, 0x86.toByte(), 0xf7.toByte(), 0x0d, 0x01, 0x01, 0x0b)) + derNull())
        val cnOid = derOid(byteArrayOf(0x55, 0x04, 0x03))
        val name = derSequence(derSet(derSequence(cnOid + derUtf8("MonoPackStudio"))))
        val validity = derSequence(derUtcTime(now) + derUtcTime(end))
        val spki = kp.public.encoded
        val version = derTag(0xa0, derInteger(BigInteger.ZERO))
        val tbs = derSequence(version + serial + sigAlg + name + validity + name + spki)

        val sig = Signature.getInstance("SHA256withRSA").apply {
            initSign(kp.private)
            update(tbs)
        }.sign()
        val sigBitString = derBitString(sig)
        val certBytes = derSequence(tbs + sigAlg + sigBitString)
        return CertificateFactory.getInstance("X.509")
            .generateCertificate(ByteArrayInputStream(certBytes)) as X509Certificate
    }

    private fun derTag(tag: Int, data: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(tag)
        val len = data.size
        when {
            len < 128 -> out.write(len)
            len < 256 -> { out.write(0x81); out.write(len) }
            else -> { out.write(0x82); out.write(len shr 8); out.write(len and 0xff) }
        }
        out.write(data)
        return out.toByteArray()
    }
    private fun derSequence(data: ByteArray) = derTag(0x30, data)
    private fun derSet(data: ByteArray) = derTag(0x31, data)
    private fun derInteger(v: BigInteger) = derTag(0x02, v.toByteArray())
    private fun derOid(oid: ByteArray) = derTag(0x06, oid)
    private fun derNull() = byteArrayOf(0x05, 0x00)
    private fun derUtf8(s: String) = derTag(0x0c, s.toByteArray(Charsets.UTF_8))
    private fun derBitString(b: ByteArray) = derTag(0x03, byteArrayOf(0x00) + b)
    private fun derUtcTime(d: Date): ByteArray {
        val fmt = SimpleDateFormat("yyMMddHHmmss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        return derTag(0x17, fmt.format(d).toByteArray(Charsets.US_ASCII))
    }
}
