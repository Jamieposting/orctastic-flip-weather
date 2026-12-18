package studio.orctastic.flipweather;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;

/** Draw fixed clock surfaces and cached weather; the launcher draws the live text. */
final class ClockArt {
    private final Canvas c;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Typeface regular,bold;
    private ClockArt(Context ctx,Canvas canvas){c=canvas;regular=ctx.getResources().getFont(R.font.clock_regular);bold=ctx.getResources().getFont(R.font.clock_bold);}
    static final class Geometry {
        final float top, panelH, weatherH, digitSize, ampmSize, dateSize;
        Geometry(float height,int dpW,int topDp) {
            top=Math.min(height*.19f,topDp*340f/dpW);
            height-=top;
            panelH=Math.max(30,Math.min(112,height*.69f));
            weatherH=Math.max(16,Math.min(48,height-panelH));
            digitSize=Math.min(76*1.15f,panelH*.87f);
            ampmSize=Math.max(7,Math.min(11,panelH*.12f));
            dateSize=Math.min(14,weatherH*.32f);
        }
    }
    static Geometry geometry(Context ctx,int dpW,int dpH) {
        return new Geometry(dpH*340f/dpW,dpW,FlipWidget.prefs(ctx).getInt("top",0));
    }
    static Bitmap draw(Context ctx,int dpW,int dpH){
        float density=Math.min(2f,ctx.getResources().getDisplayMetrics().density);
        int w=Math.max(180,Math.min(1000,Math.round(dpW*density))),h=Math.max(90,Math.min(500,Math.round(dpH*density)));
        Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        ClockArt a=new ClockArt(ctx,new Canvas(b));
        a.c.scale(w/340f,h*dpW/(340f*dpH)); a.render(FlipWidget.prefs(ctx),geometry(ctx,dpW,dpH));return b;
    }
    private int color(String s){return Color.parseColor(s);}
    private void fill(int color){p.reset();p.setAntiAlias(true);p.setColor(color);}
    private void text(String str,float x,float baseline,float size,Typeface face,int color,Paint.Align align,boolean shadow){fill(color);p.setTypeface(face);p.setTextSize(size);p.setTextAlign(align);if(shadow)p.setShadowLayer(2,0,1,0xff111111);c.drawText(str,x,baseline,p);p.clearShadowLayer();}
    private void fitText(String str,float x,float baseline,float maxWidth,float size,Typeface face,int color,Paint.Align align){fill(color);p.setTypeface(face);p.setTextSize(size);while(p.measureText(str)>maxWidth&&size>7){size-=.5f;p.setTextSize(size);} text(str,x,baseline,size,face,color,align,true);}
    static int ink(SharedPreferences pref) {
        switch(pref.getString("skin","Stella Red")) {
            case "Classic White": return 0xff202124;
            case "Custom": return pref.getInt(ClockColors.DIGITS,ClockColors.DEFAULT_DIGITS);
            default: return Color.WHITE;
        }
    }
    static final float[] PANELS={5,82,181,258};
    static final float AMPM_WIDTH=23f;
    private void render(SharedPreferences pref,Geometry g){
        c.translate(0,g.top);
        float h=g.panelH, weatherH=g.weatherH;
        int[] skin={color("#F24950"),color("#B21726"),color("#D92C36"),color("#8C0B16")};int ink=ink(pref);
        switch(pref.getString("skin","Stella Red")){
            case "Classic White":skin=new int[]{0xffffffff,0xffb7bbc1,0xfff5f5f5,0xffd2d3d5};break;
            case "Gloss Black":skin=new int[]{0xff55585c,0xff191a1d,0xff343639,0xff08090a};break;
            case "Emerald Green":skin=new int[]{0xff2fb882,0xff086148,0xff169a6b,0xff073e2d};break;
            case "Royal Blue":skin=new int[]{0xff568eff,0xff183da2,0xff2e63db,0xff10266c};break;
            case "Custom":skin=ClockColors.gradient(pref.getInt(ClockColors.PANEL,ClockColors.DEFAULT_PANEL));break;
        }
        for(float x:PANELS) panel(x,0,76,h,skin);
        boolean right=pref.getBoolean("ampm_right",true);
        float pillX=right?331-AMPM_WIDTH:8;
        fill(ink==Color.WHITE?0x99000000:ink==0xff202124?0xcceeeeee:ClockColors.light(ink)?Color.BLACK:Color.WHITE);
        c.drawRoundRect(new RectF(pillX,h-3-g.ampmSize,pillX+AMPM_WIDTH,h-2),2,2,p);
        fill("Custom".equals(pref.getString("skin","Stella Red"))?ink:Color.WHITE);p.setShadowLayer(2,0,1,0xff111111);float r=Math.min(4.4f,h*.045f);c.drawCircle(169.5f,h*.40f,r,p);c.drawCircle(169.5f,h*.67f,r,p);p.clearShadowLayer();
        float label=Math.min(14,weatherH*.32f), y=h+weatherH*.38f, y2=h+weatherH*.80f;
        fitText(pref.getString("place","Blackburn"),5,y2,180,label,regular,Color.WHITE,Paint.Align.LEFT);
        String cond=condition(pref);
        weather(pref.getInt("code",-1),pref.getInt("day",1),205,h+weatherH*.50f,Math.min(19,weatherH*.39f));
        fitText(Temperature.display(pref),335,y,99,Math.min(20,weatherH*.44f),bold,Color.WHITE,Paint.Align.RIGHT);
        fitText(cond,335,y2,99,Math.min(13,weatherH*.30f),regular,Color.WHITE,Paint.Align.RIGHT);
    }
    static String condition(SharedPreferences pref) {
        long last=pref.getLong("updated",0);
        return last>0&&System.currentTimeMillis()-last>2*60*60*1000L
                ? "Stale" : pref.getString("condition","Waiting");
    }
    private void panel(float x,float y,float w,float h,int[] colors){
        RectF rect=new RectF(x,y,x+w,y+h);float radius=Math.min(7,h*.10f);
        fill(Color.WHITE);p.setShader(new LinearGradient(0,y,0,y+h,colors,new float[]{0,.49f,.50f,1},Shader.TileMode.CLAMP));c.drawRoundRect(rect,radius,radius,p);p.setShader(null);
        fill(0x66ffffff);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.7f);c.drawRoundRect(new RectF(x+.5f,y+.5f,x+w-.5f,y+h-.5f),radius,radius,p);p.setStyle(Paint.Style.FILL);
    }
    /** A narrow image sits above the live glyphs to preserve the flap seam. */
    static Bitmap hinges(float unit, float panelH) {
        int w=Math.max(1,Math.round(340*unit)), h=Math.max(1,Math.round(6*unit));
        Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);c.scale(w/340f,h/6f);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        for(float x:PANELS) {
            p.setColor(0x9b20070c);p.setStrokeWidth(Math.max(1,panelH*.017f));
            c.drawLine(x+.8f,3,x+75.2f,3,p);
            p.setColor(0x48ffffff);p.setStrokeWidth(.65f);
            c.drawLine(x+1,4.2f,x+75,4.2f,p);
        }
        return b;
    }
    private void weather(int code,int day,float x,float y,float r){
        c.save();c.translate(x,y);c.scale(r/20f,r/20f);
        if(code<0){text("?",0,7,22,bold,0xffdddddd,Paint.Align.CENTER,true);c.restore();return;}
        if(code<=2){if(day==1){fill(0xffffbb36);p.setStrokeWidth(2);for(int i=0;i<8;i++){double a=i*Math.PI/4;c.drawLine((float)Math.cos(a)*12,(float)Math.sin(a)*12,(float)Math.cos(a)*17,(float)Math.sin(a)*17,p);}c.drawCircle(0,-2,10,p);}else{fill(0xfff6e7ac);Path moon=new Path();moon.moveTo(3,-13);moon.cubicTo(-18,-12,-17,15,6,13);moon.cubicTo(-3,7,-8,-3,3,-13);moon.close();c.drawPath(moon,p);}if(code==0){c.restore();return;}c.translate(4,5);c.scale(.8f,.8f);}
        fill(0x55000000);c.drawRoundRect(new RectF(-19,0,20,13),8,8,p);
        fill(0xffb8c6d4);p.setShader(new LinearGradient(0,-12,0,12,0xfffcfeff,0xff9caec1,Shader.TileMode.CLAMP));c.drawCircle(-10,1,9,p);c.drawCircle(0,-5,12,p);c.drawCircle(11,1,9,p);c.drawRoundRect(new RectF(-19,0,20,10),7,7,p);p.setShader(null);
        if(code==45||code==48){fill(0xffcbd3dc);p.setStrokeWidth(1.5f);for(int k=0;k<2;k++)c.drawLine(-14,13+k*3,14,13+k*3,p);}
        else if(code>=51){if((code>=71&&code<=77)||code==85||code==86){fill(Color.WHITE);for(int k=-1;k<=1;k++)c.drawCircle(k*10,15,2,p);}else if(code>=95){fill(0xffffd452);Path bolt=new Path();bolt.moveTo(0,7);bolt.lineTo(-5,14);bolt.lineTo(1,14);bolt.lineTo(-1,21);bolt.lineTo(9,11);bolt.lineTo(3,11);bolt.close();c.drawPath(bolt,p);}else{fill(0xff56b6f5);p.setStrokeWidth(2);p.setStrokeCap(Paint.Cap.ROUND);for(int k=-1;k<=1;k++)c.drawLine(k*10,12,k*10-3,18,p);}}
        c.restore();
    }
}
