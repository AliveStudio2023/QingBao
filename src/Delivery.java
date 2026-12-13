package local.qingbao.notice;
import android.app.job.*;
import android.content.*;
import android.os.PersistableBundle;
import java.io.*;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONObject;
import java.util.Date;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.concurrent.*;

public class Delivery extends JobService {
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("local",0);}
 static void status(Context c,String id,String s,int k){
  SharedPreferences p=prefs(c);
  if(p.contains(id))p.edit().putString(id+"state",new SimpleDateFormat("MM-dd HH:mm",Locale.CHINA).format(new Date())+"  ·  "+Notice.labels[k]+"  ·  "+s).putInt(id+"last",k).apply();
 }
 static void queue(Context c,String id,int k){
  PersistableBundle b=new PersistableBundle();
  b.putString("rule",id);b.putInt("kind",k);
  b.putLong("until",System.currentTimeMillis()+3600000L);
  int n=prefs(c).getInt("job",0)+1;
  prefs(c).edit().putInt("job",n).apply();
  JobInfo job=new JobInfo.Builder(n,new ComponentName(c,Delivery.class)).setExtras(b)
    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setOverrideDeadline(60000).build();
  try{
   if(c.getSystemService(JobScheduler.class).schedule(job)==JobScheduler.RESULT_SUCCESS){
    status(c,id,"排队中",k);return;
   }
  }catch(RuntimeException ignored){}
  status(c,id,"排队失败",k);
 }
 private final ConcurrentMap<Integer,Thread> running=new ConcurrentHashMap<>();
 public boolean onStartJob(JobParameters j){
  PersistableBundle b=j.getExtras();String id=b.getString("rule");int k=b.getInt("kind");
  SharedPreferences p=prefs(this);
  String url=p.getString(id,"");
  if(!Notice.valid(url)||k<0||k>Notice.TEST)return false;
  if(System.currentTimeMillis()>b.getLong("until")||(k!=Notice.TEST&&!p.getBoolean("on",false))){
   status(this,id,"已取消",k);return false;
  }
  Thread t=new Thread(()->{
   String result="发送失败";
   try{result=send(url,k);}catch(Exception ignored){}
   if(running.remove(j.getJobId())!=null){
    status(this,id,result,k);
    jobFinished(j,false);
   }
  });
  running.put(j.getJobId(),t);t.start();return true;
 }
 public boolean onStopJob(JobParameters j){
  Thread t=running.remove(j.getJobId());if(t!=null)t.interrupt();
  status(this,j.getExtras().getString("rule"),"任务中断",j.getExtras().getInt("kind"));return false;
 }
 static String send(String url,int k)throws Exception{
  HttpsURLConnection h=(HttpsURLConnection)new URL(url).openConnection();
  try{
   h.setConnectTimeout(8000);h.setReadTimeout(8000);h.setInstanceFollowRedirects(false);
   h.setRequestMethod("POST");h.setDoOutput(true);h.setRequestProperty("Content-Type","application/json; charset=utf-8");
   String body=new JSONObject().put("msgtype","text").put("text",new JSONObject().put("content","【轻报】"+Notice.labels[k])).toString();
   try(OutputStream out=h.getOutputStream()){out.write(body.getBytes("UTF-8"));}
   if(h.getResponseCode()!=200)return "HTTP "+h.getResponseCode();
   try(BufferedReader in=new BufferedReader(new InputStreamReader(h.getInputStream(),"UTF-8"))){
    StringBuilder s=new StringBuilder();String line;
    while((line=in.readLine())!=null&&s.length()<8192)s.append(line);
    int code=new JSONObject(s.toString()).getInt("errcode");
    return code==0?"已送达接口":"接口错误 "+code;
   }
  }finally{h.disconnect();}
 }
}
