package local.dnd;
import android.content.*;
import android.database.ContentObserver;
import android.os.*;
import android.provider.Settings;
import java.lang.reflect.*;
import java.util.*;
import io.github.libxposed.api.*;
public final class Recovery {
 static final String BASE="com.xiaomi.fitness.devicesettings.", Z=BASE+"common.zenmode.ZenModeSyncHelper", S=BASE+"DeviceSettingsSyncer", L=BASE+"DeviceSettingsComponent$initDeviceDataHandler$1";
 static final Handler h=Probe.H;
 static final Set<String> attached=new HashSet<>();
 static XposedModule mod; static ClassLoader loader; static Context app;
 static boolean observing; static int tries,repairs,connected,zenCount,acks,errors;
 static String issue="",last="等待连接事件",did="",ackDid="";
 static long lastZen=-1,lastAck=-1,requested=-1,repaired=-1,changed;
 static Class<?> type(String s)throws Exception{return Class.forName(s,false,loader);}
 static String clock(){return android.text.format.DateFormat.format("HH:mm:ss",System.currentTimeMillis()).toString();}
 static long now(){return SystemClock.elapsedRealtime();}
 static void error(String where,Throwable e){while(e.getCause()!=null&&e.getCause()!=e)e=e.getCause();issue=where+" "+e.getClass().getSimpleName();Journal.write(issue);android.util.Log.w("Dnd21",issue);}
 public static void init(Object module,ClassLoader cl,String name){
  PhoneSync.monitor(module,cl,name);if(!"com.mi.health:device".equals(name)||mod!=null)return;
  try{mod=(XposedModule)module;loader=cl;setup();}catch(Throwable e){error("初始化",e);}
 }
 static void setup(){
  String[] names={L,L,S,S+"$syncZenModeMode$2",S+"$syncZenModeMode$2",Z+"$mZenModeSyncReceiver$1"};
  String[] methods={"onConnectSuccess","onDisconnect","syncZenModeMode","onSuccess","onError","onReceive"};
  for(int i=0;i<names.length;i++){
   String key=methods[i]; if(attached.contains(key))continue;
   try{
    Method found=null;
    for(Method m:type(names[i]).getDeclaredMethods())if(m.getName().equals(key)&&m.getParameterCount()==new int[]{1,1,2,3,3,2}[i]&&!m.isBridge()){found=m;break;}
    if(found==null)throw new NoSuchMethodException();
    final int n=i;
    mod.hook(found).intercept(new XposedInterface.Hooker(){
     public Object intercept(XposedInterface.Chain c)throws Throwable{
      if(n==0)try{BandFirst.mark(PhoneSync.context());}catch(Throwable ignored){}
      Object ret=c.proceed();
      try{
       Object a=c.getArg(n==5?1:0);
       if(n==4&&c.getArg(2) instanceof Integer)Journal.write("读取错误码 "+c.getArg(2));
       String id=a instanceof String?(String)a:"";
       if(n!=5||(a instanceof Intent&&"miui.intent.action.ZEN_RULE_CHANGED".equals(((Intent)a).getAction())))h.post(()->event(n,id));
      }catch(Throwable ignored){}
      return ret;
     }
    });
    attached.add(key);
   }catch(Throwable e){error(key,e);}
  }
  Journal.write("检测点 "+attached.size()+"/6");if(attached.size()==6)issue="";else if(tries++<2)h.postDelayed(Recovery::setup,tries*1500L);
 }
 static void event(int n,String id){
  Journal.write(new String[]{"设备已连接","设备断开","发起设置读取","设置读取成功","设置读取失败","收到勿扰规则事件"}[n]);
  if(n==5){lastZen=now();zenCount++;h.removeCallbacks(fallback);PhoneSync.schedule("规则事件");return;}
  if(id.isEmpty())return;
  if(n==0){
   if(id.equals(did)&&BandFirst.pending)return;
   PhoneSync.cancel();ackDid="";lastAck=-1;did=id;BandFirst.join(id);connected++;last="重连 "+clock();h.removeCallbacks(check);h.postDelayed(check,12000);
  }else if(n==1&&id.equals(did)){
   PhoneSync.cancel();BandFirst.stop();did="";ackDid="";h.removeCallbacks(check);h.removeCallbacks(fallback);last="已断开 "+clock();
  }else if(n==2){requested=now();}
  else if(n==3){acks++;lastAck=now();ackDid=id;last="设置读取成功 "+clock();if(id.equals(did)){h.removeCallbacks(check);}}
  else if(n==4){errors++;last="设置读取失败 "+clock();}
 }
 static String active()throws Exception{
  String pkg="com.xiaomi.fitness.device.manager.export.";
  Class<?> w=type(pkg+"WearableDeviceManager");Field f=w.getField("Companion");
  Object mgr=type(pkg+"DeviceManagerExtKt").getMethod("getInstance",f.getType()).invoke(null,f.get(null));
  if(!Boolean.TRUE.equals(w.getMethod("isConnected").invoke(mgr)))return "";
  Object m=w.getMethod("getCurrentDeviceModel").invoke(mgr);
  if(m==null)return "";
  String id=(String)m.getClass().getMethod("getDid").invoke(m);
  if(id==null||id.isEmpty()||!Boolean.TRUE.equals(mod.getClass().getMethod("j",String.class).invoke(mod,id)))return "";
  return id;
 }
 static final Runnable check=()->{
  try{
   long t=now();
   if(did.isEmpty()||attached.size()<6){Journal.write("跳过补读：无连接或检测点未就绪");return;}
   if(did.equals(ackDid)&&t-lastAck<18000){Journal.write("跳过补读：已有回执");return;}
   if(requested>=0&&t-requested<8000||repaired>=0&&t-repaired<30000){Journal.write("跳过补读：请求冷却中");return;}
   if(app==null||!did.equals(active())){Journal.write("跳过补读：连接、设备或同步条件不符");return;}
   if(!"3.59.2".equals(app.getPackageManager().getPackageInfo("com.mi.health",0).versionName)){issue="版本变化，已暂停补读";Journal.write(issue);return;}
   Class<?> s=type(S);Method m=s.getMethod("syncZenModeMode",String.class,type("kotlin.coroutines.Continuation"));
   repaired=t;
   m.invoke(s.getField("INSTANCE").get(null),did,null);
   Journal.write("已发起重连补读");repairs++;last="重连补读 "+clock();
  }catch(Throwable e){error("重连补读",e);}
 };
 static final Runnable fallback=()->{
  try{
   if(attached.size()<6||lastZen>=changed-1000||now()-changed>10000||active().isEmpty()){Journal.write("跳过补发：已处理、事件过期或同步条件不符");return;}
   Class<?> rule=type(Z);if(!Boolean.TRUE.equals(rule.getMethod("isSupportZenRuleSync",Context.class).invoke(rule.getField("INSTANCE").get(null),app)))return;
   Field f=type(Z).getDeclaredField("mZenModeSyncReceiver");f.setAccessible(true);
   ((BroadcastReceiver)f.get(null)).onReceive(app,new Intent("miui.intent.action.ZEN_RULE_CHANGED"));
   Journal.write("已补发勿扰事件");repairs++;last="补发勿扰事件 "+clock();
  }catch(Throwable e){error("补发",e);}
 };
 static void watch(Context c)throws Exception{
  if(observing||mod==null)return;
  app=c;
  c.getContentResolver().registerContentObserver(Settings.Global.getUriFor("zen_mode"),false,new ContentObserver(h){
   public void onChange(boolean self){changed=now();Journal.write("系统勿扰变化 zen="+Settings.Global.getInt(app.getContentResolver(),"zen_mode",-1));h.removeCallbacks(fallback);PhoneSync.schedule("系统状态变化");if(lastZen<changed-1000)h.postDelayed(fallback,2300);}
  });
  observing=true;Journal.write("系统勿扰监听就绪");
  h.postDelayed(()->{try{if(!did.isEmpty())return;String id=active();if(!id.isEmpty()&&did.isEmpty()){BandFirst.join(id);Journal.write("进程重建后检查连接");did=id;last="启动检查 "+clock();h.postDelayed(check,12000);}}catch(Throwable e){error("启动检查",e);}},4500);
 }
 static String status(){
  return BandFirst.status+"\n设备进程 "+attached.size()+"/6 · "+(observing?"监听中":"监听未就绪")+"\n连接 "+connected+" · 规则事件 "+zenCount+" · 补偿 "+repairs+"\n"+last+" · 成功 "+acks+" / 失败 "+errors+(issue.isEmpty()?"":"\n异常："+issue);
 }
}

