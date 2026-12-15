package br.com.jullyus.launchertv;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(5, 10, 20);
    private static final int PANEL = Color.rgb(12, 23, 41);
    private static final int PANEL_2 = Color.rgb(17, 34, 58);
    private static final int BLUE = Color.rgb(35, 132, 245);
    private static final int MUTED = Color.rgb(151, 170, 196);

    private LinearLayout appRail;
    private TextView heroName, heroHint, appCount, clock;
    private ImageView heroIcon;
    private final ArrayList<ApplicationInfo> apps = new ArrayList<>();
    private ApplicationInfo focusedApp;
    private PackageManager pm;

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private TextView label(String value, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private LinearLayout.Layout(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        pm = getPackageManager();
        buildScreen();
        loadApps();
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(54, 24, 54, 24);
        root.setBackgroundColor(BG);
        setContentView(root);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = label("LAUNCHER", 25, Color.WHITE, true);
        TextView tv = label(" TV", 25, BLUE, true);
        header.addView(brand);
        header.addView(tv);
        Space spacer = new Space(this);
        header.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1));
        clock = label("", 15, MUTED, true);
        header.addView(clock);
        TextView settings = label("   ⚙  CONFIGURAÇÕES   ", 13, Color.WHITE, true);
        settings.setPadding(14, 12, 14, 12);
        settings.setBackground(rounded(PANEL_2, 16));
        settings.setFocusable(true);
        settings.setClickable(true);
        settings.setOnClickListener(v -> showSettings());
        LinearLayout.LayoutParams cfg = new LinearLayout.LayoutParams(-2, -2);
        cfg.leftMargin = 24;
        header.addView(settings, cfg);
        root.addView(header, new LinearLayout.LayoutParams(-1, 58));

        LinearLayout body = new LinearLayout(this);
        body.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, 0, 1);
        bp.topMargin = 18;
        root.addView(body, bp);

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.setPadding(34, 28, 30, 28);
        hero.setBackground(rounded(PANEL, 28));
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(0, -1, 0.92f);
        hp.rightMargin = 22;
        body.addView(hero, hp);

        TextView eyebrow = label("EM DESTAQUE", 12, BLUE, true);
        hero.addView(eyebrow);
        heroIcon = new ImageView(this);
        heroIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(112, 112);
        ip.topMargin = 22;
        hero.addView(heroIcon, ip);
        heroName = label("Escolha um aplicativo", 29, Color.WHITE, true);
        heroName.setMaxLines(2);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
        np.topMargin = 22;
        hero.addView(heroName, np);
        heroHint = label("Navegue pelos aplicativos para ver os detalhes e abrir o selecionado.", 15, MUTED, false);
        heroHint.setMaxLines(3);
        LinearLayout.LayoutParams hintp = new LinearLayout.LayoutParams(-1, -2);
        hintp.topMargin = 12;
        hero.addView(heroHint, hintp);
        TextView instruction = label("OK  •  ABRIR APLICATIVO", 13, Color.WHITE, true);
        instruction.setGravity(Gravity.CENTER);
        instruction.setPadding(20, 15, 20, 15);
        instruction.setBackground(rounded(BLUE, 14));
        LinearLayout.LayoutParams actionp = new LinearLayout.LayoutParams(-1, -2);
        actionp.topMargin = 26;
        hero.addView(instruction, actionp);

        LinearLayout appsPanel = new LinearLayout(this);
        appsPanel.setOrientation(LinearLayout.VERTICAL);
        appsPanel.setPadding(24, 24, 18, 18);
        appsPanel.setBackground(rounded(Color.rgb(8, 17, 31), 28));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(0, -1, 1.45f);
        body.addView(appsPanel, ap);

        TextView appsTitle = label("SEUS APLICATIVOS", 17, Color.WHITE, true);
        appsPanel.addView(appsTitle);
        appCount = label("Carregando aplicativos...", 13, MUTED, false);
        LinearLayout.LayoutParams countp = new LinearLayout.LayoutParams(-1, -2);
        countp.topMargin = 6;
        appsPanel.addView(appCount, countp);

        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        LinearLayout.LayoutParams scrollp = new LinearLayout.LayoutParams(-1, 0, 1);
        scrollp.topMargin = 12;
        appsPanel.addView(scroll, scrollp);
        appRail = new LinearLayout(this);
        appRail.setOrientation(LinearLayout.HORIZONTAL);
        appRail.setGravity(Gravity.CENTER_VERTICAL);
        appRail.setPadding(4, 12, 18, 12);
        scroll.addView(appRail);

        TextView footer = label("← →  NAVEGAR     •     OK  ABRIR     •     MENU  CONFIGURAÇÕES", 12, MUTED, false);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, 34);
        fp.topMargin = 8;
        root.addView(footer, fp);
        updateClock();
    }

    private void updateClock() {
        if (clock != null) clock.setText(new SimpleDateFormat("EEE, dd MMM  •  HH:mm", Locale.getDefault()).format(new Date()));
    }

    private void loadApps() {
        if (appRail == null) return;
        appRail.removeAllViews();
        apps.clear();
        for (ApplicationInfo info : pm.getInstalledApplications(PackageManager.GET_META_DATA)) {
            if (!info.packageName.equals(getPackageName()) && pm.getLaunchIntentForPackage(info.packageName) != null) apps.add(info);
        }
        Collections.sort(apps, (a, b) -> pm.getApplicationLabel(a).toString().compareToIgnoreCase(pm.getApplicationLabel(b).toString()));
        appCount.setText(apps.size() + (apps.size() == 1 ? " aplicativo disponível" : " aplicativos disponíveis"));
        for (ApplicationInfo info : apps) addAppCard(info);
        if (!apps.isEmpty()) appRail.getChildAt(0).requestFocus();
        else {
            heroName.setText("Nenhum aplicativo encontrado");
            heroHint.setText("Os aplicativos compatíveis aparecerão aqui quando estiverem instalados.");
            heroIcon.setImageDrawable(null);
        }
    }

    private void addAppCard(ApplicationInfo info) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(14, 16, 14, 14);
        card.setBackground(rounded(PANEL_2, 20));
        card.setFocusable(true);
        card.setClickable(true);
        card.setContentDescription(pm.getApplicationLabel(info).toString());
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(142, 164);
        cp.rightMargin = 14;
        appRail.addView(card, cp);

        ImageView icon = new ImageView(this);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        try { icon.setImageDrawable(pm.getApplicationIcon(info)); } catch (Exception ignored) { }
        card.addView(icon, new LinearLayout.LayoutParams(66, 66));

        TextView name = label(pm.getApplicationLabel(info).toString(), 14, Color.WHITE, true);
        name.setGravity(Gravity.CENTER);
        name.setMaxLines(2);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams namep = new LinearLayout.LayoutParams(-1, -2);
        namep.topMargin = 12;
        card.addView(name, namep);

        card.setOnFocusChangeListener((v, focused) -> {
            v.animate().scaleX(focused ? 1.09f : 1f).scaleY(focused ? 1.09f : 1f).setDuration(140).start();
            v.setBackground(rounded(focused ? BLUE : PANEL_2, 20));
            if (focused) showSelected(info);
        });
        card.setOnClickListener(v -> openApp(info));
        card.setOnKeyListener((v, keyCode, event) -> {
            if (event.getAction() == KeyEvent.ACTION_UP && (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER)) {
                openApp(info);
                return true;
            }
            return false;
        });
    }

    private void showSelected(ApplicationInfo info) {
        focusedApp = info;
        heroName.setText(pm.getApplicationLabel(info).toString());
        heroHint.setText("Aplicativo instalado neste dispositivo. Pressione OK para iniciar.");
        try { heroIcon.setImageDrawable(pm.getApplicationIcon(info)); } catch (Exception ignored) { }
    }

    private void openApp(ApplicationInfo info) {
        Intent intent = pm.getLaunchIntentForPackage(info.packageName);
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        }
    }

    private void showSettings() {
        new AlertDialog.Builder(this)
                .setTitle("Configurações • LauncherTV 1.1")
                .setMessage("Aparência: azul e preto\nNavegação: controle remoto e toque\nAplicativos: identificação automática\n\nA administração remota, as licenças e os créditos serão integrados em uma etapa própria, com painel protegido do administrador.")
                .setPositiveButton("Atualizar aplicativos", (dialog, which) -> loadApps())
                .setNegativeButton("Fechar", null)
                .show();
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            showSettings();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_BACK) return true;
        return super.onKeyDown(keyCode, event);
    }

    @Override protected void onResume() {
        super.onResume();
        updateClock();
        if (appRail != null) loadApps();
    }
}