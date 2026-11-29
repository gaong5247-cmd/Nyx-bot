package com.nyx.bot;

import android.app.*;
import android.content.*;
import android.os.IBinder;
import android.os.Build;
import android.content.pm.ServiceInfo;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.HttpsURLConnection;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import org.json.*;

public final class GatewayService extends Service {
 static final String GATEWAY="wss://bot-gateway.kakao.com/gateway";
 static final String CALLBACK="https://kapi.kakao.com/v1/bot/callback";
 static volatile boolean active;
 private volatile boolean running;
 private volatile String token="";
 private final ScheduledExecutorService loop=Executors.newSingleThreadScheduledExecutor();
 private final ThreadPoolExecutor replies=new ThreadPoolExecutor(1,1,0,TimeUnit.SECONDS,new ArrayBlockingQueue<>(20));
 private final LinkedHashMap<String,Long> seen=new LinkedHashMap<>();
 private WebSocketClient socket;
 private ScheduledFuture<?> heartbeat, deadline, retry;
 private String session="";private long seq=0;private long interval=40000;private boolean hello,ready,waitingAck;private int failures=0;
 private SharedPreferences cfg;
 @Override public IBinder onBind(Intent i){return null;}
 @Override public void onCreate(){super.onCreate();cfg=AppState.config(this);}
 private void status(String s){AppState.status(this,s);}
 private JSONObject frame(int op) throws JSONException{return new JSONObject().put("op",op);}
 @Override public int onStartCommand(Intent i,int flags,int id){
  if(i==null||"stop".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}
  String supplied=i.getStringExtra("bot_token");
  if(supplied==null||supplied.trim().isEmpty()){status("공식 봇 인증 토큰 필요");stopSelf();return START_NOT_STICKY;}
  if(running)return START_NOT_STICKY;
  NotificationManager nm=getSystemService(NotificationManager.class);
  nm.createNotificationChannel(new NotificationChannel("nyx_gateway","Nyx 연결 상태",NotificationManager.IMPORTANCE_LOW));
  PendingIntent open=PendingIntent.getActivity(this,1,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  PendingIntent stop=PendingIntent.getService(this,2,new Intent(this,GatewayService.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  Notification n=new Notification.Builder(this,"nyx_gateway").setContentTitle("Nyx Gateway").setContentText("공식 봇 연결 실행 중").setSmallIcon(com.nyx.bot.gateway.R.drawable.nyx).setOngoing(true).setContentIntent(open).addAction(new Notification.Action.Builder(null,"중지",stop).build()).build();
  if(Build.VERSION.SDK_INT>=34)startForeground(61,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);else startForeground(61,n);
  token=supplied.trim(); i.removeExtra("bot_token");running=true;active=true;status("공식 게이트웨이 연결 시작");loop.execute(this::connect);return START_NOT_STICKY;
 }
 private void enqueue(Runnable r){if(running)try{loop.execute(r);}catch(RejectedExecutionException ignored){}}
 private void cancel(ScheduledFuture<?> f){if(f!=null)f.cancel(false);}
 private void connect(){
  if(!running)return;
  hello=false;ready=false;waitingAck=false;status("서버 연결 중");
  try{
   WebSocketClient ws=new WebSocketClient(URI.create(GATEWAY)){
    @Override public void onOpen(ServerHandshake h){enqueue(()->{if(socket==this)status("TLS 연결 · HELLO 대기");});}
    @Override public void onMessage(String s){enqueue(()->receive(this,s));}
    @Override public void onClose(int code,String reason,boolean remote){enqueue(()->closed(this,code));}
    @Override public void onError(Exception e){enqueue(()->{if(socket==this)status("연결 오류 · 복구 확인 중");});}
   };
   ws.setConnectionLostTimeout(60);socket=ws;
   deadline=loop.schedule(()->{if(socket==ws&&!ready)ws.closeConnection(1006,"handshake timeout");},30,TimeUnit.SECONDS);
   ws.connect();
  }catch(Exception e){status("연결 시작 실패");schedule();}
 }
 private void schedule(){if(!running)return;cancel(retry);long delay=Math.min(60,3L<<Math.min(failures++,4));retry=loop.schedule(this::connect,delay,TimeUnit.SECONDS);}
 private void closed(WebSocketClient ws,int code){
  if(socket!=ws)return;
  cancel(heartbeat);cancel(deadline);socket=null;ready=false;hello=false;
  if(!running)return;
  if(GatewayPolicy.terminal(code)){status("연결 중단: "+code+" (인증/프로토콜/중복 연결 확인)");stopSelf();return;}
  if(code==4009){session="";seq=0;}
  status("연결 종료 "+code+" · 자동 재연결");schedule();
 }
 private void heartbeat(WebSocketClient ws){
  if(socket!=ws||!running||!ready||!ws.isOpen())return;
  if(waitingAck){ws.closeConnection(1006,"heartbeat timeout");return;}
  try{ws.send(frame(1).toString());waitingAck=true;}catch(Exception e){ws.closeConnection(1006,"heartbeat failure");}
 }
 private void becomeReady(WebSocketClient ws){
  ready=true;failures=0;waitingAck=false;cancel(deadline);cancel(heartbeat);
  heartbeat=loop.scheduleAtFixedRate(()->heartbeat(ws),Math.max(1000,interval-1000),Math.max(1000,interval-1000),TimeUnit.MILLISECONDS);
 }
 private void receive(WebSocketClient ws,String raw){
  if(socket!=ws||!running||raw==null||raw.length()>131072)return;
  try{
   JSONObject x=new JSONObject(raw),d=x.optJSONObject("d");int op=x.optInt("op",-1);
   if(op==10&&d!=null&&!hello){
    hello=true;interval=Math.max(3000,Math.min(80000,d.optLong("heartbeat_interval",41250)));
    JSONObject auth=new JSONObject().put("token",token);
    if(!session.isEmpty()){ws.send(frame(6).put("d",auth.put("session_id",session).put("seq",seq)).toString());becomeReady(ws);status("RESUME 요청 · 서버 응답 대기");}
    else ws.send(frame(2).put("d",auth).toString());return;
   }
   if(op==3&&d!=null&&hello){String id=d.optString("session_id","");if(id.isEmpty())return;session=id;seq=0;becomeReady(ws);status("READY · 인증 성공");return;}
   if(op==11&&ready){waitingAck=false;status("연결 유지 · ACK 수신");return;}
   if(op!=0||!ready||d==null)return;
   long s=x.optLong("s",-1);if(s<0)return;seq=Math.max(seq,s);
   if(!"MESSAGE_CREATE".equals(x.optString("t")))return;
   String room=d.optString("botGroupKey",""),user=d.optString("botUserKey",""),msg=GatewayPolicy.clean(d.optString("content","")),cb=d.optString("callbackToken",""),id=d.optString("id","");
   if(room.isEmpty()||user.isEmpty()||msg.isEmpty()||id.isEmpty()||cb.isEmpty())return;
   long now=System.currentTimeMillis();long eventTime;
   try{eventTime=Instant.parse(d.optString("timestamp","")).toEpochMilli();}catch(Exception e){return;}
   if(now-eventTime>240000||eventTime-now>60000)return;
   if(GatewayPolicy.register(cfg.getString("nonce",""),cfg.getLong("nonceExpires",0),msg,now)){
    cfg.edit().remove("nonce").remove("nonceExpires").putString("candidate",room).putString("candidateUser",user).apply();
    status("방 등록 후보 수신 · 앱에서 승인 필요");return;
   }
   if(!GatewayPolicy.allowed(cfg.getString("roomKeys",""),cfg.getString("userKeys",""),room,user))return;
   String fingerprint=Engine.hash(room+":"+id);seen.entrySet().removeIf(e->now-e.getValue()>300000);
   if(seen.containsKey(fingerprint)||replies.getQueue().remainingCapacity()==0)return;
   seen.put(fingerprint,now);if(seen.size()>4096)seen.remove(seen.keySet().iterator().next());
   String out=AppState.engine(this).reply(room,GatewayPolicy.userAlias(user),msg,now);
   if(out==null||out.isEmpty())return;
   replies.execute(()->send(room,user,cb,out,eventTime));
  }catch(Exception e){status("메시지 처리 실패: "+e.getClass().getSimpleName());}
 }
 private void send(String room,String user,String cb,String out,long eventTime){
  if(!running||!GatewayPolicy.allowed(cfg.getString("roomKeys",""),cfg.getString("userKeys",""),room,user)||System.currentTimeMillis()-eventTime>270000)return;
  HttpsURLConnection conn=null;
  try{
   JSONArray outputs=new JSONArray();
   int pos=0;
   while(pos<out.length()&&outputs.length()<3){int end=Math.min(pos+950,out.length());if(end<out.length()&&Character.isHighSurrogate(out.charAt(end-1)))end--;outputs.put(new JSONObject().put("simpleText",new JSONObject().put("text",out.substring(pos,end))));pos=end;}
   JSONObject body=new JSONObject().put("skillResponse",new JSONObject().put("version","2.0").put("template",new JSONObject().put("outputs",outputs)));
   conn=(HttpsURLConnection)new URL(CALLBACK).openConnection();conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(10000);conn.setReadTimeout(10000);conn.setRequestMethod("POST");conn.setDoOutput(true);
   String auth=token;if(!running||auth.isEmpty())return;
   conn.setRequestProperty("Authorization","KakaoAK "+auth);conn.setRequestProperty("X-Bot-Callback-Token",cb);conn.setRequestProperty("Content-Type","application/json; charset=utf-8");
   byte[] bytes=body.toString().getBytes(StandardCharsets.UTF_8);conn.setFixedLengthStreamingMode(bytes.length);
   try(OutputStream os=conn.getOutputStream()){os.write(bytes);}
   int code=conn.getResponseCode();
   if(code>=200&&code<300){ByteArrayOutputStream buf=new ByteArrayOutputStream();try(InputStream in=conn.getInputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1&&buf.size()<65536)buf.write(b,0,n);}JSONObject result=new JSONObject(buf.toString("UTF-8"));status(result.optInt("sendCount",0)>0&&result.optInt("errorCount",0)==0?"카카오 응답 전송 확인":"카카오 응답 결과 확인 필요");}
   else status("콜백 HTTP "+code+" · 전송 확인 실패");
  }catch(Exception e){status("콜백 실패: "+e.getClass().getSimpleName());}finally{if(conn!=null)conn.disconnect();}
 }
 @Override public void onDestroy(){running=false;active=false;token="";try{if(socket!=null)socket.close();}catch(Exception ignored){}loop.shutdownNow();replies.shutdownNow();stopForeground(STOP_FOREGROUND_REMOVE);String old=cfg.getString("status","");if(!old.startsWith("연결 중단"))status("연결 중지");super.onDestroy();}
}
