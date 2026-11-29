package com.nyx.bot;
import java.util.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.io.*;
import java.math.*;
import java.time.*;

final class OptionalServices {
 private final Engine e;
 private final Transport http;
 private final LinkedHashMap<String,Cached> cache=new LinkedHashMap<>();
 interface Transport {String request(String url,String body,int timeout)throws IOException;}
 private record Cached(String text,long expires){}
 OptionalServices(Engine e){this(e,OptionalServices::request);}
 OptionalServices(Engine e,Transport http){this.e=e;this.http=http;}
 static String request(String url,String body,int timeout)throws IOException{
  URI uri=URI.create(url);
  Set<String> hosts=Set.of("geocoding-api.open-meteo.com","api.open-meteo.com","air-quality-api.open-meteo.com","api.frankfurter.dev","api.upbit.com","data-api.binance.vision");
  boolean local="http".equals(uri.getScheme())&&"127.0.0.1".equals(uri.getHost())&&uri.getPort()==11434&&"/api/chat".equals(uri.getPath());
  if(!local&&!("https".equals(uri.getScheme())&&hosts.contains(uri.getHost())&&uri.getPort()==-1))throw new IOException("provider not permitted");
  if(uri.getUserInfo()!=null||uri.getFragment()!=null||(!local&&body!=null))throw new IOException("invalid request");
  HttpURLConnection c=(HttpURLConnection)uri.toURL().openConnection(Proxy.NO_PROXY);
  try{c.setInstanceFollowRedirects(false);c.setConnectTimeout(4000);c.setReadTimeout(timeout);c.setRequestProperty("Accept","application/json");c.setRequestProperty("User-Agent","Nyx-Local-Preview/0.4.1");
   if(body!=null){c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");byte[] bytes=body.getBytes(StandardCharsets.UTF_8);c.setFixedLengthStreamingMode(bytes.length);try(OutputStream out=c.getOutputStream()){out.write(bytes);}}
   int status=c.getResponseCode();if(status!=200)throw new IOException("HTTP "+status);try(InputStream in=c.getInputStream()){byte[] bytes=in.readNBytes(1048577);if(bytes.length>1048576)throw new IOException("response too large");return new String(bytes,StandardCharsets.UTF_8);}
  }finally{c.disconnect();}
 }
 static String url(String s){return URLEncoder.encode(s,StandardCharsets.UTF_8);}
 boolean publicEnabled(){return "true".equals(e.db.get("desktop.publicData","false"));}
 boolean aiEnabled(){return e.db.get("desktop.aiModel","").matches("[A-Za-z0-9_.:/-]{1,100}");}
 private Object get(String url,long ttl)throws IOException{long now=System.currentTimeMillis();Cached c=cache.get(url);if(c!=null&&c.expires>now)return MiniJson.parse(c.text);String body=http.request(url,null,5000);Object value=MiniJson.parse(body);cache.put(url,new Cached(body,now+ttl));if(cache.size()>64)cache.remove(cache.keySet().iterator().next());return value;}
 static Map<?,?> object(Object x){return MiniJson.obj(x);}
 static BigDecimal number(Map<?,?> m,String k){return MiniJson.num(m.get(k));}
 static String label(Map<?,?> m,String k){Object v=m.get(k);return v instanceof String s?s:"";}
 static String fmt(BigDecimal v,int scale){return v.setScale(scale,RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();}
 static String asset(String raw){String a=raw.strip().toUpperCase(Locale.ROOT);if(a.isEmpty()||a.equals("비트코인"))a="BTC";if(a.equals("이더리움"))a="ETH";if(a.equals("리플"))a="XRP";if(a.equals("솔라나"))a="SOL";if(a.endsWith("USDT")&&a.length()>4)a=a.substring(0,a.length()-4);if(!a.matches("[A-Z0-9]{2,12}")||a.equals("USDT"))throw new IllegalArgumentException("asset");return a;}
 String data(String c,String a){
  if(!publicEnabled())return "!"+c+" · 외부 연동 필요 · Windows 외부 데이터 설정에서 직접 활성화하세요.";
  try{return switch(c){case "날씨"->weather(a);case "달러"->fx();case "코인"->upbit(asset(a));case "바낸"->binance(asset(a));case "김프"->premium(asset(a));default->"외부 기능 미연결";};}
  catch(Exception ex){return "공개 데이터 조회 실패 ("+ex.getClass().getSimpleName()+") · 도시/종목, 네트워크 또는 제공자 상태를 확인하세요. 추정값을 만들지 않습니다.";}
 }
 static String weatherCode(int code){if(code==0)return "맑음";if(code<=3)return "구름";if(code==45||code==48)return "안개";if(code>=95)return "뇌우";if(code>=71&&code<=77||code==85||code==86)return "눈";if(code>=51&&code<=67||code>=80&&code<=82)return "비";return "기상 코드 "+code;}
 String weather(String a)throws IOException{
  String city=a.isBlank()?"서울":a.strip();if(!city.matches("[\\p{L} .,-]{1,50}"))throw new IllegalArgumentException("city");
  String lookup=Map.of("서울","Seoul","부산","Busan","대전","Daejeon","제주","Jeju","대구","Daegu","인천","Incheon","광주","Gwangju","울산","Ulsan","수원","Suwon").getOrDefault(city,city);
  Map<?,?> geo=object(get("https://geocoding-api.open-meteo.com/v1/search?name="+url(lookup)+"&count=1&language=ko&format=json",86400000));
  if(geo.get("results")==null)return "해당 도시를 찾지 못했습니다. 도시명을 입력하세요.";
  List<?> matches=MiniJson.arr(geo.get("results"));if(matches.isEmpty())return "해당 도시를 찾지 못했습니다.";
  Map<?,?> loc=object(matches.get(0));String lat=number(loc,"latitude").toPlainString(),lon=number(loc,"longitude").toPlainString();
  String coordinates="latitude="+lat+"&longitude="+lon;
  Map<?,?> f=object(get("https://api.open-meteo.com/v1/forecast?"+coordinates+"&current=temperature_2m,apparent_temperature,weather_code&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max&forecast_days=3&timezone=auto",300000));
  Map<?,?> curr=object(f.get("current")),daily=object(f.get("daily"));
  List<?> times=MiniJson.arr(daily.get("time")),max=MiniJson.arr(daily.get("temperature_2m_max")),min=MiniJson.arr(daily.get("temperature_2m_min")),rain=MiniJson.arr(daily.get("precipitation_probability_max")),codes=MiniJson.arr(daily.get("weather_code"));
  StringBuilder b=new StringBuilder("Open-Meteo 모델 예보 · "+label(loc,"name")+" / "+label(loc,"admin1")+" / "+label(loc,"country")+"\n기준 "+label(curr,"time")+" ("+label(f,"timezone")+")\n"+weatherCode(number(curr,"weather_code").intValue())+" "+fmt(number(curr,"temperature_2m"),1)+"°C · 체감 "+fmt(number(curr,"apparent_temperature"),1)+"°C\n");
  for(int i=0;i<Math.min(3,times.size());i++)b.append(times.get(i)).append(" · ").append(weatherCode(MiniJson.num(codes.get(i)).intValue())).append(" ").append(min.get(i)).append("~").append(max.get(i)).append("°C · 강수확률 ").append(rain.get(i)==null?"자료 없음":rain.get(i)+"%").append("\n");
  try{Map<?,?> air=object(get("https://air-quality-api.open-meteo.com/v1/air-quality?"+coordinates+"&current=pm10,pm2_5&timezone=auto",300000));Map<?,?> ac=object(air.get("current"));b.append("대기 모델: PM10 ").append(fmt(number(ac,"pm10"),1)).append(" · PM2.5 ").append(fmt(number(ac,"pm2_5"),1)).append(" µg/m³ (CAMS / Open-Meteo)");}catch(Exception ex){b.append("대기 자료 조회 불가");}
  return b.toString();
 }
 String fx()throws IOException{Map<?,?> m=object(get("https://api.frankfurter.dev/v1/latest?base=USD&symbols=KRW",600000));return "USD 1 = "+fmt(number(object(m.get("rates")),"KRW"),2)+" KRW · 기준일 "+label(m,"date")+" · Frankfurter 일별 기준환율 (실시간 아님)";}
 Map<?,?> up(String a)throws IOException{List<?> m=MiniJson.arr(get("https://api.upbit.com/v1/ticker?markets=KRW-"+a,15000));if(m.size()!=1)throw new IllegalArgumentException("ticker");Map<?,?> row=object(m.get(0));if(!("KRW-"+a).equals(label(row,"market")))throw new IllegalArgumentException("ticker mismatch");return row;}
 Map<?,?> bn(String a)throws IOException{Map<?,?> m=object(get("https://data-api.binance.vision/api/v3/ticker/price?symbol="+a+"USDT",15000));if(!(a+"USDT").equals(label(m,"symbol")))throw new IllegalArgumentException("ticker mismatch");return m;}
 String upbit(String a)throws IOException{Map<?,?> m=up(a);return "Upbit KRW-"+a+" · "+fmt(number(m,"trade_price"),8)+"원 · 전일 대비 "+fmt(number(m,"signed_change_rate").multiply(BigDecimal.valueOf(100)),2)+"%\n최근 체결 "+Instant.ofEpochMilli(number(m,"trade_timestamp").longValueExact())+" UTC · 시세 정보만";}
 String binance(String a)throws IOException{return "Binance "+a+"/USDT · "+fmt(number(bn(a),"price"),8)+" USDT · 최근 조회 스냅샷 (최대 15초 캐시)";}
 String premium(String a)throws IOException{BigDecimal domestic=number(up(a),"trade_price"),international=number(bn(a),"price"),usdt=number(up("USDT"),"trade_price");BigDecimal ref=international.multiply(usdt);if(ref.signum()<=0)throw new IllegalArgumentException("price");return a+" 국내/해외 USDT 환산 가격차 "+fmt(domestic.divide(ref,8,RoundingMode.HALF_UP).subtract(BigDecimal.ONE).multiply(BigDecimal.valueOf(100)),2)+"%\nUpbit KRW "+fmt(domestic,8)+" / Binance USDT 환산 "+fmt(ref,8)+"원 · USDT/KRW 환산 비교, 동시 체결 또는 일반 달러 기준 김프 아님.";}
 String local(String k,String c,String a){
  if(Set.of("아리","엘리","타리","닉스").contains(c)&&!a.isEmpty()&&!a.equals("기억")&&!a.equals("리셋"))return chat(c,a);
  if(c.equals("내코인")){
   Set<String> names=new LinkedHashSet<>(Arrays.asList(e.db.get(k+"coins","").split(",")));names.remove("");
   if(a.isEmpty())return names.isEmpty()?"관심 코인 없음 · !내코인 추가 BTC":"로컬 관심 코인 (실제 보유 아님): "+String.join(", ",names);
   String[] p=a.split("\\s+",2);if(p.length!=2||!Set.of("추가","삭제").contains(p[0]))return "!내코인 추가/삭제 BTC";try{String v=asset(p[1]);if(p[0].equals("추가")){if(names.size()>=20&&!names.contains(v))return "최대 20개";names.add(v);}else names.remove(v);e.db.put(k+"coins",String.join(",",names));return "관심 코인: "+String.join(", ",names);}catch(Exception ex){return "코인 기호 오류";}
  }
  if(c.equals("노래검색")||c.equals("노래가사")){if(a.isBlank()||a.length()>100)return "!"+c+" [곡 이름]";String q=url(a+(c.equals("노래가사")?" lyrics":""));return "검색 링크 (재생/가사 본문 제공 없음)\n"+(c.equals("노래검색")?"https://www.youtube.com/results?search_query=":"https://www.google.com/search?q=")+q;}
  return null;
 }
 String chat(String persona,String prompt){
  if(!aiEnabled())return "로컬 AI 모델 미연결 · 외부 데이터 / AI 탭에서 PC에 설치된 Ollama 모델을 설정하세요.";
  if(prompt.length()>1000)return "AI 입력은 1000자 이하";
  String model=e.db.get("desktop.aiModel","");String role=persona.startsWith("엘")?"정확하고 진지하게 설명하는":persona.startsWith("타")?"가벼운 재치를 쓰는":"친절하고 간결한";
  String body="{\"model\":"+MiniJson.quote(model)+",\"stream\":false,\"messages\":[{\"role\":\"system\",\"content\":"+MiniJson.quote("너는 "+role+" 한국어 로컬 도우미 Nyx다. 실행 권한이나 외부 도구가 없다. 개인정보 요청을 피하고 모르면 모른다고 말한다.")+"},{\"role\":\"user\",\"content\":"+MiniJson.quote(prompt)+"}],\"options\":{\"num_predict\":384}}";
  try{Map<?,?> m=object(MiniJson.parse(http.request("http://127.0.0.1:11434/api/chat",body,45000)));String answer=MiniJson.str(object(m.get("message")).get("content")).strip();if(answer.isEmpty())return "로컬 AI 빈 응답";return "[로컬 AI · "+model+"] "+answer.substring(0,Math.min(1600,answer.length()));}catch(Exception ex){return "로컬 AI 응답 실패 · 설치된 모델 이름과 Ollama 실행 상태를 확인하세요.";}
 }
}
