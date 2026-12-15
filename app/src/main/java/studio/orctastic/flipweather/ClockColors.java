package studio.orctastic.flipweather;

import android.graphics.Color;
import java.util.Locale;

/** Opaque user-selected RGB colours and derived split-flap shading. */
final class ClockColors {
    static final String PANEL="custom_panel", DIGITS="custom_digits";
    static final int DEFAULT_PANEL=0xffd92c36, DEFAULT_DIGITS=Color.WHITE;
    static int mix(int a,int b,float f){
        return Color.rgb(Math.round(Color.red(a)*(1-f)+Color.red(b)*f),Math.round(Color.green(a)*(1-f)+Color.green(b)*f),Math.round(Color.blue(a)*(1-f)+Color.blue(b)*f));
    }
    static int[] gradient(int base){
        return new int[]{mix(base,Color.WHITE,.22f),mix(base,Color.BLACK,.22f),base,mix(base,Color.BLACK,.40f)};
    }
    static String hex(int color){return String.format(Locale.ROOT,"#%06X",color&0xffffff);}
    static Integer parse(String input){
        String s=input.trim();
        if(s.startsWith("#"))s=s.substring(1);
        if(!s.matches("[0-9a-fA-F]{6}"))return null;
        return 0xff000000|Integer.parseInt(s,16);
    }
    static boolean light(int ink){return (Color.red(ink)*299+Color.green(ink)*587+Color.blue(ink)*114)>=128000;}
}
