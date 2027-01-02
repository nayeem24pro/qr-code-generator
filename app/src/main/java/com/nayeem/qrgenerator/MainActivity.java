
package com.nayeem.qrgenerator;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.webkit.DownloadListener;
import android.webkit.WebResourceRequest;
import android.content.Intent;
import android.net.Uri;
import android.util.Base64;
import android.widget.Toast;
import java.io.OutputStream;

public class MainActivity extends Activity {

    private WebView webView;
    private byte[] pendingDownload;
    private static final int SAVE_REQUEST = 1001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);

        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setAllowFileAccess(false);

        // Keep external websites outside the app
        webView.getSettings().setSupportMultipleWindows(false);

        webView.setWebViewClient(new WebViewClient() {

            @Override
            public boolean shouldOverrideUrlLoading(
                    WebView view,
                    WebResourceRequest request) {

                if (!request.isForMainFrame()) {
                    return false;
                }

                return openExternalLink(
                    request.getUrl()
                );
            }

            @Override
            public boolean shouldOverrideUrlLoading(
                    WebView view,
                    String url) {

                return openExternalLink(Uri.parse(url));
            }
        });

        webView.setWebChromeClient(new WebChromeClient());

        webView.setDownloadListener(
            new DownloadListener() {
                @Override
                public void onDownloadStart(
                    String url,
                    String userAgent,
                    String contentDisposition,
                    String mimeType,
                    long contentLength
                ) {
                    saveQR(url);
                }
            }
        );

        setContentView(webView);

        webView.loadUrl(
            "file:///android_asset/index.html"
        );
    }

    // Open external links in the phone browser
    private boolean openExternalLink(Uri uri) {

        String scheme = uri.getScheme();

        if (scheme == null) {
            return false;
        }

        if (scheme.equals("file") ||
            scheme.equals("about")) {
            return false;
        }

        try {
            Intent intent = new Intent(
                Intent.ACTION_VIEW, uri
            );

            startActivity(intent);
            return true;

        } catch (Exception e) {

            Toast.makeText(this,
                "Cannot open this link",
                Toast.LENGTH_SHORT).show();

            return true;
        }
    }

    private void saveQR(String url) {
        try {
            if (!url.startsWith("data:image/png;base64,")) {
                Toast.makeText(this,
                    "Unsupported download format",
                    Toast.LENGTH_SHORT).show();
                return;
            }

            String encoded = url.substring(
                url.indexOf(",") + 1
            );

            pendingDownload = Base64.decode(
                encoded, Base64.DEFAULT
            );

            Intent intent = new Intent(
                Intent.ACTION_CREATE_DOCUMENT
            );

            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/png");

            intent.putExtra(
                Intent.EXTRA_TITLE,
                "my-qr-code.png"
            );

            startActivityForResult(
                intent, SAVE_REQUEST
            );

        } catch (Exception e) {
            Toast.makeText(this,
                "Could not prepare QR code",
                Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(
        int requestCode,
        int resultCode,
        Intent data
    ) {
        super.onActivityResult(
            requestCode, resultCode, data
        );

        if (requestCode == SAVE_REQUEST &&
            resultCode == RESULT_OK &&
            data != null &&
            pendingDownload != null) {

            try {
                Uri uri = data.getData();

                OutputStream output =
                    getContentResolver().openOutputStream(uri);

                if (output != null) {
                    output.write(pendingDownload);
                    output.close();

                    Toast.makeText(this,
                        "QR code saved successfully!",
                        Toast.LENGTH_LONG).show();
                }

            } catch (Exception e) {
                Toast.makeText(this,
                    "Download failed",
                    Toast.LENGTH_SHORT).show();
            }
        }

        pendingDownload = null;
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
        }

        super.onDestroy();
    }
}
