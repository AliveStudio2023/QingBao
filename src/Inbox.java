package local.qingbao.notice;
import android.content.*;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import java.util.HashSet;

public class Inbox extends BroadcastReceiver {
 public void onReceive(Context c,Intent intent){
  if(!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction()))return;
  SharedPreferences p=Delivery.prefs(c);
  if(!p.getBoolean("on",false))return;
  SmsMessage[] parts=Telephony.Sms.Intents.getMessagesFromIntent(intent);
  if(parts==null||parts.length!=1||parts[0]==null)return;
  int kind=Notice.classify(parts[0].getMessageBody());
  if(kind<0)return;
  HashSet<String> sent=new HashSet<>();
  for(String id:p.getAll().keySet()){
   if(!id.matches("r[0-9]+")||!p.getString(id+"from","").equals(parts[0].getOriginatingAddress()))continue;
   String url=p.getString(id,"");
   if(Notice.match(Notice.labels[kind],p.getString(id+"word",""),p.getString(id+"skip",""),p.getString(id+"re",""))&&sent.add(url))
    Delivery.queue(c,id,kind);
  }
 }
}
