package com.example.alarmfa;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray; import org.json.JSONObject; import java.util.ArrayList; import java.util.List;

public class AlarmStore {
    private static SharedPreferences p(Context c){ return c.getSharedPreferences("alarms", Context.MODE_PRIVATE); }
    public static List<AlarmData> all(Context c){ List<AlarmData> out=new ArrayList<>(); try { JSONArray a=new JSONArray(p(c).getString("items","[]")); for(int i=0;i<a.length();i++){ JSONObject o=a.getJSONObject(i); out.add(new AlarmData(o.getInt("id"),o.getInt("year"),o.getInt("month"),o.getInt("day"),o.getInt("hour"),o.getInt("minute"),o.optString("title","آلارم"),o.optString("sound",""),o.optBoolean("enabled",true),o.optBoolean("daily",false),o.optBoolean("weekly",false),o.optString("note",""))); }}catch(Exception ignored){} return out; }
    public static void save(Context c,List<AlarmData> list){ JSONArray a=new JSONArray(); try { for(AlarmData d:list){ JSONObject o=new JSONObject(); o.put("id",d.id);o.put("year",d.year);o.put("month",d.month);o.put("day",d.day);o.put("hour",d.hour);o.put("minute",d.minute);o.put("title",d.title);o.put("sound",d.soundUri);o.put("enabled",d.enabled);o.put("daily",d.repeatDaily);o.put("weekly",d.repeatWeekly);o.put("note",d.note==null?"":d.note);a.put(o); }}catch(Exception ignored){} p(c).edit().putString("items",a.toString()).apply(); }
}
