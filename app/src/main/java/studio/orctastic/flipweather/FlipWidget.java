package studio.orctastic.flipweather;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.util.SizeF;
import android.widget.RemoteViews;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

public class FlipWidget extends AppWidgetProvider {
    static final int PERIODIC=410, IMMEDIATE=411;
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("flip",0); }
    static int[] ids(Context c) { return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,FlipWidget.class)); }
    static void refreshAll(Context c) { for(int id:ids(c)) render(c,id); }

    // Weather updates are intentionally independent of the fixed-font clock updates.
    static void schedule(Context c, boolean now) {
        JobScheduler scheduler=c.getSystemService(JobScheduler.class);
        ComponentName service=new ComponentName(c,WeatherJob.class);
        if(ids(c).length>0 && scheduler.getPendingJob(PERIODIC)==null) {
            scheduler.schedule(new JobInfo.Builder(PERIODIC,service)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(30*60*1000L).build());
        }
        if(now) {
            scheduler.schedule(new JobInfo.Builder(IMMEDIATE,service)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build());
        }
    }

    // Cancel the old beta's pending minute alarm without creating a new one.
    private static void cancelLegacyTick(Context c) {
        PendingIntent old=PendingIntent.getBroadcast(c,20,new Intent(c,FlipWidget.class)
                .setAction("studio.orctastic.flipweather.TICK"),
                PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_NO_CREATE);
        if(old!=null) {
            c.getSystemService(AlarmManager.class).cancel(old);
            old.cancel();
        }
    }
    @Override public void onEnabled(Context c) { schedule(c,false); }
    @Override public void onUpdate(Context c,AppWidgetManager manager,int[] ids) {
        for(int id:ids) render(c,id);
        // The framework periodically redraws this cached state even when offline.
        // Only kick the immediate network job here when there is no first forecast.
        boolean initial=prefs(c).getLong("updated",0)==0 &&
                c.getSystemService(JobScheduler.class).getPendingJob(IMMEDIATE)==null;
        schedule(c,initial);
    }
    @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle options) { render(c,id); }
    @Override public void onDisabled(Context c) {
        JobScheduler s=c.getSystemService(JobScheduler.class);
        s.cancel(PERIODIC);
        s.cancel(IMMEDIATE);
        cancelLegacyTick(c);
        ClockUpdateService.stop(c);
    }
    @Override public void onReceive(Context c,Intent i) {
        super.onReceive(c,i);
        String action=i.getAction();
        if(Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) cancelLegacyTick(c);
        if(Intent.ACTION_BOOT_COMPLETED.equals(action)||Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            if(ids(c).length>0) {
                refreshAll(c);
                schedule(c,true);
            }
        } else if(Intent.ACTION_TIME_CHANGED.equals(action)||Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            // Draw cached weather with the current date-dependent unit setting.
            refreshAll(c);
        }
    }
    static void render(Context c,int id) {
        AppWidgetManager manager=AppWidgetManager.getInstance(c);
        Bundle opt=manager.getAppWidgetOptions(id);
        if(Build.VERSION.SDK_INT>=31) {
            ArrayList<SizeF> sizes=opt.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
            if(sizes!=null&&!sizes.isEmpty()&&sizes.size()<=2) {
                Map<SizeF,RemoteViews> layouts=new LinkedHashMap<>();
                for(SizeF s:sizes) {
                    if(s!=null&&s.getWidth()>=100&&s.getHeight()>=60) {
                        layouts.put(s,views(c,Math.round(s.getWidth()),Math.round(s.getHeight())));
                    }
                }
                if(!layouts.isEmpty()) {
                    manager.updateAppWidget(id,new RemoteViews(layouts));
                    return;
                }
            }
        }
        int w=opt.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,300), h=opt.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,140);
        if(c.getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE){
            w=opt.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,w);h=opt.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,h);
        }
        manager.updateAppWidget(id,views(c,w<100?300:w,h<60?140:h));
    }

    static RemoteViews views(Context c,int w,int h) {
        SharedPreferences p=prefs(c);
        long time=System.currentTimeMillis();
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.flip_widget);
        v.setImageViewBitmap(R.id.widget_art,ClockArt.draw(c,w,h,time));
        String formatted=new java.text.SimpleDateFormat("hh:mm a", java.util.Locale.UK)
                .format(new java.util.Date(time));
        v.setContentDescription(R.id.widget_art,formatted+", "+p.getString("place","Blackburn")+
                ", "+Temperature.display(p)+", "+ClockArt.condition(p));
        Intent open=new Intent(c,SettingsActivity.class);
        PendingIntent click=PendingIntent.getActivity(c,0,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        v.setOnClickPendingIntent(R.id.widget_root,click);
        return v;
    }
}
