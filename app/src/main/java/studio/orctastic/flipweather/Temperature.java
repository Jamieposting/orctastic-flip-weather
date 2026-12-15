package studio.orctastic.flipweather;

import android.content.SharedPreferences;
import java.util.Calendar;

/** Temperature preferences and backwards-compatible Celsius cache. */
final class Temperature {
    static final String KEY="temperature_units";
    static final String[] MODES={"c","f","dual","jamie"};
    static final String[] LABELS={"Celsius (°C)","Fahrenheit (°F)","Both units","Automatic seasonal units (Jamie Mode)"};
    static final String JAMIE_DESCRIPTION="The developer finds warmer temperatures more intuitive in Fahrenheit, whilst colder temperatures make considerably more sense in Celsius.\n\nThis mode automatically switches to Fahrenheit on 1 May and returns to Celsius on 1 November.\n\nCaution: May induce lifelong crippling autism, social dysfunction and an obsessional, detail-oriented fascination with vintage 1990s football shirts.\n\nAdditional side effects may include an irrational hatred of incorrectly reproduced collars, excessive eBay browsing and the inability to accept embroidered badges where flocked badges are historically appropriate.\n\nNo clinical trials have been conducted. The developer is a sample size of one.";
    static boolean summer(int month){return month>=Calendar.MAY && month<Calendar.NOVEMBER;}
    static String format(double c,String mode,int month){
        if(!Double.isFinite(c))return "—°";
        String cs=Math.round(c)+"°C",fs=Math.round(c*9.0/5.0+32.0)+"°F";
        if("dual".equals(mode))return cs+" / "+fs;
        if("f".equals(mode)||("jamie".equals(mode)&&summer(month)))return fs;
        return cs;
    }
    static String display(SharedPreferences p){
        String value=p.getString("temperature_c",null);
        if(value==null)value=p.getString("temperature","").replace("°","");
        double c;
        try{c=Double.parseDouble(value);}catch(NumberFormatException e){c=Double.NaN;}
        return format(c,p.getString(KEY,"c"),Calendar.getInstance().get(Calendar.MONTH));
    }
}
