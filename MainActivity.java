package com.gym.manager;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.webkit.*;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import java.io.*;

public class MainActivity extends Activity {
    private static final int PICK = 1, CAMERA = 2, SAVE = 3;
    private ValueCallback<Uri[]> callback;
    private Uri photo;
    private String backup;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        WebView web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.addJavascriptInterface(this, "Android");
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (callback != null) callback.onReceiveValue(null);
                callback = cb;
                try {
                    if (p.isCaptureEnabled()) {
                        photo = FileProvider.getUriForFile(MainActivity.this, "com.gym.manager.files", new File(getCacheDir(), "cam.jpg"));
                        Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT, photo);
                        i.setClipData(ClipData.newRawUri("", photo));
                        i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        startActivityForResult(i, CAMERA);
                    } else startActivityForResult(p.createIntent(), PICK);
                } catch (ActivityNotFoundException e) { callback.onReceiveValue(null); callback = null; }
                return true;
            }
        });
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    @JavascriptInterface public void save(String json, String name) {
        backup = json;
        runOnUiThread(() -> startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType("application/json").putExtra(Intent.EXTRA_TITLE, name), SAVE));
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req == SAVE) {
            if (res != RESULT_OK || data == null) return;
            try (OutputStream o = getContentResolver().openOutputStream(data.getData())) {
                o.write(backup.getBytes("UTF-8"));
                Toast.makeText(this, "تم حفظ النسخة الاحتياطية", Toast.LENGTH_SHORT).show();
            } catch (Exception e) { Toast.makeText(this, "تعذّر الحفظ", Toast.LENGTH_LONG).show(); }
        } else if (callback != null) {
            Uri[] r = null;
            if (res == RESULT_OK) r = req == CAMERA ? new Uri[]{photo} : WebChromeClient.FileChooserParams.parseResult(res, data);
            callback.onReceiveValue(r);
            callback = null;
        }
    }
}
