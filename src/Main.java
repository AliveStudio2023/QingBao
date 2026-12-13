package local.qingbao.notice;
import android.app.*;
import android.content.*;
import android.widget.*;
import android.view.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import java.util.*;
import java.util.regex.Pattern;

public class Main extends Activity {
 SharedPreferences p;
 LinearLayout root,list;
 Switch toggle;
 final String perm="android.permission.RECEIVE_SMS";
 final int ink=0xff152f38,green=0xff006e61,muted=0xff49646b;
 int dp(int v){return Math.round(getResources().getDisplayMetrics().density*v);}
 LinearLayout box(LinearLayout parent,boolean horizontal){
  LinearLayout l=new LinearLayout(this);l.setOrientation(horizontal?0:1);
  if(parent!=null)parent.addView(l,-1,-2);
  return l;
 }
 void card(LinearLayout l,int color){
  GradientDrawable bg=new GradientDrawable();bg.setColor(color);bg.setCornerRadius(dp(18));l.setBackground(bg);
  l.setPadding(dp(16),dp(14),dp(16),dp(14));
  ((LinearLayout.LayoutParams)l.getLayoutParams()).setMargins(0,dp(12),0,0);
 }
 TextView text(LinearLayout l,String s,int size,int color){
  TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
  t.setLineSpacing(dp(3),1);t.setPadding(0,dp(5),0,dp(5));if(size>=18)t.setTypeface(Typeface.DEFAULT_BOLD);
  l.addView(t);return t;
 }
 Button btn(LinearLayout l,String s,View.OnClickListener click){
  Button v=new Button(this);v.setText(s);v.setTextColor(green);v.setTextSize(14);v.setOnClickListener(click);
  v.setBackgroundResource(android.R.drawable.list_selector_background);
  l.addView(v,new LinearLayout.LayoutParams(l.getOrientation()==0?0:-1,dp(50),1));return v;
 }
 boolean allowed(){return checkSelfPermission(perm)==0;}
 public void onCreate(Bundle b){
  super.onCreate(b);p=Delivery.prefs(this);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xffeff5f3);
  scroll.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(0,i.getSystemWindowInsetTop(),0,i.getSystemWindowInsetBottom());return i.consumeSystemWindowInsets();});
  root=box(null,false);scroll.addView(root);root.setPadding(dp(18),dp(22),dp(18),dp(30));setContentView(scroll);
  text(root,"轻报",32,ink);text(root,"短信通知  /  企业微信群",15,muted);
  LinearLayout top=box(root,false);card(top,green);
  toggle=new Switch(this);toggle.setText("自动通知");toggle.setTextSize(20);toggle.setTextColor(Color.WHITE);toggle.setMinHeight(dp(48));top.addView(toggle,-1,-2);
  text(top,"只处理开启后收到的新短信。仅发送固定标题，号码和原文留在手机上。",14,0xffdbfff5);
  toggle.setOnClickListener(v->{
   if(toggle.isChecked()&&!allowed()){toggle.setChecked(false);requestPermissions(new String[]{perm},1);}
   else p.edit().putBoolean("on",toggle.isChecked()).apply();
  });
  LinearLayout actions=box(root,true);btn(actions,"＋ 新建规则",v->edit(""));btn(actions,"本地预览",v->preview());
  text(root,"分组规则",20,ink);list=box(root,false);
  btn(root,"刷新发送状态",v->refresh());
  text(root,"支持的通知标题",18,ink);
  text(root,String.join("  ·  ",Arrays.copyOf(Notice.labels,Notice.TEST)),14,muted);
  text(root,"仅识别完整短句，例如「您的快递已签收。」。含取件码、链接、额外说明或未知签名的短信会跳过。",14,muted);
 }
 public void onRequestPermissionsResult(int n,String[] a,int[] r){
  super.onRequestPermissionsResult(n,a,r);p.edit().putBoolean("on",allowed()).apply();refresh();
  if(!allowed())Toast.makeText(this,"短信权限未授予，自动通知已关闭",Toast.LENGTH_LONG).show();
 }
 protected void onResume(){super.onResume();refresh();}
 String get(String key){return p.getString(key,"");}
 Set<String> rules(){
  Set<String> ids=new TreeSet<>();for(String s:p.getAll().keySet())if(s.matches("r[0-9]+"))ids.add(s);return ids;
 }
 void refresh(){
  if(!allowed())p.edit().putBoolean("on",false).apply();
  toggle.setChecked(allowed()&&p.getBoolean("on",false));list.removeAllViews();
  if(rules().isEmpty())text(list,"还没有规则。先准备企业微信群机器人的 Webhook 地址，再添加发件号码和群名。",15,muted);
  for(String id:rules()){
   LinearLayout c=box(list,false);card(c,Color.WHITE);
   text(c,get(id+"name"),19,ink);text(c,"来自 "+get(id+"from")+"   ·   "+(get(id+"word").isEmpty()?"全部支持标题":get(id+"word")),14,muted);
   TextView state=text(c,p.getString(id+"state","暂无发送记录"),13,green);
   LinearLayout row=box(c,true);
   btn(row,"编辑",v->edit(id));
   btn(row,"测试",v->confirm(id,Notice.TEST));
   btn(row,"删除",v->new AlertDialog.Builder(this).setMessage("删除这条规则和本地配置？").setPositiveButton("删除",(d,i)->{remove(p.edit(),id).apply();refresh();}).setNegativeButton("取消",null).show());
   int k=p.getInt(id+"last",-1);
   if(k>=0&&!state.getText().toString().matches(".*(排队中|已送达接口|已取消)$"))btn(c,"重试上次通知",v->confirm(id,k));
  }
 }
 void confirm(String id,int k){
  new AlertDialog.Builder(this).setMessage("向「"+get(id+"name")+"」发送【轻报】"+Notice.labels[k]+"？").setPositiveButton("发送",(d,i)->{Delivery.queue(this,id,k);refresh();}).setNegativeButton("取消",null).show();
 }
 final String[] fields={"name","from","word","skip","re",""};
 SharedPreferences.Editor remove(SharedPreferences.Editor e,String id){
  for(String s:fields)e.remove(id+s);return e.remove(id+"state").remove(id+"last");
 }
 EditText input(LinearLayout l,String hint,String value){
  EditText e=new EditText(this);e.setSingleLine();e.setHint(hint);e.setText(value);e.setTextSize(15);e.setMinHeight(dp(50));l.addView(e,-1,-2);return e;
 }
 void edit(String old){
  ScrollView scroll=new ScrollView(this);LinearLayout form=box(null,false);form.setPadding(dp(20),0,dp(20),0);scroll.addView(form);
  String[] hints={"群名备注（仅本机）","完整发件号码，含实际区号","标题包含（可选）","标题排除（可选）","标题正则（可选）","企业微信机器人 Webhook 地址"};
  EditText[] edits=new EditText[6];
  for(int i=0;i<6;i++){text(form,hints[i],13,green);edits[i]=input(form,"",old.isEmpty()?"":get(old+fields[i]));}
  edits[5].setInputType(129);
  text(form,"所有条件同时满足才发送。正则示例：快递|包裹。多个群可分别建规则。",14,muted);
  AlertDialog d=new AlertDialog.Builder(this).setTitle("分组规则").setView(scroll).setPositiveButton("保存",null).setNegativeButton("取消",null).create();
  d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);d.show();
  d.getButton(-1).setOnClickListener(v->{
   String[] x=new String[6];for(int i=0;i<6;i++)x[i]=edits[i].getText().toString().trim();
   if(x[0].isEmpty()){edits[0].setError("请填写群名");return;}
   if(!x[1].matches("[+]?[0-9]{3,24}")){edits[1].setError("请填写完整号码");return;}
   if(!Notice.valid(x[5])){edits[5].setError("请检查企业微信机器人地址");return;}
   try{if(x[4].length()>64)throw new IllegalArgumentException();Pattern.compile(x[4]);}
   catch(Exception ex){edits[4].setError("正则无效或超过 64 字符");return;}
   int n=p.getInt("next",0)+1;String id="r"+n;
   SharedPreferences.Editor e=p.edit().putInt("next",n);
   if(!old.isEmpty())remove(e,old);
   for(int i=0;i<6;i++)e.putString(id+fields[i],x[i]);e.apply();d.dismiss();refresh();
  });
 }
 void preview(){
  LinearLayout f=box(null,false);f.setPadding(dp(20),0,dp(20),0);
  EditText from=input(f,"模拟发件号码",""),body=input(f,"模拟短句","您的快递已签收。");
  TextView result=text(f,"仅在本机计算，不会发到群里。",14,muted);
  btn(f,"查看匹配",v->{
   int k=Notice.classify(body.getText().toString());
   if(k<0){result.setText("不支持此短句，不发送");return;}
   String label=Notice.labels[k];Set<String> names=new LinkedHashSet<>();
   for(String id:rules())if(get(id+"from").equals(from.getText().toString().trim())&&Notice.match(label,get(id+"word"),get(id+"skip"),get(id+"re")))names.add(get(id+"name"));
   result.setText("【轻报】"+label+"\n"+(names.isEmpty()?"没有匹配的群":String.join("、",names)));
  });
  new AlertDialog.Builder(this).setTitle("本地预览").setView(f).setNegativeButton("关闭",null).show();
 }
}
