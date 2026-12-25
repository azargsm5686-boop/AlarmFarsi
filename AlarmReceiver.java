package com.example.alarmfa;
import android.app.*; import android.content.*; import android.media.Ringtone; import android.media.RingtoneManager; import android.net.Uri; import android.os.*;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i){ String title=i.getStringExtra("title"); String sound=i.getStringExtra("sound"); String note=i.getStringExtra("note"); Uri uri=(sound==null||sound.isEmpty())?RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM):Uri.parse(sound); try { Ringtone r=RingtoneManager.getRingtone(c,uri); if(r!=null)r.play(); }catch(Exception ignored){} Intent show=new Intent(c,MainActivity.class); show.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP); show.putExtra("fired",true); show.putExtra("title",title); show.putExtra("note",note); c.startActivity(show); }
}
