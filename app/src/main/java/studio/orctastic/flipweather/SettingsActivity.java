package studio.orctastic.flipweather;

import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.widget.*;
import android.view.View;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.URLEncoder;
import java.text.DateFormat;
import java.util.Date;

public class SettingsActivity extends Activity {
    private SharedPreferences p; private TextView status; private Typeface regular,bold;
    private final String[] skins={"Stella Red","Classic White","Gloss Black","Emerald Green","Royal Blue"};
    @Override public void onCreate(Bundle state) {
        super.onCreate(state); p=FlipWidget.prefs(this);regular=getResources().getFont(R.font.clock_regular);bold=getResources().getFont(R.font.clock_bold);
        ScrollView scroll=new ScrollView(this); LinearLayout col=new LinearLayout(this);col.setOrientation(1);int pad=dp(20);col.setPadding(pad,pad,pad,pad);scroll.addView(col);setContentView(scroll);
        TextView title=label("ORCTASTIC\nFlip Weather",24);title.setTypeface(bold);col.addView(title);
        col.addView(label("Beta 0.1  •  Independent Roboto typography",14));
        col.addView(label("Clock skin",17));
        Spinner spinner=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,skins){
            @Override public View getView(int pos,View old,android.view.ViewGroup parent){View v=super.getView(pos,old,parent);if(v instanceof TextView)((TextView)v).setTypeface(regular);return v;}
            @Override public View getDropDownView(int pos,View old,android.view.ViewGroup parent){View v=super.getDropDownView(pos,old,parent);if(v instanceof TextView)((TextView)v).setTypeface(regular);return v;}
        };adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);spinner.setAdapter(adapter);col.addView(spinner);
        for(int i=0;i<skins.length;i++)if(skins[i].equals(p.getString("skin","Stella Red")))spinner.setSelection(i);
        spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> a){}public void onItemSelected(AdapterView<?> a,View v,int i,long id){p.edit().putString("skin",skins[i]).apply();FlipWidget.refreshAll(SettingsActivity.this);}});
        col.addView(label("AM / PM position",17));
        RadioGroup sides=new RadioGroup(this);sides.setOrientation(RadioGroup.HORIZONTAL);
        RadioButton left=new RadioButton(this),right=new RadioButton(this);left.setId(View.generateViewId());right.setId(View.generateViewId());left.setText("Left");right.setText("Right");left.setTypeface(regular);right.setTypeface(regular);sides.addView(left);sides.addView(right);col.addView(sides);sides.check(p.getBoolean("ampm_right",true)?right.getId():left.getId());
        sides.setOnCheckedChangeListener((group,id)->{p.edit().putBoolean("ampm_right",id==right.getId()).apply();FlipWidget.refreshAll(this);});
        Button exact=button("Enable precise clock updates");col.addView(exact);exact.setOnClickListener(v->{if(FlipWidget.exactAllowed(this)){Toast.makeText(this,"Precise updates already enabled",Toast.LENGTH_SHORT).show();return;}try{startActivity(new android.content.Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,android.net.Uri.parse("package:"+getPackageName())));}catch(Exception e){Toast.makeText(this,"Allow alarms and reminders in Android settings",Toast.LENGTH_LONG).show();}});
        col.addView(label("On Android 12 and later, allow precise alarms for minute-boundary clock updates. The clock does not wake the sleeping device.",13));
        TextView offset=label("Top offset: "+p.getInt("top",0)+" dp",16);col.addView(offset);SeekBar seek=new SeekBar(this);seek.setMax(24);seek.setProgress(p.getInt("top",0));col.addView(seek);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){FlipWidget.refreshAll(SettingsActivity.this);}public void onProgressChanged(SeekBar b,int value,boolean user){offset.setText("Top offset: "+value+" dp");p.edit().putInt("top",value).apply();}});
        col.addView(label("Weather location (manual town search)",17));EditText query=new EditText(this);query.setTypeface(regular);query.setSingleLine(true);query.setText(p.getString("place","Blackburn"));col.addView(query);
        Button search=button("Find town");col.addView(search);search.setOnClickListener(v->find(query.getText().toString().trim(),search));
        Button refresh=button("Refresh weather");col.addView(refresh);refresh.setOnClickListener(v->{FlipWidget.schedule(this,true);Toast.makeText(this,"Weather refresh requested",Toast.LENGTH_SHORT).show();});
        Button add=button("Add to home screen");col.addView(add);add.setOnClickListener(v->{AppWidgetManager m=AppWidgetManager.getInstance(this);if(m.isRequestPinAppWidgetSupported()){boolean sent=m.requestPinAppWidget(new ComponentName(this,FlipWidget.class),null,null);if(!sent)Toast.makeText(this,"Use your launcher widget picker",Toast.LENGTH_LONG).show();}else new AlertDialog.Builder(this).setMessage("Long-press your home screen, choose Widgets, then Orctastic Flip Weather.").setPositiveButton("OK",null).show();});
        status=label("",13);col.addView(status);showStatus();
        col.addView(label("Weather data: Open-Meteo.com • Location search: GeoNames via Open-Meteo. No GPS permission. No advertising. Clock always uses 12-hour time with AM/PM.",13));
        p.registerOnSharedPreferenceChangeListener(listener);
        FlipWidget.schedule(this,true);
    }
    private final SharedPreferences.OnSharedPreferenceChangeListener listener=(prefs,key)->{if(status!=null)runOnUiThread(this::showStatus);};
    @Override protected void onResume(){super.onResume();FlipWidget.refreshAll(this);FlipWidget.scheduleTick(this);if(status!=null)showStatus();}
    @Override protected void onDestroy(){if(p!=null)p.unregisterOnSharedPreferenceChangeListener(listener);super.onDestroy();}
    private void showStatus(){long last=p.getLong("updated",0);status.setText((FlipWidget.exactAllowed(this)?"Precise updates enabled":"Precise updates not enabled; clock may lag")+"\n"+p.getString("place","Blackburn")+"  •  "+p.getString("temperature","—°")+" "+p.getString("condition","Waiting")+"\n"+(last==0?"No weather data yet":"Updated: "+DateFormat.getDateTimeInstance().format(new Date(last))));}
    private void find(String query,Button search){if(query.isEmpty())return;search.setEnabled(false);
        new Thread(()->{try{
            JSONObject response=WeatherJob.getJson("https://geocoding-api.open-meteo.com/v1/search?name="+URLEncoder.encode(query,"UTF-8")+"&count=10&language=en&format=json");
            JSONArray items=response.optJSONArray("results"); if(items==null||items.length()==0)throw new Exception("No matching places");
            String[] labels=new String[items.length()];for(int i=0;i<items.length();i++){JSONObject o=items.getJSONObject(i);labels[i]=o.getString("name")+", "+o.optString("admin1","")+", "+o.optString("country","");}
            runOnUiThread(()->{if(isFinishing()||isDestroyed())return;search.setEnabled(true);new AlertDialog.Builder(this).setTitle("Choose weather location").setItems(labels,(dialog,index)->{try{JSONObject item=items.getJSONObject(index);p.edit().putString("place",item.getString("name")).putString("lat",Double.toString(item.getDouble("latitude"))).putString("lon",Double.toString(item.getDouble("longitude"))).remove("temperature").remove("condition").remove("code").remove("day").remove("updated").apply();FlipWidget.refreshAll(this);FlipWidget.schedule(this,true);showStatus();}catch(Exception e){Toast.makeText(this,"Invalid location",Toast.LENGTH_SHORT).show();}}).show();});
        }catch(Exception e){runOnUiThread(()->{search.setEnabled(true);Toast.makeText(this,"Town search unavailable: "+e.getMessage(),Toast.LENGTH_LONG).show();});}}).start();
    }
    private TextView label(String text,int size){TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setTypeface(regular);t.setPadding(0,dp(7),0,dp(7));return t;}
    private Button button(String text){Button b=new Button(this);b.setTypeface(bold);b.setText(text);b.setAllCaps(false);return b;}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
}
