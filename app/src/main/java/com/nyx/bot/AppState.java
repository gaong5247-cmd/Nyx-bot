package com.nyx.bot;
import android.content.*;
import java.util.*;
final class AppState {
 static final Object LOCK=new Object();static Engine engine;
 static SharedPreferences config(Context c){return c.getSharedPreferences("nyx_config",Context.MODE_PRIVATE);}
 static Engine engine(Context c){synchronized(LOCK){if(engine==null){SharedPreferences p=c.getApplicationContext().getSharedPreferences("nyx_data",Context.MODE_PRIVATE);engine=new Engine(new Engine.Store(){
 public String get(String k,String d){return p.getString(k,d);}public void put(String k,String v){p.edit().putString(k,v).apply();}public void remove(String k){p.edit().remove(k).apply();}public Set<String> keys(){return new HashSet<>(p.getAll().keySet());}});}return engine;}}
 static void status(Context c,String s){config(c).edit().putString("status",s).apply();}
}
