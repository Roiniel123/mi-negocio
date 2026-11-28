package com.motoganancias.flotante;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.content.res.Configuration;
import android.view.inputmethod.InputMethodManager;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;

public class OverlayService extends Service {
    public static final String ACTION_STOP = "com.motoganancias.flotante.STOP";
    private static final String CHANNEL = "radar_flotante_v4";
    private static final int NOTIFICATION_ID = 517;
    private static final String TAG = "MotoRadar";
    private static final int INK = Color.rgb(240,247,253);
    private static final int MUTED = Color.rgb(180,201,213);
    private static final int BG = Color.rgb(16,28,40);
    private WindowManager wm;
    private WindowManager.LayoutParams params;
    private View overlay;
    static OverlayService active;
    private boolean expanded;
    private boolean filling, automaticSnapshot;
    private String readingStatus="Lectura automática desactivada";
    private TextView readingLabel;
    private TextView settingsError;
    private SharedPreferences prefs;
    private EditText pago, kmPedido, kmRegreso, minutos;
    private TextView verdict, metrics;
    private LinearLayout settingsView;
    private float touchX, touchY;
    private int startX, startY;
    private boolean moved;

    @Override public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        prefs = getSharedPreferences("radar_prefs", MODE_PRIVATE);
        active=this;
        if(prefs.getBoolean("autoRead",false))prefs.edit().putString("lastPay","").putString("lastKm","").putString("lastMins","").apply();
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "Moto Radar flotante", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Control de la calculadora flotante");
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(channel);
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        PendingIntent open = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent stop = PendingIntent.getService(this, 1,
                new Intent(this, OverlayService.class).setAction(ACTION_STOP),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification notification = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher)
                .setContentTitle("Moto Radar activo")
                .setContentText("Toca para administrar la burbuja")
                .setContentIntent(open)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "CERRAR BURBUJA", stop)
                .setOngoing(true)
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
        if (!Settings.canDrawOverlays(this)) {
            Log.w(TAG, "Permiso de superposición no concedido");
            stopSelf();
            return START_NOT_STICKY;
        }
        if (overlay == null) show(false);
        return START_NOT_STICKY;
    }

    @Override public IBinder onBind(Intent intent) { return null; }
    @Override public void onDestroy() { active=null; rememberPosition(); removeOverlay(); stopForeground(STOP_FOREGROUND_REMOVE); super.onDestroy(); }
    @Override public void onConfigurationChanged(Configuration config) {
        super.onConfigurationChanged(config);
        if (overlay != null) { resizeToScreen(); updateWindow(); }
    }
    private String positionKey() { return expanded ? "panel" : "bubble"; }
    private void rememberPosition() {
        if (overlay != null && params != null) prefs.edit().putInt(positionKey()+"X",params.x).putInt(positionKey()+"Y",params.y).apply();
    }
    private void hideKeyboard() {
        if (overlay!=null) ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(overlay.getWindowToken(),0);
    }
    private void releaseInput() {
        hideKeyboard();
        if(overlay!=null) { overlay.clearFocus(); if(expanded) overlay.requestFocus(); }
    }
    private void updateWindow() {
        if(overlay==null || !overlay.isAttachedToWindow())return;
        try {wm.updateViewLayout(overlay,params);} catch(WindowManager.BadTokenException|SecurityException e){Log.e(TAG,"Ventana retirada por Android",e);stopSelf();}
    }
    private void resizeToScreen() {
        params.width=Math.min(dp(expanded?prefs.getInt("panelWidth",310):prefs.getInt("bubbleSize",56)),screenWidth()-dp(8));
        params.height=Math.min(dp(expanded?prefs.getInt("panelHeight",450):prefs.getInt("bubbleSize",56)),screenHeight()-dp(8));
        params.x=clamp(params.x,0,screenWidth()-params.width);params.y=clamp(params.y,0,screenHeight()-params.height);
    }
    private void inputFocus(EditText field) {
        field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(12)});
        field.setKeyListener(android.text.method.DigitsKeyListener.getInstance("0123456789.,-"));
        field.setRawInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        field.setSelectAllOnFocus(true);
        field.setOnTouchListener((v,e)->{
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN) {
                field.requestFocus();
                field.postDelayed(()->{
                    if(field.isAttachedToWindow() && field.hasWindowFocus() && field.isFocused())
                        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(field,InputMethodManager.SHOW_IMPLICIT);
                },150);
            }
            return false;
        });
        field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        field.setOnEditorActionListener((v,a,e)->{releaseInput();return true;});
    }

    private int dp(float n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }
    private TextView label(String content, int sp, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(content);
        v.setTextSize(sp);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return v;
    }
    private TextView action(String title, Runnable job) {
        TextView b = label(title, 17, Color.WHITE, true);
        b.setGravity(Gravity.CENTER);
        b.setBackground(rounded(Color.rgb(43,65,80), 10));
        b.setOnClickListener(v -> job.run());
        return b;
    }
    private void add(LinearLayout parent, View view, int marginTop) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(marginTop);
        parent.addView(view, lp);
    }
    private void removeOverlay() {
        if (overlay != null) {
            hideKeyboard();
            try { if(overlay.isAttachedToWindow()) wm.removeViewImmediate(overlay); }
            catch (RuntimeException e) { Log.w(TAG, "No se pudo retirar ventana", e); }
        }
        overlay = null;
    }
    private int screenWidth() { return Build.VERSION.SDK_INT>=30?wm.getCurrentWindowMetrics().getBounds().width():getResources().getDisplayMetrics().widthPixels; }
    private int screenHeight() {
        if(Build.VERSION.SDK_INT>=30) {
            android.view.WindowMetrics m=wm.getCurrentWindowMetrics();
            android.graphics.Insets i=m.getWindowInsets().getInsetsIgnoringVisibility(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout());
            return m.getBounds().height()-i.top-i.bottom;
        }
        return getResources().getDisplayMetrics().heightPixels-dp(56);
    }
    private int clamp(int value, int lo, int hi) { return Math.max(lo, Math.min(value, Math.max(lo, hi))); }

    private void show(boolean open) {
        if (params != null && overlay != null) {
            rememberPosition();
        }
        removeOverlay();
        expanded = open;
        params = new WindowManager.LayoutParams();
        params.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        params.format = PixelFormat.TRANSLUCENT;
        params.gravity = Gravity.TOP | Gravity.START;
        params.flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | (open ? 0 : WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH;
        params.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
        params.width = open ? dp(prefs.getInt("panelWidth", 310)) : dp(prefs.getInt("bubbleSize", 56));
        params.height = open ? dp(prefs.getInt("panelHeight", 450)) : dp(prefs.getInt("bubbleSize", 56));
        params.width = Math.min(params.width, screenWidth() - dp(8));
        params.height = Math.min(params.height, screenHeight() - dp(60));
        params.x = clamp(prefs.getInt(positionKey()+"X", dp(15)), 0, screenWidth()-params.width);
        params.y = clamp(prefs.getInt(positionKey()+"Y", dp(open?70:130)), 0, screenHeight()-params.height);
        overlay = open ? makeCard() : makeBubble();
        params.setTitle(open?"Moto Radar calculadora":"Moto Radar burbuja");
        overlay.setOnTouchListener((v,e)->{if(e.getActionMasked()==MotionEvent.ACTION_OUTSIDE){releaseInput();return true;}return false;});
        if(!open) overlay.setOnTouchListener((v,e)->dragOrToggle(e,true));
        try { wm.addView(overlay, params); }
        catch (RuntimeException e) {
            Log.e(TAG, "Error abriendo panel flotante", e);
            overlay = null;
            stopSelf();
        }
    }

    private View makeBubble() {
        TextView bubble = label("R$", 21, Color.WHITE, true);
        bubble.setId(R.id.bubble);bubble.setGravity(Gravity.CENTER);
        bubble.setBackground(rounded(Color.rgb(7,165,110), 99));
        bubble.setElevation(dp(9));
        bubble.setContentDescription("Moto Radar. Tocar para abrir, arrastrar para mover.");
        bubble.setOnClickListener(v->show(true));
        bubble.setOnTouchListener((v, event) -> dragOrToggle(event, true));
        return bubble;
    }

    private boolean dragOrToggle(MotionEvent e, boolean togglesOnTap) {
        if (params == null || overlay == null) return true;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                touchX=e.getRawX(); touchY=e.getRawY();
                startX=params.x; startY=params.y; moved=false;
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx=e.getRawX()-touchX, dy=e.getRawY()-touchY;
                if (Math.abs(dx)>dp(7) || Math.abs(dy)>dp(7)) moved=true;
                if (moved) {
                    params.x=clamp(startX+Math.round(dx),0,screenWidth()-params.width);
                    params.y=clamp(startY+Math.round(dy),0,screenHeight()-params.height);
                    try { wm.updateViewLayout(overlay,params); }
                    catch(RuntimeException ex) { Log.w(TAG,"No se pudo mover",ex); }
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (!moved && togglesOnTap) overlay.performClick();
                else rememberPosition();
                return true;
            case MotionEvent.ACTION_CANCEL: return true;
            default: return false;
        }
    }

    void onReading(OfferParser.Offer offer,String reason) {
        if(!prefs.getBoolean("autoRead",false))return;
        boolean complete=offer!=null&&offer.complete;
        double back;try{back=Double.parseDouble(prefs.getString("lastReturn","0").replace(',','.'));}catch(RuntimeException e){back=Double.NaN;}
        double speed=prefs.getFloat("returnSpeed",25f);
        double totalMinutes=complete?offer.minutes+back*60/speed:0;
        readingStatus=complete?"AUTO · "+offer.source+" · regreso estimado a "+num(speed)+" km/h":("AUTO · "+reason+" · revisa manualmente");
        automaticSnapshot=complete;
        // Clear the previous offer atomically, including when switching apps or losing screen access.
        prefs.edit().putString("lastPay",complete?num(offer.pay):"")
            .putString("lastKm",complete?num(offer.km):"")
            .putString("lastMins",complete?num(totalMinutes):"").apply();
        if(complete&&!expanded)show(true);
        if(expanded&&pago!=null){
            filling=true;
            pago.setText(complete?num(offer.pay):"");kmPedido.setText(complete?num(offer.km):"");
            minutos.setText(complete?num(totalMinutes):"");filling=false;
            if(readingLabel!=null)readingLabel.setText(readingStatus);
            calculate();
        }
        if(!expanded&&overlay instanceof TextView){
            overlay.setBackground(rounded(Color.rgb(70,85,100),99));
        }
    }
    private String num(double n){return String.format(Locale.US,"%.2f",n);}

    private View makeCard() {
        LinearLayout outer=new LinearLayout(this);outer.setId(R.id.panel);outer.setOrientation(LinearLayout.VERTICAL);
        outer.setFocusableInTouchMode(true);outer.setDescendantFocusability(android.view.ViewGroup.FOCUS_BEFORE_DESCENDANTS);
        outer.setPadding(dp(8),dp(6),dp(8),dp(6));outer.setBackground(rounded(BG,16));
        LinearLayout card=new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(2),dp(4),dp(2),dp(10));
        card.setBackground(rounded(BG,16));
        LinearLayout bar=new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView drag=label("≡ RADAR",13,INK,true);drag.setId(R.id.drag_handle);drag.setContentDescription("Mover calculadora");
        drag.setGravity(Gravity.CENTER_VERTICAL);
        drag.setOnTouchListener((v,e)->dragOrToggle(e,false));
        bar.addView(drag,new LinearLayout.LayoutParams(0,dp(48),1));
        TextView minimize=action("_",()->show(false));
        TextView close=action("×",()->stopSelf());
        minimize.setId(R.id.minimize);close.setId(R.id.close);
        minimize.setContentDescription("Minimizar a burbuja");close.setContentDescription("Cerrar Moto Radar");
        for(TextView button:new TextView[]{minimize,close}){
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(44),dp(48));
            p.leftMargin=dp(3);bar.addView(button,p);
        }
        add(outer,bar,0);
        readingLabel=label(prefs.getBoolean("autoRead",false)?readingStatus:"MANUAL · activa lectura en Moto Radar",11,MUTED,false);
        readingLabel.setId(R.id.reading_status);add(card,readingLabel,3);
        LinearLayout a=new LinearLayout(this);a.setOrientation(LinearLayout.HORIZONTAL);
        pago=field("PAGO (R$)","12",a,true,"lastPay");
        kmPedido=field("KM DEL PEDIDO","4",a,false,"lastKm");add(card,a,7);
        LinearLayout b=new LinearLayout(this);b.setOrientation(LinearLayout.HORIZONTAL);
        kmRegreso=field("KM REGRESO","0",b,true,"lastReturn");
        minutos=field("MINUTOS","25",b,false,"lastMins");add(card,b,6);
        verdict=label("INGRESA DATOS",16,INK,true);verdict.setId(R.id.verdict);
        verdict.setGravity(Gravity.CENTER);
        verdict.setPadding(dp(5),dp(8),dp(5),dp(8));
        add(card,verdict,8);
        metrics=label("",12,INK,false);metrics.setId(R.id.metrics);metrics.setGravity(Gravity.CENTER);
        add(card,metrics,6);
        TextWatcher watcher=new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int c,int after){}
            public void onTextChanged(CharSequence s,int st,int before,int count){
                if(filling)return;
                automaticSnapshot=false;
                if(readingLabel!=null)readingLabel.setText("MANUAL · datos editados por ti");
                prefs.edit().putString("lastPay",pago.getText().toString())
                    .putString("lastKm",kmPedido.getText().toString())
                    .putString("lastReturn",kmRegreso.getText().toString())
                    .putString("lastMins",minutos.getText().toString()).apply();
                calculate();
            }
            public void afterTextChanged(Editable editable){}
        };
        pago.addTextChangedListener(watcher);kmPedido.addTextChangedListener(watcher);
        kmRegreso.addTextChangedListener(watcher);minutos.addTextChangedListener(watcher);
        calculate();
        TextView clear=action("NUEVO PEDIDO",()->{pago.setText("");kmPedido.setText("");kmRegreso.setText("0");minutos.setText("");});
        clear.setId(R.id.new_order);add(card,clear,7);
        TextView settingsButton=label("⚙ COSTES Y OBJETIVOS ▾",12,MUTED,true);settingsButton.setId(R.id.settings_toggle);
        settingsButton.setGravity(Gravity.CENTER);settingsButton.setPadding(dp(4),dp(8),dp(4),dp(8));add(card,settingsButton,4);
        settingsView=new LinearLayout(this);settingsView.setOrientation(LinearLayout.VERTICAL);
        settingsView.setVisibility(View.GONE);add(card,settingsView,0);
        makeSettings();
        settingsButton.setOnClickListener(v->{releaseInput();settingsView.setVisibility(settingsView.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE);});
        TextView notice=label("Incluye recogida, entrega, espera y regreso en km y minutos.\nEstimación tras gasolina y mantenimiento; no incluye impuestos, seguro ni financiación. Usa la app estacionado.",10,MUTED,false);
        notice.setGravity(Gravity.CENTER);add(card,notice,7);
        ScrollView scroll=new ScrollView(this);scroll.setId(R.id.content_scroll);
        scroll.setFillViewport(false);scroll.setVerticalScrollBarEnabled(true);
        scroll.setBackground(rounded(BG,16));scroll.addView(card);
        outer.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        outer.requestFocus();
        return outer;
    }

    private EditText field(String name,String hint,LinearLayout parent,boolean left,String savedKey){
        LinearLayout cell=new LinearLayout(this);cell.setOrientation(LinearLayout.VERTICAL);
        cell.addView(label(name,10,MUTED,true));
        EditText v=new EditText(this);
        int id=savedKey.equals("lastPay")?R.id.pay:savedKey.equals("lastKm")?R.id.distance:savedKey.equals("lastReturn")?R.id.return_distance:R.id.minutes;
        v.setId(id);v.setContentDescription(name);
        v.setSingleLine(true);v.setTextSize(17);v.setTextColor(INK);
        v.setHintTextColor(Color.rgb(115,130,150));v.setHint(hint);
        v.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        v.setPadding(dp(8),dp(6),dp(8),dp(6));v.setBackground(rounded(Color.rgb(36,52,68),8));
        v.setText(prefs.getString(savedKey,savedKey.equals("lastReturn")?"0":""));inputFocus(v);
        LinearLayout.LayoutParams inputParams=new LinearLayout.LayoutParams(-1,dp(43));inputParams.topMargin=dp(4);
        cell.addView(v,inputParams);
        LinearLayout.LayoutParams cellParams=new LinearLayout.LayoutParams(0,-2,1);
        if(left)cellParams.rightMargin=dp(6);
        parent.addView(cell,cellParams);
        return v;
    }
    private double parse(EditText v,double fallback) {
        try {
            String s=v.getText().toString().trim().replace(',','.');
            return s.isEmpty()?fallback:Double.parseDouble(s);
        } catch (RuntimeException ignored) {return Double.NaN;}
    }
    private void calculate() {
        if(pago==null||kmPedido==null||kmRegreso==null||minutos==null||verdict==null||metrics==null)return;
        double pay=parse(pago,-1), km=parse(kmPedido,-1),back=parse(kmRegreso,0),mins=parse(minutos,-1);
        double fuelPrice=prefs.getFloat("fuelPrice",6.30f),cons=prefs.getFloat("consumption",40f);
        double wear=prefs.getFloat("wearKm",0.15f);
        double targetHour=prefs.getFloat("targetHour",25f),targetKm=prefs.getFloat("targetKm",1.30f);
        RadarCalculator.Result result=RadarCalculator.evaluate(pay,km,back,mins,fuelPrice,cons,wear,targetHour,targetKm,prefs.getFloat("reviewPercent",80f)/100.0);
        if(!result.valid){
            verdict.setText("INGRESA DATOS VÁLIDOS");
            verdict.setBackground(rounded(Color.rgb(58,73,84),10));
            metrics.setText("Incluye recogida, trayecto, espera y regreso estimado.");
            return;
        }
        int color=result.status==RadarCalculator.Status.GOOD?Color.rgb(4,119,75):
                result.status==RadarCalculator.Status.CHECK?Color.rgb(154,108,27):Color.rgb(149,44,58);
        verdict.setText(result.status==RadarCalculator.Status.GOOD?"🟢 CONVIENE":
                result.status==RadarCalculator.Status.CHECK?"🟡 REVISAR":"🔴 NO CONVIENE");
        verdict.setBackground(rounded(color,10));
        metrics.setText((automaticSnapshot?"Tiempo de oferta + regreso estimado\n":"")+String.format(Locale.forLanguageTag("pt-BR"),
                "R$ %.2f tras gastos · R$ %.2f/h\nR$ %.2f/km · %.1f km total\nGasolina R$ %.2f · Mant. R$ %.2f",
                result.margin,result.perHour,result.perKm,result.totalKm,result.fuelCost,result.maintenanceCost));
    }
    private void makeSettings(){
        TextView desc=label("Verde: ambas metas. Amarillo: ambas al % indicado. Rojo: por debajo. Estimaciones editables.",11,MUTED,false);add(settingsView,desc,5);
        LinearLayout a=new LinearLayout(this);a.setOrientation(LinearLayout.HORIZONTAL);
        EditText fuel=setting("GASOLINA R$/L",prefs.getFloat("fuelPrice",6.30f),a,true);
        EditText cons=setting("CONSUMO KM/L",prefs.getFloat("consumption",40f),a,false);add(settingsView,a,5);
        LinearLayout b=new LinearLayout(this);b.setOrientation(LinearLayout.HORIZONTAL);
        EditText wear=setting("DESGASTE R$/KM",prefs.getFloat("wearKm",0.15f),b,true);
        EditText hour=setting("META R$/H",prefs.getFloat("targetHour",25f),b,false);add(settingsView,b,5);
        LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.HORIZONTAL);
        EditText perKm=setting("META R$/KM",prefs.getFloat("targetKm",1.30f),c,true);
        EditText review=setting("REVISAR DESDE %",prefs.getFloat("reviewPercent",80f),c,false);add(settingsView,c,5);
        LinearLayout d=new LinearLayout(this);d.setOrientation(LinearLayout.HORIZONTAL);
        EditText speed=setting("REGRESO KM/H",prefs.getFloat("returnSpeed",25f),d,true);speed.setId(R.id.return_speed);add(settingsView,d,5);
        TextView autoHint=label("AUTO: suma al tiempo leído los km de regreso a esta velocidad estimada. Añade manualmente esperas no incluidas en la oferta. Los km de regreso son tu estimación guardada.",10,MUTED,false);add(settingsView,autoHint,5);
        settingsError=label("",12,Color.rgb(255,180,180),true);settingsError.setId(R.id.settings_error);add(settingsView,settingsError,4);
        TextView save=action("GUARDAR",()->{
            double a1=parse(fuel,-1),b1=parse(cons,-1),c1=parse(wear,-1),d1=parse(hour,-1),e1=parse(perKm,-1),f1=parse(review,-1);
            double g1=parse(speed,-1);
            if(!(g1>0&&g1<=200&&Double.isFinite(g1)&&a1>0&&b1>0&&c1>=0&&d1>0&&e1>0&&f1>0&&f1<=100&&Double.isFinite(f1)&&a1<=Float.MAX_VALUE&&b1<=Float.MAX_VALUE&&c1<=Float.MAX_VALUE&&d1<=Float.MAX_VALUE&&e1<=Float.MAX_VALUE&&Double.isFinite(a1)&&Double.isFinite(b1)&&Double.isFinite(c1)&&Double.isFinite(d1)&&Double.isFinite(e1))){
                saveSettingsError(settingsView); return;
            }
            prefs.edit().putFloat("fuelPrice",(float)a1).putFloat("consumption",(float)b1)
                .putFloat("wearKm",(float)c1).putFloat("targetHour",(float)d1)
                .putFloat("targetKm",(float)e1).putFloat("reviewPercent",(float)f1).putFloat("returnSpeed",(float)g1).apply();
            settingsError.setText("");releaseInput();settingsView.setVisibility(View.GONE);calculate();
        });save.setId(R.id.settings_save);add(settingsView,save,6);
    }
    private EditText setting(String name,float val,LinearLayout parent,boolean left){
        LinearLayout cell=new LinearLayout(this);cell.setOrientation(LinearLayout.VERTICAL);
        cell.addView(label(name,10,MUTED,false));
        EditText input=new EditText(this);
        input.setId(name.startsWith("GASOLINA")?R.id.fuel_price:name.startsWith("CONSUMO")?R.id.consumption:name.startsWith("DESGASTE")?R.id.maintenance:name.equals("META R$/H")?R.id.target_hour:name.equals("META R$/KM")?R.id.target_km:R.id.review_percent);
        input.setContentDescription(name);input.setSingleLine(true);input.setTextSize(16);
        input.setTextColor(INK);input.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setBackground(rounded(Color.rgb(36,52,68),8));
        input.setPadding(dp(7),dp(5),dp(7),dp(5));
        input.setText(String.format(Locale.US,"%.2f",val));
        inputFocus(input);cell.addView(input,new LinearLayout.LayoutParams(-1,dp(48)));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);
        if(left)p.rightMargin=dp(6);parent.addView(cell,p);return input;
    }
    private void saveSettingsError(LinearLayout parent){
        if(settingsError!=null)settingsError.setText("Valores inválidos. Consumo y metas > 0; porcentaje entre 0 y 100.");
    }
}
