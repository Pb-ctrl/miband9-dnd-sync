package local.dnd;
import android.content.Context;
import java.lang.reflect.*;
import java.io.*;
import android.os.SystemClock;
final class BandFirst {
 static final String PK="com.xiaomi.fitness.device.contact.export.";
 static int generation;
 
 static boolean pending;
 static String status="等待手环状态";
 static Class<?> cls(String s)throws Exception{return Recovery.type(s);}
 static void mark(Context c){mark(c,-2);}
 static void mark(Context c,int value){
  if(c==null)return;
  try(DataOutputStream o=new DataOutputStream(new FileOutputStream(new File(c.getNoBackupFilesDir(),"dnd215.join")))){
   o.writeLong(SystemClock.elapsedRealtime());o.writeInt(value);
  }catch(Exception e){Journal.write("重连标记不可用");}
 }
 static boolean hold(Context c,int mode){
  try(DataInputStream i=new DataInputStream(new FileInputStream(new File(c.getNoBackupFilesDir(),"dnd215.join")))){
   long age=SystemClock.elapsedRealtime()-i.readLong();
   int saved=i.readInt();return age>=0&&(saved==-2?age<12000:age<1250&&mode==saved);
  }catch(Exception ignored){return false;}
 }
 static void stop(){generation++;pending=false;status="已断开";}
 static void join(String id){
  generation++;int g=generation;pending=true;status="重连等待手环";
  mark(Recovery.app);
  Recovery.h.postDelayed(()->query(g,id,0),1300);
 }
 static void query(int g,String id,int attempt){
  if(g!=generation||!pending)return;
  try{
   if(Recovery.app==null||!id.equals(Recovery.active())){if(attempt==0)Recovery.h.postDelayed(()->query(g,id,1),1800);else finish("同步条件未满足");return;}
   Context c=Recovery.app;
   if(!"3.59.2".equals(c.getPackageManager().getPackageInfo("com.mi.health",0).versionName)){finish("版本不匹配");return;}
   Class<?> dc=cls(PK+"DeviceContact"), cb=cls(PK+"OnSyncCallback"), pkt=cls("oyt");
   Field f=dc.getField("Companion");
   Object contact=cls(PK+"DeviceSyncExtKt").getMethod("getInstance",f.getType()).invoke(null,f.get(null));
   Object p=pkt.getConstructor().newInstance();pkt.getField("e").setInt(p,2);pkt.getField("f").setInt(p,22);
   Object listener=Proxy.newProxyInstance(cb.getClassLoader(),new Class<?>[]{cb},(o,m,a)->{
    switch(m.getName()){
     case "hashCode":return System.identityHashCode(o);
     case "equals":return o==a[0];
     case "toString":return "BandQuietRead";
     case "onSuccess":case "onError":
      if(a==null||a.length<3||!id.equals(a[0]))return null;
      if(m.getName().equals("onError"))Recovery.h.post(()->{if(g==generation&&pending)Journal.write("读取手环勿扰失败 "+a[2]);});
      else try{
       Object packet=cls(PK+"SyncResult").getMethod("getPacket").invoke(a[2]);
       Object system=pkt.getMethod("E").invoke(packet);
       Object quiet=cls("shr").getMethod("M").invoke(system);
       int v=cls("xhr").getField("c").getInt(quiet);
       Recovery.h.post(()->apply(g,id,v));
      }catch(Throwable ex){Journal.write("手环状态响应不完整 "+ex.getClass().getSimpleName());}
      return null;
     default:return null;
    }
   });
   Method call=dc.getMethod("call$default",dc,pkt,boolean.class,cb,int.class,int.class,Object.class);
   Journal.write("读取手环实际勿扰 2/22 #"+(attempt+1));
   call.invoke(null,contact,p,true,listener,0,8,null);
   Recovery.h.postDelayed(()->{if(g==generation&&pending){if(attempt==0)query(g,id,1);else finish("手环未返回状态，保留手环");}},3400);
  }catch(Throwable e){Recovery.error("读取手环勿扰",e);finish("读取失败，保留手环");}
 }
 static void finish(String s){pending=false;Recovery.h.removeCallbacks(PhoneSync.send);Recovery.h.removeCallbacks(Recovery.fallback);if(Recovery.app!=null)mark(Recovery.app,PhoneSync.mode(Recovery.app));status=s;Journal.write(s);}
 static void apply(int g,String id,int v){
  if(g!=generation||!pending)return;
  try{
   if(!id.equals(Recovery.active())){finish("设备变化，忽略旧回执");return;}
   if(v!=0&&v!=2){finish("定时或未知模式 "+v+"，保留手环");return;}
   boolean on=v==0;
   finish("手环优先：手环勿扰"+(on?"开":"关"));
   int actual=PhoneSync.mode(Recovery.app);
   if(actual<0||(actual!=0)==on)return;
   Class<?> u=cls(PhoneSync.U);
   u.getMethod("postSetZenMode",boolean.class).invoke(u.getField("INSTANCE").get(null),on);
   Recovery.h.postDelayed(()->{if(g==generation)Journal.write("重连复核 手机 zen="+PhoneSync.mode(Recovery.app));},950);
  }catch(Throwable e){finish("手环状态写入异常");Recovery.error("手环优先",e);}
 }
}
