package com.motoganancias.fixture;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.Color;
import android.widget.*;
/** Emulated screen ONLY: uses target package IDs to exercise the real release reader allowlist. */
public class OfferActivity extends Activity {
 @Override public void onCreate(Bundle b){super.onCreate(b);render();}
 @Override public void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);render();}
 private void render(){
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(25,80,25,40);root.setBackgroundColor(0xffe7edf5);
  String scenario=getIntent().getStringExtra("scenario");
  String[] lines="incomplete".equals(scenario)?new String[]{"OFERTA SIMULADA · NO ES IFOOD / 99", "Novo pedido", "R$ 80,00", "Distância total 5 km"}:
   "ambiguous".equals(scenario)?new String[]{"OFERTA SIMULADA", "Nova rota", "R$ 90,00", "R$ 10,00", "Distância total 5 km", "Tempo total 20 min"}:
   "bad".equals(scenario)?new String[]{"OFERTA SIMULADA", "Nova entrega", "R$ 6,00", "Distância total 9 km", "Tempo total 60 min"}:
   "empty".equals(scenario)?new String[]{"OFERTA SIMULADA", "Nenhum pedido disponível", "Ganhos de hoje R$ 350,00"}:
   new String[]{"OFERTA SIMULADA · NO ES IFOOD / 99", "Nova entrega", "R$ 16,00", "Distância total 4 km", "Tempo total 20 min"};
  for(String line:lines){TextView t=new TextView(this);t.setText(line);t.setTextSize(21);t.setTextColor(Color.BLACK);t.setPadding(0,12,0,12);root.addView(t);}
  Button accept=new Button(this);accept.setText("empty".equals(scenario)?"Mapa":"Aceitar");accept.setOnClickListener(v->{accept.setText("ERROR: la prueba pulsó aceptar");});root.addView(accept);
  setContentView(root);
 }
}
