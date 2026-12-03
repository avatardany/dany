package mx.cotizador.obra;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import android.widget.Toast;
import java.io.OutputStream;

/** Contenedor de la app: muestra la página empaquetada y le da acceso a archivos, compartir y portapapeles. */
public class MainActivity extends Activity {
    private static final String INICIO = "file:///android_asset/index.html";
    private static final int PEDIR_ARCHIVO = 7;
    private WebView web;
    private ValueCallback<Uri[]> archivoCb;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setTextZoom(100);
        web.setOverScrollMode(WebView.OVER_SCROLL_NEVER);
        web.addJavascriptInterface(this, "AndroidApp");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (u.toString().startsWith("file:///android_asset/")) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { /* sin app que lo abra */ }
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (archivoCb != null) archivoCb.onReceiveValue(null);
                archivoCb = cb;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                try { startActivityForResult(Intent.createChooser(i, "Elegir respaldo"), PEDIR_ARCHIVO); }
                catch (Exception e) { archivoCb = null; cb.onReceiveValue(null); }
                return true;
            }
        });
        if (estado == null) web.loadUrl(INICIO); else web.restoreState(estado);
    }

    @Override
    protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); web.saveState(b); }

    @Override
    protected void onActivityResult(int codigo, int resultado, Intent datos) {
        super.onActivityResult(codigo, resultado, datos);
        if (codigo != PEDIR_ARCHIVO || archivoCb == null) return;
        archivoCb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultado, datos));
        archivoCb = null;
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("(window.appBack ? window.appBack() : false)", new ValueCallback<String>() {
            @Override public void onReceiveValue(String v) { if (!"true".equals(v)) finish(); }
        });
    }

    private void aviso(final String t) {
        runOnUiThread(new Runnable() { @Override public void run() { Toast.makeText(MainActivity.this, t, Toast.LENGTH_LONG).show(); } });
    }

    /** Guarda el archivo en Descargas/Cotizaciones y abre el menú de compartir (WhatsApp, correo, etc.). */
    @JavascriptInterface
    public void saveFile(final String nombre, final String mime, String base64) {
        try {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.MediaColumns.DISPLAY_NAME, nombre);
            cv.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            cv.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/Cotizaciones");
            final Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
            if (uri == null) throw new IllegalStateException("sin destino");
            try (OutputStream o = getContentResolver().openOutputStream(uri)) { o.write(bytes); }
            runOnUiThread(new Runnable() { @Override public void run() {
                Toast.makeText(MainActivity.this, "Guardado en Descargas/Cotizaciones", Toast.LENGTH_SHORT).show();
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType(mime);
                i.putExtra(Intent.EXTRA_STREAM, uri);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                try { startActivity(Intent.createChooser(i, "Compartir " + nombre)); } catch (Exception e) { /* ya quedó guardado */ }
            } });
        } catch (Exception e) {
            aviso("No se pudo guardar el archivo.");
        }
    }

    @JavascriptInterface
    public void copy(final String texto) {
        runOnUiThread(new Runnable() { @Override public void run() {
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Cotización", texto));
        } });
    }
}
