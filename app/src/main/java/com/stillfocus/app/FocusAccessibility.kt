package com.stillfocus.app

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.*
import androidx.core.graphics.toColorInt
import com.stillfocus.core.*
import java.net.URI

class FocusAccessibility:AccessibilityService(){
    private val store by lazy{Store.get(this)}
    private val handler=Handler(Looper.getMainLooper())
    private var overlay:LinearLayout?=null
    private var blocked=""
    private var bypass="";private var bypassUntil=0L
    private var safe=emptySet<String>();private var lastUsage=0L;private var usages=emptyMap<String,Long>()
    private val pulse=object:Runnable{override fun run(){ runCatching{evaluate()}.onFailure{remove()};handler.postDelayed(this,2000)}}
    override fun onServiceConnected(){super.onServiceConnected();safe=protectedPackages(this);serviceInfo=serviceInfo.apply{flags=flags or AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS};handler.removeCallbacks(pulse);handler.post(pulse)}
    override fun onAccessibilityEvent(event:AccessibilityEvent?){if(event==null)return;val pkg=event.packageName?.toString().orEmpty();if(pkg==packageName)return;if(event.eventType==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && overlay!=null && pkg!=blocked)remove();runCatching{evaluate()}.onFailure{remove()}}
    private fun evaluate(){
        val session=store.active();val scheduled=store.scheduleActive();val focus=session?.kind=="focus";val active=focus||scheduled
        val rules=store.rules();val premium=session?.premium==true && focus
        if(!active && rules.none{it.limit>0}){remove();return}
        val root=rootInActiveWindow?:return
        val pkg=root.packageName?.toString().orEmpty()
        if(pkg==packageName && overlay!=null){
            val r=rules.firstOrNull{it.pkg==blocked}
            if(!active && (r==null || r.limit<=0 || (usages[blocked]?:0L)<r.limit*MINUTE_MS))remove()
            else if(active && r==null && !premium)remove()
            return
        }
        if(!safePackage(pkg,packageName,safe) || pkg==bypass && SystemClock.elapsedRealtime()<bypassUntil){remove();return}
        val now=SystemClock.elapsedRealtime();if(now-lastUsage>10000 || lastUsage==0L){usages=usage(this).associate{it.pkg to it.ms};lastUsage=now}
        val rule=rules.firstOrNull{it.pkg==pkg}
        var reason=blockReason(pkg,packageName,safe,rules.map{it.pkg}.toSet(),active,rule!=null&&rule.limit>0&&(usages[pkg]?:0L)>=rule.limit*MINUTE_MS)
        if(reason==null && premium){
            if(store.prefs.getBoolean("shorts",false) && pkg in setOf("com.instagram.android","com.google.android.youtube","com.facebook.katana")){
                val ids=mutableSetOf<String>();scan(root){n->n.viewIdResourceName?.let{ids.add(it)}};if(shortVideo(pkg,ids))reason="Short-video feed blocked"
            }
            if(reason==null && pkg in setOf("com.android.chrome","org.mozilla.firefox","com.microsoft.emmx")){
                val domains=store.prefs.getString("domains","").orEmpty().split(',').filter{it.isNotBlank()};if(domains.isNotEmpty())scan(root){n->if(n.viewIdResourceName?.substringAfterLast('/') in setOf("url_bar","mozac_browser_toolbar_url_view","url_field")){val value=n.text?.toString().orEmpty();val host=runCatching{URI(if(value.contains("://"))value else "https://$value").host}.getOrNull();if(host!=null && domains.any{hostMatches(host,it)})reason="Website blocked"}}
            }
        }
        if(reason!=null)show(pkg,reason!!) else remove()
    }
    private fun scan(root:AccessibilityNodeInfo,visit:(AccessibilityNodeInfo)->Unit){val queue=ArrayDeque<AccessibilityNodeInfo>();queue.add(root);var count=0;while(queue.isNotEmpty()&&count++<250){val node=queue.removeFirst();visit(node);for(i in 0 until minOf(node.childCount,40))node.getChild(i)?.let{queue.add(it)}}}
    private fun show(pkg:String,reason:String){if(overlay!=null&&blocked==pkg)return;remove();blocked=pkg
        val dp=resources.displayMetrics.density;val layout=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER;setPadding((28*dp).toInt(),(24*dp).toInt(),(28*dp).toInt(),(24*dp).toInt());setBackgroundColor("#173D31".toColorInt())}
        fun text(s:String,size:Float){layout.addView(TextView(this).apply{text=s;textSize=size;gravity=Gravity.CENTER;setTextColor(Color.WHITE);setPadding(0,16,0,16)})}
        text(getString(R.string.overlay_brand),14f);text(getString(R.string.overlay_headline),30f);text(reason,18f);text(getString(R.string.overlay_subhead),16f)
        layout.addView(Button(this).apply{text=getString(R.string.overlay_return_home);setOnClickListener{bypass=pkg;bypassUntil=SystemClock.elapsedRealtime()+1500;remove();performGlobalAction(GLOBAL_ACTION_HOME)}})
        layout.addView(Button(this).apply{text=getString(R.string.overlay_emergency);setOnClickListener{bypass=pkg;bypassUntil=SystemClock.elapsedRealtime()+60000;remove()}})
        layout.addView(Button(this).apply{text=getString(R.string.overlay_open_settings);setOnClickListener{remove();startActivity(android.content.Intent(this@FocusAccessibility,MainActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))}})
        val wm=getSystemService(WindowManager::class.java);val params=WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT)
        runCatching{wm.addView(layout,params)}.onSuccess{overlay=layout}.onFailure{blocked=""}
    }
    private fun remove(){overlay?.let{runCatching{getSystemService(WindowManager::class.java).removeViewImmediate(it)}};overlay=null;blocked=""}
    override fun onInterrupt(){remove()}
    override fun onDestroy(){handler.removeCallbacksAndMessages(null);remove();super.onDestroy()}
}
