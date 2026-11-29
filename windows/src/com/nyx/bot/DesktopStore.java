package com.nyx.bot;
import java.io.*;
import java.nio.file.*;
import java.util.*;

final class DesktopStore implements Engine.Store {
 private final Path file; private final Properties data=new Properties();
 DesktopStore(Path file)throws IOException{
  this.file=file;Files.createDirectories(file.toAbsolutePath().getParent());
  if(Files.exists(file))try(InputStream in=Files.newInputStream(file)){data.load(in);}
 }
 public synchronized String get(String k,String d){return data.getProperty(k,d);}
 public synchronized void put(String k,String v){data.setProperty(k,v);save();}
 public synchronized void remove(String k){data.remove(k);save();}
 public synchronized Set<String> keys(){return new HashSet<>(data.stringPropertyNames());}
 private void save(){
  Path tmp=null;
  try {
   tmp=Files.createTempFile(file.toAbsolutePath().getParent(),"nyx-",".tmp");
   try(OutputStream out=Files.newOutputStream(tmp)){data.store(out,"Nyx local simulation only");}
   try{Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
   catch(AtomicMoveNotSupportedException ex){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}
  }catch(IOException ex){throw new UncheckedIOException(ex);}
  finally{if(tmp!=null)try{Files.deleteIfExists(tmp);}catch(IOException ignored){}}
 }
}
