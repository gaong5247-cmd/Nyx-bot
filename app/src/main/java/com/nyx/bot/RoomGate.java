package com.nyx.bot;
import java.util.*;
public final class RoomGate {
  public static boolean allows(String rules,String title,String shortcut,String senderRules,String sender){
    if(title==null||title.trim().isEmpty()||sender==null||sender.trim().isEmpty())return false;
    boolean room=false;
    for(String raw:rules.split("\\r?\\n")){
      String s=raw.trim();if(s.isEmpty())continue;
      int bar=s.indexOf('|');
      if(bar<0)room|=s.equals(title);
      else room|=s.substring(0,bar).trim().equals(title)&&shortcut!=null&&!shortcut.isEmpty()&&s.substring(bar+1).trim().equals(shortcut);
    }
    if(!room)return false;
    if(senderRules.trim().isEmpty())return true;
    for(String s:senderRules.split("\\r?\\n"))if(!s.trim().isEmpty()&&s.trim().equals(sender))return true;
    return false;
  }
}
