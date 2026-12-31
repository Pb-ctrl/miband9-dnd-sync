package local.dnd;
import android.content.*;
import android.provider.Settings;
import java.io.*;
import java.lang.reflect.*;
import io.github.libxposed.api.*;
final class PhoneSync {
 static final String U=Recovery.BASE+"utils.ZenUtils";
 static volatile int epoch;
 
 
 
 static String cause="";
 static Context context(){try{return (Context)Class.forName("x").getMethod("h").invoke(null);}catch(Throwable e){return null;}}
 static int mode(Context c){return Settings.Global.getInt(c.getContentResolver(),"zen_mode",-1);}
 static void monitor(Object owner,ClassLoader cl,String name){
  if(!"com.mi.health".equals(name)&&!"com.mi.health:device".equals(name))return;
  try{
   BandHook.install(owner,cl);
   Method m=cl.loadClass(U+"$postSyncZenMode$2").getDeclaredMethod("invokeSuspend",Object.class);
   ((XposedModule)owner).hook(m).intercept(new XposedInterface.Hooker(){
    public Object intercept(XposedInterface.Chain chain)throws Throwable{
     try{
      Context ctx=context();
      if(ctx!=null){
       int mode=mode(ctx);
       if(mode>=0&&"3.59.2".equals(ctx.getPackageManager().getPackageInfo("com.mi.health",0).versionName)){
        boolean joining=BandFirst.hold(ctx,mode);int decision=joining?Flow.REFLECTION:Flow.record(ctx,Flow.PHONE,mode);
        if(decision!=Flow.ALLOW){
         Field prev=cl.loadClass(U).getDeclaredField("preValue");prev.setAccessible(true);
         prev.setBoolean(null,mode!=0);
         Journal.write((joining?"重连保护，暂停下发":decision==Flow.REFLECTION?"手环发起，不回传":"合并双进程重复发送")+" zen="+mode);
         return cl.loadClass("kotlin.Unit").getField("INSTANCE").get(null);
        }
       }
      }
     }catch(Throwable ignored){}
     Object result;
     try{result=chain.proceed();}catch(Throwable e){Flow.record(context(),Flow.RESET,0);throw e;}
     try{
      Context c=context();if(c!=null){
       int z=mode(c);
       Journal.write("普通勿扰发送代码已完成 zen="+z);
       
      }
     }catch(Throwable ignored){}
     return result;
    }
   });
  }catch(Throwable e){Journal.write("普通同步监测失败 "+e.getClass().getSimpleName());}
 }
 static void schedule(String why){
  cause=why;Recovery.h.removeCallbacks(send);Recovery.h.postDelayed(send,1200);
 }
 static void cancel(){Recovery.h.removeCallbacks(send);epoch++;Flow.record(Recovery.app,Flow.RESET,0);}
 static final Runnable send=()->{
  try{
   Context c=Recovery.app;if(c==null)return;
   if(!"3.59.2".equals(c.getPackageManager().getPackageInfo("com.mi.health",0).versionName))return;
   String id=Recovery.active();
   if(id.isEmpty()||(!Recovery.did.isEmpty()&&!id.equals(Recovery.did))){Journal.write("普通同步跳过：未连接、同步关闭或无授权");return;}
   Class<?> z=Recovery.type(Recovery.Z);
   if(Boolean.TRUE.equals(z.getMethod("isSupportZenRuleSync",Context.class).invoke(z.getField("INSTANCE").get(null),c)))return;
   int v=mode(c);if(v<0)return;
   int session=epoch;
   if(BandFirst.hold(c,v)||Flow.record(c,Flow.CHECK,v)!=Flow.ALLOW){
    Journal.write("普通同步去重 zen="+v);return;
   }
   Class<?> task=Recovery.type(U+"$postSyncZenMode$2");
   Constructor<?> init=task.getDeclaredConstructor(Recovery.type("kotlin.coroutines.Continuation"));init.setAccessible(true);
   Method run=task.getDeclaredMethod("invokeSuspend",Object.class);run.setAccessible(true);
   Object unit=Recovery.type("kotlin.Unit").getField("INSTANCE").get(null);
   Journal.write(cause+"：规则同步不支持，改用普通勿扰 zen="+v);
   new Thread(()->{
    try{
     if(session==epoch&&!BandFirst.hold(c,v)&&mode(c)==v&&id.equals(Recovery.active()))run.invoke(init.newInstance(new Object[]{null}),unit);
    }catch(Throwable ex){Recovery.h.post(()->Recovery.error("发送",ex));}
   },"DndOnce").start();
   Recovery.repairs++;Recovery.last="普通同步已请求 "+Recovery.clock();
  }catch(Throwable e){Recovery.error("普通同步",e);}
 };
}
