package com.nyx.bot;
import java.util.*;

public final class DesktopEventRouter {
 public enum Origin { OTHER, OWN, BOT }
 public record Event(String id, String room, String sender, String text, Origin origin, long time) {}
 public record Result(String state, String reply) {}
 private final Engine engine;
 private final LinkedHashMap<String,Boolean> seen = new LinkedHashMap<>();
 private String rooms = "", senders = "";
 public DesktopEventRouter(Engine engine){this.engine=Objects.requireNonNull(engine);}
 public synchronized void configure(String roomRules,String senderRules){
  rooms=roomRules==null?"":roomRules;senders=senderRules==null?"":senderRules;
 }
 private static boolean contains(String rules,String value){
  if(value==null||value.isBlank())return false;
  return rules.lines().map(String::strip).filter(s->!s.isEmpty()).anyMatch(value::equals);
 }
 public synchronized Result handle(Event e){
  if(e==null||e.id()==null||e.id().isBlank()||e.id().length()>100||e.room()==null||e.room().length()>100||e.sender()==null||e.sender().length()>100||e.origin()==null||e.text()==null||e.text().length()>2000)return new Result("잘못된 이벤트",null);
  if(e.origin()==Origin.BOT)return new Result("봇 출력 무시",null);
  if(!contains(rooms,e.room()))return new Result("허용되지 않은 방",null);
  if(e.sender().isBlank()||(!senders.isBlank()&&!contains(senders,e.sender())))return new Result("허용되지 않은 발신자",null);
  String key=e.room()+"\u0000"+e.id();
  if(seen.containsKey(key))return new Result("중복 이벤트 무시",null);
  seen.put(key,true);if(seen.size()>4096)seen.remove(seen.keySet().iterator().next());
  String answer=engine.reply(e.room(),e.sender(),e.text(),e.time());
  return new Result(answer==null?"응답 없음":"로컬 처리 완료",answer);
 }
}
