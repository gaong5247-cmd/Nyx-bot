package com.nyx.bot;
import java.util.Random;
public class CoreTest {
 static int n=0;
 static void ok(boolean a,String why){if(!a)throw new AssertionError(why);n++;}
 public static void main(String[] args){
  Engine e=new Engine(new Engine.Memory(),new Random(1));long t=1780000000000L;
  ok(Catalog.GROUP.size()>250,"catalog count");
  ok(RoomGate.allows("A\nB","A",null,"","me"),"allowed room");
  ok(!RoomGate.allows("A","AB",null,"","me"),"exact room");
  ok(!RoomGate.allows("","A",null,"","me"),"empty allowlist fails closed");
  ok(RoomGate.allows("A|id","A","id","me","me"),"pinned room");
  ok(!RoomGate.allows("A|id","A","wrong","me","me"),"pinned other room");
  ok(!RoomGate.allows("A","A",null,"me","other"),"sender filter");
  ok(e.reply("A","me","안녕",t)==null,"plain message ignored");
  ok(e.reply("A","me","닉스야 출석해줘",t).contains("100P"),"natural attendance");
  ok(e.reply("A","me","포인트 알려줘",t+5000).contains("100P"),"continuation");
  ok(e.reply("A","other","포인트 알려줘",t+5000)==null,"continuation sender isolated");
  ok(e.reply("B","me","포인트 알려줘",t+5000)==null,"continuation room isolated");
  ok(e.reply("A","me","포인트 알려줘",t+14000)==null,"continuation expiry");
  ok(e.reply("A","me","!출석",t+14000).contains("이미"),"duplicate attendance");
  ok(e.reply("B","me","!포인트",t).contains("0P"),"room balance isolation");
  ok(e.reply("A","me","!송금 10 @other",t).contains("동의"),"transfer opt-in");
  e.reply("A","other","!선물허용 켜기",t);
  ok(e.reply("A","me","!송금 10 @other",t).contains("완료"),"transfer");
  ok(e.reply("A","other","!포인트",t).contains("10P"),"credit");
  ok(e.reply("A","me","!꾸미기구매 1",t).contains("완료"),"purchase");
  ok(e.reply("A","me","!꾸미기구매 1",t).contains("소장"),"duplicate purchase");
  ok(e.reply("A","me","!한능검",t).contains("훈민정음"),"quiz");
  ok(e.reply("A","me","2",t).contains("정답"),"bare quiz answer");
  ok(e.reply("A","me","!2048",t).contains("2048"),"game");
  ok(e.reply("A","me","!슬롯 100",t).contains("비활성"),"nonwager boundary");
  ok(e.reply("A","me","닉스야 부산 날씨 알려줘",t).contains("외부 연동"),"weather routed honestly");
  System.out.println("PASS "+n+" checks; "+Catalog.GROUP.size()+" registered; "+Catalog.CORE.size()+" core command aliases");
 }
}
