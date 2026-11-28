package com.motoganancias.qa;
import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.widget.*;
/** Independent app below the overlay. Not part of the production APK. */
public class UnderlayActivity extends Activity {
 private int taps;
 @Override public void onCreate(Bundle b){
  super.onCreate(b);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(12,60,12,60);root.setBackgroundColor(0xffe7edf5);
  TextView title=new TextView(this);title.setText("OTRA APP · PRUEBA DE TOQUES");title.setTextColor(Color.BLACK);root.addView(title);
  TextView count=new TextView(this);count.setText("Toques recibidos: 0");count.setTextColor(Color.BLACK);root.addView(count);
  for(int y=0;y<8;y++){
   LinearLayout row=new LinearLayout(this);
   for(int x=0;x<3;x++){
    Button button=new Button(this);button.setText("Zona "+(y*3+x));button.setContentDescription("zona_"+(y*3+x));
    button.setOnClickListener(v->{taps++;count.setText("Toques recibidos: "+taps);});row.addView(button,new LinearLayout.LayoutParams(0,-1,1));
   }root.addView(row,new LinearLayout.LayoutParams(-1,0,1));
  }setContentView(root);
 }
}
