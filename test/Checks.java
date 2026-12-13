package local.qingbao.notice;
public class Checks {
 static int count;
 static void check(boolean ok){if(!ok)throw new AssertionError(count);count++;}
 public static void main(String[] args){
  for(int i=0;i<Notice.TEST;i++)check(Notice.classify(Notice.labels[i])==i);
  check(Notice.classify("【顺丰速运】您的快递已签收。")==1);
  check(Notice.classify("验证码123456")==-1);
  check(Notice.classify("设备离线，登录确认")==-1);
  check(Notice.classify("快递已送达 取件码1234")==-1);
  check(Notice.match("设备离线","设备","","离线|上线"));
  check(!Notice.match("设备离线","设备","离线",""));
  check(!Notice.valid("https://example.org"));
  System.out.println(count+" passed");
 }
}
