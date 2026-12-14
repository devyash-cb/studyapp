package com.devyash.studyapp

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class SiteGuardService:AccessibilityService(){
 private var lastBlocked=""
 private val browsers=setOf("com.android.chrome","com.brave.browser","com.microsoft.emmx","org.mozilla.firefox","com.sec.android.app.sbrowser","com.opera.browser","com.opera.gx","com.vivaldi.browser","com.duckduckgo.mobile.android","com.kiwibrowser.browser","com.ecosia.android","com.yandex.browser","com.UCMobile.intl","com.jio.web","com.mi.globalbrowser","com.vivo.browser","com.oppo.browser","com.android.browser")
 override fun onAccessibilityEvent(event:AccessibilityEvent?){
  if(event==null)return
  val pkg=event.packageName?.toString().orEmpty()
  if(pkg !in browsers)return
  val root=rootInActiveWindow?:return
  val found=StringBuilder();collect(root,found,0)
  val text=found.toString().lowercase()
  val domain=(SitePolicy.builtInBlocked+SitePolicy.custom(this)).firstOrNull{d->Regex("(^|[^a-z0-9.-])"+Regex.escape(d)+"([^a-z0-9.-]|$)").containsMatchIn(text)}
  if(domain!=null&&lastBlocked!=domain){lastBlocked=domain;startActivity(Intent(this,BlockedSiteActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra("domain",domain))}
  if(domain==null)lastBlocked=""
 }
 private fun collect(node:AccessibilityNodeInfo,out:StringBuilder,depth:Int){if(depth>12||out.length>12000)return;node.text?.let{out.append(' ').append(it)};node.contentDescription?.let{out.append(' ').append(it)};for(i in 0 until node.childCount)node.getChild(i)?.let{collect(it,out,depth+1)}}
 override fun onInterrupt(){}
}
