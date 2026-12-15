package studio.orctastic.flipweather;

import android.app.job.JobParameters;
import android.app.job.JobService;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Future;

public class WeatherJob extends JobService {
    private final ExecutorService executor=Executors.newSingleThreadExecutor();
    private final ConcurrentHashMap<JobParameters,Future<?>> active=new ConcurrentHashMap<>();
    @Override public boolean onStartJob(JobParameters args) {
        Future<?> future=executor.submit(()->{
            boolean retry=false;
            try {
                SharedPreferences p=FlipWidget.prefs(this);
                String lat=p.getString("lat","53.75"),lon=p.getString("lon","-2.48");
                String url=String.format(Locale.US,"https://api.open-meteo.com/v1/forecast?latitude=%s&longitude=%s&current=temperature_2m,weather_code,is_day&timezone=auto",lat,lon);
                JSONObject current=getJson(url).getJSONObject("current");
                int code=current.getInt("weather_code"),day=current.optInt("is_day",1);
                double tempC=current.getDouble("temperature_2m");
                String temp=Math.round(tempC)+"°";
                if(!Thread.currentThread().isInterrupted() && lat.equals(p.getString("lat","53.75")) && lon.equals(p.getString("lon","-2.48"))) {
                    p.edit().putString("temperature",temp).putString("temperature_c",Double.toString(tempC)).putString("condition",describe(code)).putInt("code",code).putInt("day",day).putLong("updated",System.currentTimeMillis()).apply();
                }
            } catch(Exception e) { retry=true; }
            final boolean failed=retry;
            new Handler(Looper.getMainLooper()).post(()->{
                if(active.remove(args)!=null) { FlipWidget.refreshAll(this); jobFinished(args,failed); }
            });
        });
        active.put(args,future); return true;
    }
    @Override public boolean onStopJob(JobParameters args) { Future<?> f=active.remove(args);if(f!=null) f.cancel(true);return true; }
    @Override public void onDestroy() { executor.shutdownNow();super.onDestroy(); }
    static JSONObject getJson(String url) throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        c.setConnectTimeout(10000); c.setReadTimeout(10000);c.setRequestProperty("Accept","application/json");
        try {
            if(c.getResponseCode()!=200) throw new java.io.IOException("HTTP "+c.getResponseCode());
            try(InputStream input=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buf=new byte[4096];int n;while((n=input.read(buf))!=-1){out.write(buf,0,n);if(out.size()>1000000)throw new java.io.IOException("Response too large");}
                return new JSONObject(out.toString("UTF-8"));
            }
        } finally { c.disconnect(); }
    }
    static String describe(int code) {
        if(code==0)return "Clear";if(code==1)return "Mostly clear";if(code==2)return "Partly cloudy";if(code==3)return "Cloudy";
        if(code==45||code==48)return "Fog";if(code>=51&&code<=57)return "Drizzle";
        if((code>=71&&code<=77)||code==85||code==86)return "Snow";if(code>=95)return "Thunder";
        if(code>=80&&code<=82)return "Showers";return "Rain";
    }
}
