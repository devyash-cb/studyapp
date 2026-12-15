package com.devyash.studyapp

import android.content.Context
import android.content.pm.PackageManager
import org.json.JSONArray
import org.json.JSONObject

object AppPolicy {
 data class Entry(val pkg:String,val label:String,val tier:Int)
 private const val P="policy"
 private val defaults=listOf("com.google.android.dialer" to "Phone","com.android.phone" to "Phone","com.google.android.apps.messaging" to "Messages","com.google.android.gm" to "Gmail","com.whatsapp" to "WhatsApp","com.whatsapp.w4b" to "WhatsApp Business","com.digilocker.android" to "DigiLocker","com.google.android.apps.docs" to "Drive","in.krosbits.musicolet" to "Musicolet","com.google.android.apps.photos" to "Photos")
 fun all(c:Context):List<Entry>{ val s=c.getSharedPreferences(P,0).getString("apps",null); if(s==null){ val a=defaults.map{Entry(it.first,it.second,0)}+listOf(Entry("org.telegram.messenger","Telegram",1),Entry("com.google.android.youtube","YouTube",3)); save(c,a); return a }; val j=JSONArray(s); return (0 until j.length()).map{val o=j.getJSONObject(it);Entry(o.getString("pkg"),o.getString("label"),o.getInt("tier"))} }
 fun save(c:Context,a:List<Entry>){val j=JSONArray();a.distinctBy{it.pkg}.forEach{j.put(JSONObject().put("pkg",it.pkg).put("label",it.label).put("tier",it.tier))};c.getSharedPreferences(P,0).edit().putString("apps",j.toString()).apply()}
 fun tier(c:Context,pkg:String)=all(c).firstOrNull{it.pkg==pkg}?.tier?:0
 fun put(c:Context,e:Entry){save(c,all(c).filterNot{it.pkg==e.pkg}+e)}
 fun end(c:Context)=c.getSharedPreferences(P,0).getLong("end",0L)
 fun setEnd(c:Context,v:Long){val old=end(c);if(old==0L||v>=old)c.getSharedPreferences(P,0).edit().putLong("end",v).apply()}
 fun active(c:Context)=end(c)>System.currentTimeMillis()
 @Suppress("DEPRECATION")
 fun installed(c:Context):List<Entry>{
  val pm=c.packageManager
  val apps=pm.getInstalledApplications(PackageManager.GET_META_DATA)
   .filter{it.packageName!=c.packageName}
   .filter{
    val system=(it.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM)!=0 ||
     (it.flags and android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)!=0
    !system || it.packageName=="com.google.android.youtube"
   }
   .map{Entry(it.packageName,pm.getApplicationLabel(it).toString(),tier(c,it.packageName))}
   .toMutableList()
  val youtube=runCatching{pm.getApplicationInfo("com.google.android.youtube",0)}.getOrNull()
  if(youtube!=null && apps.none{it.pkg==youtube.packageName}){
   apps.add(Entry(youtube.packageName,pm.getApplicationLabel(youtube).toString(),tier(c,youtube.packageName)))
  }
  return apps.distinctBy{it.pkg}.sortedBy{it.label.lowercase()}
 }
}
