package local.dnd;
import android.content.Context;
import android.provider.Settings;
import android.os.SystemClock;
import java.io.*;
import java.nio.channels.FileLock;

// A single record shared by both health processes. Never contains a device id.
final class Flow {
 static final int BAND=1, PHONE=2, CHECK=3, RESET=4;
 static final int ALLOW=0, REFLECTION=1, DUPLICATE=2;
 static int decide(int source,int prev,int state,int wanted,long age){
  if(age<0||source==BAND||source==RESET)return ALLOW;
  // The platform first drops the app rule while the manual rule is still on.
  // Defer an unchanged ON callback until the pending OFF has been verified.
  if(source==PHONE&&prev==BAND&&state==0&&wanted==1&&age<180)return REFLECTION;
  if(wanted!=state)return ALLOW;
  if(prev==BAND&&age<2400)return REFLECTION;
  if(prev==PHONE&&age<(source==CHECK?3100:550))return DUPLICATE;
  return ALLOW;
 }
 static long manual(Context c){
  try{return Settings.Secure.getLong(c.getContentResolver(),"manual_zen_mode_last_update_time",-1L);}catch(Exception e){return -1;}
 }
 static synchronized int record(Context c,int source,int z){
  if(c==null||z<0)return ALLOW;
  try(RandomAccessFile out=new RandomAccessFile(new File(c.getNoBackupFilesDir(),"dnd214-flow.bin"),"rw");
      FileLock lock=out.getChannel().tryLock()){
   if(lock==null)return ALLOW;
   long t=SystemClock.elapsedRealtime();int result=ALLOW;
   if(out.length()==16){
    long time=out.readLong();int prev=out.readInt(),state=out.readInt();
    result=decide(source,prev,state,z,t-time);
   }
   if(result==ALLOW&&source!=CHECK){
    out.seek(0);out.writeLong(t);out.writeInt(source);out.writeInt(z);
   }
   return result;
  }catch(Exception e){return ALLOW;}
 }
}
