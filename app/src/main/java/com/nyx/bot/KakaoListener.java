package com.nyx.bot;
import android.app.*;
import android.os.*;
import android.content.*;
import android.service.notification.*;
import java.util.*;
public final class KakaoListener extends NotificationListenerService {
 private final Map<String,Long> seen=new LinkedHashMap<>();
 private final Map<String,Long> lastReply=new HashMap<>();
 @Override public void onListenerConnected(){super.onListenerConnected();AppState.status(this,"알림 리스너 연결됨");}
 @Override public void onListenerDisconnected(){AppState.status(this,"알림 리스너 연결 끊김");super.onListenerDisconnected();}
 @Override public synchronized void onNotificationPosted(StatusBarNotification sbn){
  if(sbn==null||!"com.kakao.talk".equals(sbn.getPackageName()))return;
  SharedPreferences cfg=AppState.config(this);
  if(!cfg.getBoolean("enabled",false))return;
  Notification n=sbn.getNotification();if(n==null||n.extras==null||(n.flags&Notification.FLAG_GROUP_SUMMARY)!=0||n.actions==null)return;
  Bundle x=n.extras;
  CharSequence title=x.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE);
  if(title==null||title.length()==0)return; // never guess room from sender/title
  String room=title.toString(), shortcut=Build.VERSION.SDK_INT>=26?n.getShortcutId():null;
  String sender=null, message=null;long ts=0;
  Parcelable[] messages=x.getParcelableArray(Notification.EXTRA_MESSAGES);
  if(messages==null||messages.length==0)return;
  List<Notification.MessagingStyle.Message> msgs=Notification.MessagingStyle.Message.getMessagesFromBundleArray(messages);
  if(msgs.isEmpty())return;
  Notification.MessagingStyle.Message m=msgs.get(msgs.size()-1);
  if(m.getText()==null)return;
  if(Build.VERSION.SDK_INT>=28){android.app.Person person=m.getSenderPerson();if(person!=null&&person.getName()!=null)sender=person.getName().toString();}
  else if(m.getSender()!=null)sender=m.getSender().toString();
  if(sender==null||sender.isEmpty())return;
  if(!RoomGate.allows(cfg.getString("rooms",""),room,shortcut,cfg.getString("senders",""),sender))return;
  if(x.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION,false)==false&&shortcut==null)return;
  if(sender.equals(cfg.getString("botSender","")))return;
  message=m.getText().toString();ts=m.getTimestamp();
  long now=System.currentTimeMillis();if(ts<=0||now-ts>120000||ts-now>10000)return;
  Notification.Action reply=null;RemoteInput selected=null;
  for(Notification.Action act:n.actions){String actionTitle=act.title==null?"":act.title.toString();if(act.getSemanticAction()!=Notification.Action.SEMANTIC_ACTION_REPLY&&!actionTitle.equalsIgnoreCase("Reply")&&!actionTitle.equals("답장"))continue;RemoteInput[] ri=act.getRemoteInputs();if(ri==null||act.actionIntent==null)continue;for(RemoteInput r:ri)if(r.getAllowFreeFormInput()){reply=act;selected=r;break;}if(reply!=null)break;}
  if(reply==null)return;
  String identity=room+"|"+(shortcut==null?"":shortcut), fingerprint=Engine.hash(identity+"|"+sender+"|"+ts+"|"+message);
  seen.entrySet().removeIf(e->now-e.getValue()>180000);
  if(seen.containsKey(fingerprint))return;
  seen.put(fingerprint,now);if(seen.size()>1024)seen.remove(seen.keySet().iterator().next());
  if(now-lastReply.getOrDefault(identity,0L)<1500)return;
  try {
   String response=AppState.engine(this).reply(identity,sender,message,now);
   if(response==null||response.isEmpty())return;
   // Re-check the latest allowlist before sending.
   if(!cfg.getBoolean("enabled",false)||!RoomGate.allows(cfg.getString("rooms",""),room,shortcut,cfg.getString("senders",""),sender))return;
   Intent fill=new Intent();Bundle b=new Bundle();b.putCharSequence(selected.getResultKey(),response.substring(0,Math.min(response.length(),1800)));
   RemoteInput.addResultsToIntent(new RemoteInput[]{selected},fill,b);
   reply.actionIntent.send(this,0,fill);
   lastReply.put(identity,now);AppState.status(this,"허용 방에서 답장 요청 성공");
  }catch(Exception e){AppState.status(this,"답장 실패: "+e.getClass().getSimpleName());}
 }
}
