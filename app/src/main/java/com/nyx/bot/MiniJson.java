package com.nyx.bot;
import java.util.*;
import java.math.BigDecimal;

/** Small bounded JSON decoder for fixed service responses; no external dependencies. */
final class MiniJson {
 private final String s;private int p;
 private MiniJson(String s){if(s==null||s.length()>1048576)throw new IllegalArgumentException("JSON length");this.s=s;}
 static Object parse(String s){MiniJson j=new MiniJson(s);Object out=j.value(0);j.ws();if(j.p!=s.length())throw j.err();return out;}
 static Map<?,?> obj(Object x){if(x instanceof Map<?,?> m)return m;throw new IllegalArgumentException("object expected");}
 static List<?> arr(Object x){if(x instanceof List<?> a)return a;throw new IllegalArgumentException("array expected");}
 static String str(Object x){if(x instanceof String s)return s;throw new IllegalArgumentException("string expected");}
 static BigDecimal num(Object x){if(x instanceof BigDecimal d)return d;if(x instanceof String s)return new BigDecimal(s);throw new IllegalArgumentException("number expected");}
 static String quote(String x){StringBuilder b=new StringBuilder("\"");for(int i=0;i<x.length();i++){char c=x.charAt(i);switch(c){case '"'->b.append("\\\"");case '\\'->b.append("\\\\");case '\n'->b.append("\\n");case '\r'->b.append("\\r");case '\t'->b.append("\\t");default->{if(c<32)b.append(String.format(Locale.ROOT,"\\u%04x",(int)c));else b.append(c);}}}return b.append('"').toString();}
 private void ws(){while(p<s.length()&&" \r\n\t".indexOf(s.charAt(p))>=0)p++;}
 private boolean take(char c){ws();if(p<s.length()&&s.charAt(p)==c){p++;return true;}return false;}
 private void expect(char c){if(!take(c))throw err();}
 private IllegalArgumentException err(){return new IllegalArgumentException("invalid JSON at "+p);}
 private Object value(int depth){if(depth>40)throw err();ws();if(p==s.length())throw err();char c=s.charAt(p);
  if(c=='{'){p++;Map<String,Object> m=new LinkedHashMap<>();if(take('}'))return m;do{ws();String k=string();expect(':');m.put(k,value(depth+1));}while(take(','));expect('}');return m;}
  if(c=='['){p++;List<Object> a=new ArrayList<>();if(take(']'))return a;do{a.add(value(depth+1));}while(take(','));expect(']');return a;}
  if(c=='"')return string();
  if(s.startsWith("true",p)){p+=4;return true;}if(s.startsWith("false",p)){p+=5;return false;}if(s.startsWith("null",p)){p+=4;return null;}
  int start=p;while(p<s.length()&&"-+0123456789.eE".indexOf(s.charAt(p))>=0)p++;if(p==start||p-start>128)throw err();String n=s.substring(start,p);if(!n.matches("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?"))throw err();BigDecimal out=new BigDecimal(n);if(Math.abs((long)out.scale())>1000)throw err();return out;
 }
 private String string(){if(p>=s.length()||s.charAt(p++)!='"')throw err();StringBuilder b=new StringBuilder();while(p<s.length()){char c=s.charAt(p++);if(c=='"')return b.toString();if(c<32)throw err();if(c!='\\'){b.append(c);continue;}if(p>=s.length())throw err();char e=s.charAt(p++);switch(e){case '"','\\','/'->b.append(e);case 'b'->b.append('\b');case 'f'->b.append('\f');case 'n'->b.append('\n');case 'r'->b.append('\r');case 't'->b.append('\t');case 'u'->{if(p+4>s.length())throw err();b.append((char)Integer.parseInt(s.substring(p,p+4),16));p+=4;}default->throw err();}}throw err();}
}
