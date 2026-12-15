package studio.orctastic.flipweather;

import android.content.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.app.AlertDialog;
import static org.robolectric.Shadows.shadowOf;
import java.io.*;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import org.robolectric.*;
import org.robolectric.annotation.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35, qualifiers="xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WidgetTest {
    @Test public void render() throws Exception {
        Context ctx = RuntimeEnvironment.getApplication();
        SharedPreferences prefs = FlipWidget.prefs(ctx);
        File dir = new File("build/test-images");
        dir.mkdirs();
        prefs.edit().putString("temperature","-40°").putString(Temperature.KEY,"dual").putInt(ClockColors.PANEL,0xff006647).putInt(ClockColors.DIGITS,0xffffdc65).putString("condition","Cloudy").putInt("code",3).commit();
        for (String skin : new String[]{"Stella Red","Classic White","Emerald Green","Royal Blue","Gloss Black","Custom"}) {
            for (int[] size : new int[][]{{340,152},{250,105},{180,90},{420,90}}) {
                prefs.edit().putString("skin",skin).putInt("top",size[0]==420?24:0).putBoolean("ampm_right",size[0]!=250).commit();
                Bitmap b = ClockArt.draw(ctx,size[0],size[1]);
                assertEquals(0,b.getPixel(0,0));
                assertEquals(255,Color.alpha(b.getPixel(b.getWidth()/8,b.getHeight()/3)));
                try(OutputStream out=new FileOutputStream(new File(dir,skin+size[0]+".png"))) {
                    assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,out));
                }
            }
        }
    }

    @Test public void temperaturesAndLegacyCache() {
        SharedPreferences p = FlipWidget.prefs(RuntimeEnvironment.getApplication());
        p.edit().clear().putString("temperature", "-7°").commit();
        assertEquals("-7°C", Temperature.display(p));
        p.edit().putString(Temperature.KEY,"dual").commit();
        assertEquals("-7°C / 19°F", Temperature.display(p));
        p.edit().putString("temperature_c","-7.4").commit();
        assertEquals("-7°C / 19°F", Temperature.display(p));
        p.edit().putString("temperature_c","-7.49").commit();
        assertEquals("-7°C / 19°F", Temperature.display(p));
        p.edit().putString("temperature_c","-6.6").commit();
        assertEquals("-7°C / 20°F", Temperature.display(p));
        assertEquals("-40°C / -40°F", Temperature.format(-40,"dual",0));
        assertEquals("32°F", Temperature.format(0,"f",0));
        assertEquals("212°F", Temperature.format(100,"f",0));
        assertEquals("—°", Temperature.format(Double.NaN,"dual",0));
    }

    @Test public void jamieModeEveryDay() {
        for(java.time.LocalDate day = java.time.LocalDate.of(2028,1,1);
                day.getYear()==2028; day=day.plusDays(1)) {
            boolean warm = day.getDayOfYear()>=122 && day.getDayOfYear()<=305;
            assertEquals(day.toString(),warm?"50°F":"10°C",
                    Temperature.format(10,"jamie",day.getMonthValue()-1));
        }
    }

    @Test public void hexAndShading() {
        for(String bad:new String[]{"","#fff","abcdef0","0x112233","#00zz00","##ABCDEF","123 56"})
            assertNull(ClockColors.parse(bad));
        assertEquals("#00FF0A",ClockColors.hex(ClockColors.parse("00ff0a")));
        assertEquals(0xff123456,(int)ClockColors.parse("#123456"));
        int[] stops=ClockColors.gradient(0xff339966);
        assertEquals(0xff339966,stops[2]);
        assertTrue(Color.green(stops[0])>Color.green(stops[2]));
        assertTrue(Color.green(stops[3])<Color.green(stops[1]));
    }

    private static <T> List<T> all(View v, Class<T> type) {
        List<T> result=new ArrayList<>();
        if(type.isInstance(v)) result.add(type.cast(v));
        if(v instanceof ViewGroup) {
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++) result.addAll(all(g.getChildAt(i),type));
        }
        return result;
    }

    @Test public void colourDialog() {
        SharedPreferences p=FlipWidget.prefs(RuntimeEnvironment.getApplication());
        p.edit().clear().putString("skin","Custom").putInt("top",8)
                .putBoolean("ampm_right",false).commit();
        try(var controller=Robolectric.buildActivity(SettingsActivity.class).setup()) {
            View root=controller.get().getWindow().getDecorView();
            Button panel=all(root,Button.class).stream()
                    .filter(b->b.getText().toString().startsWith("Flip background")).findFirst().get();
            panel.performClick();
            shadowOf(android.os.Looper.getMainLooper()).idle();
            AlertDialog d=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
            View form=d.getWindow().getDecorView();
            EditText hex=all(form,EditText.class).get(0);
            List<SeekBar> bars=all(form,SeekBar.class);
            hex.setText("123XYZ");
            d.getButton(-1).performClick();
            assertTrue(d.isShowing());
            assertFalse(p.contains(ClockColors.PANEL));
            d.getButton(-3).performClick();
            assertEquals("#D92C36",hex.getText().toString());
            hex.setText("#123456");
            assertEquals(18,bars.get(0).getProgress());
            assertEquals(52,bars.get(1).getProgress());
            assertEquals(86,bars.get(2).getProgress());
            SeekBar red=bars.get(0);
            red.setProgress(255);
            shadowOf(red).getOnSeekBarChangeListener().onProgressChanged(red,255,true);
            assertEquals("#FF3456",hex.getText().toString());
            d.getButton(-1).performClick();
            controller.recreate();
            assertEquals(0xffff3456,p.getInt(ClockColors.PANEL,0));
            assertFalse(p.contains(ClockColors.DIGITS));
            assertEquals(8,p.getInt("top",0));
            assertFalse(p.getBoolean("ampm_right",true));
        }
    }
}
