package com.motoganancias.qa;
import android.app.*;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.view.accessibility.*;
import org.json.*;
import java.io.*;
import java.util.*;
/** Black-box tests against the installed signed APK. No production test hooks. */
public class RadarInstrumentation extends Instrumentation {
 static final String APP="com.motoganancias.flotante",QA="com.motoganancias.qa";
 UiAutomation ui;File out;Bundle args;JSONArray checks=new JSONArray();int images;
 @Override public void onCreate(Bundle a){super.onCreate(a);args=a;start();}
 @Override public void onStart(){
  boolean passed=false;String error="";
  try{
   ui=getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES);AccessibilityServiceInfo i=ui.getServiceInfo();i.flags|=AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS|AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;ui.setServiceInfo(i);
   out=new File(getTargetContext().getExternalFilesDir(null),"evidence");out.mkdirs();runChecks();passed=true;
  }catch(Throwable e){error=android.util.Log.getStackTraceString(e);android.util.Log.e("RadarQA",error);try{shot("failure");}catch(Throwable ignored){}}
  try{
   JSONObject r=new JSONObject();r.put("status",passed?"passed":"failed");r.put("api",Build.VERSION.SDK_INT);r.put("android",Build.VERSION.RELEASE);r.put("device",Build.MODEL);r.put("apk_sha256",args.getString("apk_sha256",""));r.put("checks",checks);r.put("count",checks.length());r.put("error",error);
   r.put("scope","Emulator; independent underlying QA app. No direct iFood/99Food or physical Samsung test.");
   write("result.json",r.toString(2));write("logcat.txt",shell("logcat -d -v threadtime"));
  }catch(Throwable e){passed=false;error+="\nEvidence error: "+e;}
  Bundle r=new Bundle();r.putString("stream",(passed?"MOTO_RADAR_PASSED":"MOTO_RADAR_FAILED")+" checks="+checks.length()+"\n"+error+"\n");finish(passed?Activity.RESULT_OK:Activity.RESULT_CANCELED,r);
 }
 void write(String name,String s)throws Exception{try(FileOutputStream f=new FileOutputStream(new File(out,name))){f.write(s.getBytes(java.nio.charset.StandardCharsets.UTF_8));}}
 String shell(String command)throws Exception{
  try(ParcelFileDescriptor p=ui.executeShellCommand(command);FileInputStream f=new FileInputStream(p.getFileDescriptor());ByteArrayOutputStream b=new ByteArrayOutputStream()){
   byte[] buf=new byte[8192];int n;while((n=f.read(buf))!=-1)b.write(buf,0,n);return b.toString("UTF-8");
  }
 }
 void pause(){SystemClock.sleep(450);}
 void check(boolean ok,String name)throws Exception{JSONObject o=new JSONObject();o.put("name",name);o.put("passed",ok);checks.put(o);Bundle progress=new Bundle();progress.putString("stream",(ok?"PASS ":"FAIL ")+name+"\n");sendStatus(1,progress);android.util.Log.i("RadarQA",(ok?"PASS ":"FAIL ")+name);if(!ok)throw new AssertionError(name);}
 AccessibilityNodeInfo walk(AccessibilityNodeInfo n,String id,String text){
  if(n==null)return null;
  if(id!=null&&id.equals(n.getViewIdResourceName())||text!=null&&(text.equals(String.valueOf(n.getText()))||text.equals(String.valueOf(n.getContentDescription()))))return n;
  for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo c=walk(n.getChild(i),id,text);if(c!=null)return c;}return null;
 }
 AccessibilityNodeInfo find(String id){if(Build.VERSION.SDK_INT>=33)ui.clearCache();for(AccessibilityWindowInfo w:ui.getWindows()){AccessibilityNodeInfo n=walk(w.getRoot(),APP+":id/"+id,null);if(n!=null)return n;}return null;}
 AccessibilityNodeInfo text(String text){if(Build.VERSION.SDK_INT>=33)ui.clearCache();for(AccessibilityWindowInfo w:ui.getWindows()){AccessibilityNodeInfo n=walk(w.getRoot(),null,text);if(n!=null)return n;}return null;}
 AccessibilityNodeInfo waitNode(String id)throws Exception{long end=SystemClock.uptimeMillis()+10000;do{AccessibilityNodeInfo n=find(id);if(n!=null&&n.isVisibleToUser())return n;SystemClock.sleep(200);}while(SystemClock.uptimeMillis()<end);throw new AssertionError("Control no visible: "+id);}
 Rect bounds(AccessibilityNodeInfo n){
  Rect r=new Rect();n.getBoundsInScreen(r);
  for(AccessibilityNodeInfo parent=n.getParent();parent!=null;parent=parent.getParent()){
   Rect clip=new Rect();parent.getBoundsInScreen(clip);
   if(!clip.isEmpty()&&!r.intersect(clip)){r.setEmpty();break;}
  }
  return r;
 }
 Rect rect(String id)throws Exception{return bounds(waitNode(id));}
 void tap(int x,int y){long t=SystemClock.uptimeMillis();MotionEvent d=MotionEvent.obtain(t,t,0,x,y,0),u=MotionEvent.obtain(t,t+80,1,x,y,0);ui.injectInputEvent(d,true);ui.injectInputEvent(u,true);d.recycle();u.recycle();pause();}
 void click(String id)throws Exception{reveal(id);Rect r=rect(id);tap(r.centerX(),r.centerY());}
 void swipe(int x,int y,int dx,int dy){
  long t=SystemClock.uptimeMillis();MotionEvent e=MotionEvent.obtain(t,t,0,x,y,0);ui.injectInputEvent(e,true);e.recycle();
  for(int i=1;i<=15;i++){SystemClock.sleep(20);e=MotionEvent.obtain(t,SystemClock.uptimeMillis(),2,x+dx*i/15f,y+dy*i/15f,0);ui.injectInputEvent(e,true);e.recycle();}
  e=MotionEvent.obtain(t,SystemClock.uptimeMillis(),1,x+dx,y+dy,0);ui.injectInputEvent(e,true);e.recycle();pause();
 }
 void key(int code){long t=SystemClock.uptimeMillis();ui.injectInputEvent(new KeyEvent(t,t,0,code,0),true);ui.injectInputEvent(new KeyEvent(t,t+20,1,code,0),true);pause();}
 boolean keyboard(){if(Build.VERSION.SDK_INT>=33)ui.clearCache();for(AccessibilityWindowInfo w:ui.getWindows())if(w.getType()==AccessibilityWindowInfo.TYPE_INPUT_METHOD)return true;return false;}
 void scrollTop(){for(int i=0;i<12;i++){AccessibilityNodeInfo n=find("content_scroll");if(n==null||!n.performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD))break;pause();}}
 void reveal(String id)throws Exception{
  if(find("content_scroll")==null){AccessibilityNodeInfo main=find("main_scroll");for(int i=0;i<10&&main!=null;i++){if(!main.performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD))break;pause();main=find("main_scroll");}}
  for(int i=0;i<12;i++){AccessibilityNodeInfo n=find(id);if(n!=null&&n.isVisibleToUser()&&!bounds(n).isEmpty())return;AccessibilityNodeInfo s=find("content_scroll");if(s==null)s=find("main_scroll");if(s==null||!s.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD))break;pause();}waitNode(id);
 }
 String value(String id)throws Exception{reveal(id);AccessibilityNodeInfo n=waitNode(id);return n.isShowingHintText()?"":String.valueOf(n.getText());}
 void set(String id,String value)throws Exception{reveal(id);click(id);Bundle b=new Bundle();b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,value);if(!waitNode(id).performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,b))throw new AssertionError("No se puede editar "+id);pause();if(!value.equals(value(id)))throw new AssertionError("Texto incorrecto "+id);key(KeyEvent.KEYCODE_ENTER);}
 void order(String p,String km,String back,String min)throws Exception{scrollTop();set("pay",p);set("distance",km);set("return_distance",back);set("minutes",min);scrollTop();}
 void shot(String name)throws Exception{Bitmap b=ui.takeScreenshot();if(b==null)throw new AssertionError("Sin captura");try(FileOutputStream f=new FileOutputStream(new File(out,String.format(Locale.US,"%02d_%s.png",++images,name)))){b.compress(Bitmap.CompressFormat.PNG,100,f);}b.recycle();}
 void outsideTap(String overlay,int expected)throws Exception{
  Rect occupied=rect(overlay);ArrayList<Rect> blocked=new ArrayList<>();blocked.add(occupied);
  for(AccessibilityWindowInfo w:ui.getWindows())if(w.getType()==AccessibilityWindowInfo.TYPE_INPUT_METHOD){Rect r=new Rect();w.getBoundsInScreen(r);blocked.add(r);}
  for(int i=0;i<24;i++){
   AccessibilityNodeInfo n=text("zona_"+i);if(n==null||!n.isVisibleToUser())continue;Rect r=bounds(n);if(r.isEmpty())continue;
   for(float fy:new float[]{.5f,.2f,.8f})for(float fx:new float[]{.5f,.2f,.8f}){
    int x=r.left+Math.round(r.width()*fx),y=r.top+Math.round(r.height()*fy);boolean covered=false;
    for(Rect cover:blocked)if(cover.contains(x,y)){covered=true;break;}
    if(covered)continue;
    tap(x,y);long deadline=SystemClock.uptimeMillis()+5000;boolean received=false;
    do{received=text("Toques recibidos: "+expected)!=null;if(received)break;SystemClock.sleep(150);}while(SystemClock.uptimeMillis()<deadline);
    check(received,"Toque exterior llega a otra app #"+expected);return;
   }
  }
  throw new AssertionError("Sin zona exterior visible y libre del teclado");
 }
 boolean serviceRunning()throws Exception{return shell("dumpsys activity services "+APP+"/.OverlayService").contains("ServiceRecord{");}
 void launch()throws Exception{shell("am start -W -f 0x14000000 -n "+APP+"/.MainActivity");pause();}
 void startBubble()throws Exception{launch();click("start");waitNode("bubble");}
 void settings()throws Exception{scrollTop();reveal("settings_toggle");click("settings_toggle");}
 void noOverlay()throws Exception{pause();check(find("panel")==null&&find("bubble")==null,"Sin ventanas flotantes tras cerrar");check(!serviceRunning(),"Servicio completamente detenido");}
 void runChecks()throws Exception{
  shell("logcat -c");shell("pm clear "+APP);shell("appops set "+APP+" SYSTEM_ALERT_WINDOW deny");shell("pm grant "+APP+" android.permission.POST_NOTIFICATIONS");launch();
  check(value("permission_status").contains("Falta"),"Avisa al faltar permiso");click("start");check(find("bubble")==null&&!serviceRunning(),"Sin permiso no inicia servicio");shot("sin_permiso");
  click("permission");check(shell("dumpsys activity activities").contains("com.android.settings"),"Abre permiso de Android");
  long settingsDeadline=SystemClock.uptimeMillis()+20000;AccessibilityNodeInfo settingsApp;
  do{settingsApp=text("Moto Radar Flotante");if(settingsApp!=null&&settingsApp.isVisibleToUser())break;SystemClock.sleep(200);}while(SystemClock.uptimeMillis()<settingsDeadline);
  check(settingsApp!=null&&settingsApp.isVisibleToUser(),"Ajustes de superposición completamente visibles");
  shell("appops set "+APP+" SYSTEM_ALERT_WINDOW allow");key(KeyEvent.KEYCODE_BACK);startBubble();
  check(serviceRunning(),"Servicio activo tras activación");Rect original=rect("bubble");shot("burbuja");
  shell("am start -W -n "+QA+"/.UnderlayActivity");pause();outsideTap("bubble",1);
  Rect b=rect("bubble");swipe(b.centerX(),b.centerY(),140,100);Rect moved=rect("bubble");check(Math.abs(moved.left-b.left)>50&&Math.abs(moved.top-b.top)>50,"Burbuja se mueve en ambos ejes");check(find("panel")==null,"Arrastrar no abre panel");
  click("bubble");Rect p=rect("panel");Bitmap screen=ui.takeScreenshot();check(p.width()<screen.getWidth()*.95&&p.height()<screen.getHeight()*.9,"Panel compacto");screen.recycle();
  check(find("panel_less")==null&&find("panel_more")==null&&find("bubble_less")==null&&find("bubble_more")==null,"Sin botones de tamaño +/−");
  for(String id:new String[]{"minimize","close"})check(waitNode(id).isVisibleToUser(),"Control visible: "+id);
  click("pay");long end=SystemClock.uptimeMillis()+6000;while(!keyboard()&&SystemClock.uptimeMillis()<end)pause();check(keyboard(),"Aparece teclado Android");
  for(KeyEvent k:KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD).getEvents("16".toCharArray()))ui.injectInputEvent(k,true);pause();check(value("pay").equals("16"),"Entrada real de teclado en panel");shot("teclado");key(KeyEvent.KEYCODE_ENTER);check(!keyboard(),"Hecho oculta teclado");
  settings();set("fuel_price","6.3");set("consumption","40");set("maintenance","0.15");set("target_hour","25");set("target_km","1.3");set("review_percent","80");reveal("settings_save");click("settings_save");
  order("16","4","1","20");check(value("verdict").contains("🟢 CONVIENE"),"Verde");String m=value("metrics");check(m.contains("14,46")&&m.contains("43,39/h")&&m.contains("2,89/km"),"Neto, hora y km correctos");shot("verde");
  order("10.5","5","0","25");check(value("verdict").contains("🟡 REVISAR"),"Amarillo");shot("amarillo");
  order("6","9","5","60");check(value("verdict").contains("🔴 NO CONVIENE"),"Rojo");shot("rojo");
  order("1","10","10","60");check(value("metrics").contains("-5,15"),"Pérdida correcta");set("minutes","0");scrollTop();check(value("verdict").contains("VÁLIDOS"),"Rechaza tiempo cero");
  order("16,5","4","1","20");check(value("metrics").contains("14,96"),"Coma decimal");set("return_distance","-");scrollTop();check(value("verdict").contains("VÁLIDOS"),"Rechaza regreso malformado");
  order("16","4","1","20");settings();set("consumption","0");reveal("settings_save");click("settings_save");check(value("settings_error").contains("inválidos"),"Rechaza consumo cero");shot("validacion");
  check(waitNode("close").isVisibleToUser()&&waitNode("minimize").isVisibleToUser(),"Controles fijos al desplazar ajustes");
  click("minimize");check(find("panel")==null,"Minimizar retira panel");click("bubble");settings();check(value("consumption").equals("40.00"),"Valor inválido no persiste");
  set("review_percent","90");reveal("settings_save");click("settings_save");order("10.5","5","0","25");check(value("verdict").contains("NO CONVIENE"),"Umbral configurable cambia decisión");
  settings();set("review_percent","80");reveal("settings_save");click("settings_save");click("minimize");
  click("bubble");Rect handle=rect("drag_handle"),old=rect("panel");swipe(handle.centerX(),handle.centerY(),30,100);check(rect("panel").top>old.top+40,"Panel se mueve por barra");shot("movido");
  outsideTap("panel",2);scrollTop();click("pay");pause();outsideTap("panel",3);check(!keyboard(),"Tocar fuera libera teclado");
  for(int i=0;i<5;i++){click("minimize");waitNode("bubble");click("bubble");waitNode("close");}check(true,"Cinco ciclos sin perder controles");
  ui.setRotation(UiAutomation.ROTATION_FREEZE_90);SystemClock.sleep(1500);Rect land=rect("panel");screen=ui.takeScreenshot();check(land.left>=0&&land.right<=screen.getWidth()&&land.bottom<=screen.getHeight(),"Rotación mantiene panel dentro de pantalla");screen.recycle();check(waitNode("close").isVisibleToUser(),"Cierre accesible en horizontal");shot("horizontal");
  ui.setRotation(UiAutomation.ROTATION_FREEZE_0);SystemClock.sleep(1200);click("close");noOverlay();shot("cerrado");
  startBubble();click("bubble");settings();check(value("consumption").equals("40.00"),"Ajustes sobreviven reiniciar servicio");check(value("review_percent").equals("80.00"),"Umbral persiste");click("close");noOverlay();
  shell("am force-stop "+APP);startBubble();click("bubble");settings();check(value("consumption").equals("40.00"),"Persistencia tras muerte del proceso");click("minimize");launch();click("stop");noOverlay();
  startBubble();click("bubble");shell("settings put system font_scale 1.3");SystemClock.sleep(1500);
  check(waitNode("close").isVisibleToUser()&&waitNode("minimize").isVisibleToUser(),"Controles accesibles con letra grande");shot("letra_grande");
  click("minimize");shell("settings put system font_scale 1.0");SystemClock.sleep(1000);
  shell("cmd statusbar expand-notifications");pause();
  AccessibilityNodeInfo stopAction=text("CERRAR BURBUJA");
  if(stopAction==null){
   AccessibilityNodeInfo title=text("Moto Radar activo");
   for(AccessibilityNodeInfo row=title;row!=null;row=row.getParent()){
    AccessibilityNodeInfo expand=walk(row,"com.android.systemui:id/expand_button",null);
    if(expand!=null&&expand.isVisibleToUser()){expand.performAction(AccessibilityNodeInfo.ACTION_CLICK);pause();break;}
   }
   long actionDeadline=SystemClock.uptimeMillis()+5000;
   do{stopAction=text("CERRAR BURBUJA");if(stopAction!=null)break;SystemClock.sleep(150);}while(SystemClock.uptimeMillis()<actionDeadline);
  }
  check(stopAction!=null,"Notificación ofrece acción de cierre");
  Rect stopBounds=bounds(stopAction);tap(stopBounds.centerX(),stopBounds.centerY());shell("cmd statusbar collapse");pause();noOverlay();
  shot("cierre_notificacion");
  automaticChecks();
  check(!shell("logcat -d -s AndroidRuntime:E").contains("FATAL EXCEPTION"),"Sin excepciones fatales");
 }
 void fixture(String pkg,String scenario)throws Exception{
  shell("am start -W -f 0x14000000 -n "+pkg+"/com.motoganancias.fixture.OfferActivity --es scenario "+scenario);SystemClock.sleep(2200);
 }
 void awaitText(String id,String needle)throws Exception{
  long until=SystemClock.uptimeMillis()+12000;do{AccessibilityNodeInfo n=find(id);if(n!=null&&String.valueOf(n.getText()).contains(needle))return;SystemClock.sleep(200);}while(SystemClock.uptimeMillis()<until);
  throw new AssertionError("No llegó "+needle+" a "+id);
 }
 void automaticChecks()throws Exception{
  launch();click("auto_read");check(text("Leer ofertas de iFood y 99")!=null,"Consentimiento antes de leer");
  AccessibilityNodeInfo consent=text("ACTIVAR LECTURA");check(consent!=null,"Activación explícita disponible");consent.performAction(AccessibilityNodeInfo.ACTION_CLICK);SystemClock.sleep(1500);
  shell("settings put secure enabled_accessibility_services "+APP+"/.OrderReaderService");shell("settings put secure accessibility_enabled 1");SystemClock.sleep(1500);
  startBubble();click("bubble");set("return_distance","1");click("minimize");fixture("br.com.ifood.driver.app","good");waitNode("panel");awaitText("reading_status","AUTO · iFood");
  check(value("pay").equals("16.00")&&value("distance").equals("4.00")&&value("minutes").equals("22.40"),"iFood SIMULADO rellena tres campos automáticamente");
  check(value("verdict").contains("CONVIENE"),"Oferta simulada verde automática");check(text("ERROR: la prueba pulsó aceptar")==null,"Lector no acepta pedidos");shot("auto_ifood_simulado");
  click("minimize");SystemClock.sleep(2400);check(find("panel")==null,"Oferta repetida no vuelve a abrir panel");
  fixture("br.com.ifood.driver.app","incomplete");click("bubble");awaitText("reading_status","Falta tiempo");
  check(value("pay").isEmpty()&&value("minutes").isEmpty()&&value("verdict").contains("VÁLIDOS"),"Oferta incompleta borra datos anteriores y no recomienda");shot("auto_incompleto");
  fixture("br.com.ifood.driver.app","ambiguous");awaitText("reading_status","ambiguo");check(value("pay").isEmpty(),"Dos pagos ambiguos no producen recomendación");
  fixture("com.app99.driver","bad");awaitText("reading_status","AUTO · 99");check(value("pay").equals("6.00")&&value("verdict").contains("NO CONVIENE"),"99 SIMULADO rellena y calcula rojo");shot("auto_99_simulado");
  shell("am start -W -n "+QA+"/.UnderlayActivity");SystemClock.sleep(2200);awaitText("reading_status","Esperando");check(value("pay").isEmpty(),"Otra app no se lee y elimina oferta anterior");
  fixture("com.app99.driver","good");awaitText("reading_status","AUTO · 99");set("pay","18");SystemClock.sleep(2000);check(value("pay").equals("18"),"Lecturas repetidas respetan corrección manual");
  click("close");noOverlay();fixture("com.app99.driver","bad");check(find("panel")==null&&find("bubble")==null,"Nuevas ofertas no reactivan la app cerrada");
  launch();click("auto_read");startBubble();fixture("com.app99.driver","good");SystemClock.sleep(1800);check(find("panel")==null,"Lectura desactivada no abre pedidos");click("bubble");check(value("reading_status").contains("MANUAL"),"Modo manual disponible");click("close");noOverlay();
 }

}
