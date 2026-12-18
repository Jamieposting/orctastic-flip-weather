package studio.orctastic.flipweather;

import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.Color;
import android.text.Editable;
import android.text.TextWatcher;
import android.os.Bundle;
import android.widget.*;
import android.view.View;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.URLEncoder;
import java.text.DateFormat;
import java.util.Date;

public class SettingsActivity extends Activity {
    private SharedPreferences p; private TextView status, clockStatus; private Button clockToggle; private Typeface regular,bold;
    private final String[] skins={"Stella Red","Classic White","Gloss Black","Emerald Green","Royal Blue","Custom"};
    @Override public void onCreate(Bundle state) {
        super.onCreate(state); p=FlipWidget.prefs(this);regular=getResources().getFont(R.font.clock_regular);bold=getResources().getFont(R.font.clock_bold);
        ScrollView scroll=new ScrollView(this); LinearLayout col=new LinearLayout(this);col.setOrientation(LinearLayout.VERTICAL);int pad=dp(20);col.setPadding(pad,pad,pad,pad);scroll.addView(col);setContentView(scroll);
        TextView title=label("ORCTASTIC\nFlip Weather",24);title.setTypeface(bold);col.addView(title);
        col.addView(label("Independent Roboto typography",14));
        clockToggle=button("Start clock updates");
        col.addView(clockToggle);
        clockStatus=label("",13);
        col.addView(clockStatus);
        clockToggle.setOnClickListener(v->{
            if(ClockUpdateService.isRunning()){
                p.edit().putBoolean(ClockUpdateService.KEY_ENABLED,false).apply();
                ClockUpdateService.stop(this);
            } else {
                if(FlipWidget.ids(this).length==0){
                    Toast.makeText(this,"Add the Fixed Font widget first, then return here",Toast.LENGTH_LONG).show();
                    return;
                }
                p.edit().putBoolean(ClockUpdateService.KEY_ENABLED,true).apply();
                if(!ClockUpdateService.start(this)){
                    p.edit().putBoolean(ClockUpdateService.KEY_ENABLED,false).apply();
                    Toast.makeText(this,"Android did not start clock updates. Try again here.",Toast.LENGTH_LONG).show();
                }
            }
            clockToggle.postDelayed(this::showClockStatus,400);
            clockToggle.postDelayed(this::showClockStatus,1200);
        });
        showClockStatus();
        col.addView(label("Clock skin",17));
        Spinner spinner=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,skins){
            @Override public View getView(int pos,View old,android.view.ViewGroup parent){View v=super.getView(pos,old,parent);if(v instanceof TextView)((TextView)v).setTypeface(regular);return v;}
            @Override public View getDropDownView(int pos,View old,android.view.ViewGroup parent){View v=super.getDropDownView(pos,old,parent);if(v instanceof TextView)((TextView)v).setTypeface(regular);return v;}
        };adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);spinner.setAdapter(adapter);col.addView(spinner);
        for(int i=0;i<skins.length;i++)if(skins[i].equals(p.getString("skin","Stella Red")))spinner.setSelection(i);
        Button panelColor=button(""),digitColor=button("");
        col.addView(panelColor);col.addView(digitColor);
        Runnable updateColors=()->{
            boolean custom="Custom".equals(p.getString("skin","Stella Red"));
            panelColor.setVisibility(custom?View.VISIBLE:View.GONE);
            digitColor.setVisibility(custom?View.VISIBLE:View.GONE);
            panelColor.setText("Flip background: "+ClockColors.hex(p.getInt(ClockColors.PANEL,ClockColors.DEFAULT_PANEL)));
            digitColor.setText("Clock digits: "+ClockColors.hex(p.getInt(ClockColors.DIGITS,ClockColors.DEFAULT_DIGITS)));
        };
        panelColor.setOnClickListener(v->pickColor("Flip background",ClockColors.PANEL,ClockColors.DEFAULT_PANEL,updateColors));
        digitColor.setOnClickListener(v->pickColor("Clock digits",ClockColors.DIGITS,ClockColors.DEFAULT_DIGITS,updateColors));
        updateColors.run();
        spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> a){}public void onItemSelected(AdapterView<?> a,View v,int i,long id){p.edit().putString("skin",skins[i]).apply();updateColors.run();FlipWidget.refreshAll(SettingsActivity.this);}});
        col.addView(label("Temperature units",17));
        Spinner units=new Spinner(this);
        ArrayAdapter<String> unitAdapter=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,Temperature.LABELS){
            @Override public View getView(int pos,View old,android.view.ViewGroup parent){View v=super.getView(pos,old,parent);if(v instanceof TextView)((TextView)v).setTypeface(regular);return v;}
            @Override public View getDropDownView(int pos,View old,android.view.ViewGroup parent){View v=super.getDropDownView(pos,old,parent);if(v instanceof TextView)((TextView)v).setTypeface(regular);return v;}
        };
        unitAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        units.setAdapter(unitAdapter);col.addView(units);
        TextView jamie=label(Temperature.JAMIE_DESCRIPTION,13);col.addView(jamie);
        int selected=0;
        for(int i=0;i<Temperature.MODES.length;i++)if(Temperature.MODES[i].equals(p.getString(Temperature.KEY,"c")))selected=i;
        units.setSelection(selected);jamie.setVisibility(selected==3?View.VISIBLE:View.GONE);
        units.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(AdapterView<?> a){}
            public void onItemSelected(AdapterView<?> a,View v,int i,long id){
                p.edit().putString(Temperature.KEY,Temperature.MODES[i]).apply();
                jamie.setVisibility(i==3?View.VISIBLE:View.GONE);
                FlipWidget.refreshAll(SettingsActivity.this);if(status!=null)showStatus();
            }
        });
        col.addView(label("AM / PM position",17));
        RadioGroup sides=new RadioGroup(this);sides.setOrientation(RadioGroup.HORIZONTAL);
        RadioButton left=new RadioButton(this),right=new RadioButton(this);left.setId(View.generateViewId());right.setId(View.generateViewId());left.setText("Left");right.setText("Right");left.setTypeface(regular);right.setTypeface(regular);sides.addView(left);sides.addView(right);col.addView(sides);sides.check(p.getBoolean("ampm_right",true)?right.getId():left.getId());
        sides.setOnCheckedChangeListener((group,id)->{p.edit().putBoolean("ampm_right",id==right.getId()).apply();FlipWidget.refreshAll(this);});
        TextView offset=label("Top offset: "+p.getInt("top",0)+" dp",16);col.addView(offset);SeekBar seek=new SeekBar(this);seek.setMax(24);seek.setProgress(p.getInt("top",0));col.addView(seek);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){FlipWidget.refreshAll(SettingsActivity.this);}public void onProgressChanged(SeekBar b,int value,boolean user){offset.setText("Top offset: "+value+" dp");p.edit().putInt("top",value).apply();}});
        col.addView(label("Weather location (manual town search)",17));EditText query=new EditText(this);query.setTypeface(regular);query.setSingleLine(true);query.setText(p.getString("place","Blackburn"));col.addView(query);
        Button search=button("Find town");col.addView(search);search.setOnClickListener(v->find(query.getText().toString().trim(),search));
        Button refresh=button("Refresh weather");col.addView(refresh);refresh.setOnClickListener(v->{FlipWidget.schedule(this,true);Toast.makeText(this,"Weather refresh requested",Toast.LENGTH_SHORT).show();});
        Button add=button("Add to home screen");col.addView(add);add.setOnClickListener(v->{AppWidgetManager m=AppWidgetManager.getInstance(this);if(m.isRequestPinAppWidgetSupported()){boolean sent=m.requestPinAppWidget(new ComponentName(this,FlipWidget.class),null,null);if(!sent)Toast.makeText(this,"Use your launcher widget picker",Toast.LENGTH_LONG).show();}else new AlertDialog.Builder(this).setMessage("Long-press your home screen, choose Widgets, then Orctastic Flip Weather.").setPositiveButton("OK",null).show();});
        status=label("",13);col.addView(status);showStatus();
        col.addView(label("The widget paints its own bundled font. Weather refreshes separately in the background and may be delayed by battery or network restrictions. Location search: GeoNames via Open-Meteo. Weather data: Open-Meteo.com. No GPS permission. No advertising. Clock always uses 12-hour time with AM/PM.",13));
        p.registerOnSharedPreferenceChangeListener(listener);
        FlipWidget.schedule(this,true);
    }
    private final SharedPreferences.OnSharedPreferenceChangeListener listener=(prefs,key)->{if(status!=null)runOnUiThread(this::showStatus);};
    @Override protected void onResume(){
        super.onResume();
        FlipWidget.refreshAll(this);
        if(p.getBoolean(ClockUpdateService.KEY_ENABLED,false)) ClockUpdateService.start(this);
        if(status!=null)showStatus();
        showClockStatus();
        clockToggle.postDelayed(this::showClockStatus,900);
    }
    private void showClockStatus(){
        boolean running=ClockUpdateService.isRunning();
        clockToggle.setText(running?"Stop clock updates":"Start clock updates");
        clockStatus.setText(running?
            "Clock updates are on. You can close this window.":
            "Add the home-screen widget, then tap Start clock updates. Android keeps the clock running separately from this window.");
    }
    @Override protected void onDestroy(){if(p!=null)p.unregisterOnSharedPreferenceChangeListener(listener);super.onDestroy();}
    private void showStatus(){long last=p.getLong("updated",0);status.setText(p.getString("place","Blackburn")+"  •  "+Temperature.display(p)+" "+p.getString("condition","Waiting")+"\n"+(last==0?"No weather data yet":"Updated: "+DateFormat.getDateTimeInstance().format(new Date(last))));}
    private void find(String query,Button search){if(query.isEmpty())return;search.setEnabled(false);
        new Thread(()->{try{
            JSONObject response=WeatherJob.getJson("https://geocoding-api.open-meteo.com/v1/search?name="+URLEncoder.encode(query,"UTF-8")+"&count=10&language=en&format=json");
            JSONArray items=response.optJSONArray("results"); if(items==null||items.length()==0)throw new Exception("No matching places");
            String[] labels=new String[items.length()];for(int i=0;i<items.length();i++){JSONObject o=items.getJSONObject(i);labels[i]=o.getString("name")+", "+o.optString("admin1","")+", "+o.optString("country","");}
            runOnUiThread(()->{if(isFinishing()||isDestroyed())return;search.setEnabled(true);new AlertDialog.Builder(this).setTitle("Choose weather location").setItems(labels,(dialog,index)->{try{JSONObject item=items.getJSONObject(index);p.edit().putString("place",item.getString("name")).putString("lat",Double.toString(item.getDouble("latitude"))).putString("lon",Double.toString(item.getDouble("longitude"))).remove("temperature").remove("temperature_c").remove("condition").remove("code").remove("day").remove("updated").apply();FlipWidget.refreshAll(this);FlipWidget.schedule(this,true);showStatus();}catch(Exception e){Toast.makeText(this,"Invalid location",Toast.LENGTH_SHORT).show();}}).show();});
        }catch(Exception e){runOnUiThread(()->{search.setEnabled(true);Toast.makeText(this,"Town search unavailable: "+e.getMessage(),Toast.LENGTH_LONG).show();});}}).start();
    }
    private void pickColor(String title,String key,int fallback,Runnable onSaved){
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);int pad=dp(20);body.setPadding(pad,dp(8),pad,0);
        int initial=p.getInt(key,fallback);
        TextView swatch=label("88:88",30);swatch.setGravity(android.view.Gravity.CENTER);swatch.setTypeface(bold);body.addView(swatch,new LinearLayout.LayoutParams(-1,dp(64)));
        EditText hex=new EditText(this);hex.setTypeface(regular);hex.setSingleLine(true);hex.setHint("#RRGGBB");hex.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);body.addView(hex);
        SeekBar[] bars=new SeekBar[3];String[] names={"Red","Green","Blue"};boolean[] syncing={false};
        Runnable preview=()->{
            Integer chosen=ClockColors.parse(hex.getText().toString());
            if(chosen==null)return;
            int panel=ClockColors.PANEL.equals(key)?chosen:p.getInt(ClockColors.PANEL,ClockColors.DEFAULT_PANEL);
            int digits=ClockColors.DIGITS.equals(key)?chosen:p.getInt(ClockColors.DIGITS,ClockColors.DEFAULT_DIGITS);
            android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,ClockColors.gradient(panel));
            bg.setCornerRadius(dp(7));swatch.setBackground(bg);swatch.setTextColor(digits);
        };
        for(int i=0;i<3;i++){
            body.addView(label(names[i],13));SeekBar b=new SeekBar(this);b.setMax(255);bars[i]=b;body.addView(b);
        }
        hex.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(Editable e){
                if(syncing[0])return;
                Integer value=ClockColors.parse(e.toString());
                if(value==null){hex.setError("Enter six hexadecimal digits");return;}
                hex.setError(null);syncing[0]=true;
                bars[0].setProgress(Color.red(value));bars[1].setProgress(Color.green(value));bars[2].setProgress(Color.blue(value));
                syncing[0]=false;preview.run();
            }
        });
        for(SeekBar bar:bars)bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
            public void onProgressChanged(SeekBar b,int value,boolean user){
                if(!user||syncing[0])return;syncing[0]=true;
                hex.setText(ClockColors.hex(Color.rgb(bars[0].getProgress(),bars[1].getProgress(),bars[2].getProgress())));
                hex.setError(null);syncing[0]=false;preview.run();
            }
        });
        hex.setText(ClockColors.hex(initial));
        ScrollView scroll=new ScrollView(this);scroll.addView(body);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(title).setView(scroll).setNegativeButton("Cancel",null).setPositiveButton("Apply",null).setNeutralButton("Reset",null).create();
        dialog.setOnShowListener(v->{
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
                Integer color=ClockColors.parse(hex.getText().toString());
                if(color==null){hex.setError("Enter a valid #RRGGBB colour");return;}
                p.edit().putInt(key,color).apply();onSaved.run();FlipWidget.refreshAll(this);dialog.dismiss();
            });
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(b->hex.setText(ClockColors.hex(fallback)));
        });
        dialog.show();
    }
    private TextView label(String text,int size){TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setTypeface(regular);t.setPadding(0,dp(7),0,dp(7));return t;}
    private Button button(String text){Button b=new Button(this);b.setTypeface(bold);b.setText(text);b.setAllCaps(false);return b;}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
}
