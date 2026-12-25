package com.mylivo.jobmanager

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Base64
import android.webkit.*
import android.widget.Toast
import java.io.OutputStream

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private var fileChooserCallback: ValueCallback<Array<Uri>>? = null
    private var pendingDownload: Pair<String, String>? = null

    companion object {
        private const val FILE_CHOOSER_REQUEST = 4101
        private const val CREATE_FILE_REQUEST = 4102
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        webView = WebView(this)
        setContentView(webView)

        WebView.setWebContentsDebuggingEnabled(false)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            loadWithOverviewMode = true
            useWideViewPort = true
            builtInZoomControls = true
            displayZoomControls = false
            cacheMode = WebSettings.LOAD_DEFAULT
        }
        CookieManager.getInstance().setAcceptCookie(true)
        webView.addJavascriptInterface(AndroidBridge(), "AndroidBridge")
        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                view: WebView?,
                callback: ValueCallback<Array<Uri>>?,
                params: FileChooserParams?
            ): Boolean {
                fileChooserCallback?.onReceiveValue(null)
                fileChooserCallback = callback
                val intent = params?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = "application/json"
                    addCategory(Intent.CATEGORY_OPENABLE)
                }
                return try {
                    startActivityForResult(intent, FILE_CHOOSER_REQUEST)
                    true
                } catch (_: ActivityNotFoundException) {
                    fileChooserCallback = null
                    Toast.makeText(this@MainActivity, "No file picker found", Toast.LENGTH_SHORT).show()
                    false
                }
            }
        }
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                installAndroidHooks()
            }
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                // Keep the app's local content inside WebView. Open external web links in browser.
                if (uri.scheme == "http" || uri.scheme == "https") {
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                    return true
                }
                return false
            }
        }
        webView.loadUrl("file:///android_asset/index.html")
    }

    private fun installAndroidHooks() {
        val js = """
            (function(){
              if(window.__mylivoAndroidHooks) return;
              window.__mylivoAndroidHooks=true;
              window.print=function(){ if(window.AndroidBridge) AndroidBridge.printPage(); };
              document.addEventListener('click', function(ev){
                var a=ev.target && ev.target.closest ? ev.target.closest('a') : null;
                if(!a || !a.href || !a.href.startsWith('blob:')) return;
                ev.preventDefault(); ev.stopPropagation();
                fetch(a.href).then(function(r){return r.blob();}).then(function(blob){
                  var reader=new FileReader();
                  reader.onloadend=function(){
                    var data=String(reader.result).split(',')[1] || '';
                    AndroidBridge.saveBase64File(a.download || 'Mylivo_Export', blob.type || 'application/octet-stream', data);
                  };
                  reader.readAsDataURL(blob);
                }).catch(function(){ alert('Unable to prepare the file for saving.'); });
              }, true);
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    inner class AndroidBridge {
        @JavascriptInterface fun printPage() = runOnUiThread {
            val manager = getSystemService(PRINT_SERVICE) as PrintManager
            val adapter = webView.createPrintDocumentAdapter("MYLIVO_Job_Manager_Report")
            manager.print("MYLIVO Job Manager", adapter, PrintAttributes.Builder().build())
        }

        @JavascriptInterface fun saveBase64File(fileName: String, mimeType: String, base64: String) {
            runOnUiThread {
                pendingDownload = Pair(fileName.ifBlank { "Mylivo_Export" }, mimeType.ifBlank { "application/octet-stream" })
                val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = pendingDownload!!.second
                    putExtra(Intent.EXTRA_TITLE, pendingDownload!!.first)
                }
                try { startActivityForResult(intent, CREATE_FILE_REQUEST) }
                catch (_: ActivityNotFoundException) { Toast.makeText(this@MainActivity, "Cannot open save dialog", Toast.LENGTH_SHORT).show() }
                downloadPayload = base64
            }
        }
    }

    private var downloadPayload: String? = null

    @Deprecated("Deprecated in Android API; retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == FILE_CHOOSER_REQUEST) {
            val result = if (resultCode == Activity.RESULT_OK && data?.data != null) arrayOf(data.data!!) else null
            fileChooserCallback?.onReceiveValue(result)
            fileChooserCallback = null
            return
        }
        if (requestCode == CREATE_FILE_REQUEST) {
            if (resultCode == Activity.RESULT_OK && data?.data != null) {
                try {
                    val bytes = Base64.decode(downloadPayload ?: "", Base64.DEFAULT)
                    contentResolver.openOutputStream(data.data!!)?.use { out: OutputStream -> out.write(bytes) }
                    Toast.makeText(this, "File saved", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(this, "Could not save file: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
            downloadPayload = null
            pendingDownload = null
        }
    }

    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        if (::webView.isInitialized) webView.destroy()
        super.onDestroy()
    }
}
