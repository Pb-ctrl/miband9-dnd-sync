package local.dnd;
import android.app.*;
import android.os.*;
import android.content.*;
import android.widget.*;
import android.view.*;
public final class Probe {
 static final String P="local.dnd.k80.CHECK";
 static final Handler H=new Handler(Looper.getMainLooper());
 static volatile int failures;
 static final java.util.concurrent.atomic.AtomicInteger hits=new java.util.concurrent.atomic.AtomicInteger();
 static final java.util.concurrent.atomic.AtomicInteger gates=new java.util.concurrent.atomic.AtomicInteger();
 public static void hit(){hits.incrementAndGet();}
 public static void gate(int id){if(id==1)gates.incrementAndGet();}
 public static void failure(){failures++;Journal.write("模块异常 #"+failures);}
 static boolean scheduled,registered;
 public static synchronized void ready(String name){
  final boolean device="com.mi.health:device".equals(name);
  if((!device&&!"com.mi.health".equals(name))||scheduled)return;
  scheduled=true;
  String action=device?P+".DEVICE":P;
  H.post(new Runnable(){int tries;
   public void run(){try{
    Context c=(Context)Class.forName("x").getMethod("h").invoke(null);
    if(c==null)throw new IllegalStateException();
    Journal.start(c,device); if(!registered)
    c.registerReceiver(new BroadcastReceiver(){
     public void onReceive(Context ctx,Intent i){
      if(isOrderedBroadcast()&&i.getBooleanExtra("journal",false)){Journal.reply(goAsync());return;}
      if(action.equals(i.getAction())&&isOrderedBroadcast())setResult(100+Math.min(failures,99),device?Recovery.status():"回调 "+hits.get()+" 次 · 同步条件通过 "+gates.get()+" 次",null);
     }
    },new IntentFilter(action),P,H,Context.RECEIVER_EXPORTED);
    if(!registered)Journal.write("诊断通道已注册");registered=true; if(device)Recovery.watch(c);
    android.util.Log.i("DndProbe","main ready errors="+failures);
   }catch(Throwable t){Journal.write("初始化重试 "+(tries+1)+" "+t.getClass().getSimpleName());if(++tries<5)H.postDelayed(this,500L<<tries);else android.util.Log.w("DndProbe","register",t);}}
  });
 }
 public static void check(final TextView title,final TextView desc,final TextView icon,final Object service){
  if(title==null||desc==null||icon==null)return;
  title.post(new Runnable(){public void run(){
      final String suffix=(service==null?"框架服务未连接":"框架服务已连接")+(title.getContext().getSystemService(NotificationManager.class).isNotificationPolicyAccessGranted()?"":" · 缺勿扰权限");
   final Object token=new Object();title.setTag(token);
   final String[] data=new String[2];final int[] codes=new int[2];
   final Runnable paint=()->{
    if(title.getTag()!=token)return;
    boolean good=title.getContext().getSystemService(NotificationManager.class).isNotificationPolicyAccessGranted()&&codes[0]==100&&codes[1]==100&&data[1]!=null&&data[1].contains("6/6 · 监听中")&&!data[1].contains("异常：");
    int color=good?0xff36bb85:0xffffb300;
    title.setTextColor(color);icon.setTextColor(color);icon.setText(good?"✓":"!");
    title.setText(good?"双进程已加载":"请检查权限或进程");
    desc.setText(suffix+" · 2.1.5 手环优先"+ "\n"+(data[0]==null?"主进程未响应":data[0])+"\n"+(data[1]==null?"设备进程未响应":data[1])+"\n"+android.text.format.DateFormat.format("HH:mm:ss",System.currentTimeMillis())+" · 点标题刷新 · 点此查看日志");
   };

   icon.setText("…");title.setText("正在检查同步模块");desc.setText(suffix);
   desc.setOnClickListener(v->Journal.show(desc,false));title.setOnClickListener(v->check(title,desc,icon,service));
   H.postDelayed(paint,3500);
   for(int n=0;n<2;n++){
    final int k=n;
    try{
     title.getContext().sendOrderedBroadcast(new Intent(k==0?P:P+".DEVICE").setPackage("com.mi.health").addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY|Intent.FLAG_RECEIVER_FOREGROUND),null,new BroadcastReceiver(){
      public void onReceive(Context c,Intent i){
       if(title.getTag()!=token)return;
       codes[k]=getResultCode();
       if(codes[k]>=100)data[k]=getResultData()+(codes[k]>100?" · 异常 "+(codes[k]-100):"");
       if(data[0]!=null&&data[1]!=null){H.removeCallbacks(paint);paint.run();}
      }
     },H,0,null,null);
    }catch(Exception ignored){}
   }
  }});
 }
}

