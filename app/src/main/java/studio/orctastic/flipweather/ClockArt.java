package studio.orctastic.flipweather;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.fonts.Font;
import android.graphics.fonts.FontFamily;
import android.os.Build;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Paint the full widget inside our process so a launcher cannot substitute its font. */
final class ClockArt {
    private final Canvas c;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Typeface regular,bold;
    private static Typeface packagedRegular,packagedBold;
    private ClockArt(Context ctx,Canvas canvas){
        c=canvas;regular=packaged(ctx,R.font.clock_regular);bold=packaged(ctx,R.font.clock_bold);
    }
    private static synchronized Typeface packaged(Context ctx,int id) {
        Typeface cached=id==R.font.clock_bold?packagedBold:packagedRegular;
        if(cached!=null) return cached;
        Typeface face=null;
        if(Build.VERSION.SDK_INT>=29) {
            try {
                // Build an anonymous family directly from the APK font bytes, not a system font name.
                Font font=new Font.Builder(ctx.getResources(),id).build();
                face=new Typeface.CustomFallbackBuilder(new FontFamily.Builder(font).build())
                        .setStyle(font.getStyle()).build();
            } catch(IOException ignored) {
                // Older storage stacks can refuse raw resource mappings. Stay in our process.
            }
        }
        if(face==null) face=ctx.getResources().getFont(id);
        if(id==R.font.clock_bold) packagedBold=face; else packagedRegular=face;
        return face;
    }
    private static final class Geometry {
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
    private static Geometry geometry(Context ctx,int dpW,int dpH) {
        return new Geometry(dpH*340f/dpW,dpW,FlipWidget.prefs(ctx).getInt("top",0));
    }
    static Bitmap draw(Context ctx,int dpW,int dpH){
        return draw(ctx,dpW,dpH,System.currentTimeMillis());
    }
    static Bitmap draw(Context ctx,int dpW,int dpH,long time){
        float density=Math.min(2f,ctx.getResources().getDisplayMetrics().density);
        int w=Math.max(180,Math.min(1000,Math.round(dpW*density))),h=Math.max(90,Math.min(500,Math.round(dpH*density)));
        Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        ClockArt a=new ClockArt(ctx,new Canvas(b));
        a.c.scale(w/340f,h*dpW/(340f*dpH)); a.render(FlipWidget.prefs(ctx),geometry(ctx,dpW,dpH),new Date(time));return b;
    }
    private int color(String s){return Color.parseColor(s);}
    private void fill(int color){p.reset();p.setAntiAlias(true);p.setColor(color);}
    private void text(String str,float x,float baseline,float size,Typeface face,int color,Paint.Align align,boolean shadow){fill(color);p.setTypeface(face);p.setTextSize(size);p.setTextAlign(align);if(shadow)p.setShadowLayer(2,0,1,0xff111111);c.drawText(str,x,baseline,p);p.clearShadowLayer();}
    private void fitText(String str,float x,float baseline,float maxWidth,float size,Typeface face,int color,Paint.Align align){fill(color);p.setTypeface(face);p.setTextSize(size);while(p.measureText(str)>maxWidth&&size>7){size-=.5f;p.setTextSize(size);} text(str,x,baseline,size,face,color,align,true);}
    private static int ink(SharedPreferences pref) {
        switch(pref.getString("skin","Stella Red")) {
            case "Classic White": return 0xff202124;
            case "Custom": return pref.getInt(ClockColors.DIGITS,ClockColors.DEFAULT_DIGITS);
            default: return Color.WHITE;
        }
    }
    private static final float[] PANELS={5,82,181,258};
    private static final float AMPM_WIDTH=23f;
    private void render(SharedPreferences pref,Geometry g,Date now){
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
        String digits=new SimpleDateFormat("hhmm",Locale.UK).format(now);
        String ampm=new SimpleDateFormat("a",Locale.US).format(now);
        for(int i=0;i<PANELS.length;i++) {
            float x=PANELS[i];panel(x,0,76,h,skin);
            float baseline=h*.48f+g.digitSize*(2146f-555f)/(2f*2048f);
            paintClockText(digits.substring(i,i+1),x+38,baseline,g.digitSize,
                    ink,Paint.Align.CENTER,true,false);
            hinge(c,p,x,h);
        }
        boolean right=pref.getBoolean("ampm_right",true);
        float pillX=right?331-AMPM_WIDTH:8;
        fill(ink==Color.WHITE?0x99000000:ink==0xff202124?0xcceeeeee:ClockColors.light(ink)?Color.BLACK:Color.WHITE);
        c.drawRoundRect(new RectF(pillX,h-3-g.ampmSize,pillX+AMPM_WIDTH,h-2),2,2,p);
        paintClockText(ampm,pillX+AMPM_WIDTH/2,h-4,g.ampmSize,
                ink,Paint.Align.CENTER,true,false);
        fill("Custom".equals(pref.getString("skin","Stella Red"))?ink:Color.WHITE);p.setShadowLayer(2,0,1,0xff111111);float r=Math.min(4.4f,h*.045f);c.drawCircle(169.5f,h*.40f,r,p);c.drawCircle(169.5f,h*.67f,r,p);p.clearShadowLayer();
        float label=Math.min(14,weatherH*.32f), y=h+weatherH*.38f, y2=h+weatherH*.80f;
        paintClockText(new SimpleDateFormat("EEE, d MMMM",Locale.UK).format(now),
                5,y,label,Color.WHITE,Paint.Align.LEFT,false,true);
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
    private static void hinge(Canvas target, Paint paint,float x,float h) {
        paint.setColor(0x9b20070c);paint.setStrokeWidth(Math.max(1,h*.017f));
        target.drawLine(x+.8f,h*.50f,x+75.2f,h*.50f,paint);
        paint.setColor(0x48ffffff);paint.setStrokeWidth(.65f);
        target.drawLine(x+1,h*.50f+1.2f,x+75,h*.50f+1.2f,paint);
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

    /**
     * Rasterise the actual packaged Roboto outlines, bypassing font resolution
     * entirely for the visible time and date. Coordinates are in the source
     * fonts' 2048 units/em at a baseline of zero, with Y flipped for Canvas.
     */
    private void paintClockText(String value,float x,float y,float size,int color,
                                Paint.Align align,boolean isBold,boolean shadow) {
        Shape[] table=isBold?Shape.BOLD:Shape.REGULAR;
        Path line=new Path();
        float width=0;
        for(int i=0;i<value.length();i++){
            int ch=value.charAt(i);
            if(ch>=table.length || table[ch]==null) {
                text(value,x,y,size,isBold?bold:regular,color,align,shadow);
                return;
            }
            Shape glyph=table[ch];
            line.addPath(glyph.outline,width,0);
            width+=glyph.advance;
        }
        float scale=size/2048f;
        Matrix transform=new Matrix();
        transform.setScale(scale,scale);
        transform.postTranslate(x-(align==Paint.Align.CENTER?width*scale/2:0),y);
        line.transform(transform);
        fill(color);
        if(shadow)p.setShadowLayer(2,0,1,0xff111111);
        c.drawPath(line,p);
        p.clearShadowLayer();
    }

    private static final class Shape {
        final int advance;
        final Path outline=new Path();
        Shape(int advance,String commands) {
            this.advance=advance;
            if(commands.isEmpty()) return;
            String[] t=commands.split(",");
            for(int i=0;i<t.length;) {
                switch(t[i++]) {
                    case "M": outline.moveTo(Integer.parseInt(t[i++]),Integer.parseInt(t[i++]));break;
                    case "L": outline.lineTo(Integer.parseInt(t[i++]),Integer.parseInt(t[i++]));break;
                    case "Q": outline.quadTo(Integer.parseInt(t[i++]),Integer.parseInt(t[i++]),Integer.parseInt(t[i++]),Integer.parseInt(t[i++]));break;
                    case "C": outline.cubicTo(Integer.parseInt(t[i++]),Integer.parseInt(t[i++]),Integer.parseInt(t[i++]),Integer.parseInt(t[i++]),Integer.parseInt(t[i++]),Integer.parseInt(t[i++]));break;
                    case "Z": outline.close();break;
                    default: throw new IllegalArgumentException("Invalid bundled glyph");
                }
            }
        }
        private static final Shape[] BOLD=new Shape[128],REGULAR=new Shape[128];
        static {
            // Extracted from the packaged Apache-licensed Roboto files with fontTools.
            BOLD[48]=new Shape(1175,"M,1079,-602,Q,1079,-300,954,-140,Q,829,20,588,20,Q,350,20,224,-137,Q,98,-294,95,-587,L,95,-855,Q,95,-1160,222,-1318,Q,348,-1476,586,-1476,Q,824,-1476,950,-1320,Q,1076,-1163,1079,-870,Z,M,790,-896,Q,790,-1077,740,-1160,Q,691,-1242,586,-1242,Q,484,-1242,436,-1164,Q,387,-1085,384,-918,L,384,-564,Q,384,-386,432,-300,Q,481,-213,588,-213,Q,694,-213,741,-296,Q,788,-379,790,-550,Z");
            BOLD[49]=new Shape(1175,"M,801,0,L,512,0,L,512,-1114,L,167,-1007,L,167,-1242,L,770,-1458,L,801,-1458,Z");
            BOLD[50]=new Shape(1175,"M,1097,0,L,99,0,L,99,-198,L,570,-700,Q,667,-806,714,-885,Q,760,-964,760,-1035,Q,760,-1132,711,-1188,Q,662,-1243,571,-1243,Q,473,-1243,416,-1176,Q,360,-1108,360,-998,L,70,-998,Q,70,-1131,134,-1241,Q,197,-1351,313,-1414,Q,429,-1476,576,-1476,Q,801,-1476,926,-1368,Q,1050,-1260,1050,-1063,Q,1050,-955,994,-843,Q,938,-731,802,-582,L,471,-233,L,1097,-233,Z");
            BOLD[51]=new Shape(1175,"M,393,-856,L,547,-856,Q,657,-856,710,-911,Q,763,-966,763,-1057,Q,763,-1145,710,-1194,Q,658,-1243,566,-1243,Q,483,-1243,427,-1198,Q,371,-1152,371,-1079,L,82,-1079,Q,82,-1193,144,-1284,Q,205,-1374,316,-1425,Q,426,-1476,559,-1476,Q,790,-1476,921,-1366,Q,1052,-1255,1052,-1061,Q,1052,-961,991,-877,Q,930,-793,831,-748,Q,954,-704,1014,-616,Q,1075,-528,1075,-408,Q,1075,-214,934,-97,Q,792,20,559,20,Q,341,20,202,-95,Q,64,-210,64,-399,L,353,-399,Q,353,-317,414,-265,Q,476,-213,566,-213,Q,669,-213,728,-268,Q,786,-322,786,-412,Q,786,-630,546,-630,L,393,-630,Z");
            BOLD[52]=new Shape(1175,"M,954,-548,L,1119,-548,L,1119,-315,L,954,-315,L,954,0,L,665,0,L,665,-315,L,68,-315,L,55,-497,L,662,-1456,L,954,-1456,Z,M,343,-548,L,665,-548,L,665,-1062,L,646,-1029,Z");
            BOLD[53]=new Shape(1175,"M,142,-716,L,226,-1456,L,1042,-1456,L,1042,-1215,L,463,-1215,L,427,-902,Q,530,-957,646,-957,Q,854,-957,972,-828,Q,1090,-699,1090,-467,Q,1090,-326,1030,-214,Q,971,-103,860,-42,Q,749,20,598,20,Q,466,20,353,-34,Q,240,-87,174,-184,Q,109,-281,105,-405,L,391,-405,Q,400,-314,454,-264,Q,509,-213,597,-213,Q,695,-213,748,-284,Q,801,-354,801,-483,Q,801,-607,740,-673,Q,679,-739,567,-739,Q,464,-739,400,-685,L,372,-659,Z");
            BOLD[54]=new Shape(1175,"M,883,-1471,L,883,-1233,L,855,-1233,Q,659,-1230,540,-1131,Q,420,-1032,396,-856,Q,512,-974,689,-974,Q,879,-974,991,-838,Q,1103,-702,1103,-480,Q,1103,-338,1042,-223,Q,980,-108,868,-44,Q,755,20,613,20,Q,383,20,242,-140,Q,100,-300,100,-567,L,100,-671,Q,100,-908,190,-1090,Q,279,-1271,446,-1370,Q,614,-1470,835,-1471,Z,M,601,-742,Q,531,-742,474,-706,Q,417,-669,390,-609,L,390,-521,Q,390,-376,447,-294,Q,504,-213,607,-213,Q,700,-213,758,-286,Q,815,-360,815,-477,Q,815,-596,757,-669,Q,699,-742,601,-742,Z");
            BOLD[55]=new Shape(1175,"M,1089,-1294,L,526,0,L,221,0,L,785,-1222,L,61,-1222,L,61,-1456,L,1089,-1456,Z");
            BOLD[56]=new Shape(1175,"M,1048,-1069,Q,1048,-963,995,-881,Q,942,-799,849,-750,Q,955,-699,1017,-610,Q,1079,-520,1079,-399,Q,1079,-205,947,-92,Q,815,20,588,20,Q,361,20,228,-93,Q,95,-206,95,-399,Q,95,-520,157,-610,Q,219,-700,324,-750,Q,231,-799,178,-881,Q,126,-963,126,-1069,Q,126,-1255,250,-1366,Q,374,-1476,587,-1476,Q,799,-1476,924,-1366,Q,1048,-1257,1048,-1069,Z,M,789,-420,Q,789,-515,734,-572,Q,679,-629,586,-629,Q,494,-629,439,-572,Q,384,-516,384,-420,Q,384,-327,438,-270,Q,492,-213,588,-213,Q,682,-213,736,-268,Q,789,-323,789,-420,Z,M,759,-1055,Q,759,-1140,714,-1192,Q,669,-1243,587,-1243,Q,506,-1243,461,-1193,Q,416,-1143,416,-1055,Q,416,-968,461,-915,Q,506,-862,588,-862,Q,670,-862,714,-915,Q,759,-968,759,-1055,Z");
            BOLD[57]=new Shape(1175,"M,775,-582,Q,662,-471,511,-471,Q,318,-471,202,-604,Q,86,-736,86,-961,Q,86,-1104,148,-1224,Q,211,-1343,323,-1410,Q,435,-1476,575,-1476,Q,719,-1476,831,-1404,Q,943,-1332,1005,-1197,Q,1067,-1062,1068,-888,L,1068,-781,Q,1068,-417,887,-209,Q,706,-1,374,13,L,303,14,L,303,-227,L,367,-228,Q,744,-245,775,-582,Z,M,582,-692,Q,652,-692,702,-728,Q,753,-764,779,-815,L,779,-934,Q,779,-1081,723,-1162,Q,667,-1243,573,-1243,Q,486,-1243,430,-1164,Q,374,-1084,374,-964,Q,374,-845,428,-768,Q,483,-692,582,-692,Z");
            BOLD[65]=new Shape(1378,"M,952,-300,L,426,-300,L,326,0,L,7,0,L,549,-1456,L,827,-1456,L,1372,0,L,1053,0,Z,M,507,-543,L,871,-543,L,688,-1088,Z");
            BOLD[77]=new Shape(1794,"M,522,-1456,L,896,-400,L,1268,-1456,L,1662,-1456,L,1662,0,L,1361,0,L,1361,-398,L,1391,-1085,L,998,0,L,792,0,L,400,-1084,L,430,-398,L,430,0,L,130,0,L,130,-1456,Z");
            BOLD[80]=new Shape(1321,"M,430,-513,L,430,0,L,130,0,L,130,-1456,L,698,-1456,Q,862,-1456,986,-1396,Q,1111,-1336,1178,-1226,Q,1245,-1115,1245,-974,Q,1245,-760,1098,-636,Q,952,-513,693,-513,Z,M,430,-756,L,698,-756,Q,817,-756,880,-812,Q,942,-868,942,-972,Q,942,-1079,879,-1145,Q,816,-1211,705,-1213,L,430,-1213,Z");
            REGULAR[32]=new Shape(507,"");
            REGULAR[44]=new Shape(402,"M,134,290,L,29,218,Q,123,87,127,-52,L,127,-219,L,308,-219,L,308,-74,Q,308,27,258,128,Q,209,229,134,290,Z");
            REGULAR[48]=new Shape(1150,"M,1034,-621,Q,1034,-296,923,-138,Q,812,20,576,20,Q,343,20,231,-134,Q,119,-289,115,-596,L,115,-843,Q,115,-1164,226,-1320,Q,337,-1476,574,-1476,Q,809,-1476,920,-1326,Q,1031,-1175,1034,-861,Z,M,849,-874,Q,849,-1109,783,-1216,Q,717,-1324,574,-1324,Q,432,-1324,367,-1217,Q,302,-1110,300,-888,L,300,-592,Q,300,-356,368,-244,Q,437,-131,576,-131,Q,713,-131,780,-237,Q,846,-343,849,-571,Z");
            REGULAR[49]=new Shape(1150,"M,729,0,L,543,0,L,543,-1233,L,170,-1096,L,170,-1264,L,700,-1463,L,729,-1463,Z");
            REGULAR[50]=new Shape(1150,"M,1075,0,L,121,0,L,121,-133,L,625,-693,Q,737,-820,780,-900,Q,822,-979,822,-1064,Q,822,-1178,753,-1251,Q,684,-1324,569,-1324,Q,431,-1324,354,-1246,Q,278,-1167,278,-1027,L,93,-1027,Q,93,-1228,222,-1352,Q,352,-1476,569,-1476,Q,772,-1476,890,-1370,Q,1008,-1263,1008,-1086,Q,1008,-871,734,-574,L,344,-151,L,1075,-151,Z");
            REGULAR[51]=new Shape(1150,"M,390,-818,L,529,-818,Q,660,-820,735,-887,Q,810,-954,810,-1068,Q,810,-1324,555,-1324,Q,435,-1324,364,-1256,Q,292,-1187,292,-1074,L,107,-1074,Q,107,-1247,234,-1362,Q,360,-1476,555,-1476,Q,761,-1476,878,-1367,Q,995,-1258,995,-1064,Q,995,-969,934,-880,Q,872,-791,766,-747,Q,886,-709,952,-621,Q,1017,-533,1017,-406,Q,1017,-210,889,-95,Q,761,20,556,20,Q,351,20,222,-91,Q,94,-202,94,-384,L,280,-384,Q,280,-269,355,-200,Q,430,-131,556,-131,Q,690,-131,761,-201,Q,832,-271,832,-402,Q,832,-529,754,-597,Q,676,-665,529,-667,L,390,-667,Z");
            REGULAR[52]=new Shape(1150,"M,902,-489,L,1104,-489,L,1104,-338,L,902,-338,L,902,0,L,716,0,L,716,-338,L,53,-338,L,53,-447,L,705,-1456,L,902,-1456,Z,M,263,-489,L,716,-489,L,716,-1203,L,694,-1163,Z");
            REGULAR[53]=new Shape(1150,"M,206,-730,L,280,-1456,L,1026,-1456,L,1026,-1285,L,437,-1285,L,393,-888,Q,500,-951,636,-951,Q,835,-951,952,-820,Q,1069,-688,1069,-464,Q,1069,-239,948,-110,Q,826,20,608,20,Q,415,20,293,-87,Q,171,-194,154,-383,L,329,-383,Q,346,-258,418,-194,Q,490,-131,608,-131,Q,737,-131,810,-219,Q,884,-307,884,-462,Q,884,-608,804,-696,Q,725,-785,593,-785,Q,472,-785,403,-732,L,354,-692,Z");
            REGULAR[54]=new Shape(1150,"M,847,-1457,L,847,-1300,L,813,-1300,Q,597,-1296,469,-1172,Q,341,-1048,321,-823,Q,436,-955,635,-955,Q,825,-955,938,-821,Q,1052,-687,1052,-475,Q,1052,-250,930,-115,Q,807,20,601,20,Q,392,20,262,-140,Q,132,-301,132,-554,L,132,-625,Q,132,-1027,304,-1240,Q,475,-1452,814,-1457,Z,M,604,-801,Q,509,-801,429,-744,Q,349,-687,318,-601,L,318,-533,Q,318,-353,399,-243,Q,480,-133,601,-133,Q,726,-133,798,-225,Q,869,-317,869,-466,Q,869,-616,796,-708,Q,724,-801,604,-801,Z");
            REGULAR[55]=new Shape(1150,"M,1061,-1352,L,458,0,L,264,0,L,865,-1304,L,77,-1304,L,77,-1456,L,1061,-1456,Z");
            REGULAR[56]=new Shape(1150,"M,1004,-1076,Q,1004,-967,946,-882,Q,889,-797,791,-749,Q,905,-700,972,-606,Q,1038,-512,1038,-393,Q,1038,-204,910,-92,Q,783,20,575,20,Q,365,20,238,-92,Q,112,-205,112,-393,Q,112,-511,176,-606,Q,241,-701,355,-750,Q,258,-798,202,-883,Q,146,-968,146,-1076,Q,146,-1260,264,-1368,Q,382,-1476,575,-1476,Q,767,-1476,886,-1368,Q,1004,-1260,1004,-1076,Z,M,853,-397,Q,853,-519,776,-596,Q,698,-673,573,-673,Q,448,-673,372,-597,Q,297,-521,297,-397,Q,297,-273,370,-202,Q,444,-131,575,-131,Q,705,-131,779,-202,Q,853,-274,853,-397,Z,M,575,-1324,Q,466,-1324,398,-1256,Q,331,-1189,331,-1073,Q,331,-962,398,-894,Q,464,-825,575,-825,Q,686,-825,752,-894,Q,819,-962,819,-1073,Q,819,-1184,750,-1254,Q,681,-1324,575,-1324,Z");
            REGULAR[57]=new Shape(1150,"M,830,-640,Q,772,-571,692,-529,Q,611,-487,515,-487,Q,389,-487,296,-549,Q,202,-611,151,-724,Q,100,-836,100,-972,Q,100,-1118,156,-1235,Q,211,-1352,313,-1414,Q,415,-1476,551,-1476,Q,767,-1476,892,-1314,Q,1016,-1153,1016,-874,L,1016,-820,Q,1016,-395,848,-200,Q,680,-4,341,1,L,305,1,L,305,-155,L,344,-155,Q,573,-159,696,-274,Q,819,-390,830,-640,Z,M,545,-640,Q,638,-640,716,-697,Q,795,-754,831,-838,L,831,-912,Q,831,-1094,752,-1208,Q,673,-1322,552,-1322,Q,430,-1322,356,-1228,Q,282,-1135,282,-982,Q,282,-833,354,-736,Q,425,-640,545,-640,Z");
            REGULAR[65]=new Shape(1336,"M,973,-380,L,363,-380,L,226,0,L,28,0,L,584,-1456,L,752,-1456,L,1309,0,L,1112,0,Z,M,421,-538,L,916,-538,L,668,-1219,Z");
            REGULAR[68]=new Shape(1343,"M,169,0,L,169,-1456,L,580,-1456,Q,770,-1456,916,-1372,Q,1062,-1288,1142,-1133,Q,1221,-978,1222,-777,L,1222,-684,Q,1222,-478,1142,-323,Q,1063,-168,916,-85,Q,768,-2,572,0,Z,M,361,-1298,L,361,-157,L,563,-157,Q,785,-157,908,-295,Q,1032,-433,1032,-688,L,1032,-773,Q,1032,-1021,916,-1158,Q,799,-1296,585,-1298,Z");
            REGULAR[70]=new Shape(1132,"M,972,-643,L,361,-643,L,361,0,L,169,0,L,169,-1456,L,1071,-1456,L,1071,-1298,L,361,-1298,L,361,-800,L,972,-800,Z");
            REGULAR[74]=new Shape(1130,"M,779,-1456,L,972,-1456,L,972,-425,Q,972,-216,846,-98,Q,721,20,512,20,Q,295,20,174,-91,Q,53,-202,53,-402,L,245,-402,Q,245,-277,314,-207,Q,382,-137,512,-137,Q,631,-137,704,-212,Q,778,-287,779,-422,Z");
            REGULAR[77]=new Shape(1788,"M,417,-1456,L,893,-268,L,1369,-1456,L,1618,-1456,L,1618,0,L,1426,0,L,1426,-567,L,1444,-1179,L,966,0,L,819,0,L,342,-1176,L,361,-567,L,361,0,L,169,0,L,169,-1456,Z");
            REGULAR[78]=new Shape(1460,"M,1288,0,L,1095,0,L,362,-1122,L,362,0,L,169,0,L,169,-1456,L,362,-1456,L,1097,-329,L,1097,-1456,L,1288,-1456,Z");
            REGULAR[79]=new Shape(1408,"M,1289,-681,Q,1289,-467,1217,-308,Q,1145,-148,1013,-64,Q,881,20,705,20,Q,533,20,400,-64,Q,267,-149,194,-306,Q,120,-462,118,-668,L,118,-773,Q,118,-983,191,-1144,Q,264,-1305,398,-1390,Q,531,-1476,703,-1476,Q,878,-1476,1012,-1392,Q,1145,-1307,1217,-1146,Q,1289,-986,1289,-773,Z,M,1098,-775,Q,1098,-1034,994,-1172,Q,890,-1311,703,-1311,Q,521,-1311,416,-1172,Q,312,-1034,309,-788,L,309,-681,Q,309,-430,414,-286,Q,520,-143,705,-143,Q,891,-143,993,-278,Q,1095,-414,1098,-667,Z");
            REGULAR[83]=new Shape(1215,"M,598,-649,Q,351,-720,238,-824,Q,126,-927,126,-1079,Q,126,-1251,264,-1364,Q,401,-1476,621,-1476,Q,771,-1476,888,-1418,Q,1006,-1360,1070,-1258,Q,1135,-1156,1135,-1035,L,942,-1035,Q,942,-1167,858,-1242,Q,774,-1318,621,-1318,Q,479,-1318,400,-1256,Q,320,-1193,320,-1082,Q,320,-993,396,-932,Q,471,-870,652,-819,Q,834,-768,936,-706,Q,1039,-645,1088,-563,Q,1138,-481,1138,-370,Q,1138,-193,1000,-86,Q,862,20,631,20,Q,481,20,351,-38,Q,221,-95,150,-195,Q,80,-295,80,-422,L,273,-422,Q,273,-290,370,-214,Q,468,-137,631,-137,Q,783,-137,864,-199,Q,945,-261,945,-368,Q,945,-475,870,-534,Q,795,-592,598,-649,Z");
            REGULAR[84]=new Shape(1222,"M,1175,-1298,L,707,-1298,L,707,0,L,516,0,L,516,-1298,L,49,-1298,L,49,-1456,L,1175,-1456,Z");
            REGULAR[87]=new Shape(1817,"M,483,-459,L,511,-267,L,552,-440,L,840,-1456,L,1002,-1456,L,1283,-440,L,1323,-264,L,1354,-460,L,1580,-1456,L,1773,-1456,L,1420,0,L,1245,0,L,945,-1061,L,922,-1172,L,899,-1061,L,588,0,L,413,0,L,61,-1456,L,253,-1456,Z");
            REGULAR[97]=new Shape(1114,"M,808,0,Q,792,-32,782,-114,Q,653,20,474,20,Q,314,20,212,-70,Q,109,-161,109,-300,Q,109,-469,238,-562,Q,366,-656,599,-656,L,779,-656,L,779,-741,Q,779,-838,721,-896,Q,663,-953,550,-953,Q,451,-953,384,-903,Q,317,-853,317,-782,L,131,-782,Q,131,-863,188,-938,Q,246,-1014,344,-1058,Q,443,-1102,561,-1102,Q,748,-1102,854,-1008,Q,960,-915,964,-751,L,964,-253,Q,964,-104,1002,-16,L,1002,0,Z,M,501,-141,Q,588,-141,666,-186,Q,744,-231,779,-303,L,779,-525,L,634,-525,Q,294,-525,294,-326,Q,294,-239,352,-190,Q,410,-141,501,-141,Z");
            REGULAR[98]=new Shape(1149,"M,1056,-529,Q,1056,-281,942,-130,Q,828,20,636,20,Q,431,20,319,-125,L,310,0,L,140,0,L,140,-1536,L,325,-1536,L,325,-963,Q,437,-1102,634,-1102,Q,831,-1102,944,-953,Q,1056,-804,1056,-545,Z,M,871,-550,Q,871,-739,798,-842,Q,725,-945,588,-945,Q,405,-945,325,-775,L,325,-307,Q,410,-137,590,-137,Q,723,-137,797,-240,Q,871,-343,871,-550,Z");
            REGULAR[99]=new Shape(1072,"M,574,-131,Q,673,-131,747,-191,Q,821,-251,829,-341,L,1004,-341,Q,999,-248,940,-164,Q,881,-80,782,-30,Q,684,20,574,20,Q,353,20,222,-128,Q,92,-275,92,-531,L,92,-562,Q,92,-720,150,-843,Q,208,-966,316,-1034,Q,425,-1102,573,-1102,Q,755,-1102,876,-993,Q,996,-884,1004,-710,L,829,-710,Q,821,-815,750,-882,Q,678,-950,573,-950,Q,432,-950,354,-848,Q,277,-747,277,-555,L,277,-520,Q,277,-333,354,-232,Q,431,-131,574,-131,Z");
            REGULAR[100]=new Shape(1155,"M,95,-550,Q,95,-799,213,-950,Q,331,-1102,522,-1102,Q,712,-1102,823,-972,L,823,-1536,L,1008,-1536,L,1008,0,L,838,0,L,829,-116,Q,718,20,520,20,Q,332,20,214,-134,Q,95,-288,95,-536,Z,M,280,-529,Q,280,-345,356,-241,Q,432,-137,566,-137,Q,742,-137,823,-295,L,823,-792,Q,740,-945,568,-945,Q,432,-945,356,-840,Q,280,-735,280,-529,Z");
            REGULAR[101]=new Shape(1085,"M,589,20,Q,369,20,231,-124,Q,93,-269,93,-511,L,93,-545,Q,93,-706,154,-832,Q,216,-959,326,-1030,Q,437,-1102,566,-1102,Q,777,-1102,894,-963,Q,1011,-824,1011,-565,L,1011,-488,L,278,-488,Q,282,-328,372,-230,Q,461,-131,599,-131,Q,697,-131,765,-171,Q,833,-211,884,-277,L,997,-189,Q,861,20,589,20,Z,M,566,-950,Q,454,-950,378,-868,Q,302,-787,284,-640,L,826,-640,L,826,-654,Q,818,-795,750,-872,Q,682,-950,566,-950,Z");
            REGULAR[103]=new Shape(1149,"M,96,-550,Q,96,-803,213,-952,Q,330,-1102,523,-1102,Q,721,-1102,832,-962,L,841,-1082,L,1010,-1082,L,1010,-26,Q,1010,184,886,305,Q,761,426,551,426,Q,434,426,322,376,Q,210,326,151,239,L,247,128,Q,366,275,538,275,Q,673,275,748,199,Q,824,123,824,-15,L,824,-108,Q,713,20,521,20,Q,331,20,214,-133,Q,96,-286,96,-550,Z,M,282,-529,Q,282,-346,357,-242,Q,432,-137,567,-137,Q,742,-137,824,-296,L,824,-790,Q,739,-945,569,-945,Q,434,-945,358,-840,Q,282,-735,282,-529,Z");
            REGULAR[104]=new Shape(1128,"M,325,-951,Q,448,-1102,645,-1102,Q,988,-1102,991,-715,L,991,0,L,806,0,L,806,-716,Q,805,-833,752,-889,Q,700,-945,589,-945,Q,499,-945,431,-897,Q,363,-849,325,-771,L,325,0,L,140,0,L,140,-1536,L,325,-1536,Z");
            REGULAR[105]=new Shape(497,"M,341,0,L,156,0,L,156,-1082,L,341,-1082,Z,M,141,-1369,Q,141,-1414,168,-1445,Q,196,-1476,250,-1476,Q,304,-1476,332,-1445,Q,360,-1414,360,-1369,Q,360,-1324,332,-1294,Q,304,-1264,250,-1264,Q,196,-1264,168,-1294,Q,141,-1324,141,-1369,Z");
            REGULAR[108]=new Shape(497,"M,341,0,L,156,0,L,156,-1536,L,341,-1536,Z");
            REGULAR[109]=new Shape(1795,"M,314,-1082,L,319,-962,Q,438,-1102,640,-1102,Q,867,-1102,949,-928,Q,1003,-1006,1090,-1054,Q,1176,-1102,1294,-1102,Q,1650,-1102,1656,-725,L,1656,0,L,1471,0,L,1471,-714,Q,1471,-830,1418,-888,Q,1365,-945,1240,-945,Q,1137,-945,1069,-884,Q,1001,-822,990,-718,L,990,0,L,804,0,L,804,-709,Q,804,-945,573,-945,Q,391,-945,324,-790,L,324,0,L,139,0,L,139,-1082,Z");
            REGULAR[110]=new Shape(1130,"M,315,-1082,L,321,-946,Q,445,-1102,645,-1102,Q,988,-1102,991,-715,L,991,0,L,806,0,L,806,-716,Q,805,-833,752,-889,Q,700,-945,589,-945,Q,499,-945,431,-897,Q,363,-849,325,-771,L,325,0,L,140,0,L,140,-1082,Z");
            REGULAR[111]=new Shape(1168,"M,91,-551,Q,91,-710,154,-837,Q,216,-964,328,-1033,Q,439,-1102,582,-1102,Q,803,-1102,940,-949,Q,1076,-796,1076,-542,L,1076,-529,Q,1076,-371,1016,-246,Q,955,-120,842,-50,Q,730,20,584,20,Q,364,20,228,-133,Q,91,-286,91,-538,Z,M,277,-529,Q,277,-349,360,-240,Q,444,-131,584,-131,Q,725,-131,808,-242,Q,891,-352,891,-551,Q,891,-729,806,-840,Q,722,-950,582,-950,Q,445,-950,361,-841,Q,277,-732,277,-529,Z");
            REGULAR[112]=new Shape(1149,"M,1054,-529,Q,1054,-282,941,-131,Q,828,20,635,20,Q,438,20,325,-105,L,325,416,L,140,416,L,140,-1082,L,309,-1082,L,318,-962,Q,431,-1102,632,-1102,Q,827,-1102,940,-955,Q,1054,-808,1054,-546,Z,M,869,-550,Q,869,-733,791,-839,Q,713,-945,577,-945,Q,409,-945,325,-796,L,325,-279,Q,408,-131,579,-131,Q,712,-131,790,-236,Q,869,-342,869,-550,Z");
            REGULAR[114]=new Shape(693,"M,663,-916,Q,621,-923,572,-923,Q,390,-923,325,-768,L,325,0,L,140,0,L,140,-1082,L,320,-1082,L,323,-957,Q,414,-1102,581,-1102,Q,635,-1102,663,-1088,Z");
            REGULAR[115]=new Shape(1056,"M,770,-287,Q,770,-362,714,-404,Q,657,-445,516,-475,Q,376,-505,294,-547,Q,211,-589,172,-647,Q,132,-705,132,-785,Q,132,-918,244,-1010,Q,357,-1102,532,-1102,Q,716,-1102,830,-1007,Q,945,-912,945,-764,L,759,-764,Q,759,-840,694,-895,Q,630,-950,532,-950,Q,431,-950,374,-906,Q,317,-862,317,-791,Q,317,-724,370,-690,Q,423,-656,562,-625,Q,700,-594,786,-551,Q,872,-508,914,-448,Q,955,-387,955,-300,Q,955,-155,839,-68,Q,723,20,538,20,Q,408,20,308,-26,Q,208,-72,152,-154,Q,95,-237,95,-333,L,280,-333,Q,285,-240,354,-186,Q,424,-131,538,-131,Q,643,-131,706,-174,Q,770,-216,770,-287,Z");
            REGULAR[116]=new Shape(669,"M,391,-1344,L,391,-1082,L,593,-1082,L,593,-939,L,391,-939,L,391,-268,Q,391,-203,418,-170,Q,445,-138,510,-138,Q,542,-138,598,-150,L,598,0,Q,525,20,456,20,Q,332,20,269,-55,Q,206,-130,206,-268,L,206,-939,L,9,-939,L,9,-1082,L,206,-1082,L,206,-1344,Z");
            REGULAR[117]=new Shape(1129,"M,808,-107,Q,700,20,491,20,Q,318,20,228,-80,Q,137,-181,136,-378,L,136,-1082,L,321,-1082,L,321,-383,Q,321,-137,521,-137,Q,733,-137,803,-295,L,803,-1082,L,988,-1082,L,988,0,L,812,0,Z");
            REGULAR[118]=new Shape(992,"M,497,-251,L,765,-1082,L,954,-1082,L,566,0,L,425,0,L,33,-1082,L,222,-1082,Z");
            REGULAR[121]=new Shape(969,"M,494,-271,L,746,-1082,L,944,-1082,L,509,167,Q,408,437,188,437,L,153,434,L,84,421,L,84,271,L,134,275,Q,228,275,280,237,Q,333,199,367,98,L,408,-12,L,22,-1082,L,224,-1082,Z");
        }
    }
}
