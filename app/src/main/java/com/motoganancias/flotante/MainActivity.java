package com.motoganancias.flotante;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ScrollView;

public class MainActivity extends Activity {
    private TextView permissionStatus, readerStatus;
    private android.widget.Switch autoRead;
    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22),dp(40),dp(22),dp(20));
        root.setBackgroundColor(Color.rgb(12,19,31));
        TextView title = text("MOTO RADAR", 29, Color.WHITE, true);
        root.addView(title);
        TextView subtitle = text("Calculadora flotante para iFood y 99Food",16,Color.rgb(177,190,206),false);
        margin(root,subtitle,0,8);
        TextView intro = text("Calcula pedidos manualmente o activa Lectura automática para rellenar los datos visibles de iFood y 99. Tú decides si aceptas el pedido.",15,Color.WHITE,false);
        margin(root,intro,0,30);
        permissionStatus = text("",14,Color.WHITE,true);permissionStatus.setId(R.id.permission_status);
        margin(root, permissionStatus,0,0);
        Button permission = button("1. Permitir mostrar sobre otras aplicaciones",Color.rgb(51,65,85));
        permission.setId(R.id.permission);margin(root,permission,0,16);
        permission.setOnClickListener(v->{
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:"+getPackageName()));
            startActivity(intent);
        });
        android.content.SharedPreferences prefs=getSharedPreferences("radar_prefs",MODE_PRIVATE);
        readerStatus=text("",13,Color.WHITE,false);readerStatus.setId(R.id.reader_status);margin(root,readerStatus,0,8);
        autoRead=new android.widget.Switch(this);autoRead.setId(R.id.auto_read);autoRead.setText("Lectura automática de pedidos");autoRead.setTextColor(Color.WHITE);
        autoRead.setChecked(prefs.getBoolean("autoRead",false));margin(root,autoRead,0,12);
        autoRead.setOnCheckedChangeListener((v,checked)->{
            if(!checked){if(OverlayService.active!=null)OverlayService.active.onReading(null,"Lectura desactivada");prefs.edit().putBoolean("autoRead",false).apply();updateReaderStatus();return;}
            // Explicit disclosure before opening the Android accessibility authorization screen.
            autoRead.setChecked(false);
            new android.app.AlertDialog.Builder(this).setTitle("Leer ofertas de iFood y 99")
                .setMessage("Moto Radar leerá el texto visible de las ofertas de iFood y 99 para calcular su rentabilidad mientras la burbuja esté activa. El análisis es local: no envía pantallas ni guarda direcciones. No acepta pedidos ni pulsa botones. Si no puede reconocer pago, distancia total y tiempo total, pedirá revisión manual. El regreso se introduce manualmente.\n\nDespués debes habilitar Moto Radar · Lectura de pedidos en Accesibilidad de Android. Puedes desactivar esta función aquí en cualquier momento.")
                .setPositiveButton("ACTIVAR LECTURA",(dialog,which)->{
                    prefs.edit().putBoolean("autoRead",true).apply();autoRead.setOnCheckedChangeListener(null);autoRead.setChecked(true);
                    recreate();startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                }).setNegativeButton("CANCELAR",null).show();
        });
        Button readerPermission=button("Configurar permiso de lectura",Color.rgb(51,65,85));readerPermission.setId(R.id.reader_permission);
        margin(root,readerPermission,0,12);readerPermission.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        Button start = button("2. ACTIVAR BURBUJA FLOTANTE",Color.rgb(20,164,105));
        start.setId(R.id.start);margin(root,start,0,12);
        start.setOnClickListener(v->{
            if (!Settings.canDrawOverlays(this)) {
                permissionStatus.setText("Primero permite la superposición."); return;
            }
            if (Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 99);
            }
            Intent i = new Intent(this,OverlayService.class);
            try {startForegroundService(i);}catch(IllegalStateException|SecurityException e){permissionStatus.setText("Android bloqueó el inicio. Revisa el permiso y vuelve a activar desde esta pantalla.");return;}
            permissionStatus.setText("Burbuja iniciada. Abre iFood o 99Food.");
        });
        Button stop = button("DETENER BURBUJA",Color.rgb(146,46,61));
        stop.setId(R.id.stop);margin(root,stop,0,12);
        stop.setOnClickListener(v->{stopService(new Intent(this,OverlayService.class));
            permissionStatus.setText("Burbuja detenida.");});
        Button exit = button("CERRAR MOTO RADAR",Color.rgb(50,67,83));
        margin(root,exit,0,12);
        exit.setOnClickListener(v->{stopService(new Intent(this,OverlayService.class));finishAndRemoveTask();});
        TextView info = text("Consejo: incluye los km hasta el restaurante + el cliente y los km sin cobrar del regreso. Estima también el tiempo de espera. Evalúa solamente estando detenido.",13,Color.rgb(177,190,206),false);
        margin(root,info,0,28);
        ScrollView scroll=new ScrollView(this);scroll.setId(R.id.main_scroll);scroll.setFillViewport(true);scroll.setBackgroundColor(Color.rgb(12,19,31));scroll.addView(root);
        scroll.setOnApplyWindowInsetsListener((v,insets)->{
            if(Build.VERSION.SDK_INT>=30){android.graphics.Insets i=insets.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout());v.setPadding(i.left,i.top,i.right,i.bottom);}return insets;
        });setContentView(scroll);
    }
    @Override protected void onResume(){ super.onResume();
        if(permissionStatus!=null) permissionStatus.setText(Settings.canDrawOverlays(this)
                ?"✓ Permiso de superposición concedido":"⚠ Falta permiso de superposición");
        updateReaderStatus();
    }
    private void updateReaderStatus(){
        if(readerStatus==null)return;
        boolean enabled=false;
        android.view.accessibility.AccessibilityManager manager=(android.view.accessibility.AccessibilityManager)getSystemService(ACCESSIBILITY_SERVICE);
        for(android.accessibilityservice.AccessibilityServiceInfo info:manager.getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK)){
            android.content.pm.ServiceInfo service=info.getResolveInfo().serviceInfo;
            if(getPackageName().equals(service.packageName)&&OrderReaderService.class.getName().equals(service.name))enabled=true;
        }
        boolean requested=getSharedPreferences("radar_prefs",MODE_PRIVATE).getBoolean("autoRead",false);
        readerStatus.setText(!requested?"Lectura desactivada · calculadora manual":enabled?"✓ Lectura habilitada · activa la burbuja":"⚠ Activa Moto Radar · Lectura de pedidos en Accesibilidad. Si Android bloquea el permiso, revisa Información de la app → Permitir ajustes restringidos.");
    }
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private TextView text(String value,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);
        t.setGravity(Gravity.START);t.setLineSpacing(dp(3),1.0f);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;
    }
    private Button button(String title,int background){
        Button b=new Button(this);b.setText(title);b.setTextColor(Color.WHITE);b.setAllCaps(false);
        GradientDrawable shape=new GradientDrawable();shape.setColor(background);shape.setCornerRadius(dp(13));
        b.setBackground(shape);b.setPadding(dp(12),dp(12),dp(12),dp(12));return b;
    }
    private void margin(LinearLayout p,View child,int top,int bottom){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(top);lp.bottomMargin=dp(bottom);p.addView(child,lp);
    }
}
