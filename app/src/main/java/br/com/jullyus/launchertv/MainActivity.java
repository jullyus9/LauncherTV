package br.com.jullyus.launchertv;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;
public class MainActivity extends Activity {
 private final int bg=Color.rgb(7,15,29),panel=Color.rgb(15,29,49),blue=Color.rgb(35,125,235);
 private LinearLayout appRow; private TextView count;
 private GradientDrawable shape(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(r);return d;}
 private TextView text(String s,int z,int c,boolean b){TextView t=new TextView(this);t.setText(s);t.setTextSize(z);t.setTextColor(c);if(b)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().getDecorView().setSystemUiVisibility(5894|1024|512);build();}
 private void build(){
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(54,30,54,28);root.setBackgroundColor(bg);setContentView(root);
  LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
  top.addView(text("LAUNCHER",26,Color.WHITE,true));top.addView(text("  TV",26,blue,true));
  Space s=new Space(this);top.addView(s,new LinearLayout.LayoutParams(0,1,1));top.addView(text("SUA CENTRAL DE APLICATIVOS",12,Color.LTGRAY,true));root.addView(top,new LinearLayout.LayoutParams(-1,58));
  TextView welcome=text("Tudo o que você gosta, em um só lugar.",25,Color.WHITE,true);LinearLayout.LayoutParams wp=new LinearLayout.LayoutParams(-1,-2);wp.topMargin=38;root.addView(welcome,wp);
  count=text("Aplicativos disponíveis",14,Color.rgb(157,177,202),false);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=8;root.addView(count,cp);
  HorizontalScrollView scroll=new HorizontalScrollView(this);scroll.setHorizontalScrollBarEnabled(false);appRow=new LinearLayout(this);appRow.setOrientation(0);appRow.setPadding(2,24,2,22);scroll.addView(appRow);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,0,1);sp.topMargin=8;root.addView(scroll,sp);
  LinearLayout foot=new LinearLayout(this);foot.setGravity(Gravity.CENTER_VERTICAL);foot.addView(text("Use as setas do controle remoto para navegar  •  OK para abrir",12,Color.rgb(132,154,181),false));Space fs=new Space(this);foot.addView(fs,new LinearLayout.LayoutParams(0,1,1));
  TextView cfg=text("⚙  Configurações",14,Color.WHITE,true);cfg.setPadding(18,12,18,12);cfg.setBackground(shape(panel,18));cfg.setFocusable(true);cfg.setOnClickListener(v->showSettings());foot.addView(cfg);root.addView(foot,new LinearLayout.LayoutParams(-1,54));loadApps();
 }
 private void loadApps(){
  if(appRow==null)return;appRow.removeAllViews();PackageManager pm=getPackageManager();ArrayList<ApplicationInfo> apps=new ArrayList<>();
  for(ApplicationInfo a:pm.getInstalledApplications(PackageManager.GET_META_DATA))if(pm.getLaunchIntentForPackage(a.packageName)!=null&&!a.packageName.equals(getPackageName()))apps.add(a);
  Collections.sort(apps,(a,b)->pm.getApplicationLabel(a).toString().compareToIgnoreCase(pm.getApplicationLabel(b).toString()));count.setText(apps.size()+" aplicativos instalados neste dispositivo");
  for(ApplicationInfo a:apps){
   LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setGravity(Gravity.CENTER);card.setPadding(12,18,12,14);card.setBackground(shape(panel,20));card.setFocusable(true);card.setClickable(true);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(154,166);p.setMargins(0,0,18,0);appRow.addView(card,p);
   ImageView icon=new ImageView(this);try{icon.setImageDrawable(pm.getApplicationIcon(a));}catch(Exception ignored){}card.addView(icon,new LinearLayout.LayoutParams(62,62));
   TextView name=text(pm.getApplicationLabel(a).toString(),14,Color.WHITE,true);name.setGravity(Gravity.CENTER);name.setMaxLines(2);LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,-2);np.topMargin=12;card.addView(name,np);
   card.setOnFocusChangeListener((v,f)->{v.setBackground(shape(f?blue:panel,20));v.setScaleX(f?1.06f:1f);v.setScaleY(f?1.06f:1f);});card.setOnClickListener(v->{Intent i=pm.getLaunchIntentForPackage(a.packageName);if(i!=null)startActivity(i);});
  }
  if(!apps.isEmpty())appRow.getChildAt(0).requestFocus();
 }
 private void showSettings(){new android.app.AlertDialog.Builder(this).setTitle("Configurações da Launcher").setMessage("LauncherTV 1.0\n\nEsta versão inicial organiza e abre os aplicativos instalados. O painel remoto multi-dispositivo, grupos e licenças será conectado em uma próxima etapa.").setPositiveButton("Atualizar lista de apps",(d,w)->loadApps()).setNegativeButton("Fechar",null).show();}
 @Override protected void onResume(){super.onResume();if(appRow!=null)loadApps();}
}