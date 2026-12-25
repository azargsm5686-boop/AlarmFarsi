package com.example.alarmfa;

import android.app.AlarmManager; import android.icu.util.PersianCalendar; import android.app.PendingIntent; import android.content.Context; import android.content.Intent; import android.os.Build; import java.util.Calendar; import java.util.TimeZone;

public class AlarmScheduler {
    public static long toEpoch(AlarmData d){ PersianCalendar c=new PersianCalendar(TimeZone.getDefault()); c.clear(); c.set(PersianCalendar.YEAR,d.year); c.set(PersianCalendar.MONTH,d.month-1); c.set(PersianCalendar.DAY_OF_MONTH,d.day); c.set(Calendar.HOUR_OF_DAY,d.hour); c.set(Calendar.MINUTE,d.minute); c.set(Calendar.SECOND,0); c.set(Calendar.MILLISECOND,0); return c.getTimeInMillis(); }
    public static void schedule(Context context, AlarmData d){ if(!d.enabled)return; long at=toEpoch(d); if(at<=System.currentTimeMillis()) return; AlarmManager am=(AlarmManager)context.getSystemService(Context.ALARM_SERVICE); Intent i=new Intent(context,AlarmReceiver.class); i.putExtra("id",d.id); i.putExtra("title",d.title); i.putExtra("sound",d.soundUri==null?"":d.soundUri); i.putExtra("note",d.note==null?"":d.note); PendingIntent pi=PendingIntent.getBroadcast(context,d.id,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE); if(am!=null){ if(Build.VERSION.SDK_INT>=23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi); else am.setExact(AlarmManager.RTC_WAKEUP,at,pi); } }
    public static void cancel(Context context,int id){ Intent i=new Intent(context,AlarmReceiver.class); PendingIntent pi=PendingIntent.getBroadcast(context,id,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE); AlarmManager am=(AlarmManager)context.getSystemService(Context.ALARM_SERVICE); if(am!=null)am.cancel(pi); }
}
