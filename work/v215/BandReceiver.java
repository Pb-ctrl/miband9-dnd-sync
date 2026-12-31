package local.dnd;
import android.app.*;
import android.content.*;
import android.os.*;
import io.github.libxposed.api.*;
public final class BandReceiver extends BroadcastReceiver {
 static final String HEALTH="com.mi.health", LOCAL="local.dnd.k80", ACTION=LOCAL+".BAND_OFF";
 public void onReceive(Context c,Intent i){
  try{
   if(!ACTION.equals(i.getAction())||!isOrderedBroadcast()||!HEALTH.equals(getSentFromPackage())||getSentFromUid()!=c.getPackageManager().getPackageUid(HEALTH,0))return;
   setResultData(apply(c,i.getLongExtra("at",-5000),i.getLongExtra("stamp",-1)));
  }catch(Exception e){setResultData("补写失败 "+e.getClass().getSimpleName());}
 }
 static synchronized String apply(Context c,long t,long stamp){
  long age=SystemClock.elapsedRealtime()-t;
  if(age<0||age>1500)return "事件过期";
  if(stamp>=0&&Flow.manual(c)!=stamp)return "手机已重新操作";
  NotificationManager nm=c.getSystemService(NotificationManager.class);
  if(!nm.isNotificationPolicyAccessGranted())return "模块未获勿扰权限";
  if(nm.getCurrentInterruptionFilter()!=NotificationManager.INTERRUPTION_FILTER_PRIORITY)return "无需补写";
  nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL);
  return "已请求关闭普通勿扰";
 }
}
