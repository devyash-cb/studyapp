package com.devyash.studyapp

import android.Manifest
import android.content.pm.PackageManager
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.speech.*
import android.view.Gravity
import android.widget.*
import org.json.JSONObject
import java.util.Locale

class GateActivity:Activity(){
 data class Option(val label:String,val penalty:Int)
 data class Layer(val type:String,val text:String,val options:List<Option>)
 private var layers= emptyList<Layer>()
 private var index=0
 private var pauseSeconds=10
 private var timer:CountDownTimer?=null
 private var recognizer:SpeechRecognizer?=null
 private lateinit var root:LinearLayout
 private lateinit var progress:TextView
 private lateinit var prompt:TextView
 private lateinit var status:TextView
 private lateinit var wait:TextView
 private lateinit var next:Button
 private lateinit var typed:EditText
 private lateinit var optionsBox:LinearLayout
 private var speechVerified=false
 private var selected=false
 private val targetPackage by lazy{intent.getStringExtra("target_package").orEmpty()}
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);UsageTracker.closeSiteSession(this);window.statusBarColor=0xFF0B1020.toInt();window.navigationBarColor=0xFF0B1020.toInt();when(intent.getIntExtra("tier",1)){1->tierOne();2->tierTwo();else->tierThree()}}
 private fun base(head:String,sub:String):LinearLayout{
  val box=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER;setPadding(22,24,22,24);setBackgroundColor(0xFF0B1020.toInt())}
  box.addView(TextView(this).apply{text=head;textSize=25f;gravity=Gravity.CENTER;setTextColor(-1)})
  box.addView(TextView(this).apply{text=sub;textSize=14f;gravity=Gravity.CENTER;setTextColor(0xFFB8C1D9.toInt());setPadding(0,12,0,18)})
  return box
 }
 private fun tierOne(){
  root=base("Quick accountability","Name your purpose, then use this app for up to 10 minutes. The gate returns when that session ends.")
  listOf("I need to complete one specific task.","I am checking something necessary.","I am bored or avoiding my planned work.").forEach{label->root.addView(Button(this).apply{text=label;setOnClickListener{grant(10);finish()}})}
  root.addView(Button(this).apply{text="Return to study";setOnClickListener{finish()}})
  setContentView(ScrollView(this).apply{addView(root)})
 }
 private fun tierThree(){
  root=base("This app is in Tier 3","It remains blocked until your selected lock date. Open Vigil to review your settings.")
  root.addView(Button(this).apply{text="Return to home";setOnClickListener{startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME));finish()}})
  setContentView(root)
 }
 private fun tierTwo(){
  layers=loadLayers()
  root=base("30-layer focus check","Read each statement or question aloud. Match at least 70%, then complete its short reflection pause.")
  progress=TextView(this).apply{textSize=14f;setTextColor(0xFF80CBC4.toInt());gravity=Gravity.CENTER}
  prompt=TextView(this).apply{textSize=19f;setTextColor(-1);gravity=Gravity.CENTER;setPadding(0,20,0,20)}
  status=TextView(this).apply{textSize=14f;setTextColor(0xFFB8C1D9.toInt());gravity=Gravity.CENTER}
  typed=EditText(this).apply{hint="Speech fallback: type the displayed text";setTextColor(-1);setHintTextColor(0xFF9AA4B2.toInt())}
  wait=TextView(this).apply{textSize=16f;setTextColor(0xFFFFCC80.toInt());gravity=Gravity.CENTER}
  next=Button(this).apply{text="Next layer";isEnabled=false;setOnClickListener{if(index<layers.lastIndex){index++;renderLayer()}else{grant(10);Toast.makeText(this@GateActivity,"Gate completed. Ten-minute access granted.",Toast.LENGTH_LONG).show();finish()}}}
  optionsBox=LinearLayout(this).apply{orientation=1}
  root.addView(progress);root.addView(prompt)
  root.addView(Button(this).apply{text="Read aloud";setOnClickListener{listenToPrompt()}})
  root.addView(typed)
  root.addView(Button(this).apply{text="Check typed text";setOnClickListener{verify(typed.text.toString())}})
  root.addView(status);root.addView(optionsBox);root.addView(wait);root.addView(next)
  setContentView(ScrollView(this).apply{addView(root)})
  renderLayer()
 }
 private fun loadLayers():List<Layer>{
  return try{
   val j=JSONObject(assets.open("gate_layers.json").bufferedReader().use{it.readText()})
   val a=j.getJSONArray("layers")
   (0 until a.length()).map{i->val o=a.getJSONObject(i);val opts=o.optJSONArray("options");val list=if(opts==null) emptyList() else (0 until opts.length()).map{k->val x=opts.getJSONObject(k);Option(x.getString("label"),x.optInt("addSeconds",0))};Layer(o.getString("type"),o.getString("text"),list)}
  }catch(_:Exception){listOf(Layer("statement","I can choose one useful task and return to it now.", emptyList()))}
 }
 private fun renderLayer(){
  timer?.cancel();speechVerified=false;selected=false;next.isEnabled=false;wait.text="";status.text="Read the text aloud (70% word match required).";typed.setText("")
  val l=layers[index];progress.text="Layer ${index+1} / ${layers.size}  •  Pause ${pauseSeconds}s";prompt.text=l.text;optionsBox.removeAllViews()
  if(l.type=="question"&&l.options.isNotEmpty()){
   optionsBox.addView(TextView(this).apply{text="Choose the answer closest to the truth:";setTextColor(0xFFFFCC80.toInt());textSize=14f})
   l.options.forEach{o->optionsBox.addView(Button(this).apply{text=o.label;setOnClickListener{if(!speechVerified){status.text="Read the question aloud first.";return@setOnClickListener};if(selected)return@setOnClickListener;selected=true;pauseSeconds=(pauseSeconds+o.penalty).coerceAtMost(60);optionsBox.childrenEnabled(false);startPause()}})}
  }
 }
 private fun LinearLayout.childrenEnabled(enabled:Boolean){for(i in 0 until childCount)getChildAt(i).isEnabled=enabled}
 private fun listenToPrompt(){
  if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),41);return}
  if(!SpeechRecognizer.isRecognitionAvailable(this)){status.text="Speech recognition unavailable. Use the text fallback.";return}
  recognizer?.destroy();recognizer=SpeechRecognizer.createSpeechRecognizer(this)
  recognizer?.setRecognitionListener(object:RecognitionListener{
   override fun onResults(b:Bundle?){verify(b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty())}
   override fun onError(e:Int){status.text="Speech check unavailable. Try again or use the text fallback."}
   override fun onReadyForSpeech(p:Bundle?){status.text="Listening…"}
   override fun onBeginningOfSpeech(){};override fun onRmsChanged(v:Float){};override fun onBufferReceived(b:ByteArray?){};override fun onEndOfSpeech(){};override fun onPartialResults(b:Bundle?){};override fun onEvent(e:Int,b:Bundle?){}
  })
  recognizer?.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE,Locale.getDefault().toLanguageTag()))
 }
 private fun verify(spoken:String){
  val target=layers[index].text.lowercase().split(Regex("\\W+")).filter{it.isNotBlank()}
  val words=spoken.lowercase().split(Regex("\\W+")).filter{it.isNotBlank()}.toMutableList()
  var matched=0;target.forEach{w->val at=words.indexOf(w);if(at>=0){matched++;words.removeAt(at)}}
  val pct=if(target.isEmpty())0 else matched*100/target.size
  status.text="Match: $pct% (70% required)"
  if(pct>=70&&!speechVerified){speechVerified=true;if(layers[index].type=="statement")startPause() else status.text="Question read. Now select your honest answer."}
 }
 private fun startPause(){
  timer?.cancel();next.isEnabled=false
  var seconds=pauseSeconds
  timer=object:CountDownTimer(seconds*1000L,1000){override fun onTick(ms:Long){seconds=(ms/1000).toInt();wait.text="Reflection pause: ${seconds}s"};override fun onFinish(){wait.text="Pause complete.";next.isEnabled=true}}.start()
 }
 private fun grant(minutes:Int){
  val key=if(targetPackage.isBlank())"grant_until" else "grant_until_$targetPackage"
  getSharedPreferences("sessions",0).edit().putLong(key,System.currentTimeMillis()+minutes*60_000L).apply()
 }
 override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray){super.onRequestPermissionsResult(requestCode,permissions,grantResults);if(requestCode==41&&grantResults.firstOrNull()==PackageManager.PERMISSION_GRANTED)listenToPrompt()}
 override fun onStop(){super.onStop();timer?.cancel();recognizer?.cancel()}
 override fun onDestroy(){timer?.cancel();recognizer?.destroy();super.onDestroy()}
}
