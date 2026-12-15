package com.rocksky.msboard.updater

import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.RandomAccessFile
import java.util.zip.ZipFile

object Bspatch {

    private fun readOfft(buf: ByteArray, offset: Int): Long {
        var y = (buf[offset + 7].toInt() and 0x7F).toLong()
        for (i in 6 downTo 0) {
            y = (y shl 8) or (buf[offset + i].toInt() and 0xFF).toLong()
        }
        if ((buf[offset + 7].toInt() and 0x80) != 0) {
            y = -y
        }
        return y
    }

    private fun readExact(stream: InputStream, buf: ByteArray, len: Int): Boolean {
        var total = 0
        while (total < len) {
            val n = stream.read(buf, total, len - total)
            if (n <= 0) return false
            total += n
        }
        return true
    }

    fun applyPatch(oldApkFile: File, patchFile: File, outApkFile: File): Boolean {
        return try {
            val patchBytes = patchFile.readBytes()
            if (patchBytes.size < 32) return false
            val magic = String(patchBytes, 0, 8, Charsets.US_ASCII)
            if (magic != "BSDIFF40") return false

            val ctrlLen = readOfft(patchBytes, 8).toInt()
            val diffLen = readOfft(patchBytes, 16).toInt()
            val newSize = readOfft(patchBytes, 24).toInt()
            if (ctrlLen < 0 || diffLen < 0 || newSize <= 0) return false
            if (32 + ctrlLen + diffLen > patchBytes.size) return false

            val ctrlStream = BZip2CompressorInputStream(
                BufferedInputStream(ByteArrayInputStream(patchBytes, 32, ctrlLen))
            )
            val diffStream = BZip2CompressorInputStream(
                BufferedInputStream(ByteArrayInputStream(patchBytes, 32 + ctrlLen, diffLen))
            )
            val extraOffset = 32 + ctrlLen + diffLen
            val extraStream = BZip2CompressorInputStream(
                BufferedInputStream(ByteArrayInputStream(patchBytes, extraOffset, patchBytes.size - extraOffset))
            )

            RandomAccessFile(oldApkFile, "r").use { oldRaf ->
                val oldSize = oldRaf.length()
                FileOutputStream(outApkFile).use { out ->
                    val ctrlBuf = ByteArray(24)
                    val buf = ByteArray(64 * 1024)
                    val oldBuf = ByteArray(64 * 1024)
                    var oldPos = 0L
                    var newPos = 0

                    while (newPos < newSize) {
                        if (!readExact(ctrlStream, ctrlBuf, 24)) return false
                        val addLen = readOfft(ctrlBuf, 0).toInt()
                        val copyLen = readOfft(ctrlBuf, 8).toInt()
                        val seekLen = readOfft(ctrlBuf, 16)
                        if (addLen < 0 || copyLen < 0 || newPos + addLen + copyLen > newSize) return false

                        // 1. Add diff + old bytes
                        var remAdd = addLen
                        while (remAdd > 0) {
                            val chunk = minOf(remAdd, buf.size)
                            if (!readExact(diffStream, buf, chunk)) return false
                            oldRaf.seek(oldPos.coerceIn(0L, oldSize))
                            val avail = (oldSize - oldPos).coerceAtLeast(0L).toInt().coerceAtMost(chunk)
                            if (avail > 0) {
                                oldRaf.readFully(oldBuf, 0, avail)
                            }
                            for (i in 0 until chunk) {
                                val ob = if (i < avail) oldBuf[i].toInt() and 0xFF else 0
                                val db = buf[i].toInt() and 0xFF
                                buf[i] = ((db + ob) and 0xFF).toByte()
                            }
                            out.write(buf, 0, chunk)
                            newPos += chunk
                            oldPos += chunk
                            remAdd -= chunk
                        }

                        // 2. Copy extra bytes
                        var remCopy = copyLen
                        while (remCopy > 0) {
                            val chunk = minOf(remCopy, buf.size)
                            if (!readExact(extraStream, buf, chunk)) return false
                            out.write(buf, 0, chunk)
                            newPos += chunk
                            remCopy -= chunk
                        }

                        oldPos += seekLen
                    }
                    out.flush()
                }
            }

            ctrlStream.close()
            diffStream.close()
            extraStream.close()

            // Verify reconstructed APK is a valid ZIP archive
            ZipFile(outApkFile).use { zf ->
                zf.getEntry("AndroidManifest.xml") != null
            }
        } catch (_: Exception) {
            outApkFile.delete()
            false
        }
    }
}
