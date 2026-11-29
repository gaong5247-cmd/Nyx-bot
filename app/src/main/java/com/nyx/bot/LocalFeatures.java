package com.nyx.bot;
import java.util.*;
import java.time.*;

final class LocalFeatures {
 private final Engine e;
 private final PaperMarket market;
 private final Map<String,Multi> multi=new HashMap<>();
 private record Multi(String host,Question question,long expires){}
 private record Question(String prompt,String answer,String explain){}
 LocalFeatures(Engine e){this.e=e;market=new PaperMarket(e);}
 String get(String k){return e.db.get(k,"");}
 void put(String k,String s){e.db.put(k,s);}
 String list(String k,String fallback){String s=get(k);return s.isEmpty()?fallback:s;}
 String room(String r){return Engine.hash(r)+":shared:";}
 void expire(long now){multi.entrySet().removeIf(x->x.getValue().expires<now);}
 boolean hasMulti(String r){return multi.containsKey(r);}
 String multiAnswer(String r,String u,String answer){Multi m=multi.get(r);if(m==null)return null;if(!m.question.answer.equals(answer))return "오답 · 다른 참가자도 도전 가능";multi.remove(r);return "🏆 "+u+" 정답!\n"+m.question.explain+" · 판돈 없음";}
 String handle(String r,String u,String k,String c,String a,long now){
  multi.entrySet().removeIf(x->x.getValue().expires<now);
  String rk=room(r), day=e.date(now);
  if(PaperMarket.COMMANDS.contains(c))return market.handle(k,c,a);
  switch(c){
   case "출석전체":return e.ranking(r,"attCount","현재 방 출석 순위 (전체 방 통합 없음)");
   case "포인트전체순위":return e.ranking(r,"points","현재 방 포인트 순위 (전체 방 통합 없음)");
   case "기분":case "일상":
    if(a.isEmpty())return "내 기분 점수 입력: !기분 1~5 · 로컬 테스트 기록";
    if(!a.matches("[1-5]"))return "1~5 중 하나를 입력";
    put(k+"mood:"+day,a);return "오늘 점수 "+a+"/5 기록";
   case "일상평균":{long sum=0,n=0;for(String x:e.db.keys())if(x.startsWith(k+"mood:")){sum+=e.num(x);n++;}return n==0?"내 기분 기록 없음":String.format(Locale.ROOT,"내 평균 %.2f/5 (%d일, 자기 기록)",(double)sum/n,n);}
   case "기분삭제":return clearPrefix(k+"mood:")+"개 기분 기록 삭제";
   case "일기":
    if(a.isEmpty()||a.length()>500)return "!일기 [1~500자 테스트 내용] · 평문 로컬 저장, 개인정보 입력 금지";
    put(k+"diary:"+day,a);return "오늘 일기 저장 (같은 날 기록은 교체)";
   case "내일기":return personal(k+"diary:",a);
   case "일기삭제":if(!a.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}|전체"))return "!일기삭제 [YYYY-MM-DD 또는 전체]";if(a.equals("전체"))return clearPrefix(k+"diary:")+"개 삭제";e.db.remove(k+"diary:"+a);return "삭제 완료";
   case "내데이터삭제":if(!a.equals("확인"))return "현재 방의 내 로컬 기록을 모두 삭제하려면 !내데이터삭제 확인";int n=clearPrefix(k);e.sessions.remove(k);return n+"개 개인 기록 삭제 (공유 게시물은 별도 삭제)";
   case "홍보":return board(rk+"board:",k,u,a,"홍보");
   case "홍보삭제":e.db.remove(rk+"board:"+Engine.hash(u));return "내 게시물 삭제";
   case "용돈":case "용돈벌이":return e.reward(k,"allowance",day,20,false);
   case "제안":case "피드백":return board(rk+"feedback:",k,u,a,"제안");
   case "제안목록":return boardList(rk+"feedback:");
   case "트리알림":case "조용모드":case "멘션알림":case "멘션켜기":case "멘션끄기":{String pref=c.startsWith("멘션")?"mention":c;String flag=c.equals("멘션켜기")?"켜기":c.equals("멘션끄기")?"끄기":a;if(flag.isEmpty())flag=get(k+"pref:"+pref).equals("켜기")?"끄기":"켜기";if(!flag.equals("켜기")&&!flag.equals("끄기"))return "!"+c+" 켜기/끄기";put(k+"pref:"+pref,flag);return c+" 설정 "+flag+" (로컬 환경설정만; 카톡 전송 없음)";}
   case "스포일러":return a.isEmpty()?"!스포일러 [내용]":"[스포일러 텍스트 미리보기] "+a+" (실제 가림 기능 없음)";
   case "트리숲":{StringBuilder b=new StringBuilder("현재 방의 공개 장식\n");int count=0;for(String x:e.db.keys())if(x.startsWith(Engine.hash(r)+":")&&x.endsWith(":tree")){String p=x.substring(0,x.length()-4);b.append(e.db.get(p+"name","익명")).append(" · ").append(get(x)).append("\n");if(++count==20)break;}return count==0?"장식된 트리 없음":b.toString();}
   case "트리편지":if(a.isEmpty()||a.length()>200)return "!트리편지 [나에게 쓰는 1~200자 편지]";put(k+"treeLetter:"+day,a);return "나에게 보내는 겨울 편지 저장";
   case "내트리편지":return personal(k+"treeLetter:",a);
   case "꾸미기선물":{String[] p=a.split("\\s+",2);if(p.length!=2||!p[0].matches("[1-3]"))return "!꾸미기선물 번호 @발신자ID";String to=e.key(r,p[1].replaceFirst("^@",""));if(to.equals(k)||!get(to+"gift").equals("yes"))return "상대 선물 수신 동의 필요";String item=p[0];if(e.has(to+"cos",item))return "상대가 이미 소장";long price=item.equals("1")?20:item.equals("2")?30:50;if(e.num(k+"points")<price)return "잔액 부족";String old=get(to+"cos");e.add(k+"points",-price);put(to+"cos",old.isEmpty()?item:old+","+item);return "선물 완료";}
   case "아이템사용":if(!e.has(k+"cos",a))return "!아이템사용 [소장 꾸미기 번호]";put(k+"equip",a);return "아이템 장착 (확률 보조 효과 없음)";
   case "간식":return e.reward(k,"snack",day,0,false).contains("이미")?"오늘 간식은 이미 줬어요.":"Nyx에게 무료 간식 전달!";
   case "곡신청":return board(rk+"songs:",k,u,a,"곡신청");
   case "플래피":case "플래피버드":return flappy(k,a);
   case "아리나이트":return night(k,a);
   case "나이트랭킹":return e.ranking(r,"nightBest","텍스트 나이트 최고 기록");
   case "목요일":return story(k,a);
   case "리듬게임":case "리듬":case "아리리듬":return rhythm(k,a);
   case "리듬랭킹":return e.ranking(r,"rhythmBest","패턴 연습 최고 기록");
   case "마피아":case "투표":case "준비":case "찬성":case "반대":return detective(k,c,a);
   default:return null;
  }
 }
 int clearPrefix(String prefix){int n=0;for(String x:e.db.keys())if(x.startsWith(prefix)){e.db.remove(x);n++;}return n;}
 String personal(String prefix,String a){List<String> keys=new ArrayList<>();for(String x:e.db.keys())if(x.startsWith(prefix))keys.add(x);keys.sort(Collections.reverseOrder());if(!a.isEmpty()){String s=get(prefix+a);return s.isEmpty()?"기록 없음":a+" · "+s;}StringBuilder b=new StringBuilder();for(String x:keys.subList(0,Math.min(10,keys.size())))b.append(x.substring(prefix.length())).append(" · ").append(get(x)).append("\n");return keys.isEmpty()?"기록 없음":b.toString();}
 String board(String prefix,String k,String u,String a,String label){if(a.isEmpty())return boardList(prefix);if(a.length()>180||a.contains("\n"))return "!"+label+" [한 줄 180자 이하]";put(prefix+Engine.hash(u),u+" · "+a);return "현재 방 게시판 등록 (이전 내 게시물 교체)";}
 String boardList(String prefix){StringBuilder b=new StringBuilder();int n=0;List<String> keys=new ArrayList<>(e.db.keys());Collections.sort(keys);for(String x:keys)if(x.startsWith(prefix)){b.append(get(x)).append("\n");if(++n==20)break;}return n==0?"게시물 없음":b.toString();}
 String study(String r,String u,String k,String c,String a,long now){
  if(a.equals("종료")){Multi m=multi.get(r);if(m==null||!m.host.equals(u))return "진행자만 종료 가능";multi.remove(r);return "멀티 종료";}
  boolean isMulti=a.startsWith("멀티");
  if(a.contains("판돈")||a.matches(".*(?:^| )멀티 [0-9]+.*"))return "판돈 없이 !"+c+" 멀티";
  if(a.equals("참가")||a.equals("시작"))return "멀티는 !"+c+" 멀티 즉시 시작, 누구나 답변";
  String mode=isMulti?a.substring(2).trim():a;
  if(!isMulti&&mode.isEmpty())return e.quiz(k,c,a);
  Question q=question(c,mode);
  if(isMulti){Multi old=multi.get(r);if(old!=null)return "이미 진행 중인 방 문제";multi.put(r,new Multi(u,q,now+120000));return "👥 멀티 (2분, 판돈 없음)\n"+q.prompt+"\n정답 숫자를 입력";}
  put(k+"quiz",q.answer+"|"+q.explain);return "📝 "+q.prompt+"\n답을 숫자로 입력";
 }
 Question question(String c,String mode){
  if(c.equals("수학")){
   if(mode.contains("미적")){int n=e.rng.nextInt(8)+2;return new Question("f(x)="+n+"x²의 x=2에서 미분값은?",String.valueOf(n*4),"f'(x)="+(n*2)+"x");}
   if(mode.contains("기하")){int n=e.rng.nextInt(5)+2;return new Question("가로 "+(3*n)+", 세로 "+(4*n)+"인 직사각형의 대각선 길이는?",String.valueOf(5*n),"피타고라스 정리: 3:4:5");}
   if(mode.contains("확통")){int n=e.rng.nextInt(5)+4;return new Question(n+"개의 서로 다른 물건 중 2개를 순서 없이 고르는 경우의 수?",String.valueOf(n*(n-1)/2),"n(n-1)/2");}
   int x=e.rng.nextInt(9)+2,b=e.rng.nextInt(8)+2;return new Question("3(x+"+b+")="+(3*(x+b))+"일 때 x는?",String.valueOf(x),"양변을 3으로 나눈 뒤 "+b+"를 뺍니다.");
  }
  if(c.equals("한능검")||c.equals("한국사"))return new Question("고려를 건국한 인물은? 1 견훤 2 왕건 3 궁예 4 이성계","2","왕건은 918년에 고려를 건국했습니다.");
  return new Question("If I had known, I ___ earlier. 1 arrive 2 would have arrived 3 arriving 4 have arrive","2","과거 사실의 반대 가정은 would have + 과거분사를 씁니다.");
 }
 String flappy(String k,String a){
  String state=get(k+"flap");if(a.equals("시작")||state.isEmpty()){put(k+"flap","1,0,0");return "텍스트 플래피 · 높이 1, 다음 기둥 통과 높이 2 · !플래피 상승/하강/유지";}
  String[] p=state.split(",");int h=Integer.parseInt(p[0]),score=Integer.parseInt(p[1]),turn=Integer.parseInt(p[2]);int target=(turn%3)+2;
  if(a.isEmpty())return "높이 "+h+" · 통과 높이 "+target+" · 점수 "+score;
  if(!Arrays.asList("상승","하강","유지").contains(a))return "!플래피 상승/하강/유지/시작";
  h+=a.equals("상승")?1:a.equals("하강")?-1:0;
  if(h!=target){e.db.remove(k+"flap");return "충돌! 점수 "+score+" · !플래피 시작";}
  score++;e.number(k+"flapBest",Math.max(e.num(k+"flapBest"),score));put(k+"flap",h+","+score+","+(turn+1));return "통과! "+score+"점 · 높이 "+h+" · 다음 통과 높이 "+(((turn+1)%3)+2);
 }
 String night(String k,String a){String s=get(k+"night");if(a.equals("시작")||s.isEmpty()){put(k+"night","1");return "텍스트 나이트: 복도에 발소리. !아리나이트 숨기 / 불켜기 / 문닫기";}
  int n=Integer.parseInt(s);String[] correct={"숨기","불켜기","문닫기"};if(a.isEmpty())return "밤 "+n+" · "+new String[]{"발소리가 다가온다","방 안이 완전히 어둡다","열린 문 뒤로 그림자가 보인다"}[(n-1)%3];
  if(!Arrays.asList(correct).contains(a))return "숨기/불켜기/문닫기 중 선택";
  if(!a.equals(correct[(n-1)%3])){e.db.remove(k+"night");return "이번 탐험 종료 · "+(n-1)+"밤 생존";}
  e.number(k+"nightBest",Math.max(e.num(k+"nightBest"),n));put(k+"night",String.valueOf(n+1));return "생존! "+(n+1)+"번째 밤 · !아리나이트";
 }
 String story(String k,String a){int n=(int)e.num(k+"story");if(a.equals("시작"))n=0;else if(a.equals("1")||a.equals("2")){if(n>=3)return "이야기 종료 · !목요일 시작";n=a.equals("1")?n+1:3;}
  e.number(k+"story",n);return switch(n){case 0->"목요일 저녁, 오래된 편지가 도착했다. 1 열어본다 / 2 내려놓는다 · !목요일 1";case 1->"지도에 작은 별이 표시돼 있다. 1 따라간다 / 2 집에 남는다";case 2->"별 아래에서 잃어버린 노트를 찾았다. 1 가져간다 / 2 돌려놓는다";default->"그날의 이야기는 여기까지. !목요일 시작";};}
 String rhythm(String k,String a){String pattern=get(k+"rhythmPattern");if(a.isEmpty()||a.equals("시작")||pattern.isEmpty()){StringBuilder b=new StringBuilder();String[] keys={"상","하","좌","우"};for(int i=0;i<5;i++)b.append(keys[e.rng.nextInt(4)]);pattern=b.toString();put(k+"rhythmPattern",pattern);return "텍스트 패턴 연습 (음악/타이밍 없음) · "+pattern+" · !리듬 "+pattern;}
  e.db.remove(k+"rhythmPattern");if(!a.replace(" ","").equals(pattern))return "패턴 불일치 · 정답 "+pattern;e.add(k+"rhythmBest",1);return "정확! 누적 성공 "+e.num(k+"rhythmBest");}
 String detective(String k,String c,String a){if(c.equals("마피아")&&(a.isEmpty()||a.equals("시작"))||c.equals("준비")){put(k+"detective","2");return "솔로 추리: 출입 기록에는 8시에 A와 B가 함께 들어왔다. A는 B와 있었다, B는 혼자였다, C는 다른 곳에 있었다고 말한다. 출입 기록과 직접 모순되는 진술은? !투표 [1=A / 2=B / 3=C]";}
  if(c.equals("마피아")&&a.equals("종료")){e.db.remove(k+"detective");return "추리 종료";}
  if(c.equals("투표")){String ans=get(k+"detective");if(ans.isEmpty())return "!마피아 시작";if(!a.matches("[1-3]"))return "!투표 1/2/3";e.db.remove(k+"detective");return ans.equals(a)?"정답! 이 문제의 지정 답은 B입니다.":"지정 답 B. A와 B의 말이 서로 모순됩니다.";}
  return "솔로 추리 게임은 찬반 투표나 다인전 직업을 지원하지 않습니다. !마피아 시작";
 }
}
