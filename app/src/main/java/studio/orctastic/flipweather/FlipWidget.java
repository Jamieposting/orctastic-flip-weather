package studio.orctastic.flipweather;

import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.TypedValue;
import android.widget.RemoteViews;

public class FlipWidget extends AppWidgetProvider {
    static final int PERIODIC=410, IMMEDIATE=411;
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("flip",0); }
    static int[] ids(Context c) { return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,FlipWidget.class)); }
    static void refreshAll(Context c) { for(int id:ids(c)) render(c,id); }
    static void schedule(Context c, boolean now) {
        JobScheduler scheduler=c.getSystemService(JobScheduler.class);
        ComponentName service=new ComponentName(c,WeatherJob.class);
        if(ids(c).length>0 && scheduler.getPendingJob(PERIODIC)==null) {
            scheduler.schedule(new JobInfo.Builder(PERIODIC,service).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(30*60*1000L).build());
        }
        if(now) scheduler.schedule(new JobInfo.Builder(IMMEDIATE,service).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build());
    }
    static final String TICK="studio.orctastic.flipweather.TICK";
    static android.app.PendingIntent tick(Context c) {
        return PendingIntent.getBroadcast(c, 20, new Intent(c,FlipWidget.class).setAction(TICK), PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
    static boolean exactAllowed(Context c) { return android.os.Build.VERSION.SDK_INT<31 || c.getSystemService(android.app.AlarmManager.class).canScheduleExactAlarms(); }
    static void scheduleTick(Context c) {
        android.app.AlarmManager a=c.getSystemService(android.app.AlarmManager.class);
        if(ids(c).length==0) { a.cancel(tick(c)); return; }
        long next=(System.currentTimeMillis()/60000+1)*60000+80;
        try { if(exactAllowed(c)) a.setExact(android.app.AlarmManager.RTC,next,tick(c)); else a.set(android.app.AlarmManager.RTC,next,tick(c)); }
        catch(SecurityException e) { a.set(android.app.AlarmManager.RTC,next,tick(c)); }
    }
    @Override public void onEnabled(Context c) { schedule(c,true); scheduleTick(c); }
    @Override public void onUpdate(Context c,AppWidgetManager manager,int[] ids) { for(int id:ids) render(c,id); schedule(c,true); scheduleTick(c); }
    @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle options) { render(c,id); scheduleTick(c); }
    @Override public void onDisabled(Context c) { JobScheduler s=c.getSystemService(JobScheduler.class); s.cancel(PERIODIC); s.cancel(IMMEDIATE); c.getSystemService(android.app.AlarmManager.class).cancel(tick(c)); }
    @Override public void onReceive(Context c,Intent i) { super.onReceive(c,i); String action=i.getAction(); if(ids(c).length>0 && (TICK.equals(action)||Intent.ACTION_BOOT_COMPLETED.equals(action)||Intent.ACTION_TIME_CHANGED.equals(action)||Intent.ACTION_TIMEZONE_CHANGED.equals(action)||"android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED".equals(action)||Intent.ACTION_MY_PACKAGE_REPLACED.equals(action))) { refreshAll(c); scheduleTick(c); if(Intent.ACTION_BOOT_COMPLETED.equals(action)||Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) schedule(c,true); } }
    static void render(Context c,int id) {
        AppWidgetManager manager=AppWidgetManager.getInstance(c);
        Bundle opt=manager.getAppWidgetOptions(id);
        int w=opt.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,300), h=opt.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,140);
        if(c.getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE){w=opt.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,w);h=opt.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,h);}
        if(w<100) w=300; if(h<60) h=140;
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.flip_widget);
        v.setImageViewBitmap(R.id.widget_art,ClockArt.draw(c,w,h));
        v.setContentDescription(R.id.widget_art,new java.text.SimpleDateFormat("hh:mm a",java.util.Locale.UK).format(new java.util.Date())+", "+prefs(c).getString("place","Blackburn")+", "+prefs(c).getString("temperature","Weather unavailable"));
        Intent open=new Intent(c,SettingsActivity.class);
        PendingIntent click=PendingIntent.getActivity(c,0,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        v.setOnClickPendingIntent(R.id.widget_art,click); manager.updateAppWidget(id,v);
    }
}
