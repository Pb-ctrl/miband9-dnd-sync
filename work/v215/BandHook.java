package local.dnd;
import android.app.*;
import android.content.*;
import android.os.*;
import io.github.libxposed.api.*;
final class BandHook {
 static final ThreadLocal<Boolean> fromBand=new ThreadLocal<>();
 static volatile long last;
 static boolean installed;
 static synchronized void install(Object mod,ClassLoader cl){
  if(installed||Build.VERSION.SDK_INT<34)return;
  try{
   XposedModule x=(XposedModule)mod;
   x.hook(cl.loadClass(PhoneSync.U).getDeclaredMethod("postSetZenMode",boolean.class)).intercept(new XposedInterface.Hooker(){
    public Object intercept(XposedInterface.Chain chain)throws Throwable{
     boolean desired=(Boolean)chain.getArg(0);
     try{
      Context ctx=PhoneSync.context();
      if(ctx!=null){
       int mode=PhoneSync.mode(ctx);
       if(mode>=0&&desired==(mode!=0)){
        last=-1;
        Journal.write("手机已一致，忽略重复手环请求 zen="+mode);
        return null;
       }
      }
     }catch(Throwable ignored){}
     Boolean prev=fromBand.get();fromBand.set(desired);
     try{return chain.proceed();}finally{if(prev==null)fromBand.remove();else fromBand.set(prev);}
    }
   });
   x.hook(NotificationManager.class.getMethod("setInterruptionFilter",int.class)).intercept(new XposedInterface.Hooker(){
    public Object intercept(XposedInterface.Chain chain)throws Throwable{
     Boolean on=fromBand.get();int filter=(Integer)chain.getArg(0);
     boolean valid=on!=null&&filter==(on?2:1);
     Context ctx=valid?PhoneSync.context():null;
     if(valid)Flow.record(ctx,Flow.BAND,on?1:0);
     Object ret=chain.proceed();
     try{if(on!=null&&filter==(on?2:1)){
      long t=SystemClock.elapsedRealtime();last=t;
      long stamp=Flow.manual(ctx);Journal.write("手环请求手机勿扰 "+(on?"开":"关"));
      Probe.H.postDelayed(()->verify(t,on,stamp),220);
     }}catch(Throwable ignored){}
     return ret;
    }
   });
   installed=true;Journal.write("反向同步监听就绪");
  }catch(Throwable e){Journal.write("反向监听失败 "+e.getClass().getSimpleName());}
 }
 static void verify(long t,boolean on,long stamp){
  try{
   if(t!=last||SystemClock.elapsedRealtime()-t>3000)return;
   Context c=PhoneSync.context();if(c==null)return;
   int z=PhoneSync.mode(c);
   Journal.write("手环请求后手机 zen="+z);
   if(on||z!=1||!c.getSystemService(NotificationManager.class).isNotificationPolicyAccessGranted())return;
   if(stamp>=0&&Flow.manual(c)!=stamp){Journal.write("手机有更新操作，取消旧关闭");return;}
   Intent i=new Intent(BandReceiver.ACTION).setClassName(BandReceiver.LOCAL,"local.dnd.BandReceiver").putExtra("at",t).putExtra("stamp",stamp).addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
   c.sendOrderedBroadcast(i,null,BroadcastOptions.makeBasic().setShareIdentityEnabled(true).toBundle(),new BroadcastReceiver(){
    public void onReceive(Context ctx,Intent i){
     Journal.write("反向同步 "+(getResultData()==null?"未收到回执":getResultData()));
     Probe.H.postDelayed(()->Journal.write("反向同步复核 zen="+PhoneSync.mode(c)),400);
    }
   },Probe.H,0,null,null);
  }catch(Throwable e){Journal.write("反向请求异常 "+e.getClass().getSimpleName());}
 }
}
