package com.devyash.studyapp

import android.content.Context

object SitePolicy{
 val builtInBlocked=listOf("youtube.com","youtu.be","instagram.com","tiktok.com","facebook.com","x.com","twitter.com","reddit.com","snapchat.com","twitch.tv","pinterest.com","netflix.com","primevideo.com","hotstar.com")
 val studyDomains=listOf("mathongo.com","quizrr.in","quizrr.com","pw.live","physicswallah.live","pwskills.com","allen.in","allen.ac.in","unacademy.com","ncert.nic.in","nta.ac.in","jeemain.nta.nic.in","byjus.com")
 private const val PREF="site_policy"
 fun custom(c:Context): Set<String> = c.getSharedPreferences(PREF,0).getStringSet("custom",emptySet())?:emptySet()
 fun add(c:Context,domain:String){val d=normalize(domain);if(d.isBlank()||isBuiltIn(d)||isStudy(d))return;val s=custom(c).toMutableSet();s.add(d);c.getSharedPreferences(PREF,0).edit().putStringSet("custom",s).apply()}
 fun remove(c:Context,domain:String){val s=custom(c).toMutableSet();s.remove(normalize(domain));c.getSharedPreferences(PREF,0).edit().putStringSet("custom",s).apply()}
 fun normalize(s:String)=s.trim().lowercase().removePrefix("https://").removePrefix("http://").removePrefix("www.").substringBefore('/').substringBefore(':')
 fun isBuiltIn(d:String)=builtInBlocked.any{d==it||d.endsWith("."+it)}
 fun isStudy(d:String)=studyDomains.any{d==it||d.endsWith("."+it)}
 fun isBlocked(c:Context,d:String)=isBuiltIn(normalize(d))||custom(c).any{normalize(d)==it||normalize(d).endsWith("."+it)}
}
