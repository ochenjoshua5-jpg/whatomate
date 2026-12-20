package com.ochenjoshua.whatomate;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.GeolocationPermissions;
import android.webkit.PermissionRequest;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.SslErrorHandler;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.net.ssl.HttpsURLConnection;
import android.net.http.SslError;

/**
 * A deliberately small, same-origin Android shell for a hosted Whatomate installation.
 *
 * The app never receives a native JavaScript bridge. It accepts one verified HTTPS
 * Whatomate server, loads that origin directly, and opens every other host in the
 * device browser. This keeps HttpOnly cookies, CSRF, API calls and WebSockets on the
 * same origin just as they are in the PWA.
 */
public final class MainActivity extends ComponentActivity {
    private static final String PREFS = "whatomate_mobile";
    private static final String PREF_SERVER_URL = "server_url";
    private static final String SOURCE_URL = "https://github.com/ochenjoshua5-jpg/whatomate";
    private static final String DEPLOY_URL = "https://github.com/ochenjoshua5-jpg/whatomate/blob/main/docs/HOSTED_DEPLOYMENT.md";
    private static final int FILE_CHOOSER_REQUEST = 4102;
    private static final int MAX_STATUS_RESPONSE_BYTES = 65_536;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private SharedPreferences preferences;
    private WebView webView;
    private ProgressBar progressBar;
    private URI trustedServer;
    private ValueCallback<Uri[]> fileChooserCallback;
    private String serverUrl;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                handleBack();
            }
        });
        preferences = getSharedPreferences(PREFS, MODE_PRIVATE);
        getWindow().setStatusBarColor(getColor(R.color.whatomate_surface));
        getWindow().setNavigationBarColor(getColor(R.color.whatomate_surface));
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        );

        String configured = preferences.getString(PREF_SERVER_URL, "");
        if (configured == null || configured.isBlank()) configured = BuildConfig.DEFAULT_SERVER_URL;
        ServerUrlValidator.Result result = ServerUrlValidator.validate(configured);
        if (result.valid) {
            preferences.edit().putString(PREF_SERVER_URL, result.normalizedUrl).apply();
            showWebApp(result.normalizedUrl);
        } else {
            showServerSetup(configured, null);
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private TextView text(String value, float sizeSp, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        view.setLineSpacing(0, 1.15f);
        return view;
    }

    private LinearLayout.LayoutParams blockParams(int topMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.topMargin = dp(topMargin);
        return params;
    }

    private void showServerSetup(String initialValue, String initialError) {
        destroyWebView();
        serverUrl = null;
        trustedServer = null;

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(getColor(R.color.whatomate_surface));

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setGravity(Gravity.CENTER_HORIZONTAL);
        outer.setPadding(dp(24), dp(40), dp(24), dp(40));
        scroll.addView(outer, new ScrollView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(24), dp(28), dp(24), dp(28));
        card.setBackgroundColor(Color.WHITE);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        );
        cardParams.width = Math.min(dp(520), getResources().getDisplayMetrics().widthPixels - dp(48));
        outer.addView(card, cardParams);

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.mipmap.ic_launcher);
        icon.setContentDescription(getString(R.string.app_name));
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(72), dp(72));
        iconParams.gravity = Gravity.CENTER_HORIZONTAL;
        card.addView(icon, iconParams);

        TextView title = text(getString(R.string.connect_title), 26, getColor(R.color.whatomate_text));
        title.setGravity(Gravity.CENTER);
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        card.addView(title, blockParams(20));

        TextView description = text(getString(R.string.connect_description), 16, Color.DKGRAY);
        description.setGravity(Gravity.CENTER);
        card.addView(description, blockParams(8));

        TextView label = text(getString(R.string.server_address), 14, getColor(R.color.whatomate_text));
        label.setTypeface(label.getTypeface(), android.graphics.Typeface.BOLD);
        card.addView(label, blockParams(28));

        EditText address = new EditText(this);
        address.setHint(R.string.server_hint);
        address.setSingleLine(true);
        address.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);
        address.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        if (initialValue != null) address.setText(initialValue);
        address.setSelection(address.length());
        address.setContentDescription(getString(R.string.server_address));
        card.addView(address, blockParams(8));

        TextView error = text(initialError == null ? "" : initialError, 14, Color.rgb(168, 32, 32));
        error.setVisibility(initialError == null ? View.GONE : View.VISIBLE);
        error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        card.addView(error, blockParams(10));

        Button connect = new Button(this);
        connect.setText(R.string.connect_action);
        connect.setTextColor(Color.WHITE);
        connect.setAllCaps(false);
        connect.setMinHeight(dp(52));
        connect.setBackgroundTintList(ColorStateList.valueOf(getColor(R.color.whatomate_green)));
        card.addView(connect, blockParams(18));

        TextView note = text(getString(R.string.https_note), 13, Color.DKGRAY);
        note.setGravity(Gravity.CENTER);
        card.addView(note, blockParams(16));

        TextView noServer = text(getString(R.string.no_server_yet), 15, getColor(R.color.whatomate_text));
        noServer.setTypeface(noServer.getTypeface(), android.graphics.Typeface.BOLD);
        noServer.setGravity(Gravity.CENTER);
        card.addView(noServer, blockParams(22));

        Button deploy = new Button(this);
        deploy.setText(R.string.deploy_online);
        deploy.setAllCaps(false);
        deploy.setBackgroundColor(Color.TRANSPARENT);
        deploy.setTextColor(getColor(R.color.whatomate_green_dark));
        deploy.setOnClickListener(view -> openExternal(Uri.parse(DEPLOY_URL)));
        card.addView(deploy, blockParams(4));

        TextView hostingNote = text(getString(R.string.hosting_note), 12, Color.DKGRAY);
        hostingNote.setGravity(Gravity.CENTER);
        card.addView(hostingNote, blockParams(0));

        Button source = new Button(this);
        source.setText(R.string.source_code);
        source.setAllCaps(false);
        source.setBackgroundColor(Color.TRANSPARENT);
        source.setTextColor(getColor(R.color.whatomate_green_dark));
        source.setOnClickListener(view -> openExternal(Uri.parse(SOURCE_URL)));
        card.addView(source, blockParams(8));

        View.OnClickListener submit = view -> {
            ServerUrlValidator.Result validation = ServerUrlValidator.validate(address.getText().toString());
            if (!validation.valid) {
                error.setText(validation.error);
                error.setVisibility(View.VISIBLE);
                address.requestFocus();
                return;
            }
            connect.setEnabled(false);
            address.setEnabled(false);
            error.setText(R.string.checking_server);
            error.setTextColor(Color.DKGRAY);
            error.setVisibility(View.VISIBLE);
            verifyServer(validation.normalizedUrl, verificationError -> {
                if (isFinishing() || isDestroyed()) return;
                connect.setEnabled(true);
                address.setEnabled(true);
                if (verificationError == null) {
                    preferences.edit().putString(PREF_SERVER_URL, validation.normalizedUrl).apply();
                    showWebApp(validation.normalizedUrl);
                } else {
                    error.setTextColor(Color.rgb(168, 32, 32));
                    error.setText(verificationError);
                    error.setVisibility(View.VISIBLE);
                }
            });
        };
        connect.setOnClickListener(submit);
        address.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO) {
                submit.onClick(connect);
                return true;
            }
            return false;
        });

        setContentView(scroll);
    }

    private interface VerificationCallback {
        void done(String error);
    }

    private void verifyServer(String normalizedUrl, VerificationCallback callback) {
        executor.execute(() -> {
            String error = null;
            HttpsURLConnection connection = null;
            try {
                URL endpoint = new URL(ServerUrlValidator.setupStatusEndpoint(normalizedUrl));
                connection = (HttpsURLConnection) endpoint.openConnection();
                connection.setRequestMethod("GET");
                connection.setInstanceFollowRedirects(false);
                connection.setConnectTimeout(10_000);
                connection.setReadTimeout(10_000);
                connection.setRequestProperty("Accept", "application/json");
                connection.setRequestProperty("User-Agent", "Whatomate-Android/" + BuildConfig.VERSION_NAME);
                int status = connection.getResponseCode();
                if (status != HttpURLConnection.HTTP_OK) {
                    error = "This address did not return a Whatomate setup check (HTTP " + status + ").";
                } else {
                    String contentType = connection.getContentType();
                    if (contentType == null || !contentType.toLowerCase(Locale.ROOT).contains("json")) {
                        error = "This address did not return a Whatomate JSON response.";
                    } else {
                        String body = readLimited(connection.getInputStream());
                        JSONObject envelope = new JSONObject(body);
                        JSONObject data = envelope.optJSONObject("data");
                        if (!"success".equals(envelope.optString("status")) || data == null || !data.has("setup_required")) {
                            error = "This address does not look like a Whatomate server.";
                        }
                    }
                }
            } catch (Exception exception) {
                error = "We could not securely reach this address. Check the address, internet connection, and HTTPS certificate.";
            } finally {
                if (connection != null) connection.disconnect();
            }
            String result = error;
            runOnUiThread(() -> callback.done(result));
        });
    }

    private String readLimited(InputStream stream) throws IOException {
        StringBuilder result = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            char[] buffer = new char[2_048];
            int read;
            while ((read = reader.read(buffer)) != -1) {
                if (result.length() + read > MAX_STATUS_RESPONSE_BYTES) {
                    throw new IOException("Response is too large");
                }
                result.append(buffer, 0, read);
            }
        }
        return result.toString();
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void showWebApp(String normalizedUrl) {
        destroyWebView();
        serverUrl = normalizedUrl;
        trustedServer = URI.create(normalizedUrl);

        FrameLayout container = new FrameLayout(this);
        container.setBackgroundColor(getColor(R.color.whatomate_surface));

        webView = new WebView(this);
        webView.setBackgroundColor(getColor(R.color.whatomate_surface));
        if (BuildConfig.DEBUG) WebView.setWebContentsDebuggingEnabled(true);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(false);
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setSafeBrowsingEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setSaveFormData(false);
        settings.setUserAgentString(settings.getUserAgentString() + " WhatomateAndroid/" + BuildConfig.VERSION_NAME);

        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(webView, false);

        webView.setWebViewClient(new TrustedWebViewClient());
        webView.setWebChromeClient(new TrustedWebChromeClient());
        webView.setDownloadListener(new SecureDownloadListener());

        container.addView(webView, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ));

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setIndeterminate(false);
        progressBar.setMax(100);
        progressBar.setProgressTintList(ColorStateList.valueOf(getColor(R.color.whatomate_green)));
        FrameLayout.LayoutParams progressParams = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(3)
        );
        progressParams.gravity = Gravity.TOP;
        container.addView(progressBar, progressParams);

        setContentView(container);
        webView.loadUrl(normalizedUrl);
    }

    private final class TrustedWebViewClient extends WebViewClient {
        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            return handleNavigation(request.getUrl());
        }

        @Override
        @SuppressWarnings("deprecation")
        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            return handleNavigation(Uri.parse(url));
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            super.onPageFinished(view, url);
            if (progressBar != null) progressBar.setVisibility(View.GONE);
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            super.onReceivedError(view, request, error);
            if (request.isForMainFrame()) {
                showLoadError("The server could not be reached. Check your connection and try again.");
            }
        }

        @Override
        public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
            handler.cancel();
            showLoadError("The server's HTTPS certificate could not be trusted. Nothing was loaded.");
        }

        @Override
        public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
            showLoadError("The Android web view stopped. You can safely reload Whatomate.");
            return true;
        }
    }

    private final class TrustedWebChromeClient extends WebChromeClient {
        @Override
        public void onProgressChanged(WebView view, int newProgress) {
            if (progressBar == null) return;
            progressBar.setVisibility(newProgress >= 100 ? View.GONE : View.VISIBLE);
            progressBar.setProgress(newProgress);
        }

        @Override
        public boolean onShowFileChooser(
            WebView view,
            ValueCallback<Uri[]> callback,
            FileChooserParams params
        ) {
            if (fileChooserCallback != null) fileChooserCallback.onReceiveValue(null);
            fileChooserCallback = callback;
            try {
                startActivityForResult(params.createIntent(), FILE_CHOOSER_REQUEST);
                return true;
            } catch (ActivityNotFoundException exception) {
                fileChooserCallback = null;
                Toast.makeText(MainActivity.this, "No file picker is available.", Toast.LENGTH_LONG).show();
                return false;
            }
        }

        @Override
        public void onPermissionRequest(PermissionRequest request) {
            // Camera and microphone access need a separate, explicit product flow.
            request.deny();
        }

        @Override
        public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
            callback.invoke(origin, false, false);
        }
    }

    private final class SecureDownloadListener implements DownloadListener {
        @Override
        public void onDownloadStart(String url, String userAgent, String contentDisposition, String mimeType, long length) {
            Uri uri = Uri.parse(url);
            if (!isTrusted(uri)) {
                openExternal(uri);
                return;
            }
            try {
                String filename = android.webkit.URLUtil.guessFileName(url, contentDisposition, mimeType)
                    .replaceAll("[^A-Za-z0-9._ -]", "_");
                if (filename.isBlank() || ".".equals(filename) || "..".equals(filename)) filename = "download";
                DownloadManager.Request request = new DownloadManager.Request(uri);
                request.setTitle(filename);
                if (mimeType != null && !mimeType.isBlank()) request.setMimeType(mimeType);
                request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                request.setDestinationInExternalFilesDir(MainActivity.this, Environment.DIRECTORY_DOWNLOADS, filename);
                String cookies = CookieManager.getInstance().getCookie(url);
                if (cookies != null) request.addRequestHeader("Cookie", cookies);
                if (userAgent != null) request.addRequestHeader("User-Agent", userAgent);
                DownloadManager manager = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
                manager.enqueue(request);
                Toast.makeText(MainActivity.this, R.string.download_started, Toast.LENGTH_SHORT).show();
            } catch (Exception exception) {
                Toast.makeText(MainActivity.this, "The file could not be downloaded.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private boolean handleNavigation(Uri uri) {
        String scheme = uri.getScheme();
        if (isTrusted(uri)) return false;
        if ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme)
            || "mailto".equalsIgnoreCase(scheme) || "tel".equalsIgnoreCase(scheme)) {
            openExternal(uri);
        }
        return true;
    }

    private boolean isTrusted(Uri uri) {
        if (trustedServer == null || uri == null || uri.getScheme() == null || uri.getHost() == null) return false;
        return "https".equalsIgnoreCase(uri.getScheme())
            && trustedServer.getHost().equalsIgnoreCase(uri.getHost())
            && effectivePort(trustedServer.getPort()) == effectivePort(uri.getPort());
    }

    private int effectivePort(int port) {
        return port == -1 ? 443 : port;
    }

    private void openExternal(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, "No app can open this link.", Toast.LENGTH_LONG).show();
        }
    }

    private void showLoadError(String message) {
        if (isFinishing() || isDestroyed()) return;
        runOnUiThread(() -> {
            destroyWebView();
            LinearLayout layout = new LinearLayout(this);
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setGravity(Gravity.CENTER);
            layout.setPadding(dp(32), dp(48), dp(32), dp(48));
            layout.setBackgroundColor(getColor(R.color.whatomate_surface));

            TextView title = text(getString(R.string.load_error_title), 24, getColor(R.color.whatomate_text));
            title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
            title.setGravity(Gravity.CENTER);
            layout.addView(title, blockParams(0));

            TextView detail = text(message, 16, Color.DKGRAY);
            detail.setGravity(Gravity.CENTER);
            layout.addView(detail, blockParams(12));

            Button retry = new Button(this);
            retry.setText(R.string.retry);
            retry.setAllCaps(false);
            retry.setOnClickListener(view -> showWebApp(serverUrl));
            layout.addView(retry, blockParams(24));

            Button change = new Button(this);
            change.setText(R.string.change_address);
            change.setAllCaps(false);
            change.setOnClickListener(view -> clearServerAndSession());
            layout.addView(change, blockParams(8));
            setContentView(layout);
        });
    }

    private void clearServerAndSession() {
        preferences.edit().remove(PREF_SERVER_URL).apply();
        CookieManager.getInstance().removeAllCookies(null);
        CookieManager.getInstance().flush();
        WebStorage.getInstance().deleteAllData();
        showServerSetup("", null);
    }

    private void destroyWebView() {
        if (webView == null) return;
        webView.stopLoading();
        webView.setWebChromeClient(null);
        webView.setWebViewClient(null);
        webView.loadUrl("about:blank");
        webView.clearHistory();
        webView.removeAllViews();
        webView.destroy();
        webView = null;
        progressBar = null;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_CHOOSER_REQUEST && fileChooserCallback != null) {
            fileChooserCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
            fileChooserCallback = null;
        }
    }

    private void handleBack() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
            return;
        }
        if (serverUrl == null) {
            finish();
            return;
        }
        String[] choices = {
            getString(R.string.close_app),
            getString(R.string.change_address),
            getString(R.string.about_source),
            getString(R.string.stay)
        };
        new AlertDialog.Builder(this)
            .setTitle(R.string.root_back_title)
            .setItems(choices, (dialog, which) -> {
                if (which == 0) finish();
                else if (which == 1) clearServerAndSession();
                else if (which == 2) showAbout();
            })
            .show();
    }

    private void showAbout() {
        String commit = BuildConfig.SOURCE_COMMIT;
        String sourceUrl = commit.matches("[0-9a-fA-F]{40}") ? SOURCE_URL + "/tree/" + commit : SOURCE_URL;
        new AlertDialog.Builder(this)
            .setTitle(R.string.app_name)
            .setMessage(getString(R.string.about_message, BuildConfig.VERSION_NAME, commit))
            .setPositiveButton(R.string.source_code, (dialog, which) -> openExternal(Uri.parse(sourceUrl)))
            .setNegativeButton(android.R.string.ok, null)
            .show();
    }

    @Override
    protected void onPause() {
        if (webView != null) webView.onPause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) webView.onResume();
    }

    @Override
    protected void onDestroy() {
        if (fileChooserCallback != null) fileChooserCallback.onReceiveValue(null);
        destroyWebView();
        executor.shutdownNow();
        super.onDestroy();
    }
}
