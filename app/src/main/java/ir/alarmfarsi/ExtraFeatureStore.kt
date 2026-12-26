package ir.alarmfarsi

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Birthday(val id:Int,val name:String,val birthYear:Int,val month:Int,val day:Int,val hour:Int,val minute:Int,val soundUri:String)
data class SportMove(val name:String,val sets:Int,val reps:Int)
data class SportSession(val day:Int,val at:Long,val moveName:String,val sets:Int,val reps:Int)

object ExtraFeatureStore {
 private const val PREFS="extra_features"
 fun birthdays(c:Context):MutableList<Birthday> = try {
  val a=JSONArray(c.getSharedPreferences(PREFS,0).getString("birthdays","[]"))
  (0 until a.length()).map { i -> a.getJSONObject(i).let { Birthday(it.getInt("id"),it.getString("name"),it.optInt("birthYear",0),it.getInt("month"),it.getInt("day"),it.optInt("hour",9),it.optInt("minute",0),it.optString("soundUri","")) } }.toMutableList()
 } catch (_:Exception){ mutableListOf() }
 fun saveBirthdays(c:Context,items:List<Birthday>){ val a=JSONArray(); items.forEach{a.put(JSONObject().put("id",it.id).put("name",it.name).put("birthYear",it.birthYear).put("month",it.month).put("day",it.day).put("hour",it.hour).put("minute",it.minute).put("soundUri",it.soundUri))}; c.getSharedPreferences(PREFS,0).edit().putString("birthdays",a.toString()).apply() }
 fun plans(c:Context):MutableMap<Int,MutableList<SportMove>> = try {
  val root=JSONObject(c.getSharedPreferences(PREFS,0).getString("plans","{}")); (1..7).associateWith { d -> val a=root.optJSONArray(d.toString())?:JSONArray(); (0 until a.length()).map{i->a.getJSONObject(i).let{SportMove(it.getString("name"),it.getInt("sets"),it.getInt("reps"))}}.toMutableList() }.toMutableMap()
 } catch (_:Exception){ (1..7).associateWith{ mutableListOf<SportMove>() }.toMutableMap() }
 fun savePlans(c:Context,plans:Map<Int,List<SportMove>>){val root=JSONObject(); plans.forEach{(d,moves)->val a=JSONArray();moves.take(10).forEach{a.put(JSONObject().put("name",it.name).put("sets",it.sets).put("reps",it.reps))};root.put(d.toString(),a)};c.getSharedPreferences(PREFS,0).edit().putString("plans",root.toString()).apply()}
 fun sessions(c:Context):MutableList<SportSession> = try { val a=JSONArray(c.getSharedPreferences(PREFS,0).getString("sessions","[]"));(0 until a.length()).map{i->a.getJSONObject(i).let{SportSession(it.getInt("day"),it.getLong("at"),it.getString("move"),it.getInt("sets"),it.getInt("reps"))}}.toMutableList() }catch(_:Exception){mutableListOf()}
 fun saveSessions(c:Context,items:List<SportSession>){val a=JSONArray();items.forEach{a.put(JSONObject().put("day",it.day).put("at",it.at).put("move",it.moveName).put("sets",it.sets).put("reps",it.reps))};c.getSharedPreferences(PREFS,0).edit().putString("sessions",a.toString()).apply()}
}