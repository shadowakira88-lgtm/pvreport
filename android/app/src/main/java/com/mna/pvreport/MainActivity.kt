package com.mna.pvreport

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

class MainActivity : Activity() {
    private lateinit var web: WebView
    private var chooser: ValueCallback<Array<Uri>>? = null
    private var camUri: Uri? = null
    private var pendingName = ""
    private var pendingMime = ""
    private var pendingFile: File? = null

    private val host = "appassets.pvreport"
    private val home = "https://$host/index.html"

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#171B21")
        window.navigationBarColor = Color.parseColor("#171B21")
        web = WebView(this)
        setContentView(web)
        WebView.setWebContentsDebuggingEnabled(false)
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW   // Thermal Snap runs on http://127.0.0.1
            mediaPlaybackRequiresUserGesture = false
            setSupportZoom(false)
            builtInZoomControls = false
        }
        web.addJavascriptInterface(Native(), "PVNative")
        web.webViewClient = object : WebViewClient() {
            // Serve the bundled app from a stable https origin so IndexedDB/localStorage persist.
            override fun shouldInterceptRequest(view: WebView, req: WebResourceRequest): WebResourceResponse? {
                val u = req.url
                if (u.host == host) {
                    val name = u.path?.trimStart('/')?.ifEmpty { "index.html" } ?: "index.html"
                    return try {
                        val ins = assets.open(name)
                        val mime = when {
                            name.endsWith(".html") -> "text/html"
                            name.endsWith(".js") -> "application/javascript"
                            name.endsWith(".css") -> "text/css"
                            name.endsWith(".png") -> "image/png"
                            else -> "application/octet-stream"
                        }
                        WebResourceResponse(mime, "utf-8", ins)
                    } catch (e: Exception) {
                        WebResourceResponse("text/plain", "utf-8", 404, "Not found", emptyMap(), "".byteInputStream())
                    }
                }
                return null
            }

            override fun shouldOverrideUrlLoading(view: WebView, req: WebResourceRequest): Boolean {
                val u = req.url
                val sch = u.scheme ?: return false
                if (sch == "https" && u.host == host) return false
                if (sch == "about" || sch == "blob" || sch == "data") return false
                // thermalsnap://start, mailto:, external links ...
                try { startActivity(Intent(Intent.ACTION_VIEW, u).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { }
                return true
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(w: WebView, cb: ValueCallback<Array<Uri>>, p: FileChooserParams): Boolean {
                chooser?.onReceiveValue(null)
                chooser = cb
                try {
                    if (p.isCaptureEnabled && p.acceptTypes.any { it.startsWith("image") || it.isEmpty() }) {
                        val f = File(cacheDir, "cam_${System.currentTimeMillis()}.jpg")
                        camUri = FileProvider.getUriForFile(this@MainActivity, "com.mna.pvreport.files", f)
                        val i = Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT, camUri)
                            .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        startActivityForResult(i, 11)
                    } else {
                        startActivityForResult(p.createIntent(), 10)
                    }
                } catch (e: Exception) {
                    chooser = null
                    cb.onReceiveValue(null)
                    toast("Cannot open the file chooser")
                }
                return true
            }
        }
        if (savedInstanceState != null) web.restoreState(savedInstanceState) else web.loadUrl(home)
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == 12) {   // folder chosen for "Download (choose folder)"
            val src = pendingFile; pendingFile = null
            val tree = data?.data
            if (res == RESULT_OK && tree != null && src != null) {
                try {
                    val dirUri = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
                    val doc = DocumentsContract.createDocument(contentResolver, dirUri, pendingMime, pendingName) ?: throw Exception("cannot create the file in that folder")
                    contentResolver.openOutputStream(doc)!!.use { o -> src.inputStream().use { it.copyTo(o) } }
                    toast("Saved: $pendingName")
                } catch (e: Exception) {
                    alert("Could not save in that folder", "${e.message}\n\nChoose another folder (not the root of storage or the Download folder itself on some phones).", false)
                }
            } else toast("Download cancelled")
            src?.delete()
            return
        }
        val cb = chooser ?: return
        chooser = null
        var out: Array<Uri>? = null
        if (res == RESULT_OK) {
            out = if (req == 11) camUri?.let { arrayOf(it) } else WebChromeClient.FileChooserParams.parseResult(res, data)
        }
        camUri = null
        cb.onReceiveValue(out)
    }

    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); web.saveState(o) }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    override fun onPause() { super.onPause(); web.onPause(); web.evaluateJavascript("window.dispatchEvent(new Event('pagehide'))", null) }
    override fun onResume() { super.onResume(); web.onResume() }

    private fun toast(t: String) = runOnUiThread { Toast.makeText(this, t, Toast.LENGTH_LONG).show() }

    private fun safeName(n: String) = n.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifEmpty { "file" }

    private fun alert(title: String, msg: String, settings: Boolean = true) = runOnUiThread {
        val b = android.app.AlertDialog.Builder(this).setTitle(title).setMessage(msg).setPositiveButton("OK", null)
        if (settings) b.setNegativeButton("Open app settings") { _, _ ->
            try {
                startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
            } catch (e: Exception) { }
        }
        b.show()
    }

    /** Copy a finished upload into Downloads (no permission needed on Android 10+). */
    private fun copyToDownloads(src: File, name: String, mime: String): Boolean {
        return try {
            val v = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, mime)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v) ?: throw Exception("Downloads is not available")
            contentResolver.openOutputStream(uri)!!.use { o -> src.inputStream().use { it.copyTo(o) } }
            toast("Saved to Downloads: $name")
            true
        } catch (e: Exception) {
            alert("Could not save the file", "${e.message}\n\nIf storage access is blocked for this app, open app settings and allow Files / Storage, then try again.")
            false
        }
    }

    inner class Native {
        @JavascriptInterface
        fun startUpload(): String {
            val dir = File(cacheDir, "up").apply { mkdirs() }
            dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 3600_000 }?.forEach { it.delete() }
            val id = "u${System.nanoTime()}"
            File(dir, id).writeBytes(ByteArray(0))
            return id
        }

        @JavascriptInterface
        fun chunk(id: String, b64: String) {
            File(File(cacheDir, "up"), id.replace("/", "")).appendBytes(Base64.decode(b64, Base64.DEFAULT))
        }

        @JavascriptInterface
        fun finish(id: String, action: String, name: String, mime: String) {
            val tmp = File(File(cacheDir, "up"), id.replace("/", ""))
            val safe = safeName(name)
            try {
                when (action) {
                    "view", "share" -> {
                        val dir = File(cacheDir, "share").apply { mkdirs() }
                        val f = File(dir, safe); tmp.copyTo(f, overwrite = true); tmp.delete()
                        val uri = FileProvider.getUriForFile(this@MainActivity, "com.mna.pvreport.files", f)
                        if (action == "view") {
                            // Plain VIEW intent: Android's own app list appears with "Just once / Always".
                            val i = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            i.clipData = android.content.ClipData.newRawUri("", uri)
                            runOnUiThread {
                                try { startActivity(i) }
                                catch (e: ActivityNotFoundException) {
                                    alert("No app can open this file", "Install an app that can open \"$safe\" (for example a PDF viewer), or use Download to save it instead.", false)
                                } catch (e: Exception) { alert("Could not open the file", e.message ?: "unknown error") }
                            }
                        } else {
                            val i = Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uri)
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            runOnUiThread { try { startActivity(Intent.createChooser(i, safe)) } catch (e: Exception) { alert("No app to share with", e.message ?: "", false) } }
                        }
                    }
                    "save" -> { copyToDownloads(tmp, safe, mime); tmp.delete() }
                    "saveAs" -> {
                        pendingFile = tmp; pendingName = safe; pendingMime = mime
                        runOnUiThread {
                            try { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), 12) }
                            catch (e: Exception) {
                                // No folder picker on this phone: fall back to Downloads and say so.
                                val ok = copyToDownloads(tmp, safe, mime); tmp.delete(); pendingFile = null
                                if (ok) alert("Folder picker not available", "This phone has no folder picker, so the file was saved to the Downloads folder instead.", false)
                            }
                        }
                    }
                    else -> alert("Unknown action", action, false)
                }
            } catch (e: Exception) { alert("Something went wrong", e.message ?: "unknown error") }
        }

        @JavascriptInterface
        fun print(title: String) {
            runOnUiThread {
                try {
                    val pm = getSystemService(PRINT_SERVICE) as PrintManager
                    val name = title.ifEmpty { "PV report" }
                    pm.print(name, web.createPrintDocumentAdapter(name), PrintAttributes.Builder().build())
                } catch (e: Exception) { toast("Print failed: ${e.message}") }
            }
        }
    }
}
