package com.agrocontrol.delahuerta;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ArrayAdapter;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class MainActivity extends Activity {
    private static final String PREFERENCES = "agrocontrol";
    private static final String PLOTS_KEY = "plots";
    private static final String TREATMENTS_KEY = "treatments";
    private static final String PRODUCTS_KEY = "products";
    private static final int GREEN = Color.rgb(46, 99, 60);
    private static final int DARK_GREEN = Color.rgb(34, 73, 47);
    private static final int DEEP_GREEN = Color.rgb(24, 55, 37);
    private static final int LEAF = Color.rgb(180, 214, 111);
    private static final int INK = Color.rgb(38, 58, 45);
    private static final int MUTED = Color.rgb(112, 122, 112);
    private static final int CREAM = Color.rgb(246, 247, 238);
    private static final int LINE = Color.rgb(232, 235, 225);
    private static final int PALE_GREEN = Color.rgb(234, 241, 222);

    private JSONArray plots;
    private JSONArray treatments;
    private JSONArray products;
    private String screen = "Resumen";
    private LinearLayout content;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(DEEP_GREEN);
        getWindow().setNavigationBarColor(CREAM);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        );
        plots = readRecords(PLOTS_KEY);
        treatments = readRecords(TREATMENTS_KEY);
        products = readRecords(PRODUCTS_KEY);
        render();
    }

    private String[] plotNames() {
        String[] names = new String[plots.length()];
        for (int i = 0; i < plots.length(); i++) {
            JSONObject plot = plots.optJSONObject(i);
            names[i] = plot == null ? "Parcela" : plot.optString("name", "Parcela");
        }
        return names;
    }

    private int activeTreatments() {
        int active = 0;
        for (int i = 0; i < treatments.length(); i++) {
            JSONObject treatment = treatments.optJSONObject(i);
            if (treatment == null) continue;
            String safeDate = safeDate(
                    treatment.optString("date", ""),
                    treatment.optInt("interval", 0)
            );
            if (daysUntil(safeDate) > 0) active++;
        }
        return active;
    }

    private void showDatePicker(EditText dateField) {
        Calendar today = Calendar.getInstance();
        int year = today.get(Calendar.YEAR);
        int month = today.get(Calendar.MONTH);
        int day = today.get(Calendar.DAY_OF_MONTH);
        String selected = dateField.getTag() instanceof String
                ? (String) dateField.getTag() : todayIso();
        try {
            Date parsed = dateFormat("yyyy-MM-dd").parse(selected);
            if (parsed != null) {
                Calendar initial = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.ROOT);
                initial.setTime(parsed);
                year = initial.get(Calendar.YEAR);
                month = initial.get(Calendar.MONTH);
                day = initial.get(Calendar.DAY_OF_MONTH);
            }
        } catch (ParseException ignored) {
            dateField.setError("No se pudo leer la fecha seleccionada.");
            return;
        }
        DatePickerDialog picker = new DatePickerDialog(
                this,
                (view, chosenYear, chosenMonth, chosenDay) -> {
                    String isoDate = String.format(
                            Locale.ROOT, "%04d-%02d-%02d",
                            chosenYear, chosenMonth + 1, chosenDay
                    );
                    dateField.setTag(isoDate);
                    dateField.setText(formatDate(isoDate));
                },
                year,
                month,
                day
        );
        picker.getDatePicker().setMaxDate(System.currentTimeMillis());
        picker.show();
    }

    private JSONArray readRecords(String key) {
        String saved = getSharedPreferences(PREFERENCES, MODE_PRIVATE).getString(key, "[]");
        try {
            return new JSONArray(saved);
        } catch (JSONException exception) {
            new AlertDialog.Builder(this)
                    .setTitle("No se pudieron leer tus datos")
                    .setMessage("Los registros guardados están dañados. No se modificarán para proteger tu información.")
                    .setPositiveButton("Cerrar app", (dialog, which) -> finish())
                    .setCancelable(false)
                    .show();
            return new JSONArray();
        }
    }

    private boolean saveRecords(String key, JSONArray records) {
        boolean saved = getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                .putString(key, records.toString())
                .commit();
        if (!saved) {
            Toast.makeText(this, "No se pudieron guardar los cambios.", Toast.LENGTH_LONG).show();
        }
        return saved;
    }

    private void render() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(CREAM);

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(20), 0, dp(20), 0);
        toolbar.setBackgroundColor(Color.WHITE);
        ImageView mark = new ImageView(this);
        mark.setImageResource(R.mipmap.ic_launcher);
        mark.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mark.setContentDescription("Logo AgroControl");
        toolbar.addView(mark, params(dp(42), dp(42)));
        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);
        brand.setPadding(dp(11), 0, 0, 0);
        TextView name = text("AgroControl", 17, DEEP_GREEN, true);
        TextView subtitle = text("TECNOLOGÍA PARA CULTIVAR", 8, MUTED, true);
        subtitle.setLetterSpacing(0.12f);
        brand.addView(name);
        brand.addView(subtitle);
        toolbar.addView(brand, new LinearLayout.LayoutParams(0, dp(62), 1));
        TextView date = text(formatHeaderDate(), 10, GREEN, true);
        date.setGravity(Gravity.CENTER);
        date.setPadding(dp(10), 0, dp(10), 0);
        date.setBackground(rounded(PALE_GREEN, PALE_GREEN, 18));
        toolbar.addView(date, params(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30)));
        page.addView(toolbar, params(ViewGroup.LayoutParams.MATCH_PARENT, dp(68)));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(16), dp(18), dp(24));
        scroll.addView(content);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1
        ));

        if ("Resumen".equals(screen)) addHero();
        switch (screen) {
            case "Parcelas":
                renderPlots();
                break;
            case "Tratamientos":
                renderTreatments();
                break;
            case "Productos":
                renderProducts();
                break;
            default:
                renderSummary();
                break;
        }
        addNavigation(page);
        setContentView(page);
    }

    private void addHero() {
        FrameLayout hero = new FrameLayout(this);
        hero.setBackground(rounded(DEEP_GREEN, DEEP_GREEN, 22));
        hero.setClipToOutline(true);
        ImageView image = new ImageView(this);
        image.setImageResource(R.drawable.agro_field);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        hero.addView(image, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(218)
        ));
        View shade = new View(this);
        GradientDrawable overlay = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.argb(10, 10, 35, 18), Color.argb(225, 15, 42, 27)}
        );
        overlay.setCornerRadius(dp(22));
        shade.setBackground(overlay);
        hero.addView(shade, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(218)
        ));

        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setPadding(dp(19), dp(17), dp(19), dp(18));
        copy.setGravity(Gravity.BOTTOM);
        TextView eyebrow = text("AGROCONTROL  /  CUADERNO DE CAMPO", 9, LEAF, true);
        eyebrow.setLetterSpacing(0.08f);
        copy.addView(eyebrow);
        TextView title = text("Cada decisión\nhace crecer.", 28, Color.WHITE, true);
        title.setLineSpacing(0, 0.96f);
        copy.addView(title);
        TextView detail = text("Tu finca, tus datos, tu siguiente paso.", 11,
                Color.rgb(229, 239, 220), false);
        detail.setPadding(0, dp(5), 0, 0);
        copy.addView(detail);
        FrameLayout.LayoutParams copyParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.BOTTOM | Gravity.START
        );
        hero.addView(copy, copyParams);
        LinearLayout.LayoutParams heroParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(218)
        );
        heroParams.bottomMargin = dp(20);
        content.addView(hero, heroParams);
    }

    private void addNavigation(LinearLayout page) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(8), dp(7), dp(8), dp(7));
        bar.setBackgroundColor(Color.WHITE);
        bar.setElevation(dp(12));
        String[] labels = {"Resumen", "Parcelas", "Tratamientos", "Productos"};
        String[] icons = {"⌂", "▦", "◷", "◉"};
        for (int i = 0; i < labels.length; i++) {
            String item = labels[i];
            boolean selected = item.equals(screen);
            LinearLayout tab = new LinearLayout(this);
            tab.setOrientation(LinearLayout.VERTICAL);
            tab.setGravity(Gravity.CENTER);
            tab.setPadding(dp(2), dp(2), dp(2), dp(2));

            TextView icon = text(icons[i], 20, selected ? GREEN : MUTED, true);
            icon.setGravity(Gravity.CENTER);
            if (selected) icon.setBackground(rounded(PALE_GREEN, PALE_GREEN, 12));
            tab.addView(icon, params(dp(38), dp(30)));

            TextView label = text(item, 9, selected ? DEEP_GREEN : MUTED, selected);
            label.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams labelParams = params(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(18)
            );
            labelParams.topMargin = dp(2);
            tab.addView(label, labelParams);

            LinearLayout.LayoutParams tabParams = new LinearLayout.LayoutParams(
                    0, dp(54), 1
            );
            bar.addView(tab, tabParams);
            tab.setContentDescription(item);
            tab.setOnClickListener(view -> {
                if (!item.equals(screen)) {
                    screen = item;
                    render();
                }
            });
        }
        page.addView(bar, params(ViewGroup.LayoutParams.MATCH_PARENT, dp(68)));
    }

    private void renderSummary() {
        TextView greeting = text(greeting() + ",", 13, MUTED, false);
        content.addView(greeting);
        TextView title = text("Así va tu finca", 25, DEEP_GREEN, true);
        LinearLayout.LayoutParams titleParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        titleParams.topMargin = dp(2);
        titleParams.bottomMargin = dp(15);
        content.addView(title, titleParams);

        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        stats.addView(statCard(String.valueOf(plots.length()), "Parcelas", "🌿"), weightParams());
        stats.addView(statCard(String.valueOf(activeTreatments()), "Plazos activos", "⏳"), weightParams());
        stats.addView(statCard(String.valueOf(products.length()), "Productos", "🧺"), weightParams());
        LinearLayout.LayoutParams statsParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        statsParams.bottomMargin = dp(16);
        content.addView(stats, statsParams);

        addFieldInsight();
        addSectionTitle("Acciones rápidas");
        addActionCard("＋", "Nueva parcela", "Añade un cultivo y su superficie.",
                () -> showPlotDialog());
        addActionCard("◷", "Anotar tratamiento", "Controla el plazo antes de cosechar.",
                () -> showTreatmentDialog());
        addSectionTitle("Actividad reciente");
        if (treatments.length() == 0) {
            addEmptyCard("Todavía no hay tratamientos registrados.",
                    "Añade una aplicación para consultar su plazo de seguridad.");
        } else {
            int start = Math.max(0, treatments.length() - 2);
            for (int i = treatments.length() - 1; i >= start; i--) {
                addTreatmentCard(treatments.optJSONObject(i));
            }
        }
        addSafetyNote();
    }

    private void addFieldInsight() {
        int pendingTreatments = activeTreatments();
        boolean hasPending = pendingTreatments > 0;
        LinearLayout insight = new LinearLayout(this);
        insight.setOrientation(LinearLayout.HORIZONTAL);
        insight.setGravity(Gravity.CENTER_VERTICAL);
        insight.setPadding(dp(14), dp(13), dp(14), dp(13));
        insight.setBackground(rounded(
                hasPending ? Color.rgb(255, 247, 225) : PALE_GREEN,
                hasPending ? Color.rgb(241, 224, 184) : PALE_GREEN,
                16
        ));

        TextView symbol = text(hasPending ? "!" : "✓", 18,
                hasPending ? Color.rgb(132, 79, 16) : GREEN, true);
        symbol.setGravity(Gravity.CENTER);
        symbol.setBackground(rounded(
                hasPending ? Color.rgb(255, 235, 186) : Color.WHITE,
                hasPending ? Color.rgb(255, 235, 186) : Color.WHITE,
                14
        ));
        insight.addView(symbol, params(dp(38), dp(38)));

        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setPadding(dp(11), 0, 0, 0);
        String insightTitle = hasPending
                ? "Revisa los plazos activos"
                : treatments.length() == 0
                        ? "Empieza tu cuaderno de campo"
                        : "Sin plazos pendientes anotados";
        TextView title = text(insightTitle, 12, INK, true);
        copy.addView(title);
        TextView detail = text(hasPending
                        ? pendingTreatments + (pendingTreatments == 1
                                ? " tratamiento requiere atención antes de cosechar."
                                : " tratamientos requieren atención antes de cosechar.")
                        : treatments.length() == 0
                                ? "Registra parcelas y tratamientos para tener la información a mano."
                                : "No hay períodos de espera activos en los tratamientos registrados.",
                10, MUTED, false);
        detail.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams detailParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        detailParams.topMargin = dp(3);
        copy.addView(detail, detailParams);
        insight.addView(copy, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        insight.setOnClickListener(view -> {
            screen = hasPending || treatments.length() > 0 ? "Tratamientos" : "Parcelas";
            render();
        });
        insight.setFocusable(true);
        content.addView(insight, bottomMargin(19));
    }

    private String greeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) return "Buenos días";
        if (hour < 19) return "Buenas tardes";
        return "Buenas noches";
    }

    private String formatHeaderDate() {
        SimpleDateFormat format = new SimpleDateFormat("EEE d MMM", new Locale("es", "ES"));
        return format.format(new Date()).toUpperCase(new Locale("es", "ES"));
    }

    private void renderPlots() {
        addHeading("Mis parcelas", "Organiza tus cultivos y superficies.");
        addPrimaryButton("+ Añadir parcela", this::showPlotDialog);
        if (plots.length() == 0) {
            addEmptyCard("Aún no has añadido parcelas.",
                    "Registra tu primera parcela para tener los cultivos de la finca ordenados aquí.");
            return;
        }
        for (int i = plots.length() - 1; i >= 0; i--) {
            JSONObject plot = plots.optJSONObject(i);
            if (plot == null) continue;
            LinearLayout card = card();
            addCardTitle(card, "🌿  " + plot.optString("name", "Parcela"));
            addCardLine(card, plot.optString("crop", "Cultivo sin especificar")
                    + " · " + plot.optString("area", "—") + " ha");
            String location = plot.optString("location", "");
            if (!location.isEmpty()) addCardLine(card, "⌖  " + location);
            content.addView(card, bottomMargin(10));
        }
    }

    private void renderTreatments() {
        addHeading("Control de insecticidas",
                "Registra aplicaciones y consulta los plazos de seguridad anotados.");
        addPrimaryButton("+ Registrar tratamiento", this::showTreatmentDialog);
        addSafetyNote();
        if (treatments.length() == 0) {
            addEmptyCard("No hay aplicaciones registradas.",
                    "Registra el producto aplicado y el plazo indicado en su etiqueta.");
            return;
        }
        for (int i = treatments.length() - 1; i >= 0; i--) {
            addTreatmentCard(treatments.optJSONObject(i));
        }
    }

    private void renderProducts() {
        addHeading("Productos locales", "Organiza tu cosecha y los productos de tu finca.");
        addPrimaryButton("+ Añadir producto", this::showProductDialog);
        if (products.length() > 0) {
            addSectionTitle("Mi catálogo");
            for (int i = products.length() - 1; i >= 0; i--) {
                JSONObject product = products.optJSONObject(i);
                if (product == null) continue;
                LinearLayout card = card();
                addCardTitle(card, "🧺  " + product.optString("name", "Producto"));
                addCardLine(card, product.optString("category", "Producto local")
                        + " · " + product.optString("unit", "Unidad"));
                addCardLine(card, "Productor/a: " + product.optString("producer", "—"));
                content.addView(card, bottomMargin(10));
            }
        } else {
            addEmptyCard("Tu catálogo está vacío.",
                    "Añade los productos de tu finca para tenerlos organizados aquí.");
        }
        addSectionTitle("Ideas de producto local");
        String[][] sampleProducts = {
                {"🍅", "Tomate de huerta", "Finca La Esperanza", "Hortaliza · cosecha de temporada"},
                {"🥬", "Lechuga fresca", "Huerta Los Olivos", "Hortaliza · recién recolectada"},
                {"🥕", "Zanahoria", "Finca La Esperanza", "Hortaliza · producción local"},
                {"🍎", "Manzana de campo", "Frutales del Valle", "Fruta · cosecha local"},
                {"🥚", "Huevos de corral", "Granja El Prado", "Producto de granja · producción local"},
                {"🍯", "Miel artesanal", "Apiario La Colmena", "Producto local · elaboración artesanal"}
        };
        for (String[] product : sampleProducts) {
            LinearLayout card = card();
            TextView icon = text(product[0], 30, GREEN, false);
            LinearLayout.LayoutParams iconParams = params(dp(45), dp(44));
            card.addView(icon, iconParams);
            addCardTitle(card, product[1]);
            addCardLine(card, product[2]);
            addCardLine(card, product[3]);
            content.addView(card, bottomMargin(10));
        }
        addEmptyCard("Ejemplos orientativos",
                "Las fincas y productos de arriba son ejemplos; no representan productores reales.");
    }

    private void addTreatmentCard(JSONObject treatment) {
        if (treatment == null) return;
        String product = treatment.optString("product", "Tratamiento");
        String plot = treatment.optString("plot", "Parcela");
        String date = treatment.optString("date", "");
        int interval = treatment.optInt("interval", 0);
        String dose = treatment.optString("dose", "");
        String safeDate = safeDate(date, interval);
        long daysLeft = daysUntil(safeDate);

        LinearLayout card = card();
        addCardTitle(card, "🧪  " + product);
        addCardLine(card, plot + " · aplicación " + formatDate(date));
        if (!dose.isEmpty()) addCardLine(card, "Dosis registrada: " + dose);
        TextView status = text(daysLeft > 0
                        ? "⏳  Cosecha permitida desde " + formatDate(safeDate)
                            + " · faltan " + daysLeft + (daysLeft == 1 ? " día" : " días")
                        : "✓  Plazo registrado cumplido · " + formatDate(safeDate),
                11, daysLeft > 0 ? Color.rgb(132, 79, 16) : DARK_GREEN, true);
        status.setPadding(dp(9), dp(9), dp(9), dp(9));
        status.setBackground(rounded(
                daysLeft > 0 ? Color.rgb(255, 247, 225) : Color.rgb(236, 245, 229),
                daysLeft > 0 ? Color.rgb(241, 224, 184) : Color.rgb(215, 232, 204),
                7
        ));
        LinearLayout.LayoutParams statusParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        statusParams.topMargin = dp(10);
        card.addView(status, statusParams);
        content.addView(card, bottomMargin(10));
    }

    private void addSafetyNote() {
        LinearLayout note = new LinearLayout(this);
        note.setOrientation(LinearLayout.VERTICAL);
        note.setPadding(dp(14), dp(12), dp(14), dp(12));
        note.setBackground(rounded(Color.rgb(255, 249, 232), Color.rgb(241, 224, 184), 9));
        TextView title = text("Registro, no recomendación", 12, INK, true);
        note.addView(title);
        TextView body = text(
                "Introduce siempre el plazo y la dosis tal como aparecen en la etiqueta autorizada del producto. Respeta las instrucciones locales.",
                11, MUTED, false
        );
        body.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams bodyParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        bodyParams.topMargin = dp(4);
        note.addView(body, bodyParams);
        LinearLayout.LayoutParams noteParams = bottomMargin(16);
        content.addView(note, noteParams);
    }

    private void showPlotDialog() {
        LinearLayout fields = dialogFields();
        EditText name = field("Nombre de la parcela", InputType.TYPE_CLASS_TEXT);
        EditText crop = field("Cultivo (por ejemplo, tomate)", InputType.TYPE_CLASS_TEXT);
        EditText area = field("Superficie en hectáreas (por ejemplo, 1,5)",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText location = field("Ubicación o referencia (opcional)", InputType.TYPE_CLASS_TEXT);
        fields.addView(name);
        fields.addView(crop, fieldMargin());
        fields.addView(area, fieldMargin());
        fields.addView(location, fieldMargin());

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Nueva parcela")
                .setView(fields)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String plotName = name.getText().toString().trim();
                    String cropName = crop.getText().toString().trim();
                    String plotArea = area.getText().toString().trim().replace(',', '.');
                    if (plotName.isEmpty() || cropName.isEmpty() || !isPositiveNumber(plotArea)
                            || hasPlot(plotName)) {
                        Toast.makeText(this, hasPlot(plotName)
                                        ? "Ya existe una parcela con ese nombre."
                                        : "Completa nombre, cultivo y una superficie válida.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    JSONObject plot = new JSONObject();
                    try {
                        plot.put("name", plotName);
                        plot.put("crop", cropName);
                        plot.put("area", plotArea);
                        plot.put("location", location.getText().toString().trim());
                        plots.put(plot);
                    } catch (JSONException exception) {
                        Toast.makeText(this, "No se pudo preparar el registro de parcela.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (!saveRecords(PLOTS_KEY, plots)) {
                        plots.remove(plots.length() - 1);
                        return;
                    }
                    screen = "Parcelas";
                    dialog.dismiss();
                    render();
                }));
        dialog.show();
    }

    private void showTreatmentDialog() {
        if (plots.length() == 0) {
            new AlertDialog.Builder(this)
                    .setTitle("Añade primero una parcela")
                    .setMessage("Cada tratamiento debe quedar vinculado a una parcela para que el registro sea útil.")
                    .setNegativeButton("Ahora no", null)
                    .setPositiveButton("Crear parcela", (dialog, which) -> {
                        screen = "Parcelas";
                        render();
                        showPlotDialog();
                    })
                    .show();
            return;
        }

        LinearLayout fields = dialogFields();
        EditText product = field("Producto o insecticida aplicado", InputType.TYPE_CLASS_TEXT);
        Spinner plot = new Spinner(this);
        ArrayAdapter<String> plotAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, plotNames()
        );
        plotAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        plot.setAdapter(plotAdapter);
        plot.setBackground(rounded(Color.WHITE, LINE, 7));
        EditText date = field("Selecciona la fecha de aplicación", InputType.TYPE_NULL);
        date.setText(formatDate(todayIso()));
        date.setTag(todayIso());
        date.setFocusable(false);
        date.setClickable(true);
        date.setOnClickListener(view -> showDatePicker(date));
        EditText interval = field("Plazo de seguridad en días (según etiqueta)",
                InputType.TYPE_CLASS_NUMBER);
        EditText dose = field("Dosis anotada (según etiqueta)", InputType.TYPE_CLASS_TEXT);
        fields.addView(product);
        fields.addView(plot, fieldMargin());
        fields.addView(date, fieldMargin());
        fields.addView(interval, fieldMargin());
        fields.addView(dose, fieldMargin());
        TextView note = text("Este registro no indica qué producto usar ni su dosis.",
                10, MUTED, false);
        note.setPadding(0, dp(9), 0, 0);
        fields.addView(note);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Nuevo tratamiento")
                .setView(fields)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String productName = product.getText().toString().trim();
                    String plotName = String.valueOf(plot.getSelectedItem());
                    String applied = date.getTag() instanceof String
                            ? (String) date.getTag() : todayIso();
                    String intervalText = interval.getText().toString().trim();
                    String doseText = dose.getText().toString().trim();
                    int days;
                    try {
                        days = Integer.parseInt(intervalText);
                    } catch (NumberFormatException exception) {
                        days = -1;
                    }
                    if (productName.isEmpty() || plotName.isEmpty() || doseText.isEmpty()
                            || !isValidDate(applied) || days < 0 || days > 365) {
                        Toast.makeText(this,
                                "Revisa producto, parcela, fecha, dosis y plazo de seguridad (0–365 días).",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    JSONObject entry = new JSONObject();
                    try {
                        entry.put("product", productName);
                        entry.put("plot", plotName);
                        entry.put("date", applied);
                        entry.put("interval", days);
                        entry.put("dose", doseText);
                        treatments.put(entry);
                    } catch (JSONException exception) {
                        Toast.makeText(this, "No se pudo preparar el registro del tratamiento.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (!saveRecords(TREATMENTS_KEY, treatments)) {
                        treatments.remove(treatments.length() - 1);
                        return;
                    }
                    screen = "Tratamientos";
                    dialog.dismiss();
                    render();
                }));
        dialog.show();
    }

    private void showProductDialog() {
        LinearLayout fields = dialogFields();
        EditText name = field("Nombre del producto", InputType.TYPE_CLASS_TEXT);
        EditText producer = field("Productor/a o finca", InputType.TYPE_CLASS_TEXT);
        EditText category = field("Categoría (fruta, hortaliza…)", InputType.TYPE_CLASS_TEXT);
        EditText unit = field("Presentación o unidad (kg, manojo…)", InputType.TYPE_CLASS_TEXT);
        fields.addView(name);
        fields.addView(producer, fieldMargin());
        fields.addView(category, fieldMargin());
        fields.addView(unit, fieldMargin());

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Añadir producto local")
                .setView(fields)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String productName = name.getText().toString().trim();
                    String producerName = producer.getText().toString().trim();
                    String productCategory = category.getText().toString().trim();
                    String productUnit = unit.getText().toString().trim();
                    if (productName.isEmpty() || producerName.isEmpty()
                            || productCategory.isEmpty() || productUnit.isEmpty()) {
                        Toast.makeText(this,
                                "Completa el producto, productor, categoría y presentación.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    JSONObject entry = new JSONObject();
                    try {
                        entry.put("name", productName);
                        entry.put("producer", producerName);
                        entry.put("category", productCategory);
                        entry.put("unit", productUnit);
                        products.put(entry);
                    } catch (JSONException exception) {
                        Toast.makeText(this, "No se pudo preparar el registro del producto.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (!saveRecords(PRODUCTS_KEY, products)) {
                        products.remove(products.length() - 1);
                        return;
                    }
                    screen = "Productos";
                    dialog.dismiss();
                    render();
                }));
        dialog.show();
    }

    private boolean hasPlot(String name) {
        if (name.isEmpty()) return false;
        for (int i = 0; i < plots.length(); i++) {
            JSONObject plot = plots.optJSONObject(i);
            if (plot != null && name.equalsIgnoreCase(plot.optString("name", "").trim())) {
                return true;
            }
        }
        return false;
    }

    private boolean isPositiveNumber(String value) {
        try {
            return Double.parseDouble(value) > 0;
        } catch (NumberFormatException exception) {
            return false;
        }
    }

    private boolean isValidDate(String value) {
        try {
            Date parsed = dateFormat("yyyy-MM-dd").parse(value);
            return parsed != null && dateFormat("yyyy-MM-dd").format(parsed).equals(value)
                    && !parsed.after(utcToday());
        } catch (ParseException exception) {
            return false;
        }
    }

    private String safeDate(String appliedDate, int interval) {
        try {
            Date parsed = dateFormat("yyyy-MM-dd").parse(appliedDate);
            if (parsed == null) return appliedDate;
            Calendar safe = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.ROOT);
            safe.setTime(parsed);
            safe.add(Calendar.DAY_OF_MONTH, interval);
            return dateFormat("yyyy-MM-dd").format(safe.getTime());
        } catch (ParseException exception) {
            return appliedDate;
        }
    }

    private long daysUntil(String isoDate) {
        try {
            Date target = dateFormat("yyyy-MM-dd").parse(isoDate);
            if (target == null) return 0;
            return Math.max(0, (target.getTime() - utcToday().getTime()) / 86400000L);
        } catch (ParseException exception) {
            return 0;
        }
    }

    private Date utcToday() {
        Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.ROOT);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTime();
    }

    private String todayIso() {
        return dateFormat("yyyy-MM-dd").format(utcToday());
    }

    private String formatDate(String isoDate) {
        try {
            Date parsed = dateFormat("yyyy-MM-dd").parse(isoDate);
            return parsed == null ? isoDate : dateFormat("dd/MM/yyyy").format(parsed);
        } catch (ParseException exception) {
            return isoDate;
        }
    }

    private SimpleDateFormat dateFormat(String pattern) {
        SimpleDateFormat format = new SimpleDateFormat(pattern, Locale.ROOT);
        format.setLenient(false);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return format;
    }

    private void addHeading(String title, String detail) {
        TextView eyebrow = text("ESPACIO DE TRABAJO", 9, GREEN, true);
        eyebrow.setLetterSpacing(0.12f);
        content.addView(eyebrow);
        TextView heading = text(title, 25, DEEP_GREEN, true);
        LinearLayout.LayoutParams headingParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        headingParams.topMargin = dp(3);
        headingParams.bottomMargin = dp(5);
        content.addView(heading, headingParams);
        TextView description = text(detail, 12, MUTED, false);
        description.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams descriptionParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        descriptionParams.bottomMargin = dp(16);
        content.addView(description, descriptionParams);
    }

    private void addSectionTitle(String title) {
        TextView heading = text(title, 15, DEEP_GREEN, true);
        LinearLayout.LayoutParams headingParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        headingParams.topMargin = dp(3);
        headingParams.bottomMargin = dp(10);
        content.addView(heading, headingParams);
    }

    private View statCard(String count, String label, String icon) {
        LinearLayout card = card();
        card.setPadding(dp(12), dp(12), dp(9), dp(12));
        card.setBackground(rounded(Color.WHITE, Color.rgb(237, 239, 230), 16));
        TextView iconView = text(icon, 16, GREEN, true);
        iconView.setGravity(Gravity.CENTER);
        iconView.setBackground(rounded(PALE_GREEN, PALE_GREEN, 11));
        card.addView(iconView, params(dp(30), dp(30)));
        TextView value = text(count, 23, DEEP_GREEN, true);
        LinearLayout.LayoutParams valueParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        valueParams.topMargin = dp(7);
        card.addView(value, valueParams);
        TextView caption = text(label, 9, MUTED, true);
        caption.setSingleLine(true);
        card.addView(caption);
        return card;
    }

    private void addActionCard(String icon, String title, String detail, Runnable action) {
        LinearLayout card = card();
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(13), dp(13), dp(12), dp(13));
        TextView iconView = text(icon, 21, GREEN, true);
        iconView.setGravity(Gravity.CENTER);
        iconView.setBackground(rounded(PALE_GREEN, PALE_GREEN, 14));
        card.addView(iconView, params(dp(42), dp(42)));
        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setPadding(dp(12), 0, dp(4), 0);
        addCardTitle(copy, title);
        addCardLine(copy, detail);
        card.addView(copy, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView arrow = text("›", 23, GREEN, true);
        arrow.setGravity(Gravity.CENTER);
        card.addView(arrow, params(dp(24), dp(32)));
        card.setOnClickListener(view -> action.run());
        card.setFocusable(true);
        content.addView(card, bottomMargin(9));
    }

    private void addPrimaryButton(String label, Runnable action) {
        TextView button = text(label, 14, DEEP_GREEN, true);
        button.setGravity(Gravity.CENTER);
        GradientDrawable gradient = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{LEAF, Color.rgb(207, 229, 154)}
        );
        gradient.setCornerRadius(dp(15));
        button.setBackground(gradient);
        button.setElevation(dp(2));
        button.setOnClickListener(view -> action.run());
        LinearLayout.LayoutParams buttonParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52)
        );
        buttonParams.bottomMargin = dp(17);
        content.addView(button, buttonParams);
    }

    private void addEmptyCard(String title, String detail) {
        LinearLayout empty = card();
        empty.setGravity(Gravity.CENTER);
        empty.setOrientation(LinearLayout.VERTICAL);
        TextView titleView = text(title, 13, INK, true);
        titleView.setGravity(Gravity.CENTER);
        empty.addView(titleView);
        TextView description = text(detail, 11, MUTED, false);
        description.setGravity(Gravity.CENTER);
        description.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams descriptionParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        descriptionParams.topMargin = dp(6);
        empty.addView(description, descriptionParams);
        content.addView(empty, bottomMargin(12));
    }

    private LinearLayout dialogFields() {
        LinearLayout fields = new LinearLayout(this);
        fields.setOrientation(LinearLayout.VERTICAL);
        fields.setPadding(dp(22), dp(8), dp(22), 0);
        return fields;
    }

    private EditText field(String hint, int inputType) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setTextSize(13);
        input.setTextColor(INK);
        input.setHintTextColor(MUTED);
        input.setHint(hint);
        input.setInputType(inputType);
        input.setPadding(dp(11), 0, dp(11), 0);
        input.setBackground(rounded(Color.WHITE, LINE, 7));
        return input;
    }

    private void addCardTitle(LinearLayout card, String title) {
        TextView view = text(title, 13, INK, true);
        card.addView(view);
    }

    private void addCardLine(LinearLayout card, String detail) {
        TextView view = text(detail, 11, MUTED, false);
        view.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams lineParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lineParams.topMargin = dp(5);
        card.addView(view, lineParams);
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        card.setBackground(rounded(Color.WHITE, Color.rgb(237, 239, 230), 16));
        return card;
    }

    private TextView text(String value, int sizeSp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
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

    private LinearLayout.LayoutParams bottomMargin(int marginDp) {
        LinearLayout.LayoutParams layoutParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        layoutParams.bottomMargin = dp(marginDp);
        return layoutParams;
    }

    private LinearLayout.LayoutParams fieldMargin() {
        LinearLayout.LayoutParams layoutParams = params(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48)
        );
        layoutParams.topMargin = dp(9);
        return layoutParams;
    }

    private LinearLayout.LayoutParams weightParams() {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1
        );
        layoutParams.rightMargin = dp(7);
        return layoutParams;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
