package com.nyx.bot;
import java.util.*;
import java.math.BigDecimal;
public class ProviderTest {
 static int n;static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);n++;}
 public static void main(String[] args){
  check(MiniJson.obj(MiniJson.parse("{\"x\":[1,\"한글\",true,null]}")).containsKey("x"),"parse object");
  String escaped="line\n\"quote\"\\한글";check(MiniJson.str(MiniJson.parse(MiniJson.quote(escaped))).equals(escaped),"quote");
  try{MiniJson.parse("{\"x\":01}");throw new AssertionError("invalid JSON");}catch(IllegalArgumentException expected){n++;}
  check(OptionalServices.asset("비트코인").equals("BTC"),"asset alias");
  try{OptionalServices.asset("BTC&x");throw new AssertionError("invalid asset");}catch(IllegalArgumentException expected){n++;}
  Engine.Memory mem=new Engine.Memory();Engine e=new Engine(mem,new Random(1));
  int[] calls={0};OptionalServices s=new OptionalServices(e,(url,body,timeout)->{
   calls[0]++;
   if(url.contains("geocoding"))return "{\"results\":[{\"name\":\"부산\",\"country\":\"대한민국\",\"latitude\":35.1,\"longitude\":129.1}]}";
   if(url.contains("/v1/forecast"))return "{\"timezone\":\"Asia/Seoul\",\"current\":{\"time\":\"2026-11-29T12:00\",\"temperature_2m\":10,\"apparent_temperature\":8,\"weather_code\":0},\"daily\":{\"time\":[\"2026-11-29\"],\"temperature_2m_max\":[11],\"temperature_2m_min\":[5],\"precipitation_probability_max\":[10],\"weather_code\":[1]}}";
   if(url.contains("air-quality"))return "{\"current\":{\"pm10\":20,\"pm2_5\":10}}";
   if(url.contains("frankfurter"))return "{\"date\":\"2026-11-27\",\"rates\":{\"KRW\":1400}}";
   if(url.contains("KRW-BTC"))return "[{\"market\":\"KRW-BTC\",\"trade_price\":154000000,\"signed_change_rate\":0.01,\"trade_timestamp\":1780000000000}]";
   if(url.contains("KRW-USDT"))return "[{\"market\":\"KRW-USDT\",\"trade_price\":1400}]";
   if(url.contains("BTCUSDT"))return "{\"symbol\":\"BTCUSDT\",\"price\":\"100000.00\"}";
   if(url.contains("127.0.0.1")){check(body.contains("fixture")&&body.contains("안녕"),"AI body");return "{\"message\":{\"content\":\"테스트 응답\"}}";}
   throw new java.io.IOException("unexpected fixture");
  });
  check(s.data("날씨","부산").contains("외부 연동")&&calls[0]==0,"default network off");
  mem.put("desktop.publicData","true");
  check(s.data("날씨","부산").contains("PM2.5 10"),"forecast air parse");
  check(s.data("달러","").contains("1400"),"daily currency");
  check(s.data("코인","BTC").contains("154000000"),"upbit parse");
  check(s.data("바낸","BTC").contains("100000"),"binance parse");
  check(s.data("김프","BTC").contains("10%"),"premium math");
  check(s.data("코인","BAD&ASSET").contains("실패"),"bad symbol");
  check(s.chat("닉스","안녕").contains("미연결"),"default AI off");
  mem.put("desktop.aiModel","fixture");check(s.chat("닉스","안녕").contains("테스트 응답"),"AI fixture");
  String key=e.key("R","u");check(s.local(key,"내코인","추가 BTC").contains("BTC"),"watch add");check(s.local(key,"내코인","").contains("BTC"),"watch get");check(s.local(key,"내코인","삭제 BTC").contains("관심 코인"),"watch remove");
  check(s.local(key,"노래검색","test & song").contains("test+%26+song"),"link encoded");
  Engine test=new Engine(new Engine.Memory(),new Random(2));long t=1780000000000L;
  test.reply("A","one","!한능검 멀티",t);check(test.reply("A","two","2",t+120001)==null,"multi expires");
  System.out.println("PASS "+n+" provider fixture and expiry checks");
 }
}
