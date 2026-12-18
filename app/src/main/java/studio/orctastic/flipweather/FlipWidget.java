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
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.util.SizeF;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

public class FlipWidget extends AppWidgetProvider {
    static final int PERIODIC=410, IMMEDIATE=411;
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("flip",0); }
    static int[] ids(Context c) { return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,FlipWidget.class)); }
    static void refreshAll(Context c) { for(int id:ids(c)) render(c,id); }

    // Weather updates are intentionally independent of the clock's launcher-owned ticker.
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
        ClockArt.Geometry g=ClockArt.geometry(c,w,h);
        float unit=w*c.getResources().getDisplayMetrics().density/340f;
        float height=h*340f/w;
        int ink=ClockArt.ink(p);
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.flip_widget);
        v.setImageViewBitmap(R.id.widget_art,ClockArt.draw(c,w,h));
        v.setContentDescription(R.id.widget_art,p.getString("place","Blackburn")+", "+Temperature.display(p)+
                ", "+ClockArt.condition(p));
        Intent open=new Intent(c,SettingsActivity.class);
        PendingIntent click=PendingIntent.getActivity(c,0,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        v.setOnClickPendingIntent(R.id.widget_root,click);

        float center=g.top+g.panelH*.48f;
        // Packaged Roboto Bold has tabular digits at 1175/2048 em. Set the
        // inter-glyph advance to one flap pitch so both digits remain centred
        // on their own panels even when the height limits the font size.
        float spacing=77/g.digitSize-(1175f/2048f);
        label(v,R.id.live_hours,unit,height,5,158,center,g.panelH*.95f,g.digitSize,ink);
        label(v,R.id.live_minutes,unit,height,181,334,center,g.panelH*.95f,g.digitSize,ink);
        v.setFloat(R.id.live_hours,"setLetterSpacing",spacing);
        v.setFloat(R.id.live_minutes,"setLetterSpacing",spacing);

        v.setImageViewBitmap(R.id.widget_hinges,ClockArt.hinges(Math.min(unit,1000f/340f),g.panelH));
        box(v,R.id.widget_hinges,unit,height,0,340,g.top+g.panelH*.5f-3,g.top+g.panelH*.5f+3);

        float pillX=p.getBoolean("ampm_right",true)?331-ClockArt.AMPM_WIDTH:8;
        label(v,R.id.live_ampm,unit,height,pillX-1,pillX+ClockArt.AMPM_WIDTH+1,
                g.top+g.panelH-2.5f-g.ampmSize/2,g.ampmSize*1.3f,g.ampmSize,ink);
        label(v,R.id.live_date,unit,height,5,185,g.top+g.panelH+g.weatherH*.29f,
                g.dateSize*1.40f,g.dateSize,Color.WHITE);
        return v;
    }
    private static void label(RemoteViews v,int id,float unit,float height,float left,float right,
                              float center,float rowHeight,float size,int color) {
        v.setTextColor(id,color);
        v.setTextViewTextSize(id,TypedValue.COMPLEX_UNIT_PX,size*unit);
        box(v,id,unit,height,left,right,center-rowHeight/2,center+rowHeight/2);
    }
    private static void box(RemoteViews v,int id,float unit,float height,float left,float right,float top,float bottom) {
        v.setViewPadding(id,Math.max(0,Math.round(left*unit)),Math.max(0,Math.round(top*unit)),
                Math.max(0,Math.round((340-right)*unit)),Math.max(0,Math.round((height-bottom)*unit)));
        v.setViewVisibility(id,View.VISIBLE);
    }
}
