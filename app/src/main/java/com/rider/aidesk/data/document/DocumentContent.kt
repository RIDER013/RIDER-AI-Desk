package com.rider.aidesk.data.document

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DocumentContent(val name: String, val text: String, val pageCount: Int, val isPdf: Boolean)

object DocumentExtractor {
    private const val MAX_FILE_BYTES = 20L * 1024L * 1024L
    private const val MAX_PDF_PAGES = 250
    private const val MAX_TEXT_CHARS = 250_000

    suspend fun extract(context: Context, uri: Uri, onProgress: (String) -> Unit): DocumentContent =
        withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            val name = queryName(appContext, uri)
            val extension = name.substringAfterLast('.', "").lowercase()
            val mime = appContext.contentResolver.getType(uri).orEmpty().lowercase()
            val isPdf = extension == "pdf" || mime == "application/pdf"

            val size = appContext.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (index >= 0 && !cursor.isNull(index)) cursor.getLong(index) else -1L
                    } else -1L
                } ?: -1L
            require(size <= MAX_FILE_BYTES || size < 0L) { "File is larger than the 20 MB import limit." }

            if (isPdf) {
                PDFBoxResourceLoader.init(appContext)
                val input = appContext.contentResolver.openInputStream(uri) ?: error("Could not open this PDF file.")
                input.use { stream ->
                    PDDocument.load(stream).use { document ->
                        require(!document.isEncrypted) { "Password-protected PDFs are not supported." }
                        require(document.numberOfPages <= MAX_PDF_PAGES) {
                            "This PDF has more than $MAX_PDF_PAGES pages. Please choose a shorter document."
                        }
                        val stripper = PDFTextStripper()
                        val result = StringBuilder()
                        val total = document.numberOfPages
                        for (page in 1..total) {
                            stripper.startPage = page
                            stripper.endPage = page
                            val pageText = stripper.getText(document).trim()
                            if (pageText.isNotEmpty()) {
                                result.append("[Page ").append(page).append("]\n").append(pageText).append("\n\n")
                            }
                            if (page == 1 || page % 5 == 0 || page == total) {
                                withContext(Dispatchers.Main) { onProgress("Reading PDF page $page of $total…") }
                            }
                            require(result.length <= MAX_TEXT_CHARS) {
                                "Extracted text is too large. Please choose a shorter PDF."
                            }
                        }
                        require(result.isNotBlank()) {
                            "No selectable text was found. This PDF may contain scanned images."
                        }
                        DocumentContent(name, result.toString(), total, true)
                    }
                }
            } else {
                require(extension == "txt" || mime.startsWith("text/")) { "Please choose a PDF or TXT file." }
                val input = appContext.contentResolver.openInputStream(uri) ?: error("Could not open this text file.")
                val text = input.bufferedReader(Charsets.UTF_8).use { reader ->
                    val result = StringBuilder()
                    val buffer = CharArray(8_192)
                    while (true) {
                        val count = reader.read(buffer)
                        if (count < 0) break
                        require(result.length + count <= MAX_TEXT_CHARS) {
                            "Text file is too large. The limit is 250,000 characters."
                        }
                        result.append(buffer, 0, count)
                    }
                    result.toString()
                }
                require(text.isNotBlank()) { "The selected text file is empty." }
                DocumentContent(name, text, 1, false)
            }
        }

    private fun queryName(context: Context, uri: Uri): String {
        val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) cursor.getString(index) else null
                } else null
            }
        return name?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment ?: "Imported document"
    }
}
