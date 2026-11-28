package com.motoganancias.flotante;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.*;

/** Conservative parser of visible text. Never combines different screen snapshots. */
public final class OfferParser {
    public static final String IFOOD = "br.com.ifood.driver.app", NINETY_NINE = "com.app99.driver";
    private static final String NUMBER = "([0-9]+(?:[.,][0-9]{1,2})?)";
    private static final Pattern MONEY = Pattern.compile("r\\$\\s*" + NUMBER + "(?![0-9.,])");
    private static final Pattern DISTANCE = Pattern.compile(NUMBER + "\\s*(km|metros|metro|m)\\b");
    private static final Pattern MINUTES = Pattern.compile(NUMBER + "\\s*(?:minutos|minuto|mins|min)\\b");
    private static final Pattern HOURS = Pattern.compile("([0-9]+)\\s*h(?:oras|ora)?(?:\\s*([0-9]{1,2})(?:\\s*min)?)?\\b");
    private OfferParser() {}
    public static boolean supported(String pkg) { return IFOOD.equals(pkg) || NINETY_NINE.equals(pkg); }
    private static String normal(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
            .replace('\u00a0',' ').toLowerCase(Locale.ROOT).trim();
    }
    public static final class Offer {
        public final String source, reason;
        public final double pay, km, minutes;
        public final boolean complete;
        Offer(String source, double pay, double km, double minutes, String reason) {
            this.source=source; this.pay=pay; this.km=km; this.minutes=minutes; this.reason=reason;
            complete=reason.isEmpty();
        }
        public String fingerprint() { return source+":"+pay+":"+km+":"+minutes+":"+reason; }
    }
    private static double number(String s) { return Double.parseDouble(s.replace(',','.')); }
    private static double only(Set<Double> values) { return values.size()==1?values.iterator().next():Double.NaN; }
    public static Offer parse(String pkg, List<String> visibleText) {
        if(!supported(pkg))return new Offer("",Double.NaN,Double.NaN,Double.NaN,"App no compatible");
        String source=IFOOD.equals(pkg)?"iFood":"99Food / 99";
        List<String> lines=new ArrayList<>();
        for(String s:visibleText)if(s!=null)for(String line:normal(s).split("[\\r\\n]+"))if(!line.isEmpty())lines.add(line);
        String all=String.join("\n",lines);
        if(!Pattern.compile("\\b(aceitar|aceite|aceptar|nova rota|novo pedido|nova entrega|nova oferta|solicitacao de entrega)\\b").matcher(all).find())
            return new Offer(source,Double.NaN,Double.NaN,Double.NaN,"Sin oferta visible");
        if(Pattern.compile("[0-9]\\s*[-–—]\\s*[0-9]").matcher(all).find()
                || Pattern.compile("(?:^|\\s)[-−]\\s*[0-9]+(?:[.,][0-9]+)?\\s*(?:km|m|min|h)\\b").matcher(all).find())
            return new Offer(source,Double.NaN,Double.NaN,Double.NaN,"Rango o valor ambiguo: revisa manualmente");
        Set<Double> money=new LinkedHashSet<>(),distance=new LinkedHashSet<>(),time=new LinkedHashSet<>();
        Set<Double> totalDistance=new LinkedHashSet<>(),totalTime=new LinkedHashSet<>();
        boolean partialDistance=false, partialTime=false;
        for(int i=0;i<lines.size();i++) {
            String line=lines.get(i);
            // Nearby labels may be separate accessibility nodes. Only total labels are privileged.
            String previous=i>0?lines.get(i-1):"";
            String context=(!previous.matches(".*[0-9].*")?previous+" ":"")+line;
            boolean extra=line.matches(".*\\b(saldo|carteira|bonus|gorjeta|extra|hoje|por km|por hora)\\b.*") || line.contains("/km") || line.contains("/h");
            Matcher m=MONEY.matcher(line);
            while(m.find())if(!extra)money.add(number(m.group(1)));
            m=DISTANCE.matcher(line);
            while(m.find()) {
                double d=number(m.group(1));if(!m.group(2).equals("km"))d/=1000;
                distance.add(d);
                if(context.matches(".*(distancia total|trajeto total|percurso total|rota total).*"))totalDistance.add(d);
                if(line.matches(".*(ate (a )?(coleta|loja|restaurante)|ate (o )?cliente|ate (a )?entrega).*"))partialDistance=true;
            }
            m=MINUTES.matcher(HOURS.matcher(line).replaceAll(""));
            while(m.find()) {double t=number(m.group(1));time.add(t);if(context.matches(".*(tempo total|duracao total).*"))totalTime.add(t);}
            m=HOURS.matcher(line);
            while(m.find()) {double t=number(m.group(1))*60+(m.group(2)==null?0:number(m.group(2)));time.add(t);if(context.matches(".*(tempo total|duracao total).*"))totalTime.add(t);}
            if(line.matches(".*(ate (a )?(coleta|loja|restaurante)|ate (o )?cliente|ate (a )?entrega).*"))partialTime=true;
        }
        double pay=only(money),km=only(totalDistance.isEmpty()?distance:totalDistance),mins=only(totalTime.isEmpty()?time:totalTime);
        // Multiple legs are deliberately not summed without a verified app-specific layout.
        String reason=!Double.isFinite(pay)||pay<=0?"Pago ausente o ambiguo":
            !Double.isFinite(km)||km<=0||(partialDistance&&totalDistance.isEmpty())?"Falta distancia total fiable":
            !Double.isFinite(mins)||mins<=0||(partialTime&&totalTime.isEmpty())?"Falta tiempo total fiable":"";
        return new Offer(source,pay,km,mins,reason);
    }
}
