package com.devyash.studyapp

import android.app.*
import android.app.AppOpsManager
import android.content.*
import android.os.*
import android.provider.Settings
import android.view.Gravity
import android.widget.*
import java.util.Calendar
import java.util.Date

class MainActivity:Activity(){
 private lateinit var root:LinearLayout
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);window.statusBarColor=0xFF0B1020.toInt();window.navigationBarColor=0xFF0B1020.toInt();render();if(AppPolicy.end(this)==0L)pickDate();if(hasUsage()&&!getSharedPreferences("boot",0).getBoolean("emergency_pause",false)){val i=Intent(this,FocusMonitorService::class.java);if(Build.VERSION.SDK_INT>=26)startForegroundService(i) else startService(i)}}
 private fun render(){
  root=LinearLayout(this).apply{orientation=1;setPadding(20,24,20,20);setBackgroundColor(0xFF0B1020.toInt())};val sc=ScrollView(this);sc.addView(root);setContentView(sc)
  label("STUDYAPP",14,0xFF80CBC4.toInt());label("Protect your focus.",28,-1);label("App tiers, study websites and a restricted inbuilt browser.",14,0xFFB8C1D9.toInt())
  val date=AppPolicy.end(this);card("JEE MAIN LOCK DATE",if(date==0L)"Not set" else java.text.DateFormat.getDateInstance().format(Date(date)));button("Set / extend lock date"){pickDate()}
  button("Open inbuilt study browser"){startActivity(Intent(this,BrowserActivity::class.java))}
  button("Enable website blocking (Accessibility)"){startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))}
  button("Enable app monitoring (Usage Access)"){startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))}
  card("BUILT-IN BLOCKED SITES",SitePolicy.builtInBlocked.joinToString(", ")+" — these cannot be removed.")
  card("ALLOWED STUDY SITES",SitePolicy.studyDomains.joinToString(", "))
  button("＋ Add a distracting website to your blocklist"){addDomain()}
  SitePolicy.custom(this).sorted().forEach{d->button("Remove custom block: $d"){SitePolicy.remove(this,d);render()}}
  for(t in 0..3){val names=listOf("FREE TIER","TIER 1 · 10-MINUTE SESSION","TIER 2 · 30-LAYER FOCUS GATE","TIER 3 · LOCKED");val desc=listOf("Phone, Messages, Gmail, WhatsApp, DigiLocker, Drive, Musicolet, Photos and essentials.","After passing the quick gate, each Tier 1 app gets its own 10-minute session. The gate returns when it expires.","Thirty editable JSON layers with read-aloud verification and reflection pauses.","Blocked until the selected lock date passes.");card(names[t],desc[t]);AppPolicy.all(this).filter{it.tier==t}.forEach{label("• "+it.label,14,-1)}}
  button("＋ Add / move installed apps"){picker()}
  button("Resume monitoring after emergency pause"){getSharedPreferences("boot",0).edit().putBoolean("emergency_pause",false).putInt("count",0).apply();if(hasUsage()){val i=Intent(this,FocusMonitorService::class.java);if(Build.VERSION.SDK_INT>=26)startForegroundService(i) else startService(i)};Toast.makeText(this,"Focus monitoring resumed.",Toast.LENGTH_SHORT).show();render()}
 }
 private fun addDomain(){val input=EditText(this).apply{hint="example.com"};AlertDialog.Builder(this).setTitle("Add distracting website").setMessage("Built-in blocked sites and approved study sites cannot be changed here.").setView(input).setPositiveButton("Add"){_,_->SitePolicy.add(this,input.text.toString());render()}.setNegativeButton("Cancel",null).show()}
 private fun label(s:String,size:Int,color:Int){root.addView(TextView(this).apply{text=s;textSize=size.toFloat();setTextColor(color);setPadding(0,5,0,5)})}
 private fun card(title:String,desc:String){val box=LinearLayout(this).apply{orientation=1;setPadding(15,12,15,12);setBackgroundColor(0xFF182034.toInt())};box.addView(TextView(this).apply{text=title;textSize=15f;setTextColor(0xFF80CBC4.toInt())});box.addView(TextView(this).apply{text=desc;textSize=13f;setTextColor(-1)});val p=LinearLayout.LayoutParams(-1,-2);p.setMargins(0,12,0,0);root.addView(box,p)}
 private fun button(s:String,fn:()->Unit){root.addView(Button(this).apply{text=s;setOnClickListener{fn()}})}
 private fun pickDate(){val now=Calendar.getInstance();val min=Calendar.getInstance().apply{set(Calendar.MONTH,Calendar.JANUARY);set(Calendar.DAY_OF_MONTH,22);if(now.get(Calendar.MONTH)>Calendar.JANUARY||(now.get(Calendar.MONTH)==Calendar.JANUARY&&now.get(Calendar.DAY_OF_MONTH)>22))add(Calendar.YEAR,1);set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)};val lower=maxOf(min.timeInMillis,AppPolicy.end(this));val cal=Calendar.getInstance().apply{timeInMillis=lower};DatePickerDialog(this,{_,y,m,d->val chosen=Calendar.getInstance().apply{set(y,m,d,23,59,59);set(Calendar.MILLISECOND,999)}.timeInMillis;if(chosen>=lower){AppPolicy.setEnd(this,chosen);render()}else Toast.makeText(this,"The date can only be extended.",Toast.LENGTH_LONG).show()},cal.get(Calendar.YEAR),cal.get(Calendar.MONTH),cal.get(Calendar.DAY_OF_MONTH)).apply{datePicker.minDate=lower}.show()}
 private fun picker(){val apps=AppPolicy.installed(this);AlertDialog.Builder(this).setTitle("Choose installed app").setItems(apps.map{it.label+" · Tier "+it.tier}.toTypedArray()){_,i->val e=apps[i];val opts=arrayOf("Free","Tier 1","Tier 2","Tier 3");AlertDialog.Builder(this).setTitle(e.label).setItems(opts){_,t->if(e.pkg=="com.google.android.youtube"&&t!=3)Toast.makeText(this,"YouTube stays in Tier 3",Toast.LENGTH_SHORT).show() else{AppPolicy.put(this,AppPolicy.Entry(e.pkg,e.label,t));render()}}.show()}.setNegativeButton("Cancel",null).show()}
 @Suppress("DEPRECATION") private fun hasUsage():Boolean{val a=getSystemService(APP_OPS_SERVICE) as AppOpsManager;return a.checkOpNoThrow("android:get_usage_stats",android.os.Process.myUid(),packageName)==AppOpsManager.MODE_ALLOWED}
}
