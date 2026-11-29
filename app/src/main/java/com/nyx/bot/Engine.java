package com.nyx.bot;
import java.util.*;
import java.time.*;
import java.security.*;
import java.nio.charset.StandardCharsets;
public final class Engine {
  public interface Store {String get(String k,String d);void put(String k,String v);void remove(String k);Set<String> keys();}
  public static final class Memory implements Store{
    final Map<String,String> m=new HashMap<>();
    public String get(String k,String d){return m.getOrDefault(k,d);}public void put(String k,String v){m.put(k,v);}public void remove(String k){m.remove(k);}public Set<String> keys(){return new HashSet<>(m.keySet());}
  }
  final Store db; final Random rng; final LocalFeatures features; final OptionalServices services; final Map<String,Long> sessions=new HashMap<>(); final ZoneId zone=ZoneId.of("Asia/Seoul");
  public Engine(Store db){this(db,new Random());} Engine(Store db,Random rng){this.db=db;this.rng=rng;this.features=new LocalFeatures(this);this.services=new OptionalServices(this);}
  static String hash(String s){try{byte[] a=MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));StringBuilder b=new StringBuilder();for(byte x:a)b.append(String.format(Locale.ROOT,"%02x",x&255));return b.toString();}catch(Exception e){throw new IllegalStateException(e);}}
  String key(String r,String u){return hash(r)+":"+hash(u)+":";}
  long num(String k){try{return Long.parseLong(db.get(k,"0"));}catch(Exception e){return 0;}}
  void number(String k,long n){db.put(k,Long.toString(n));}
  void add(String k,long n){number(k,Math.addExact(num(k),n));}
  String date(long now){return Instant.ofEpochMilli(now).atZone(zone).toLocalDate().toString();}
  String text(String v){return v.trim().replaceAll("\\s+"," ");}
  String natural(String a){
    String s=text(a);
    if(s.startsWith("!"))return s;
    if(s.contains("날씨")){String city=s.replace("날씨","").replace("알려줘","").replace("오늘","").replace("어때","").trim();return "!날씨 "+city;}
    if(s.contains("출석")&&(s.contains("횟수")||s.contains("기록")))return "!내출석";
    if(s.contains("출석"))return "!출석";
    if(s.contains("기분")&&s.contains("평균"))return "!일상평균";
    if(s.startsWith("일기 "))return "!"+s;
    if(s.contains("모의주식")||s.contains("모의 주식"))return "!주식";
    if(s.contains("포인트")&&(s.contains("순위")||s.contains("랭킹")))return "!포인트순위";
    if(s.contains("포인트")||s.contains("잔액"))return "!포인트";
    if(s.contains("채팅")&&s.contains("순위"))return "!채팅순위";
    if(s.contains("환율")||s.contains("달러"))return "!달러";
    if(s.contains("비트코인"))return "!코인 BTC";
    if(s.contains("수학")&&(s.contains("문제")||s.contains("퀴즈")))return "!수학";
    if(s.contains("영어")&&(s.contains("문제")||s.contains("퀴즈")))return "!영어";
    if(s.contains("단어")&&(s.contains("시험")||s.contains("퀴즈")))return "!단어시험";
    if(s.contains("한국사")||s.contains("한능검"))return "!한능검";
    if(s.contains("명령어")||s.contains("뭐 할 수")||s.contains("기능"))return "!명령어";
    if(s.contains("기상")||s.contains("일어났"))return "!기상";
    if(s.contains("취침")||s.contains("잘게"))return "!취침";
    String first=s.split(" ",2)[0]; if(Catalog.GROUP.containsKey(first))return "!"+s;
    if(s.matches("^[0-9]{1,6}$"))return "!"+s;
    return "";
  }
  public synchronized String reply(String room,String user,String raw,long now){
    if(room==null||user==null||raw==null||raw.length()>2000)return null;
    features.expire(now);
    String k=key(room,user), s=raw.trim();
    if(db.get(k+"consent","").equals("yes")){add(k+"chat",1);db.put(k+"name",user);}
    if(s.isEmpty())return null;
    String wake=null;for(String w:new String[]{"닉스야","닉스","Nyx","nyx","아리야","엘리야","타리야","아리아나","엘리아나","타리아나"})if(s.equals(w)||s.startsWith(w+" ")||s.startsWith(w+",")){wake=w;break;}
    if(wake!=null){sessions.put(k,now+13000);s=s.substring(wake.length()).replaceFirst("^[ ,]+","").trim();String routed=natural(s);if(routed.isEmpty())return s.isEmpty()?"응, 무슨 일이야?":services.chat(wake,s);s=routed;}
    else if(!s.startsWith("!")&&!s.equals("/ping")){
      if(s.matches("^[0-9]{1,6}$")&&(!db.get(k+"quiz","").isEmpty()||features.hasMulti(room)))s="!"+s;
      else if(sessions.getOrDefault(k,0L)>=now&&sessions.containsKey(k)){String phrase=s;s=natural(s);if(s.isEmpty())return services.aiEnabled()?services.chat("닉스",phrase):null;}
      else return null;
    }
    sessions.entrySet().removeIf(e->e.getValue()<now);
    String input=s.equals("/ping")?"/ping":s.substring(1).trim();if(input.isEmpty())return null;
    String[] p=input.split("\\s+",2);String c=p[0], a=p.length>1?p[1].trim():"";
    if(c.matches("[0-9]{1,6}")&&!Catalog.GROUP.containsKey(c)){String result=answer(k,c);return result!=null?result:features.multiAnswer(room,user,c);}
    if(!Catalog.GROUP.containsKey(c))return "알 수 없는 명령어: !"+c+" · !명령어";
    if(Catalog.PROVIDER.contains(c))return services.data(c,a);
    if(!Catalog.CORE.contains(c))return "!"+c+" · "+Catalog.status(c)+"\n"+(Catalog.DISABLED.contains(c)?"현재 제공하지 않는 기능입니다.":"실제 제공자나 별도 기능 연결 전에는 결과를 생성하지 않습니다.");
    db.put(k+"name",user);
    String provided=services.local(k,c,a);if(provided!=null)return provided;
    String extended=features.handle(room,user,k,c,a,now);if(extended!=null)return extended;
    switch(c){
      case "/ping":case "ping":return "Pong! Nyx V2 로컬 코어";
      case "명령어":case "도움말":case "help":return Catalog.help(a);
      case "업데이트":return "Nyx Windows 0.4.1 · 공개 데이터, 선택형 로컬 AI, 모의시장, 학습, 로컬 게임";
      case "봇상태":case "연결상태":return "Windows 로컬 엔진 동작 중. 실제 카톡/KiwiTalk 연결 없음.";
      case "관리자":case "기능관리":return "방 허용 목록과 자동응답 설정은 Nyx 앱 화면에서만 변경할 수 있습니다.";
      case "아리":case "엘리":case "타리":case "닉스":if(a.equals("리셋")){sessions.remove(k);return "대화 연결 초기화";}return "로컬 명령어 도우미입니다. AI 대화 모델 미연결.";
      case "기억":return "채팅 원문 및 AI 대화 기록을 저장하지 않습니다.";
      case "리셋":sessions.remove(k);return "대화 연결 초기화";
      case "기록동의":db.put(k+"consent",a.equals("켜기")?"yes":"no");return "채팅 횟수 집계 "+(a.equals("켜기")?"켜짐":"꺼짐")+" · !기록동의 켜기";
      case "내기록삭제":db.remove(k+"chat");db.remove(k+"consent");return "내 채팅 횟수 및 집계 동의를 삭제했어요.";
      case "채팅":case "채팅분석":return "내 동의 기반 채팅 횟수: "+num(k+"chat")+"회";
      case "채팅순위":return ranking(room,"chat","채팅 순위");
      case "출석":return reward(k,"att",date(now),100,true);
      case "내출석":return "누적 "+num(k+"attCount")+"일 · 연속 "+num(k+"streak")+"일 · 마지막 "+db.get(k+"att","없음");
      case "출석랭킹":return ranking(room,"attCount","출석 순위");
      case "출석달력":{String month=a.isEmpty()?date(now).substring(0,7):a;if(!month.matches("[0-9]{4}-[0-9]{2}"))return "사용법: !출석달력 2026-11";StringBuilder b=new StringBuilder(month+" 출석\n");for(int d=1;d<=31;d++){String day=month+"-"+String.format(Locale.ROOT,"%02d",d);if(db.get(k+"day:"+day,"").equals("yes"))b.append(d).append("일 ");}return b.toString();}
      case "포인트":case "내포인트":return "💎 "+user+" · "+num(k+"points")+"P";
      case "포인트순위":return ranking(room,"points","포인트 순위");
      case "일급":return reward(k,"daily",date(now),50,false);
      case "민생지원금":{LocalDate d=LocalDate.parse(date(now));return reward(k,"week",d.minusDays(d.getDayOfWeek().getValue()-1).toString(),200,false);}
      case "선물허용":db.put(k+"gift",a.equals("켜기")?"yes":"no");return "선물 수신 "+(a.equals("켜기")?"허용":"거부");
      case "송금":return transfer(room,k,a);
      case "기상":case "취침":db.put(k+c,Instant.ofEpochMilli(now).atZone(zone).toLocalDateTime().toString());return c+" 기록 완료";
      case "루틴":return "기상 "+db.get(k+"기상","미기록")+"\n취침 "+db.get(k+"취침","미기록");
      case "릴레이소설":case "노래추천":{String rk=hash(room)+":shared:"+c;if(a.isEmpty())return db.get(rk,"등록된 문장이 없어요. 명령어 뒤에 내용을 입력하세요.");if(a.length()>200)return "200자 이하로 입력";String old=db.get(rk,"");String combined=old.isEmpty()?a:old+"\n"+a;db.put(rk,combined.length()>2000?combined.substring(combined.length()-2000):combined);return "등록 완료";}
      case "노래추천목록":return db.get(hash(room)+":shared:노래추천","추천곡 없음");
      case "수학":case "영어":case "한능검":case "한국사":case "단어":case "단어시험":case "문법":case "독해":return features.study(room,user,k,c,a,now);
      case "끝말잇기":return wordGame(k,a);
      case "2048":return game(k,a);
      case "자판기":case "자판기목록":return "고정가 굿즈: 1 별 스티커(20P), 2 달 배지(30P), 3 Nyx 카드(50P) · !구매 [번호]";
      case "뽑기":return "확률형 구매 대신 !구매 1 처럼 원하는 굿즈를 선택하세요.";
      case "굿즈":case "내굿즈":return "내 굿즈: "+db.get(k+"goods","없음");
      case "구매":return buy(k,a,false);
      case "포인트상점":return "꾸미기: 1 파란 별(20P), 2 보라 달(30P), 3 금빛 카드(50P) · !꾸미기구매 번호";
      case "꾸미기미리보기":return "1 파란 별 · 2 보라 달 · 3 금빛 카드";
      case "꾸미기구매":return buy(k,a,true);
      case "내꾸미기":return "소장 "+db.get(k+"cos","없음")+" · 장착 "+db.get(k+"equip","없음");
      case "꾸미기장착":if(!has(k+"cos",a))return "보유하지 않은 아이템";db.put(k+"equip",a);return "장착 완료";
      case "꾸미기해제":case "꾸미기전체해제":db.remove(k+"equip");return "장착 해제";
      case "코디저장":if(!a.matches("[1-5]"))return "슬롯 1~5 지정";db.put(k+"outfit:"+a,db.get(k+"equip",""));return "저장 완료";
      case "코디":if(!a.matches("[1-5]"))return "슬롯 1~5 지정";String e=db.get(k+"outfit:"+a,"");if(!e.isEmpty()&&!has(k+"cos",e))return "소장 아이템 없음";db.put(k+"equip",e);return "코디 불러오기 완료";
      case "무기상점":return "무기 강화는 확정 성장 방식 · 1강당 10P";
      case "무기정보":return "나무검 +"+num(k+"weapon")+"강";
      case "무기강화":case "무기강화5":{long cur=num(k+"weapon"), step=c.endsWith("5")?Math.max(0,5-cur):1;if(cur+step>20)return "최대 20강";if(step==0)return "이미 목표 달성";if(num(k+"points")<step*10)return "포인트 부족";add(k+"points",-step*10);add(k+"weapon",step);return "확정 강화 +"+num(k+"weapon")+"강";}
      case "무기판매":{long value=num(k+"weapon")*5;db.remove(k+"weapon");add(k+"points",value);return "판매 "+value+"P";}
      case "트리":return "🎄 내 트리 · "+db.get(k+"tree","기본 장식")+" · !트리꾸미기 [장식]";
      case "트리꾸미기":if(a.isEmpty()||a.length()>30)return "1~30자 장식 이름";db.put(k+"tree",a);return "🎄 장식 완료: "+a;
      case "주식":return "모의 투자 시세·체결 서비스는 아직 미연결. 관심종목 목록은 사용 가능.";
      case "관심종목":return db.get(k+"watch","관심종목 없음");
      case "관심추가":case "관심삭제":return watch(k,c,a);
      case "경고수치":return "방 관리자 경고 데이터와 연결되지 않았습니다.";
      case "mbti":return a.toUpperCase(Locale.ROOT).matches("[IE][NS][TF][JP]")?a.toUpperCase(Locale.ROOT)+" · MBTI는 자기보고식 선호 지표로 개인의 능력이나 궁합을 확정하지 않습니다.":"사용법: !mbti INTP";
      default:return "이 기능은 아직 구현되지 않았습니다.";
    }
  }
  String reward(String k,String id,String period,long value,boolean att){if(db.get(k+id,"").equals(period))return "이미 받았어요.";
    if(att){String prev=db.get(k+id,"");long streak=1;try{if(LocalDate.parse(prev).plusDays(1).toString().equals(period))streak=num(k+"streak")+1;}catch(Exception ignored){}number(k+"streak",streak);add(k+"attCount",1);db.put(k+"day:"+period,"yes");}
    db.put(k+id,period);add(k+"points",value);return "✅ "+value+"P 지급 · 잔액 "+num(k+"points")+"P";
  }
  String ranking(String room,String field,String label){String prefix=hash(room)+":";List<String> keys=new ArrayList<>();for(String x:db.keys())if(x.startsWith(prefix)&&x.endsWith(":"+field)&&num(x)>0)keys.add(x);keys.sort((a,b)->Long.compare(num(b),num(a)));StringBuilder b=new StringBuilder(label+"\n");for(int i=0;i<Math.min(10,keys.size());i++){String x=keys.get(i), p=x.substring(0,x.length()-field.length());b.append(i+1).append(". ").append(db.get(p+"name","익명")).append(" · ").append(num(x)).append("\n");}return keys.isEmpty()?"기록 없음":b.toString();}
  String transfer(String room,String from,String arg){String[] p=arg.split("\\s+",2);if(p.length<2)return "!송금 [금액] [닉네임]";long n;try{n=Long.parseLong(p[0]);}catch(Exception ex){return "금액 오류";}if(n<=0||n>100000||num(from+"points")<n)return "금액 또는 잔액 오류";String to=key(room,p[1].replaceFirst("^@",""));if(to.equals(from)||!db.get(to+"gift","").equals("yes"))return "본인에게 송금하거나 동의하지 않은 상대에게 송금할 수 없습니다.";add(to+"points",n);add(from+"points",-n);return "송금 "+n+"P 완료";}
  boolean has(String k,String value){return Arrays.asList(db.get(k,"").split(",")).contains(value)&&!value.isEmpty();}
  String buy(String k,String a,boolean cos){String bag=k+(cos?"cos":"goods");if(!a.matches("[1-3]"))return "번호 1~3 지정";if(has(bag,a))return "이미 소장";long price=a.equals("1")?20:a.equals("2")?30:50;if(num(k+"points")<price)return "포인트 부족";add(k+"points",-price);String old=db.get(bag,"");db.put(bag,old.isEmpty()?a:old+","+a);if(cos)db.put(k+"equip",a);return "구매 완료 · "+price+"P";}
  String watch(String k,String c,String a){if(a.length()>25||!a.matches("[가-힣A-Za-z0-9. -]+"))return "종목명을 입력";Set<String> v=new LinkedHashSet<>(Arrays.asList(db.get(k+"watch","").split(",")));v.remove("");if(c.equals("관심추가")){if(v.size()>=20)return "최대 20개";v.add(a);}else v.remove(a);db.put(k+"watch",String.join(",",v));return "관심종목: "+String.join(", ",v);}
  String quiz(String k,String c,String a){if(a.contains("멀티")||a.contains("참가")||a.contains("시작")||a.contains("심화")||a.contains("미적")||a.contains("기하"))return "현재 솔로 기본 자체 문제만 지원합니다.";
    String q;int ans;String explanation;
    if(c.equals("수학")){int x=rng.nextInt(15)+1,b=rng.nextInt(10)+1;q="2x + "+b+" = "+(2*x+b)+" 일 때 x는?";ans=x;explanation="양변에서 "+b+"를 빼고 2로 나눕니다.";}
    else if(c.equals("한능검")||c.equals("한국사")){q="훈민정음을 창제한 왕은? 1 태조 2 세종 3 정조 4 광해군";ans=2;explanation="세종은 1443년에 훈민정음을 창제했습니다.";}
    else {String[][] qs={{"abandon의 뜻? 1 포기하다 2 고치다 3 웃다 4 빌리다","1","abandon = 포기하다, 버리다"},{"She ___ a book. 1 readed 2 reads 3 reading 4 reades","2","3인칭 단수 현재형 reads"},{"I am tired. I need to rest. 무엇이 필요한가? 1 공부 2 운동 3 휴식 4 음식","3","rest는 휴식입니다."}};String[] row=qs[rng.nextInt(qs.length)];q=row[0];ans=Integer.parseInt(row[1]);explanation=row[2];}
    db.put(k+"quiz",ans+"|"+explanation);return "📝 "+q+"\n답을 숫자로 입력하세요. (판돈 없음)";
  }
  String answer(String k,String a){String q=db.get(k+"quiz","");if(q.isEmpty())return null;db.remove(k+"quiz");String[] p=q.split("\\|",2);return (p[0].equals(a)?"정답!":"오답. 정답: "+p[0])+"\n"+(p.length>1?p[1]:"");}
  String wordGame(String k,String a){String[] words={"사과","과자","자동차","차표","표범","범인","인형","형제","제비","비누","누나","나무","무지개","개미","미소","소금","금요일","일기","기차","차례"};if(a.equals("시작")||a.isEmpty()){db.put(k+"word","사과");return "끝말잇기(내장 단어 연습) · 사과 · !끝말잇기 과자";}String last=db.get(k+"word","사과");if(!Arrays.asList(words).contains(a)||!a.startsWith(last.substring(last.length()-1))||a.equals(last))return "내장 단어 또는 끝 글자 확인 · "+last;for(String w:words)if(w.startsWith(a.substring(a.length()-1))&&!w.equals(a)&&!w.equals(last)){db.put(k+"word",w);return "Nyx: "+w;}db.remove(k+"word");return "이번 연습은 여기까지!";}
  String game(String k,String arg){int[] grid=new int[16];String saved=db.get(k+"2048","");if(!saved.isEmpty()&&!arg.equals("새판")){String[] t=saved.split(",");if(t.length==16)for(int i=0;i<16;i++)grid[i]=Integer.parseInt(t[i]);}
    if(saved.isEmpty()||arg.equals("새판")){spawn(grid);spawn(grid);}
    else if(Arrays.asList("상","하","좌","우","up","down","left","right").contains(arg)){int[] before=grid.clone();for(int line=0;line<4;line++){int[] ids=new int[4];for(int j=0;j<4;j++){if(arg.equals("좌")||arg.equals("left"))ids[j]=line*4+j;else if(arg.equals("우")||arg.equals("right"))ids[j]=line*4+3-j;else if(arg.equals("상")||arg.equals("up"))ids[j]=j*4+line;else ids[j]=(3-j)*4+line;}List<Integer> v=new ArrayList<>();for(int idx:ids)if(grid[idx]!=0)v.add(grid[idx]);List<Integer> out=new ArrayList<>();for(int j=0;j<v.size();j++){int val=v.get(j);if(j+1<v.size()&&val==v.get(j+1)){val*=2;j++;}out.add(val);}for(int j=0;j<4;j++)grid[ids[j]]=j<out.size()?out.get(j):0;}if(!Arrays.equals(before,grid))spawn(grid);}
    StringJoiner j=new StringJoiner(",");for(int val:grid)j.add(Integer.toString(val));db.put(k+"2048",j.toString());StringBuilder b=new StringBuilder("2048\n");for(int i=0;i<16;i++){b.append(String.format(Locale.ROOT,"%4s",grid[i]==0?"·":grid[i]));if(i%4==3)b.append("\n");}return b+"!2048 상/하/좌/우/새판";}
  void spawn(int[] g){List<Integer> empty=new ArrayList<>();for(int i=0;i<g.length;i++)if(g[i]==0)empty.add(i);if(!empty.isEmpty())g[empty.get(rng.nextInt(empty.size()))]=2;}
}
