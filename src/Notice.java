package local.qingbao.notice;
import java.util.regex.Pattern;

final class Notice {
 static final String[] labels={"快递已送达","快递已签收","包裹派送中","设备离线","设备恢复在线","停水通知","停电通知","恢复供水","恢复供电","机器人连接测试"};
 static final int TEST=labels.length-1;
 private static final String[] accepted={
  "(?:您的)?(?:快递|包裹)已(?:经)?(?:送达|投递|放至驿站|到达驿站)(?:[，,]请及时领取)?",
  "(?:您的)?(?:快递|包裹)已(?:经)?签收",
  "(?:您的)?(?:快递|包裹)(?:正在派送|派送中)",
  "(?:您的)?设备(?:已)?离线","(?:您的)?设备(?:(?:已)?恢复在线|已上线)",
  "停水通知","停电通知","(?:已)?恢复供水","(?:已)?恢复供电"};
 static int classify(String body){
  if(body==null||body.length()>80)return -1;
  for(int i=0;i<accepted.length;i++)
   if(body.trim().matches("(?:【(?:顺丰速运|京东物流|菜鸟驿站|物业|设备监控)】)?"+accepted[i]+"[。！!]?"))return i;
  return -1;
 }
 static boolean match(String label,String word,String exclude,String regex){
  return label.contains(word)&&(exclude.isEmpty()||!label.contains(exclude))&&
   (regex.isEmpty()||Pattern.compile(regex).matcher(label).find());
 }
 static boolean valid(String url){
  return url.matches("https://qyapi\\.weixin\\.qq\\.com/cgi-bin/webhook/send\\?key=[a-zA-Z0-9_-]{12,128}");
 }
}

