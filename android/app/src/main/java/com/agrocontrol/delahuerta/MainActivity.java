package com.agrocontrol.delahuerta;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

public class MainActivity extends Activity {
    private static final String PREFERENCES = "delahuerta";
    private static final String SERVER_URL_KEY = "server_url";
    private static final int GREEN = Color.rgb(46, 99, 60);
    private static final int INK = Color.rgb(38, 58, 45);
    private static final int MUTED = Color.rgb(112, 122, 112);
    private static final int CREAM = Color.rgb(246, 247, 238);

    private String serverUrl;
    private LinearLayout root;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(CREAM);
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        );
        applySafeInsets();

        serverUrl = getPreferences(MODE_PRIVATE).getString(SERVER_URL_KEY, "");
        if (serverUrl.isEmpty()) {
            showServerSetup("");
        } else {
            showMarket();
        }
    }

    private void showServerSetup(String previousUrl) {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(CREAM);
        root.setPadding(dp(24), dp(30), dp(24), dp(24));

        TextView brand = text("🌱  de la huerta", 20, INK, true);
        root.addView(brand, params(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView eyebrow = text("TU MERCADO LOCAL", 11, GREEN, true);
        eyebrow.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams eyebrowParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        eyebrowParams.topMargin = dp(55);
        root.addView(eyebrow, eyebrowParams);

        TextView title = text("Fresco del campo,\ndirecto a tu puerta.", 31, INK, true);
        title.setTypeface(Typeface.create("serif", Typeface.NORMAL));
        title.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams titleParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        titleParams.topMargin = dp(10);
        root.addView(title, titleParams);

        TextView description = text(
                "Conecta con el mercado de agricultores de tu zona. Introduce la dirección segura de la tienda para empezar.",
                14, MUTED, false
        );
        description.setLineSpacing(dp(4), 1f);
        LinearLayout.LayoutParams descriptionParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        descriptionParams.topMargin = dp(12);
        root.addView(description, descriptionParams);

        TextView label = text("DIRECCIÓN DEL SERVIDOR", 11, INK, true);
        LinearLayout.LayoutParams labelParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        labelParams.topMargin = dp(32);
        root.addView(label, labelParams);

        EditText urlInput = new EditText(this);
        urlInput.setSingleLine(true);
        urlInput.setTextSize(14);
        urlInput.setTextColor(INK);
        urlInput.setHintTextColor(MUTED);
        urlInput.setHint("https://tu-dominio.com");
        urlInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        urlInput.setText(previousUrl);
        urlInput.setPadding(dp(14), 0, dp(14), 0);
        urlInput.setBackground(rounded(Color.WHITE, Color.rgb(224, 229, 217), 8));
        LinearLayout.LayoutParams inputParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52)
        );
        inputParams.topMargin = dp(9);
        root.addView(urlInput, inputParams);

        TextView note = text(
                "La dirección debe usar HTTPS. Para probar en tu red local puedes usar una dirección privada, por ejemplo http://192.168.1.20:5000.",
                11, MUTED, false
        );
        note.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams noteParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        noteParams.topMargin = dp(10);
        root.addView(note, noteParams);

        Button connect = button("Conectar con el mercado");
        LinearLayout.LayoutParams buttonParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52)
        );
        buttonParams.topMargin = dp(22);
        root.addView(connect, buttonParams);
        connect.setOnClickListener(view -> {
            String value = urlInput.getText().toString().trim().replaceAll("/+$", "");
            if (!isAllowedServer(value)) {
                urlInput.setError("Usa una URL HTTPS o una dirección HTTP de red local.");
                return;
            }
            serverUrl = value;
            getPreferences(MODE_PRIVATE).edit().putString(SERVER_URL_KEY, serverUrl).apply();
            showMarket();
        });

        TextView privacy = text(
                "Tus pedidos se guardan en el servidor que configures. No compartimos tus datos con otros servicios.",
                11, MUTED, false
        );
        privacy.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams privacyParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        privacyParams.topMargin = dp(25);
        root.addView(privacy, privacyParams);

        setContentView(root);
    }

    private void showMarket() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(16), 0, dp(12), 0);
        toolbar.setBackgroundColor(CREAM);
        TextView brand = text("🌱  de la huerta", 17, INK, true);
        toolbar.addView(brand, new LinearLayout.LayoutParams(0, dp(56), 1));
        Button settings = button("Servidor");
        settings.setTextSize(11);
        settings.setMinHeight(dp(38));
        settings.setPadding(dp(13), 0, dp(13), 0);
        toolbar.addView(settings, params(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)));
        settings.setOnClickListener(view -> showServerSetup(serverUrl));
        root.addView(toolbar, params(ViewGroup.LayoutParams.MATCH_PARENT, dp(56)));

        WebView webView = new WebView(this);
        WebSettings webSettings = webView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setAllowFileAccess(false);
        webSettings.setAllowContentAccess(false);
        webSettings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        webSettings.setSupportMultipleWindows(false);
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri target = request.getUrl();
                if (sameOrigin(Uri.parse(serverUrl), target)) {
                    return false;
                }
                Toast.makeText(MainActivity.this, "Enlace externo bloqueado.", Toast.LENGTH_SHORT).show();
                return true;
            }

            @Override
            public void onReceivedError(
                    WebView view, WebResourceRequest request, android.webkit.WebResourceError error
            ) {
                if (request.isForMainFrame()) {
                    Toast.makeText(
                            MainActivity.this,
                            "No se pudo conectar. Comprueba la URL y tu conexión.",
                            Toast.LENGTH_LONG
                    ).show();
                }
            }
        });
        root.addView(webView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1
        ));
        setContentView(root);
        webView.loadUrl(serverUrl + "/");
    }

    private boolean isAllowedServer(String value) {
        if (value.isEmpty()) {
            return false;
        }
        Uri uri = Uri.parse(value);
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (scheme == null || host == null || uri.getUserInfo() != null
                || uri.getQuery() != null || uri.getFragment() != null) {
            return false;
        }
        if ("https".equalsIgnoreCase(scheme)) {
            return true;
        }
        return "http".equalsIgnoreCase(scheme) && isPrivateHost(host.toLowerCase(Locale.ROOT));
    }

    private void applySafeInsets() {
        getWindow().getDecorView().setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(
                    view.getPaddingLeft(),
                    insets.getSystemWindowInsetTop(),
                    view.getPaddingRight(),
                    insets.getSystemWindowInsetBottom()
            );
            return insets.consumeSystemWindowInsets();
        });
    }

    private boolean isPrivateHost(String host) {
        if (host.equals("localhost") || host.endsWith(".localhost") || host.endsWith(".local")) {
            return true;
        }
        String[] parts = host.split("\\.");
        if (parts.length != 4) {
            return false;
        }
        int[] octets = new int[4];
        try {
            for (int i = 0; i < parts.length; i++) {
                octets[i] = Integer.parseInt(parts[i]);
                if (octets[i] < 0 || octets[i] > 255) {
                    return false;
                }
            }
        } catch (NumberFormatException exception) {
            return false;
        }
        return octets[0] == 10
                || octets[0] == 192 && octets[1] == 168
                || octets[0] == 172 && octets[1] >= 16 && octets[1] <= 31
                || octets[0] == 169 && octets[1] == 254
                || octets[0] == 127;
    }

    private boolean sameOrigin(Uri first, Uri second) {
        return first.getScheme() != null && first.getScheme().equalsIgnoreCase(second.getScheme())
                && first.getHost() != null && first.getHost().equalsIgnoreCase(second.getHost())
                && effectivePort(first) == effectivePort(second);
    }

    private int effectivePort(Uri uri) {
        if (uri.getPort() != -1) {
            return uri.getPort();
        }
        return "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
    }

    private TextView text(String value, int sizeSp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return view;
    }

    private Button button(String value) {
        Button view = new Button(this);
        view.setText(value);
        view.setTextColor(Color.WHITE);
        view.setTextSize(14);
        view.setAllCaps(false);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setBackground(rounded(GREEN, GREEN, 8));
        view.setPadding(dp(16), 0, dp(16), 0);
        return view;
    }

    private GradientDrawable rounded(int fillColor, int strokeColor, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fillColor);
        drawable.setCornerRadius(dp(radiusDp));
        drawable.setStroke(dp(1), strokeColor);
        return drawable;
    }

    private LinearLayout.LayoutParams params(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
