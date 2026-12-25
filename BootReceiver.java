package com.example.alarmfa;
import android.content.*;
public class BootReceiver extends BroadcastReceiver { @Override public void onReceive(Context c,Intent i){ if(Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())) for(AlarmData d:AlarmStore.all(c)) if(d.enabled) AlarmScheduler.schedule(c,d); } }
