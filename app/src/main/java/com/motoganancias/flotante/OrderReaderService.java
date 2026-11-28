package com.motoganancias.flotante;

import android.accessibilityservice.AccessibilityService;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.util.ArrayList;
import java.util.List;

/** Read-only, local screen reader. No click/gesture capability and no network permission. */
public class OrderReaderService extends AccessibilityService {
    private final Handler handler=new Handler(Looper.getMainLooper());
    private String last="";
    private OverlayService previousTarget;
    private final Runnable poll=new Runnable(){public void run(){read();handler.postDelayed(this,800);}};
    @Override protected void onServiceConnected(){handler.removeCallbacks(poll);handler.post(poll);}
    @Override public void onAccessibilityEvent(AccessibilityEvent event){
        if(event.getPackageName()!=null&&OfferParser.supported(event.getPackageName().toString())) {
            handler.removeCallbacks(refresh);handler.postDelayed(refresh,220);
        }
    }
    private final Runnable refresh=this::read;
    private void read(){
        OverlayService target=OverlayService.active;
        if(target==null||!getSharedPreferences("radar_prefs",MODE_PRIVATE).getBoolean("autoRead",false)){last="";previousTarget=null;return;}
        if(target!=previousTarget){last="";previousTarget=target;}
        try{
            // Windows are in layer order. Inspect text ONLY in the top application, never other apps.
            AccessibilityNodeInfo root=null;
            for(AccessibilityWindowInfo w:getWindows())if(w.getType()==AccessibilityWindowInfo.TYPE_APPLICATION){root=w.getRoot();break;}
            if(root==null){publish(target,null,"Pantalla no legible");return;}
            String pkg=String.valueOf(root.getPackageName());
            if(!OfferParser.supported(pkg)){publish(target,null,"Esperando iFood o 99Food");return;}
            List<String> text=new ArrayList<>();collect(root,text,new int[]{0});
            OfferParser.Offer offer=OfferParser.parse(pkg,text);publish(target,offer,offer.reason);
        }catch(RuntimeException e){publish(target,null,"No se pudo leer esta pantalla");}
    }
    private void collect(AccessibilityNodeInfo node,List<String> text,int[] count){
        if(node==null||++count[0]>600)return;
        if(node.isVisibleToUser()&&!node.isPassword()&&!node.isShowingHintText()){
            CharSequence s=node.getText(),d=node.getContentDescription();
            if(s!=null&&s.length()<1500)text.add(s.toString());
            if(d!=null&&d.length()<1500&&(s==null||!d.toString().equals(s.toString())))text.add(d.toString());
        }
        for(int i=0;i<node.getChildCount()&&count[0]<600;i++){
            AccessibilityNodeInfo child=node.getChild(i);
            if(child!=null){try{collect(child,text,count);}finally{child.recycle();}}
        }
    }
    private void publish(OverlayService target,OfferParser.Offer offer,String reason){
        String key=offer==null?reason:offer.fingerprint();
        if(key.equals(last))return;last=key;target.onReading(offer,reason);
    }
    @Override public void onInterrupt(){last="";if(OverlayService.active!=null)OverlayService.active.onReading(null,"Lectura interrumpida");}
    @Override public void onDestroy(){handler.removeCallbacksAndMessages(null);if(OverlayService.active!=null)OverlayService.active.onReading(null,"Lectura desactivada");super.onDestroy();}
}
