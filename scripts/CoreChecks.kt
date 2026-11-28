import com.stillfocus.core.*
import java.time.*
fun main(){
 var n=0
 fun test(name:String,ok:Boolean){check(ok){name};println("PASS $name");n++}
 val c=FocusClock(100000,1000,60000,4)
 test("timer monotonic",c.remaining(1,31000,4)==30000L)
 test("timer expires",c.remaining(100001,61001,4)==0L)
 test("reboot wall fallback",c.remaining(130000,500,5)==30000L)
 test("negative wall shift bounded",c.remaining(1,500,5)==60000L)
 val s=Schedule(22*60,6*60,setOf(DayOfWeek.MONDAY))
 test("overnight Monday",s.active(LocalDateTime.parse("2026-11-23T23:00")))
 test("overnight Tuesday",s.active(LocalDateTime.parse("2026-11-24T05:59")))
 test("end exclusive",!s.active(LocalDateTime.parse("2026-11-24T06:00")))
 test("wrong day",!s.active(LocalDateTime.parse("2026-11-25T01:00")))
 test("domain subdomain",hostMatches("m.example.com","example.com"))
 test("domain suffix attack",!hostMatches("notexample.com","example.com"))
 test("phone protected",blockReason("dialer","app",setOf("dialer"),setOf("dialer"),true,true)==null)
 test("settings protected",!safePackage("com.android.settings","app",emptySet()))
 test("selected block",blockReason("game","app",emptySet(),setOf("game"),true,false)!=null)
 test("not selected allowed",blockReason("notes","app",emptySet(),setOf("game"),true,false)==null)
 test("limit only",blockReason("game","app",emptySet(),setOf("game"),false,true)=="Daily limit reached")
 test("shorts matching",shortVideo("com.google.android.youtube",setOf("com.google.android.youtube:id/reel_watch_player")))
 test("normal player not matched",!shortVideo("com.google.android.youtube",setOf("player_view")))
 println("$n checks passed")
}
