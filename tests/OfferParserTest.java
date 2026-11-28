import com.motoganancias.flotante.OfferParser;
import java.util.*;
public class OfferParserTest {
 static int count;
 static void check(boolean b,String name){count++;if(!b)throw new AssertionError(name);}
 static OfferParser.Offer parse(String...lines){return OfferParser.parse(OfferParser.IFOOD,Arrays.asList(lines));}
 public static void main(String[] args){
  var a=parse("Novo pedido","R$ 16,50","Distância total 4,2 km","Tempo total 20 min","Aceitar");
  check(a.complete,"Portuguese/decimal comma");check(a.pay==16.5&&a.km==4.2&&a.minutes==20,"values");
  check(!parse("R$ 350,00","4 km","20 min").complete,"not an offer");
  check(!parse("Aceitar","R$ 16,00","R$ 19,00","4km","20 min").complete,"ambiguous pay");
  check(!parse("Aceitar","R$ 16,00","4 km").complete,"missing time");
  check(!parse("Aceitar","R$ 16,00","20 min").complete,"missing distance");
  check(!parse("Aceitar","R$ 16,00","1 km até a coleta","5 km até a entrega","20 min").complete,"don't confuse legs");
  check(parse("Aceitar","R$ 16,00","Distância total 5 km","1 km até a coleta","Tempo total 20 min").complete,"total beats pickup");
  check(!parse("Aceitar","R$ 16,00","4 km","3 km","20 min").complete,"ambiguous distance");
  check(!parse("Aceitar","R$ 16,00","4 km","20 min","10 min").complete,"ambiguous time");
  check(parse("Aceitar","R$ 16,00","400 metros","20 min").km==.4,"metres");
  check(parse("Aceitar","R$ 16,00","4 km","1h20min").minutes==80,"hours plus minutes");
  check(parse("Aceitar","R$ 16,00","4 km","1 hora").minutes==60,"hours");
  check(parse("Aceitar","R$ 16,00","4 km","20 min","Bônus R$ 3,00").pay==16,"bonus not counted twice");
  check(parse("Aceitar","R$ 16,00","4 km","20 min","R$ 4,00/km").pay==16,"per km is not pay");
  check(!OfferParser.parse("org.bank.app",Arrays.asList("Aceitar","R$ 16,00","4 km","20 min")).complete,"package allowlist");
  check(!parse("Aceitar","R$ 0,00","4 km","20 min").complete,"zero pay");
  check(!parse("Aceitar","R$ 16,00","0 km","20 min").complete,"zero distance");
  check(!parse("Aceitar","R$ 16,00","4 km","0 min").complete,"zero time");
  check(parse("Aceitar","R$ 16,00","R$ 16,00","4 km","20 min").complete,"duplicate descriptions");
  check(!parse("Aceitar","R$ 1.200,00","4 km","20 min").complete,"reject unsupported money format");
  check(OfferParser.parse(OfferParser.NINETY_NINE,Arrays.asList("Nova entrega","R$ 6,00","9 km","60 min")).complete,"99 package");
  check(!parse("Aceitar","R$ 16,00","4 km","5 min até a coleta").complete,"partial time");
  check(!parse("Aceitar","R$ 16,00","4 km","20–30 min").complete,"time range is ambiguous");
  check(!parse("Aceitar","R$ 16,00","4-6 km","20 min").complete,"distance range is ambiguous");
  check(!parse("Aceitar","R$ 16,00","-4 km","20 min").complete,"negative distance");
  System.out.println("PASS: "+count+" parser assertions (synthetic layouts; not real app compatibility).");
 }
}
