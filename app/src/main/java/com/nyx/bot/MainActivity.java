package com.nyx.bot;
import android.app.Activity;
import android.os.Bundle;
import android.content.*;
import android.provider.Settings;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
public final class MainActivity extends Activity {
 SharedPreferences cfg; EditText rooms,senders,botName,testRoom,testSender,testText; Switch enabled; TextView output,status;
 final Engine sandbox=new Engine(new Engine.Memory());
 int dp(int n){return (int)(getResources().getDisplayMetrics().density*n);}
 TextView text(String s,int size,int color){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);return v;}
 EditText field(String hint,String val,int lines){EditText e=new EditText(this);e.setTextColor(Color.WHITE);e.setHintTextColor(0xffa9b6cf);e.setHint(hint);e.setText(val);e.setMinLines(lines);e.setSingleLine(lines==1);e.setInputType(lines==1?1:131073);e.setPadding(dp(12),dp(8),dp(12),dp(8));e.setBackgroundColor(0xff25334b);return e;}
 void add(LinearLayout l,View v){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);l.addView(v,p);}
 Button button(String s){Button b=new Button(this);b.setText(s);return b;}
 @Override public void onCreate(Bundle state){super.onCreate(state);cfg=AppState.config(this);ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);LinearLayout page=new LinearLayout(this);page.setOrientation(1);page.setPadding(dp(20),dp(26),dp(20),dp(20));page.setBackgroundColor(0xff11192c);scroll.addView(page);setContentView(scroll);
  add(page,text("NYX  /  V2",30,0xff71e6f3));add(page,text("허용된 대화방 전용 · Android 로컬 봇",15,0xffb8b2ff));
  status=text("",14,0xffd3deee);add(page,status);
  add(page,text("01   자동응답 설정",20,Color.WHITE));
  enabled=new Switch(this);enabled.setText("자동응답 활성화");enabled.setTextColor(Color.WHITE);enabled.setChecked(cfg.getBoolean("enabled",false));add(page,enabled);
  add(page,text("허용할 정확한 알림 대화 제목 (한 줄에 하나). 동명이 있는 방은 피하세요. 제목|shortcutID로 제한할 수 있습니다.",13,0xffc0cbe0));
  rooms=field("예: 개발자 모임",cfg.getString("rooms",""),3);add(page,rooms);
  senders=field("선택: 허용 발신자 이름 (한 줄에 하나)",cfg.getString("senders",""),2);add(page,senders);
  botName=field("선택: 봇 계정 표시 이름 (응답 루프 방지)",cfg.getString("botSender",""),1);add(page,botName);
  Button save=button("방 목록 저장");save.setOnClickListener(v->{boolean on=enabled.isChecked()&&!rooms.getText().toString().trim().isEmpty();enabled.setChecked(on);cfg.edit().putString("rooms",rooms.getText().toString()).putString("senders",senders.getText().toString()).putString("botSender",botName.getText().toString().trim()).putBoolean("enabled",on).apply();refresh();Toast.makeText(this,"설정 저장",Toast.LENGTH_SHORT).show();});add(page,save);
  Button permission=button("Android 알림 접근 권한 열기");permission.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));add(page,permission);
  add(page,text("02   로컬 테스트 (카톡에 전송되지 않음)",20,Color.WHITE));
  testRoom=field("테스트 방 제목","개발자 모임",1);add(page,testRoom);testSender=field("테스트 발신자","테스터",1);add(page,testSender);testText=field("닉스야 포인트 알려줘","!출석",1);add(page,testText);
  output=text("테스트 결과 대기 중",15,Color.WHITE);Button run=button("테스트 실행");run.setOnClickListener(v->{String title=testRoom.getText().toString(),sender=testSender.getText().toString();if(!RoomGate.allows(rooms.getText().toString(),title,null,senders.getText().toString(),sender)){output.setText("차단: 허용 목록 불일치 (shortcutID 규칙은 실기기 테스트 필요)");return;}String reply=sandbox.reply(title,sender,testText.getText().toString(),System.currentTimeMillis());output.setText(reply==null?"응답 없음":reply);});add(page,run);add(page,output);
  Button help=button("전체 명령어 상태 보기");help.setOnClickListener(v->{StringBuilder b=new StringBuilder();for(String c:Catalog.GROUP.keySet())b.append("!").append(c).append(" · ").append(Catalog.status(c)).append("\n");new android.app.AlertDialog.Builder(this).setTitle("등록 "+Catalog.GROUP.size()+"개").setMessage(b).setPositiveButton("닫기",null).show();});add(page,help);
  add(page,text("앱에 등록된 기능과 카카오톡 실기기 연동은 별개입니다. 수신 알림에서 대화 제목·발신자·답장 액션을 확인할 수 있을 때만 답장합니다. 자기 계정의 발신 메시지는 감지하지 않습니다.",13,0xffa9b6cf));
  refresh();
 }
 @Override protected void onResume(){super.onResume();if(status!=null)refresh();}
 void refresh(){status.setText((cfg.getBoolean("enabled",false)?"자동응답 ON":"자동응답 OFF")+"\n"+cfg.getString("status","리스너 미확인"));}
}
