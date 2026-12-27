package ir.alarmfarsi

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class FriendEntry(val id:Int,val name:String,val phone:String,val lastMeeting:String,val nextMeeting:String)
data class TripEntry(val id:Int,val date:String,val destination:String,val days:Int,val companions:String,val hour:Int=9,val minute:Int=0)

object CompanionTripStore {
 private const val PREF="companion_trip"
 fun friends(c:Context):MutableList<FriendEntry> = try {
  val a=JSONArray(c.getSharedPreferences(PREF,0).getString("friends","[]"))
  (0 until a.length()).map{i->a.getJSONObject(i).let{FriendEntry(it.getInt("id"),it.getString("name"),it.optString("phone",""),it.optString("last",""),it.getString("next"))}}.toMutableList()
 }catch(_:Exception){mutableListOf()}
 fun saveFriends(c:Context,v:List<FriendEntry>){val a=JSONArray();v.forEach{a.put(JSONObject().put("id",it.id).put("name",it.name).put("phone",it.phone).put("last",it.lastMeeting).put("next",it.nextMeeting))};c.getSharedPreferences(PREF,0).edit().putString("friends",a.toString()).apply()}
 fun trips(c:Context):MutableList<TripEntry> = try {
  val a=JSONArray(c.getSharedPreferences(PREF,0).getString("trips","[]"))
  (0 until a.length()).map{i->a.getJSONObject(i).let{TripEntry(it.getInt("id"),it.getString("date"),it.getString("destination"),it.getInt("days"),it.optString("companions",""),it.optInt("hour",9),it.optInt("minute",0))}}.toMutableList()
 }catch(_:Exception){mutableListOf()}
 fun saveTrips(c:Context,v:List<TripEntry>){val a=JSONArray();v.forEach{a.put(JSONObject().put("id",it.id).put("date",it.date).put("destination",it.destination).put("days",it.days).put("companions",it.companions).put("hour",it.hour).put("minute",it.minute))};c.getSharedPreferences(PREF,0).edit().putString("trips",a.toString()).apply()}
 fun schedule(c:Context,type:String,id:Int,at:Long){
  if(at<=System.currentTimeMillis()) return
  val i=Intent(c,FriendTripReceiver::class.java).putExtra("type",type).putExtra("id",id)
  val pi=PendingIntent.getBroadcast(c,if(type=="friend")700000+id else 800000+id,i,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
  val am=c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
  if(Build.VERSION.SDK_INT>=23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi) else am.setExact(AlarmManager.RTC_WAKEUP,at,pi)
 }
 fun cancel(c:Context,type:String,id:Int){val i=Intent(c,FriendTripReceiver::class.java);val pi=PendingIntent.getBroadcast(c,if(type=="friend")700000+id else 800000+id,i,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE);(c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pi);pi.cancel()}
 fun tripReminderTime(date:String,hour:Int,minute:Int):Long = try {
  val p=date.split("-").map{it.toInt()}
  Calendar.getInstance().apply{set(p[0],p[1]-1,p[2],hour,minute,0);set(Calendar.MILLISECOND,0);add(Calendar.DAY_OF_YEAR,-5)}.timeInMillis
 }catch(_:Exception){0L}
 fun reminderTime(date:String,daysBefore:Int):Long = try {
  val p=date.split("-").map{it.toInt()}
  Calendar.getInstance().apply{set(p[0],p[1]-1,p[2],9,0,0);set(Calendar.MILLISECOND,0);add(Calendar.DAY_OF_YEAR,-daysBefore)}.timeInMillis
 }catch(_:Exception){0L}
}
class FriendTripReceiver:BroadcastReceiver(){
 override fun onReceive(c:Context, i:Intent?){
  val type=i?.getStringExtra("type")?:return;val id=i.getIntExtra("id",-1)
  val title=if(type=="friend")"یادآوری دیدار دوست" else "یادآوری سفر"
  val body=if(type=="friend") CompanionTripStore.friends(c).firstOrNull{it.id==id}?.let{"فردا زمان دیدار با ${it.name} است."} else CompanionTripStore.trips(c).firstOrNull{it.id==id}?.let{"تا سفر به ${it.destination} پنج روز یا کمتر باقی مانده است."}
  if(body!=null){
   if(type=="trip"){
    val trip=CompanionTripStore.trips(c).firstOrNull{it.id==id}
    if(trip!=null){
     val parts=trip.date.split("-").map{it.toInt()}
     val next=Calendar.getInstance().apply{timeInMillis=System.currentTimeMillis();add(Calendar.DAY_OF_YEAR,1);set(Calendar.HOUR_OF_DAY,trip.hour);set(Calendar.MINUTE,trip.minute);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}
     val tripDay=Calendar.getInstance().apply{clear();set(parts[0],parts[1]-1,parts[2])}
     if(next.before(tripDay)) CompanionTripStore.schedule(c,"trip",id,next.timeInMillis)
    }
   }
   val nm=c.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
   if(Build.VERSION.SDK_INT>=26) nm.createNotificationChannel(android.app.NotificationChannel("friend_trip","یادآوری دوستان و سفر",android.app.NotificationManager.IMPORTANCE_HIGH))
   val open=PendingIntent.getActivity(c,900000+id,Intent(c,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
   val n=if(Build.VERSION.SDK_INT>=26) android.app.Notification.Builder(c,"friend_trip") else android.app.Notification.Builder(c)
   nm.notify((if(type=="friend")700000 else 800000)+id,n.setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle(title).setContentText(body).setAutoCancel(true).setContentIntent(open).build())
  }
 }
}
