package com.devyash.studyapp

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class SiteGuardService:AccessibilityService(){
 private var lastBlocked=""
 private var lastApp=""
 private var previousGrantValid=false
 private var gateShowing=false
 private val handler=Handler(Looper.getMainLooper())
 private var sessionPackage=""
 private var sessionUntil=0L
 private var expiryTask:Runnable?=null
 private val knownBrowsers=setOf("com.android.chrome","com.brave.browser","com.microsoft.emmx","org.mozilla.firefox","com.sec.android.app.sbrowser","com.opera.browser","com.opera.gx","com.vivaldi.browser","com.duckduckgo.mobile.android","com.kiwibrowser.browser","com.ecosia.android","com.yandex.browser","com.UCMobile.intl","com.jio.web","com.mi.globalbrowser","com.vivo.browser","com.oppo.browser","com.android.browser","com.google.android.apps.chrome")
 private val browserPackages: Set<String> by lazy {
  val intent=Intent(Intent.ACTION_VIEW,Uri.parse("https://example.com")).addCategory(Intent.CATEGORY_BROWSABLE)
  val discovered=packageManager.queryIntentActivities(intent,PackageManager.MATCH_ALL).mapNotNull{ri->
   val pkg=ri.activityInfo?.packageName?:return@mapNotNull null
   val label=runCatching{packageManager.getApplicationLabel(ri.activityInfo.applicationInfo).toString().lowercase()}.getOrDefault("")
   val p=pkg.lowercase()
   if(label.contains("browser")||listOf("chrome","firefox","brave","opera","vivaldi","edge","browser","duckduckgo","kiwi","samsung","yandex","ecosia").any{p.contains(it)})pkg else null
  }.toSet()
  knownBrowsers+discovered
 }
 override fun onAccessibilityEvent(event:AccessibilityEvent?){
  if(event==null)return
  val pkg=event.packageName?.toString().orEmpty()
  if(pkg==packageName){lastApp="";previousGrantValid=false;gateShowing=false;lastBlocked="";return}
  if(getSharedPreferences("boot",0).getBoolean("emergency_pause",false))return
  if(!gateShowing){
   val tier=AppPolicy.tier(this,pkg)
   val until=getSharedPreferences("sessions",0).getLong("grant_until_$pkg",0L)
   val valid=until>System.currentTimeMillis()
   if(tier==3&&AppPolicy.active(this)&&lastApp!=pkg)launchGate(3,pkg)
   else if((tier==1||tier==2)&&!valid&&(lastApp!=pkg||previousGrantValid))launchGate(tier,pkg)
   previousGrantValid=valid
   lastApp=pkg
   if((tier==1||tier==2)&&valid)scheduleExpiry(pkg,tier,until)
  }
  if(pkg !in browserPackages){lastBlocked="";return}
  val root=rootInActiveWindow?:return
  val found=StringBuilder();collect(root,found,0)
  val text=found.toString().lowercase()
  val domain=(SitePolicy.builtInBlocked+SitePolicy.custom(this)).firstOrNull{d->Regex("(^|[^a-z0-9.-])"+Regex.escape(d)+"([^a-z0-9.-]|$)").containsMatchIn(text)}
  if(domain!=null&&lastBlocked!=domain){lastBlocked=domain;startActivity(Intent(this,BlockedSiteActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra("domain",domain))}
  if(domain==null)lastBlocked=""
 }
 private fun scheduleExpiry(pkg:String,tier:Int,until:Long){if(sessionPackage==pkg&&sessionUntil==until)return;expiryTask?.let{handler.removeCallbacks(it)};sessionPackage=pkg;sessionUntil=until;val task=Runnable{sessionPackage="";expiryTask=null;val activePkg=rootInActiveWindow?.packageName?.toString().orEmpty();if(activePkg==pkg&&!gateShowing)launchGate(tier,pkg)};expiryTask=task;handler.postDelayed(task,(until-System.currentTimeMillis()).coerceAtLeast(0L))}
 private fun launchGate(tier:Int,pkg:String){expiryTask?.let{handler.removeCallbacks(it)};expiryTask=null;sessionPackage="";gateShowing=true;startActivity(Intent(this,GateActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra("tier",tier).putExtra("target_package",pkg))}
 private fun collect(node:AccessibilityNodeInfo,out:StringBuilder,depth:Int){if(depth>12||out.length>12000)return;node.text?.let{out.append(' ').append(it)};node.contentDescription?.let{out.append(' ').append(it)};for(i in 0 until node.childCount)node.getChild(i)?.let{collect(it,out,depth+1)}}
 override fun onInterrupt(){}
}
