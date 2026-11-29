package com.nyx.bot;
import android.app.Activity;
import android.app.AlertDialog;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
import java.security.SecureRandom;
import java.util.Locale;

public final class MainActivity extends Activity {
 SharedPreferences cfg; EditText token,rooms,users,trial;TextView status,registration,out;Handler handler=new Handler(Looper.getMainLooper());
 final Engine test=new Engine(new Engine.Memory());final Runnable poll=new Runnable(){public void run(){refresh();handler.postDelayed(this,1000);}};
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
 TextView label(String s,int size,int col){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(col);return v;}
 EditText field(String hint,String val,int lines){EditText v=new EditText(this);v.setTextColor(Color.WHITE);v.setHintTextColor(0xffa9b6cf);v.setHint(hint);v.setInputType(lines==1?1:131073);v.setMinLines(lines);v.setText(val);v.setPadding(dp(12),dp(8),dp(12),dp(8));v.setBackgroundColor(0xff25334b);return v;}
 void add(LinearLayout l,View v){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);l.addView(v,p);}
 void button(LinearLayout l,String name,View.OnClickListener fn){Button b=new Button(this);b.setText(name);b.setOnClickListener(fn);add(l,b);}
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);cfg=AppState.config(this);ScrollView sv=new ScrollView(this);LinearLayout page=new LinearLayout(this);page.setOrientation(1);page.setBackgroundColor(0xff11192c);page.setPadding(dp(20),dp(32),dp(20),dp(22));sv.setFillViewport(true);sv.addView(page);setContentView(sv);
  add(page,label("NYX / GATEWAY",30,0xff71e6f3));add(page,label("v0.3.0 · 공식 서버 직접 연결 · 카톡 알림 불필요",14,0xffb8b2ff));
  status=label("",15,Color.WHITE);add(page,status);
  add(page,label("01   봇 연결",20,Color.WHITE));add(page,label("카카오 제휴 승인 및 봇 인증 토큰이 필요합니다. 개인 계정 LOCO 토큰은 지원하지 않습니다.",13,0xffa9b6cf));
  token=field("공식 봇 인증 토큰","",1);token.setInputType(129);token.setSaveEnabled(false);add(page,token);
  button(page,"연결 시작",v->{String value=token.getText().toString().trim();if(value.isEmpty()){toast("토큰을 입력하세요");return;}if(GatewayService.active){toast("기존 연결 먼저 중지");return;}Intent i=new Intent(this,GatewayService.class).putExtra("bot_token",value);try{startForegroundService(i);token.setText("");}catch(Exception e){toast("서비스 시작 실패");}refresh();});
  button(page,"연결 중지",v->{stopService(new Intent(this,GatewayService.class));refresh();});
  add(page,label("02   허용할 채팅방",20,Color.WHITE));add(page,label("방 이름 대신 botGroupKey를 정확히 비교합니다. 아래 등록 코드로 후보를 확인한 뒤 직접 승인하세요.",13,0xffa9b6cf));
  rooms=field("허용 botGroupKey (한 줄에 하나)",cfg.getString("roomKeys",""),3);add(page,rooms);
  users=field("선택: 허용 botUserKey (한 줄에 하나)",cfg.getString("userKeys",""),2);add(page,users);
  button(page,"허용 목록 저장",v->{cfg.edit().putString("roomKeys",rooms.getText().toString()).putString("userKeys",users.getText().toString()).apply();toast("저장 완료");});
  registration=label("",14,0xff71e6f3);add(page,registration);
  button(page,"2분 방 등록 코드 만들기",v->{String nonce=String.format(Locale.ROOT,"%08d",new SecureRandom().nextInt(100000000));cfg.edit().putString("nonce",nonce).putLong("nonceExpires",System.currentTimeMillis()+120000).remove("candidate").remove("candidateUser").apply();refresh();});
  button(page,"후보 방 승인 및 저장",v->{String candidate=cfg.getString("candidate","");if(candidate.isEmpty()){toast("후보 없음");return;}new AlertDialog.Builder(this).setTitle("방 승인").setMessage(candidate+"\n직접 요청한 방이 맞는지 확인하세요.").setNegativeButton("취소",null).setPositiveButton("승인",(d,w)->{String old=rooms.getText().toString().trim();if(!GatewayPolicy.matches(old,candidate))old=old.isEmpty()?candidate:old+"\n"+candidate;rooms.setText(old);cfg.edit().putString("roomKeys",old).remove("candidate").remove("candidateUser").apply();refresh();}).show();});
  button(page,"방 등록 취소",v->{cfg.edit().remove("nonce").remove("nonceExpires").remove("candidate").remove("candidateUser").apply();refresh();});
  add(page,label("03   로컬 코어 테스트",20,Color.WHITE));trial=field("명령어 또는 자연어","닉스야 출석해줘",1);add(page,trial);out=label("",14,Color.WHITE);button(page,"테스트 (카카오 전송 없음)",v->{String r=test.reply("test","tester",trial.getText().toString(),System.currentTimeMillis());out.setText(r==null?"응답 없음":r);});add(page,out);
  button(page,"전체 명령어 상태",v->{StringBuilder s=new StringBuilder();for(String c:Catalog.GROUP.keySet())s.append("!").append(c).append(" · ").append(Catalog.status(c)).append("\n");new AlertDialog.Builder(this).setTitle("등록 "+Catalog.GROUP.size()+"개").setMessage(s).setPositiveButton("닫기",null).show();});
  add(page,label("카카오가 전달하는 봇 호출에만 응답합니다. 카톡 알림 접근 권한을 요청하지 않습니다. Android의 Nyx 서비스 상태 알림은 OS 요구사항입니다. 실제 접속은 승인 토큰으로 확인해야 합니다.",13,0xffa9b6cf));refresh();
 }
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 void refresh(){if(status==null)return;status.setText((GatewayService.active?"서비스 실행 중":"서비스 중지")+"\n"+cfg.getString("status","연결 대기"));String candidate=cfg.getString("candidate","");String nonce=cfg.getString("nonce","");if(!candidate.isEmpty())registration.setText("후보 방: "+candidate+"\n발화자: "+cfg.getString("candidateUser","")+"\n앱에서 승인해야 응답합니다.");else if(!nonce.isEmpty()&&System.currentTimeMillis()<cfg.getLong("nonceExpires",0))registration.setText("대상 방에서 봇을 호출해 다음 문장을 보내세요.\n!방등록 "+nonce);else registration.setText("등록 대기 · 코드 생성 후 봇 호출");}
 @Override protected void onResume(){super.onResume();handler.removeCallbacks(poll);handler.post(poll);}
 @Override protected void onPause(){handler.removeCallbacks(poll);super.onPause();}
}
