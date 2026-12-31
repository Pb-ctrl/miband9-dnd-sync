package local.dnd;
import android.app.*;
import android.content.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.text.*;
import java.util.concurrent.*;
final class Journal {
 private static final ThreadPoolExecutor io=new ThreadPoolExecutor(0,1,8,TimeUnit.SECONDS,new ArrayBlockingQueue<Runnable>(128),r->{Thread t=new Thread(r,"DndJournal");t.setDaemon(true);return t;});
 private static final int LIMIT=65536;
 private static volatile Context ctx;
 private static String role;
 private static final Deque<String> early=new ArrayDeque<>();
 private static String stamp(){return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS",Locale.ROOT).format(new Date());}
 static synchronized void start(Context c,boolean device){
  if(ctx!=null)return;
  role=device?"device":"main";ctx=c;
  write("启动 v2.1.5 · PID "+android.os.Process.myPid()+" · Hook 异常 "+Probe.failures);
  while(!early.isEmpty())append(early.removeFirst());
 }
 static synchronized void write(String msg){
  try{
   String line=stamp()+" "+msg+"\n";
   if(ctx==null){if(early.size()==16)early.removeFirst();early.addLast(line);return;}
   append(line);
  }catch(Exception ignored){}
 }
 static File file(String part){return new File(ctx.getNoBackupFilesDir(),"dnd211-"+part+".log");}
 static void append(String line){
  try{io.execute(()->{
   try{
    File f=file(role);byte[] b=(line.substring(0,23)+" ["+role+"]"+line.substring(23)).getBytes("UTF-8");
    boolean full=f.length()+b.length>LIMIT;
    if(full&&!f.renameTo(file(role+".old")))throw new IOException("rotation");
    try(FileOutputStream out=new FileOutputStream(f,true)){out.write(b);}
   }catch(Exception ex){android.util.Log.w("DndJournal","write "+ex.getClass().getSimpleName());}
  });}catch(RejectedExecutionException ignored){}
 }
 static String recent()throws Exception{
  List<String> rows=new ArrayList<>();
  for(String part:new String[]{"device.old","main.old","device","main"}){
   File f=file(part);if(!f.isFile())continue;
   try(BufferedReader r=new BufferedReader(new InputStreamReader(new FileInputStream(f),"UTF-8"))){
    String s;while((s=r.readLine())!=null)if(s.length()>=24)rows.add(s);
   }catch(FileNotFoundException ignored){}
  }
  Collections.sort(rows,Comparator.comparing(a->a.substring(0,23)));
  StringBuilder b=new StringBuilder();
  for(int i=rows.size()-1;i>=0&&i>=rows.size()-100&&b.length()<16000;i--)b.append(rows.get(i)).append('\n');
  return b.length()==0?"暂无记录":b.toString();
 }
 static void reply(BroadcastReceiver.PendingResult result){
  try{io.execute(()->{try{result.setResultData(recent());}catch(Exception e){result.setResultData("读取失败 "+e.getClass().getSimpleName());}finally{result.finish();}});}
  catch(RejectedExecutionException e){result.finish();}
 }
 static void show(TextView view,boolean second){
  Context c=view.getContext();
  c.sendOrderedBroadcast(new Intent(second?Probe.P+".DEVICE":Probe.P).setPackage("com.mi.health").putExtra("journal",true).addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY|Intent.FLAG_RECEIVER_FOREGROUND),null,new BroadcastReceiver(){
   public void onReceive(Context unused,Intent i){
    if(!view.isAttachedToWindow())return;
    String s=getResultData();
    if(s==null&&!second){show(view,true);return;}
    if(s==null){Toast.makeText(c,"请先打开小米运动健康，再查看日志",Toast.LENGTH_LONG).show();return;}
    TextView text=new TextView(c);text.setTextIsSelectable(true);text.setTextSize(13);text.setPadding(36,12,36,24);text.setText(s);
    ScrollView scroll=new ScrollView(c);scroll.addView(text);
    new AlertDialog.Builder(c).setTitle("诊断日志 · 最近 100 条").setView(scroll).setPositiveButton("关闭",null).setNeutralButton("复制日志",(d,w)->c.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("勿扰同步日志",s))).show();
   }
  },Probe.H,0,null,null);
 }
}

