package com.nyx.bot;
import java.util.*;
import java.util.stream.Collectors;

/** Fictional single-user practice market. No quotes, real orders or transferable points. */
final class PaperMarket {
 static final Set<String> COMMANDS=Set.of("주식","조회","상세","매수","일괄매수","일괄매수P","지정가매수","지정가매도","스탑매수","스탑매도","스탑리밋매수","스탑리밋매도","익절손절","주문","주문취소","거래내역","매도","전량매도","내주식","가치","포트폴리오","손익표","지갑","차트","시장현황","가격알림","가격알림목록","가격알림취소","주식랭킹");
 static final List<String> SYMBOLS=List.of("ALPHA","BETA","GAMMA");
 static final long INITIAL=100000;
 private final Engine engine;
 PaperMarket(Engine e){engine=e;}
 private record Order(int id,String sym,String type,boolean buy,long qty,long trigger,long limit,int until,boolean armed) {
  String encode(){return id+","+sym+","+type+","+buy+","+qty+","+trigger+","+limit+","+until+","+armed;}
  static Order parse(String s){String[] v=s.split(",");return new Order(Integer.parseInt(v[0]),v[1],v[2],Boolean.parseBoolean(v[3]),Long.parseLong(v[4]),Long.parseLong(v[5]),Long.parseLong(v[6]),Integer.parseInt(v[7]),Boolean.parseBoolean(v[8]));}
 }
 private record Alert(int id,String sym,long target,boolean above) {
  String encode(){return id+","+sym+","+target+","+above;}
  static Alert parse(String s){String[] v=s.split(",");return new Alert(Integer.parseInt(v[0]),v[1],Long.parseLong(v[2]),Boolean.parseBoolean(v[3]));}
 }
 private static final class State{
  long cash=INITIAL;int step=0,next=1;
  final Map<String,Long> shares=new LinkedHashMap<>(),costs=new LinkedHashMap<>();
  final List<Order> orders=new ArrayList<>();final List<Alert> alerts=new ArrayList<>();final List<String> history=new ArrayList<>();
  State(){for(String s:SYMBOLS){shares.put(s,0L);costs.put(s,0L);}}
  String encode(){StringBuilder b=new StringBuilder().append(cash).append(',').append(step).append(',').append(next).append("\n");for(String s:SYMBOLS)b.append(shares.get(s)).append(',').append(costs.get(s)).append("\n");for(Order o:orders)b.append("O ").append(o.encode()).append("\n");for(Alert a:alerts)b.append("A ").append(a.encode()).append("\n");for(String h:history)b.append("H ").append(h).append("\n");return b.toString();}
  static State decode(String raw){State s=new State();if(raw.isEmpty())return s;String[] rows=raw.split("\n");String[] h=rows[0].split(",");s.cash=Long.parseLong(h[0]);s.step=Integer.parseInt(h[1]);s.next=Integer.parseInt(h[2]);for(int i=0;i<3;i++){String[] p=rows[i+1].split(",");s.shares.put(SYMBOLS.get(i),Long.parseLong(p[0]));s.costs.put(SYMBOLS.get(i),Long.parseLong(p[1]));}for(int i=4;i<rows.length;i++){String row=rows[i];if(row.startsWith("O "))s.orders.add(Order.parse(row.substring(2)));else if(row.startsWith("A "))s.alerts.add(Alert.parse(row.substring(2)));else if(row.startsWith("H "))s.history.add(row.substring(2));}return s;}
 }
 static long base(String s){return switch(s){case "ALPHA"->100;case "BETA"->200;case "GAMMA"->50;default->throw new IllegalArgumentException("가상 종목 ALPHA/BETA/GAMMA만 사용");};}
 static long price(String s,int t){long b=base(s);int[] wave={0,5,-4,12,-8,20,-12,3,-20,8,15,-5};int phase=Math.floorMod(t+(s.equals("ALPHA")?0:s.equals("BETA")?3:6),wave.length);return b+b*wave[phase]/100;}
 static long cap(String s){return base(s)*120/100;}
 static long positive(String s){long n;try{n=Long.parseLong(s);}catch(NumberFormatException ex){throw new IllegalArgumentException("양의 정수를 입력");}if(n<1||n>1000000)throw new IllegalArgumentException("숫자는 1~1000000");return n;}
 static String sym(String s){String x=s.toUpperCase(Locale.ROOT);base(x);return x;}
 static void require(boolean b,String m){if(!b)throw new IllegalArgumentException(m);}
 static long reserved(Order o){return o.buy?o.qty*(o.type.equals("LIMIT")||o.type.equals("STOPLIMIT")?o.limit:cap(o.sym)):0;}
 static long freeCash(State s){long n=s.cash;for(Order o:s.orders)n-=reserved(o);return n;}
 static long freeShares(State s,String sym){long n=s.shares.get(sym);for(Order o:s.orders)if(!o.buy&&o.sym.equals(sym))n-=o.qty;return n;}
 static long equity(State s){long n=s.cash;for(String sym:SYMBOLS)n+=s.shares.get(sym)*price(sym,s.step);return n;}
 static void log(State s,String line){s.history.add("T"+s.step+" "+line);while(s.history.size()>100)s.history.remove(0);}
 static String trade(State s,String sym,boolean buy,long qty){require(qty>0&&qty<=10000,"수량 1~10000");long p=price(sym,s.step),v=p*qty;
  if(buy){require(freeCash(s)>=v,"가용 연습 크레딧 부족");s.cash-=v;s.shares.put(sym,s.shares.get(sym)+qty);s.costs.put(sym,s.costs.get(sym)+v);}
  else{require(freeShares(s,sym)>=qty,"가용 보유 수량 부족");long before=s.shares.get(sym),cost=s.costs.get(sym);s.cash+=v;s.shares.put(sym,before-qty);s.costs.put(sym,before==qty?0:cost-cost*qty/before);}
  String line=(buy?"매수 ":"매도 ")+sym+" "+qty+"주 × "+p+"C = "+v+"C";log(s,line);return line;
 }
 static String portfolio(State s){StringBuilder b=new StringBuilder("가상 시장 T"+s.step+" · 실제 시세 아님\n현금 "+s.cash+"C · 가용 "+freeCash(s)+"C\n");for(String x:SYMBOLS){long q=s.shares.get(x);if(q>0)b.append(x).append(" ").append(q).append("주 · 원가 ").append(s.costs.get(x)).append("C · 평가 ").append(q*price(x,s.step)).append("C\n");}return b.append("총 평가 ").append(equity(s)).append("C · 누적 변화 ").append(equity(s)-INITIAL).append("C").toString();}
 static String tick(State s){
  require(s.step<100000,"연습 세션 최대 단계 도달");s.step++;StringBuilder b=new StringBuilder("가상 시장 T"+s.step+" (실제 시세 아님)\n");
  List<Order> pending=new ArrayList<>(s.orders);
  for(Order o:pending){if(o.until<s.step){s.orders.remove(o);b.append("#").append(o.id).append(" 만료\n");continue;}
   long p=price(o.sym,s.step);boolean armed=o.armed,fill=false;
   switch(o.type){
    case "LIMIT":fill=o.buy?p<=o.limit:p>=o.limit;break;
    case "STOP":fill=o.buy?p>=o.trigger:p<=o.trigger;break;
    case "STOPLIMIT":armed|=o.buy?p>=o.trigger:p<=o.trigger;fill=armed&&(o.buy?p<=o.limit:p>=o.limit);break;
    case "OCO":fill=p>=o.limit||p<=o.trigger;break;
    default:throw new IllegalStateException("unknown order");
   }
   if(fill){s.orders.remove(o);b.append("#").append(o.id).append(" 체결 · ").append(trade(s,o.sym,o.buy,o.qty)).append("\n");}
   else if(armed!=o.armed){s.orders.set(s.orders.indexOf(o),new Order(o.id,o.sym,o.type,o.buy,o.qty,o.trigger,o.limit,o.until,armed));b.append("#").append(o.id).append(" 스탑 발동 · 지정가 대기\n");}
  }
  for(Alert a:new ArrayList<>(s.alerts)){long p=price(a.sym,s.step);if(a.above?p>=a.target:p<=a.target){b.append("알림 #").append(a.id).append(" ").append(a.sym).append(" ").append(p).append("C\n");s.alerts.remove(a);}}
  for(String x:SYMBOLS)b.append(x).append(" ").append(price(x,s.step)).append("C\n");return b.toString();
 }
 String handle(String k,String c,String a){
  String key=k+"paper:v1";State s;
  try{s=State.decode(engine.db.get(key,""));}catch(RuntimeException ex){return "가상 시장 기록 읽기 실패 · 데이터는 덮어쓰지 않음";}
  String[] p=a.isEmpty()?new String[0]:a.split("\\s+");String result;
  try{
   switch(c){
    case "주식":if(a.equals("다음"))result=tick(s);else if(a.equals("초기화 확인")){s=new State();result="가상 시장 초기화 100000C";}else result="가상 시장 연습 · ALPHA/BETA/GAMMA · 실제 시세/포인트/현금과 무관\n!주식 다음 · !조회 ALPHA · !매수 ALPHA 2 · !지정가매수 ALPHA 90 2 · !주문 · !지갑";break;
    case "조회":case "상세":{require(p.length==1,"!"+c+" ALPHA");String x=sym(p[0]);long v=price(x,s.step);result="가상 "+x+" T"+s.step+" · "+v+"C"+(c.equals("상세")?" · 이전 "+price(x,Math.max(0,s.step-1))+"C · 초기 기준 "+base(x)+"C":"");break;}
    case "시장현황":{StringBuilder b=new StringBuilder("가상 시장 T"+s.step+"\n");for(String x:SYMBOLS)b.append(x).append(" ").append(price(x,s.step)).append("C\n");result=b.toString();break;}
    case "매수":case "매도":require(p.length==2,"!"+c+" ALPHA 수량");result=trade(s,sym(p[0]),c.equals("매수"),positive(p[1]));break;
    case "일괄매수":case "일괄매수P":{require(p.length==2,"!"+c+" ALPHA 연습크레딧예산");String x=sym(p[0]);long q=Math.min(10000,Math.min(positive(p[1]),freeCash(s))/price(x,s.step));require(q>0,"예산 부족");result=trade(s,x,true,q)+" · 실제 포인트 미사용";break;}
    case "전량매도":{require(p.length<=1,"!전량매도 [ALPHA]");List<String> syms=p.length==0?SYMBOLS:List.of(sym(p[0]));StringBuilder b=new StringBuilder();for(String x:syms){long q=freeShares(s,x);while(q>0){long amount=Math.min(10000,q);b.append(trade(s,x,false,amount)).append("\n");q-=amount;}}result=b.length()==0?"가용 주식 없음 (예약 주문 확인)":b.toString();break;}
    case "내주식":case "가치":case "포트폴리오":case "손익표":case "지갑":result=portfolio(s);break;
    case "주식랭킹":result="개별 가상 시장 진행 속도가 달라 공정한 순위 비교는 지원하지 않습니다.\n"+portfolio(s);break;
    case "차트":{require(p.length>=1&&p.length<=2,"!차트 ALPHA [단계수 1~30]");String x=sym(p[0]);long n=p.length==2?Math.min(30,positive(p[1])):10;StringBuilder b=new StringBuilder("가상 가격 기록 · "+x+"\n");for(int i=Math.max(0,s.step-(int)n+1);i<=s.step;i++)b.append("T").append(i).append(" ").append(price(x,i)).append("C\n");result=b.toString();break;}
    case "거래내역":{int page=p.length==0?1:(int)positive(p[0]);require(p.length<=1&&page<=10,"페이지 1~10");int end=Math.max(0,s.history.size()-(page-1)*10),start=Math.max(0,end-10);List<String> h=new ArrayList<>(s.history.subList(start,end));Collections.reverse(h);result=h.isEmpty()?"거래내역 없음":String.join("\n",h);break;}
    case "주문":result=s.orders.isEmpty()?"미체결 주문 없음":s.orders.stream().map(o->"#"+o.id+" "+o.type+" "+(o.buy?"매수 ":"매도 ")+o.sym+" "+o.qty+"주 · 발동 "+o.trigger+"C · 지정 "+o.limit+"C · 만료 T"+o.until+(o.armed?" · 발동됨":"")).collect(Collectors.joining("\n"));break;
    case "주문취소":{require(p.length==1,"!주문취소 번호|전체");int n=s.orders.size();if(a.equals("전체"))s.orders.clear();else{int id=(int)positive(a);s.orders.removeIf(o->o.id==id);}result=(n-s.orders.size())+"건 취소 · 가용 "+freeCash(s)+"C";break;}
    case "가격알림":{require(p.length==3,"!가격알림 ALPHA 가격 상승|하락");String x=sym(p[0]);long target=positive(p[1]);require(p[2].equals("상승")||p[2].equals("하락"),"상승/하락 지정");require(s.alerts.size()<20,"알림 최대 20개");int id=s.next++;s.alerts.add(new Alert(id,x,target,p[2].equals("상승")));result="가상 틱 알림 #"+id+" 등록";break;}
    case "가격알림목록":result=s.alerts.isEmpty()?"알림 없음":s.alerts.stream().map(x->"#"+x.id+" "+x.sym+" "+x.target+"C "+(x.above?"이상":"이하")).collect(Collectors.joining("\n"));break;
    case "가격알림취소":{require(p.length==1,"!가격알림취소 번호|전체");int n=s.alerts.size();if(a.equals("전체"))s.alerts.clear();else{int id=(int)positive(a);s.alerts.removeIf(x->x.id==id);}result=(n-s.alerts.size())+"개 알림 취소";break;}
    default:{
     boolean oco=c.equals("익절손절"),sl=c.startsWith("스탑리밋"),stop=c.startsWith("스탑"),buy=c.endsWith("매수");int args=(oco||sl)?4:3;
     require(p.length==args||p.length==args+1,"!"+c+(oco?" ALPHA 수량 익절가 손절가":sl?" ALPHA 발동가 지정가 수량":" ALPHA 가격 수량")+" [당일|30일]");String x=sym(p[0]);long qty=positive(p[oco?1:sl?3:2]);require(qty<=10000,"수량 1~10000");long trigger=oco?positive(p[3]):stop?positive(p[1]):0,limit=oco?positive(p[2]):sl?positive(p[2]):stop?0:positive(p[1]);String duration=p.length==args+1?p[args]:"30일";require(duration.equals("당일")||duration.equals("30일"),"유효 기간: 당일 또는 30일 (가상 틱)");require(!oco||trigger<price(x,s.step)&&limit>price(x,s.step),"손절가 < 현재가 < 익절가");require(s.orders.size()<30,"주문 최대 30개");
     Order o=new Order(s.next,x,oco?"OCO":sl?"STOPLIMIT":stop?"STOP":"LIMIT",buy,qty,trigger,limit,s.step+(duration.equals("당일")?1:30),false);
     require(buy?freeCash(s)>=reserved(o):freeShares(s,x)>=qty,"가용 크레딧/수량 부족");s.next++;s.orders.add(o);result="#"+o.id+" 예약 등록 · !주식 다음으로 가상 체결 확인";break;}
   }
   engine.db.put(key,s.encode());return result;
  }catch(IllegalArgumentException ex){return "입력 오류: "+ex.getMessage();}
 }
}
