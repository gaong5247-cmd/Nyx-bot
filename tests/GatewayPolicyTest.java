package com.nyx.bot;
public class GatewayPolicyTest {
 static int n=0;
 static void ok(boolean condition){if(!condition)throw new AssertionError("check "+n);n++;}
 public static void main(String[] args){
  ok(!GatewayPolicy.allowed("","","room","user"));
  ok(GatewayPolicy.allowed("room\nother","","room","user"));
  ok(!GatewayPolicy.allowed("room","","room-2","user"));
  ok(GatewayPolicy.allowed("room","user","room","user"));
  ok(!GatewayPolicy.allowed("room","user","room","other"));
  ok(!GatewayPolicy.allowed("room","","room",""));
  ok(GatewayPolicy.register("12345678",120000,"!방등록 12345678",1000));
  ok(!GatewayPolicy.register("12345678",120000,"!방등록 12345678",120001));
  ok(!GatewayPolicy.register("12345678",120000,"!방등록 12345679",1000));
  ok(!GatewayPolicy.register("",120000,"!방등록 ",1000));
  ok(GatewayPolicy.terminal(4001)&&GatewayPolicy.terminal(4003)&&GatewayPolicy.terminal(4004)&&!GatewayPolicy.terminal(4009));
  ok(GatewayPolicy.clean("@닉스 !출석").equals("!출석"));
  ok(GatewayPolicy.clean("@다른봇 !출석").equals("@다른봇 !출석"));
  ok(!GatewayPolicy.userAlias("test").contains("test"));
  System.out.println("PASS "+n+" gateway policy checks");
 }
}
