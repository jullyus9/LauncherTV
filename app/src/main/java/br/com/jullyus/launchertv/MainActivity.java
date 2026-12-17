package br.com.jullyus.launchertv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(5, 10, 19);
    private static final int PANEL = Color.rgb(12, 23, 40);
    private static final int PANEL_ALT = Color.rgb(17, 32, 53);
    private static final int BLUE = Color.rgb(35, 132, 245);
    private static final int TEXT = Color.rgb(245, 248, 255);
    private static final int MUTED = Color.rgb(148, 166, 190);
    private static final String PREFS = "launchertv_home";
    private static final String FAVORITES = "favorites";

    private final ArrayList<ApplicationInfo> apps = new ArrayList<>();
    private final LinkedHashSet<String> favoritePackages = new LinkedHashSet<>();
    private PackageManager pm;
    private SharedPreferences preferences;
    private LinearLayout content;
    private LinearLayout favoriteRail;
    private LinearLayout allAppsRail;
    private TextView clock;
    private TextView appCount;
    private TextView pageTitle;
    private String currentPage = "home";

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private TextView text(String value, float size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        pm = getPackageManager();
        preferences = getSharedPreferences(PREFS, MODE_PRIVATE);
        favoritePackages.addAll(preferences.getStringSet(FAVORITES, new LinkedHashSet<>()));
        loadApps();
        buildShell();
        showPage("home");
    }

    private void buildShell() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(24), dp(18), dp(28), dp(18));
        setContentView(root);

        LinearLayout sidebar = new LinearLayout(this);
        sidebar.setOrientation(LinearLayout.VERTICAL);
        sidebar.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        sidebar.setPadding(dp(8), dp(10), dp(8), dp(10));
        sidebar.setBackground(shape(PANEL, 24));
        root.addView(sidebar, new LinearLayout.LayoutParams(dp(176), -1));

        TextView logo = text("L", 28, TEXT, true);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(shape(BLUE, 16));
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(dp(54), dp(54));
        logoParams.bottomMargin = dp(10);
        sidebar.addView(logo, logoParams);
        TextView brand = text("LAUNCHER", 16, TEXT, true);
        brand.setGravity(Gravity.CENTER);
        sidebar.addView(brand);
        TextView brandTv = text("TV  •  1.3", 11, BLUE, true);
        brandTv.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams brandParams = new LinearLayout.LayoutParams(-1, -2);
        brandParams.bottomMargin = dp(28);
        sidebar.addView(brandTv, brandParams);

        addNav(sidebar, "⌂", "Início", "home");
        addNav(sidebar, "▦", "Aplicativos", "apps");
        addNav(sidebar, "★", "Favoritos", "favorites");

        Space grow = new Space(this);
        sidebar.addView(grow, new LinearLayout.LayoutParams(1, 0, 1));
        addNav(sidebar, "⚙", "Configurações", "settings");

        LinearLayout main = new LinearLayout(this);
        main.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mainParams = new LinearLayout.LayoutParams(0, -1, 1);
        mainParams.leftMargin = dp(24);
        root.addView(main, mainParams);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        main.addView(header, new LinearLayout.LayoutParams(-1, dp(54)));

        pageTitle = text("Sua central de entretenimento", 22, TEXT, true);
        header.addView(pageTitle, new LinearLayout.LayoutParams(0, -2, 1));
        clock = text("", 14, MUTED, true);
        header.addView(clock);
        TextView add = actionButton("+  ADICIONAR", BLUE);
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(-2, dp(44));
        addParams.leftMargin = dp(16);
        header.addView(add, addParams);
        add.setOnClickListener(v -> showAddDialog());

        TextView status = text("●  LAUNCHER PRONTA  •  MODO LOCAL — SERVIDOR A CONFIGURAR", 10, MUTED, true);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(-1, dp(24));
        statusParams.topMargin = dp(3);
        main.addView(status, statusParams);

        ScrollView pageScroll = new ScrollView(this);
        pageScroll.setFillViewport(false);
        pageScroll.setVerticalScrollBarEnabled(false);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(-1, 0, 1);
        scrollParams.topMargin = dp(8);
        main.addView(pageScroll, scrollParams);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        pageScroll.addView(content, new ScrollView.LayoutParams(-1, -2));

        TextView footer = text("← →  NAVEGAR     •     OK  SELECIONAR     •     MENU  CONFIGURAÇÕES", 11, MUTED, false);
        footer.setGravity(Gravity.CENTER);
        main.addView(footer, new LinearLayout.LayoutParams(-1, dp(28)));
        updateClock();
    }

    private void addNav(LinearLayout sidebar, String icon, String label, String page) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setPadding(dp(5), dp(10), dp(5), dp(10));
        item.setBackground(shape(PANEL_ALT, 15));
        item.setFocusable(true);
        item.setClickable(true);
        TextView glyph = text(icon, 23, TEXT, true);
        glyph.setGravity(Gravity.CENTER);
        item.addView(glyph);
        TextView caption = text(label, 11, TEXT, true);
        caption.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams captionParams = new LinearLayout.LayoutParams(-1, -2);
        captionParams.topMargin = dp(3);
        item.addView(caption, captionParams);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(68));
        params.bottomMargin = dp(8);
        sidebar.addView(item, params);
        item.setOnFocusChangeListener((v, focused) -> {
            v.setBackground(shape(focused || currentPage.equals(page) ? BLUE : PANEL_ALT, 15));
            v.animate().scaleX(focused ? 1.04f : 1f).scaleY(focused ? 1.04f : 1f).setDuration(120).start();
        });
        item.setOnClickListener(v -> showPage(page));
        item.setOnKeyListener((v, key, event) -> {
            if (event.getAction() == KeyEvent.ACTION_UP &&
                    (key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER)) {
                showPage(page);
                return true;
            }
            return false;
        });
    }

    private TextView actionButton(String title, int color) {
        TextView button = text(title, 12, Color.WHITE, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(18), dp(10), dp(18), dp(10));
        button.setBackground(shape(color, 14));
        button.setFocusable(true);
        button.setClickable(true);
        button.setOnFocusChangeListener((v, focused) -> {
            v.setBackground(shape(focused ? Color.rgb(70, 158, 255) : color, 14));
            v.animate().scaleX(focused ? 1.05f : 1f).scaleY(focused ? 1.05f : 1f).setDuration(120).start();
        });
        return button;
    }

    private void showPage(String page) {
        currentPage = page;
        content.removeAllViews();
        if ("settings".equals(page)) {
            pageTitle.setText("Configurações");
            buildSettings();
        } else if ("apps".equals(page)) {
            pageTitle.setText("Todos os aplicativos");
            addSectionTitle("APLICATIVOS INSTALADOS", apps.size() + " disponíveis");
            addAppRail(content, apps, false);
            TextView add = actionButton("+  Adicionar aos favoritos", BLUE);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(48));
            p.topMargin = dp(18);
            content.addView(add, p);
            add.setOnClickListener(v -> showAddDialog());
        } else if ("favorites".equals(page)) {
            pageTitle.setText("Seus favoritos");
            ArrayList<ApplicationInfo> favorites = getFavoriteApps();
            addSectionTitle("ACESSO RÁPIDO", favorites.size() + " selecionados");
            addAppRail(content, favorites, true);
            if (favorites.isEmpty()) {
                TextView empty = text("Seus aplicativos favoritos aparecerão aqui. Use ADICIONAR para escolher.", 15, MUTED, false);
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(90));
                p.topMargin = dp(20);
                content.addView(empty, p);
            }
        } else {
            pageTitle.setText("Sua central de entretenimento");
            buildHome();
        }
    }

    private void buildHome() {
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.HORIZONTAL);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.setPadding(dp(30), dp(22), dp(30), dp(22));
        hero.setBackground(shape(Color.rgb(14, 37, 66), 24));
        LinearLayout.LayoutParams heroParams = new LinearLayout.LayoutParams(-1, dp(166));
        heroParams.bottomMargin = dp(20);
        content.addView(hero, heroParams);

        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        hero.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        TextView eyebrow = text("BEM-VINDO À SUA TV", 11, Color.rgb(104, 178, 255), true);
        copy.addView(eyebrow);
        TextView headline = text("Tudo o que você gosta.\nEm um só lugar.", 25, TEXT, true);
        LinearLayout.LayoutParams headlineParams = new LinearLayout.LayoutParams(-1, -2);
        headlineParams.topMargin = dp(8);
        copy.addView(headline, headlineParams);
        TextView subtitle = text("Acesse seus aplicativos com rapidez e praticidade.", 13, MUTED, false);
        LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(-1, -2);
        subParams.topMargin = dp(7);
        copy.addView(subtitle, subParams);

        TextView badge = text("1.3", 28, TEXT, true);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(shape(BLUE, 22));
        hero.addView(badge, new LinearLayout.LayoutParams(dp(82), dp(82)));

        ArrayList<ApplicationInfo> favorites = getFavoriteApps();
        addSectionTitle("SEUS FAVORITOS", favorites.size() + " atalhos");
        addAppRail(content, favorites, true);
        LinearLayout.LayoutParams favSpace = new LinearLayout.LayoutParams(-1, dp(166));
        favoriteRail.setLayoutParams(favSpace);

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(18), 0, dp(8));
        content.addView(row);
        TextView allTitle = text("TODOS OS APLICATIVOS", 15, TEXT, true);
        row.addView(allTitle, new LinearLayout.LayoutParams(0, -2, 1));
        TextView count = text(apps.size() + " disponíveis", 11, MUTED, false);
        row.addView(count);
        addAppRail(content, apps, false);
    }

    private void addSectionTitle(String title, String detail) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, dp(9));
        content.addView(row);
        TextView heading = text(title, 15, TEXT, true);
        row.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(text(detail, 11, MUTED, false));
    }

    private void addAppRail(LinearLayout parent, ArrayList<ApplicationInfo> source, boolean favoriteMode) {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        parent.addView(scroll, new LinearLayout.LayoutParams(-1, dp(166)));
        LinearLayout rail = new LinearLayout(this);
        rail.setGravity(Gravity.CENTER_VERTICAL);
        rail.setPadding(dp(4), dp(8), dp(18), dp(8));
        scroll.addView(rail);
        if (favoriteMode) favoriteRail = rail;
        else allAppsRail = rail;

        for (ApplicationInfo info : source) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER);
            card.setPadding(dp(10), dp(12), dp(10), dp(10));
            card.setBackground(shape(PANEL_ALT, 18));
            card.setFocusable(true);
            card.setClickable(true);
            card.setContentDescription(pm.getApplicationLabel(info).toString());
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(dp(128), dp(138));
            cardParams.rightMargin = dp(12);
            rail.addView(card, cardParams);

            ImageView icon = new ImageView(this);
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            try { icon.setImageDrawable(pm.getApplicationIcon(info)); } catch (Exception ignored) { }
            card.addView(icon, new LinearLayout.LayoutParams(dp(58), dp(58)));
            TextView name = text(pm.getApplicationLabel(info).toString(), 12, TEXT, true);
            name.setGravity(Gravity.CENTER);
            name.setMaxLines(2);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(-1, -2);
            nameParams.topMargin = dp(9);
            card.addView(name, nameParams);

            card.setOnFocusChangeListener((v, focused) -> {
                v.setBackground(shape(focused ? BLUE : PANEL_ALT, 18));
                v.animate().scaleX(focused ? 1.08f : 1f).scaleY(focused ? 1.08f : 1f).setDuration(130).start();
            });
            card.setOnClickListener(v -> openApp(info));
            card.setOnLongClickListener(v -> {
                showAppOptions(info);
                return true;
            });
        }
        if (source.isEmpty()) {
            TextView empty = text("Nenhum aplicativo nesta seção. Selecione ADICIONAR para escolher.", 13, MUTED, false);
            empty.setGravity(Gravity.CENTER_VERTICAL);
            rail.addView(empty, new LinearLayout.LayoutParams(dp(380), dp(100)));
        }
    }

    private void buildSettings() {
        addSectionTitle("PREFERÊNCIAS", "LauncherTV 1.3");
        addSettingRow("Atualizar aplicativos", "Buscar novamente os aplicativos instalados", () -> {
            loadApps();
            showPage("settings");
        });
        addSettingRow("Adicionar aplicativos", "Escolher atalhos para a tela inicial", this::showAddDialog);
        addSettingRow("Limpar favoritos", "Remover todos os atalhos salvos", () -> {
            favoritePackages.clear();
            saveFavorites();
            showPage("settings");
        });
        addSettingRow("Sobre a LauncherTV", "Versão 1.3 • Android TV / TV Box", () ->
                new AlertDialog.Builder(this).setTitle("LauncherTV 1.3")
                        .setMessage("Interface premium em azul e preto, navegação por controle remoto e favoritos personalizados.\n\nA sincronização remota será ativada quando o endereço do servidor e o pareamento seguro forem configurados.").setPositiveButton("OK", null).show());
        TextView note = text("CONEXÃO COM SERVIDOR\nA interface desta versão funciona localmente e preserva seus favoritos. A integração com a API remota será habilitada após configurar o servidor HTTPS e concluir o pareamento seguro do dispositivo.", 13, MUTED, false);
        note.setPadding(dp(18), dp(16), dp(18), dp(16));
        note.setBackground(shape(PANEL, 18));
        LinearLayout.LayoutParams noteParams = new LinearLayout.LayoutParams(-1, -2);
        noteParams.topMargin = dp(14);
        content.addView(note, noteParams);
    }

    private void addSettingRow(String title, String subtitle, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(18), dp(13), dp(18), dp(13));
        row.setBackground(shape(PANEL_ALT, 16));
        row.setFocusable(true);
        row.setClickable(true);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(72));
        params.bottomMargin = dp(9);
        content.addView(row, params);
        row.addView(text(title, 14, TEXT, true));
        TextView sub = text(subtitle, 11, MUTED, false);
        LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(-1, -2);
        subParams.topMargin = dp(3);
        row.addView(sub, subParams);
        row.setOnFocusChangeListener((v, focused) -> v.setBackground(shape(focused ? BLUE : PANEL_ALT, 16)));
        row.setOnClickListener(v -> action.run());
    }

    private void loadApps() {
        apps.clear();
        for (ApplicationInfo info : pm.getInstalledApplications(PackageManager.GET_META_DATA)) {
            if (!info.packageName.equals(getPackageName()) && pm.getLaunchIntentForPackage(info.packageName) != null) apps.add(info);
        }
        Collections.sort(apps, (a, b) -> pm.getApplicationLabel(a).toString().compareToIgnoreCase(pm.getApplicationLabel(b).toString()));
        HashSet<String> installed = new HashSet<>();
        for (ApplicationInfo info : apps) installed.add(info.packageName);
        favoritePackages.retainAll(installed);
        saveFavorites();
    }

    private ArrayList<ApplicationInfo> getFavoriteApps() {
        ArrayList<ApplicationInfo> result = new ArrayList<>();
        for (ApplicationInfo info : apps) if (favoritePackages.contains(info.packageName)) result.add(info);
        return result;
    }

    private void showAddDialog() {
        if (apps.isEmpty()) {
            new AlertDialog.Builder(this).setMessage("Nenhum aplicativo compatível foi encontrado.").setPositiveButton("OK", null).show();
            return;
        }
        String[] labels = new String[apps.size()];
        for (int i = 0; i < apps.size(); i++) {
            String name = pm.getApplicationLabel(apps.get(i)).toString();
            labels[i] = (favoritePackages.contains(apps.get(i).packageName) ? "✓  " : "+  ") + name;
        }
        new AlertDialog.Builder(this).setTitle("Adicionar à tela inicial")
                .setItems(labels, (dialog, which) -> {
                    ApplicationInfo selected = apps.get(which);
                    favoritePackages.add(selected.packageName);
                    saveFavorites();
                    showPage(currentPage);
                }).setNegativeButton("Fechar", null).show();
    }

    private void showAppOptions(ApplicationInfo info) {
        boolean isFavorite = favoritePackages.contains(info.packageName);
        String action = isFavorite ? "Remover dos favoritos" : "Adicionar aos favoritos";
        new AlertDialog.Builder(this).setTitle(pm.getApplicationLabel(info))
                .setItems(new String[]{"Abrir aplicativo", action}, (dialog, which) -> {
                    if (which == 0) openApp(info);
                    else {
                        if (isFavorite) favoritePackages.remove(info.packageName);
                        else favoritePackages.add(info.packageName);
                        saveFavorites();
                        showPage(currentPage);
                    }
                }).show();
    }

    private void saveFavorites() {
        preferences.edit().putStringSet(FAVORITES, new HashSet<>(favoritePackages)).apply();
    }

    private void openApp(ApplicationInfo info) {
        Intent intent = pm.getLaunchIntentForPackage(info.packageName);
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        }
    }

    private void updateClock() {
        if (clock != null) clock.setText(new SimpleDateFormat("EEE, dd MMM  •  HH:mm", Locale.getDefault()).format(new Date()));
    }

    private void showSettingsDialog() {
        showPage("settings");
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            showSettingsDialog();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (!"home".equals(currentPage)) {
                showPage("home");
                return true;
            }
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override protected void onResume() {
        super.onResume();
        updateClock();
        if (pm != null) {
            loadApps();
            if (content != null) showPage(currentPage);
        }
    }
}