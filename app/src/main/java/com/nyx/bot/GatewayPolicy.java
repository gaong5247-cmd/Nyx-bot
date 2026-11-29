package com.nyx.bot;
import java.util.*;
public final class GatewayPolicy {
 public static boolean matches(String rules,String key){
  if(rules==null||key==null||key.isEmpty())return false;
  for(String line:rules.split("\\r?\\n"))if(!line.trim().isEmpty()&&line.trim().equals(key))return true;
  return false;
 }
 public static boolean allowed(String rooms,String senders,String room,String user){
  return matches(rooms,room)&&user!=null&&!user.isEmpty()&&(senders==null||senders.trim().isEmpty()||matches(senders,user));
 }
 public static boolean register(String nonce,long expires,String content,long now){
  return nonce!=null&&nonce.matches("[0-9]{8}")&&now<=expires&&now>=expires-120000&&content!=null&&content.trim().equals("!방등록 "+nonce);
 }
 public static boolean terminal(int closeCode){return closeCode==4001||closeCode==4003||closeCode==4004;}
 public static String clean(String input){
  if(input==null)return "";
  // Only known bot call prefixes; do not reinterpret arbitrary mentions.
  return input.trim().replaceFirst("^@(?:Nyx|닉스|Nyx Gateway)\\s+","");
 }
 public static String userAlias(String key){return "u"+Engine.hash(key).substring(0,16);}
}
