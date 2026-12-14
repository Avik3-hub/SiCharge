package app.sicharge;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import android.graphics.*;
import android.view.*;
import java.io.*;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=33,qualifiers="w360dp-h800dp-xhdpi")
public class ScreenTest {
 @Test public void energy() throws Exception {
  try(org.robolectric.android.controller.ActivityController<Main> controller=Robolectric.buildActivity(Main.class)){

   RuntimeEnvironment.getApplication().getSharedPreferences("settings",0).edit().putInt("limit",70).putInt("volume",100).apply();
   controller.setup();Main a=controller.get();
   View view=a.findViewById(android.R.id.content);
   a.energy.update(77,false,70);
   android.widget.Switch toggle=(android.widget.Switch)((android.widget.LinearLayout)a.box.getChildAt(0)).getChildAt(1);
   toggle.setChecked(true);
   toggle.jumpDrawablesToCurrentState();
   view.measure(View.MeasureSpec.makeMeasureSpec(720,1073741824),View.MeasureSpec.makeMeasureSpec(1510,1073741824));
   view.layout(0,0,720,1510);
   Bitmap img=Bitmap.createBitmap(720,1510,Bitmap.Config.ARGB_8888);
   Canvas c=new Canvas(img);c.drawColor(0xff020b1c);view.draw(c);
   android.widget.TextView value=a.text("5 мин",16);
   Bitmap preview=Bitmap.createBitmap(1500,930,Bitmap.Config.ARGB_8888);
   Canvas sheet=new Canvas(preview);sheet.drawColor(0xff020b1c);
   a.options.show();capture(a,sheet,0);
   Assert.assertFalse(a.p.getBoolean("fade",false));
   a.menus.body.getChildAt(1).performClick();
   Assert.assertTrue(a.p.getBoolean("fade",false));
   a.menus.body.getChildAt(1).performClick();
   Assert.assertFalse(a.p.getBoolean("fade",false));
   a.options.hours();capture(a,sheet,1);
   a.options.background();capture(a,sheet,2);
   a.menus.close();
   a.interval(value);
   android.widget.LinearLayout actions=(android.widget.LinearLayout)a.menus.body.getChildAt(2);
   android.widget.SeekBar bar=(android.widget.SeekBar)a.menus.body.getChildAt(1);
   bar.setProgress(17);actions.getChildAt(0).performClick();
   Assert.assertEquals(5,a.p.getInt("minutes",5));
   a.interval(value);
   ((android.widget.LinearLayout)a.menus.body.getChildAt(0)).getChildAt(2).performClick();
   ((android.widget.LinearLayout)a.menus.body.getChildAt(2)).getChildAt(2).performClick();
   Assert.assertEquals(6,a.p.getInt("minutes",5));
   a.soundMenu();
   a.menus.body.getChildAt(0).performClick();
   Assert.assertEquals(8,a.menus.body.getChildCount());
   a.menus.close();
   a.p.edit().putString("uri","content://legacy").apply();
   Sounds.set(a.p,1,"content://new","Заряд.mp3");
   Assert.assertEquals("content://legacy",Sounds.uri(a.p,0));
   Assert.assertNull(Sounds.uri(a.p,4));
   Sounds.set(a.p,Sounds.ALL,"content://all","Мелодия.mp3");
   for(int i=0;i<8;i++)Assert.assertEquals("content://all",Sounds.uri(a.p,i));
   Sounds.set(a.p,7,"content://five","Внимание.mp3");
   Assert.assertEquals("content://five",Sounds.uri(a.p,7));
   Assert.assertEquals("content://all",Sounds.uri(a.p,6));
   Sounds.set(a.p,2,null,null);
   Assert.assertNull(Sounds.uri(a.p,2));
   a.soundMenu();a.menus.body.getChildAt(1).performClick();
   Assert.assertEquals(9,a.menus.body.getChildCount());
   a.menus.close();
   Sounds.set(a.p,Sounds.ALL,null,null);
   Assert.assertTrue(Sounds.used(a.p).isEmpty());
   try(FileOutputStream file=new FileOutputStream("menus.jpg")){preview.compress(Bitmap.CompressFormat.JPEG,92,file);}
   try(FileOutputStream file=new FileOutputStream("screen.jpg")){img.compress(Bitmap.CompressFormat.JPEG,93,file);}
   Assert.assertTrue(a.energy.getWidth()>0);
   Assert.assertTrue(a.box.getChildAt(a.box.getChildCount()-1).getBottom()<=view.getHeight());
   a.energy.update(50,true,90);view.draw(c);
   a.energy.update(90,true,90);view.draw(c);
   a.playing(true);view.draw(c);
  }
 }
 void capture(Main a,Canvas sheet,int position){
    View shell=(View)a.menus.body.getParent().getParent();
    shell.measure(View.MeasureSpec.makeMeasureSpec(656,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(1420,View.MeasureSpec.AT_MOST));
    shell.layout(0,0,656,shell.getMeasuredHeight());
    sheet.save();sheet.translate(500*position+14,20);sheet.scale(.72f,.72f);shell.draw(sheet);sheet.restore();
 }
}