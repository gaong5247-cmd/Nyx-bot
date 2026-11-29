package com.nyx.bot;
import java.nio.file.*;

public class DesktopTest {
 static int n;
 static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);n++;}
 static DesktopEventRouter.Event event(String id,String room,String sender,String text,DesktopEventRouter.Origin origin){return new DesktopEventRouter.Event(id,room,sender,text,origin,1780000000000L);}
 public static void main(String[] args)throws Exception{
  var engine=new Engine(new Engine.Memory());var r=new DesktopEventRouter(engine);
  check(r.handle(event("1","A","me","!출석",DesktopEventRouter.Origin.OWN)).reply()==null,"default deny");
  r.configure("A\nB","me");
  check(r.handle(event("1","A2","me","!출석",DesktopEventRouter.Origin.OWN)).reply()==null,"exact room");
  check(r.handle(event("1","A","other","!출석",DesktopEventRouter.Origin.OTHER)).reply()==null,"exact user");
  check(r.handle(event("1","A","me","!출석",DesktopEventRouter.Origin.BOT)).reply()==null,"bot loop");
  check(r.handle(event("1","A","me","닉스야 출석해줘",DesktopEventRouter.Origin.OWN)).reply().contains("100P"),"own natural");
  check(r.handle(event("1","A","me","!출석",DesktopEventRouter.Origin.OWN)).reply()==null,"duplicate");
  check(r.handle(event("2","A","me","포인트 알려줘",DesktopEventRouter.Origin.OWN)).reply().contains("100P"),"followup");
  check(r.handle(event("1","B","me","!포인트",DesktopEventRouter.Origin.OTHER)).reply().contains("0P"),"room isolation");
  r.configure("A","");
  check(r.handle(event("3","A","other","!포인트",DesktopEventRouter.Origin.OTHER)).reply().contains("0P"),"optional sender filter");
  r.configure("","");
  check(r.handle(event("4","A","me","!포인트",DesktopEventRouter.Origin.OWN)).reply()==null,"revocation");
  Path dir=Files.createTempDirectory("nyx-store-test");
  try{Path file=dir.resolve("state");DesktopStore s=new DesktopStore(file);s.put("hello","한글");check(new DesktopStore(file).get("hello","").equals("한글"),"persist");s.remove("hello");check(new DesktopStore(file).get("hello","").isEmpty(),"delete");}
  finally{Files.deleteIfExists(dir.resolve("state"));Files.deleteIfExists(dir);}
  System.out.println("PASS "+n+" desktop checks");
 }
}
