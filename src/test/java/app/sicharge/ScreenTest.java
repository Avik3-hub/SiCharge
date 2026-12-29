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
 @Test public void dotPreview(){
   android.content.Context ctx=RuntimeEnvironment.getApplication();
   android.content.Intent intent=new android.content.Intent(ctx,Indicator.class).putExtra("demo",true);
   try(org.robolectric.android.controller.ActivityController<Indicator> ctl=Robolectric.buildActivity(Indicator.class,intent)){
     Indicator host=ctl.setup().get();
     View dot=((ViewGroup)host.findViewById(android.R.id.content)).getChildAt(0);
     dot.layout(0,0,720,1600);
     Bitmap b=Bitmap.createBitmap(720,1600,Bitmap.Config.ARGB_8888);
     Indicator.Dot light=(Indicator.Dot)dot;
     Assert.assertTrue(light.nova);
     Assert.assertTrue(Indicator.brightness(0)<Indicator.brightness(100));
     Assert.assertTrue(Indicator.brightness(100)<Indicator.brightness(1500));
     Assert.assertEquals(.16f,Indicator.brightness(Float.NaN),.001f);
     light.epoch=android.os.SystemClock.uptimeMillis()-980;
     light.draw(new Canvas(b));
     int blue=0;
     for(int dx=22;dx<=32;dx++)blue=Math.max(blue,Color.blue(b.getPixel((int)light.x+dx,(int)light.y)));
     Assert.assertTrue(blue>40);
     light.epoch-=900;
     light.draw(new Canvas(b));
     Assert.assertEquals(Color.BLACK,b.getPixel((int)light.x,(int)light.y));
     light.nova=false;
     light.epoch=android.os.SystemClock.uptimeMillis()-650;
     light.draw(new Canvas(b));
     Assert.assertTrue(light.x>360 && light.y<300);
     Assert.assertTrue(Color.blue(b.getPixel((int)light.x,(int)light.y))>150);
     int halo=b.getPixel((int)light.x+12,(int)light.y);
     Assert.assertTrue(Color.blue(halo)>Color.green(halo)*2 && Color.blue(halo)<160);
     Assert.assertEquals(Color.BLACK,b.getPixel((int)light.x+22,(int)light.y));
     Assert.assertEquals(Color.BLACK,b.getPixel(100,800));
     light.epoch-=1200;
     light.draw(new Canvas(b));
     Assert.assertEquals(Color.BLACK,b.getPixel((int)light.x,(int)light.y));
     dot.performClick();Assert.assertTrue(host.isFinishing());
   }
 }
 @Test public void currentScale(){
   Assert.assertTrue(History.modelUsesMa("DCO-LX9"));
   Assert.assertFalse(History.modelUsesMa("other"));
   Assert.assertEquals(9600f,History.milliamps(9600,true),0f);
   Assert.assertEquals(9.6f,History.milliamps(9600,false),0.001f);
   Assert.assertEquals(-400f,History.milliamps(-400,true),0f);
   Assert.assertEquals(9600f,History.milliamps(9600000,false),0f);
   Assert.assertTrue(Float.isNaN(History.milliamps(Integer.MIN_VALUE,true)));
   android.content.Context ctx=RuntimeEnvironment.getApplication();
   android.content.SharedPreferences prefs=ctx.getSharedPreferences("settings",0);
   android.database.MatrixCursor cursor=new android.database.MatrixCursor(new String[]{"session","stamp","level","current","status"});
   cursor.addRow(new Object[]{1,1,25,9600,2});cursor.moveToFirst();
   History.Session row=new History.Session(1);row.add(new History.Point(cursor));cursor.close();
   for(boolean on:new boolean[]{true,false}){
     prefs.edit().putBoolean(History.SCALE,on).apply();
     Assert.assertEquals(on?9600f:9.6f,new History.Plot(ctx,row,true).hi,0.001f);
     Assert.assertEquals("нет данных",History.amps(ctx,Integer.MIN_VALUE));
     Assert.assertEquals(9600,row.get(0).current);
   }
   prefs.edit().remove(History.SCALE).apply();
 }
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
   Events.add(a,"Порог 20%");
   Assert.assertTrue(Events.read(a).contains("Порог 20%"));
   a.options.journal();
   Assert.assertTrue(a.menus.body.getChildCount()>=3);
   a.menus.close();
   History.Session row=new History.Session(1700000000000L);
   for(int j=0;j<20;j++){
     android.database.MatrixCursor sample=new android.database.MatrixCursor(new String[]{"session","stamp","level","current","status"});
     sample.addRow(new Object[]{row.start,row.start+j*60000L,80+Math.min(10,j),j<11?1200000-j*51000:-(j%3)*12000,2});
     sample.moveToFirst();row.add(new History.Point(sample));sample.close();
   }
   a.options.plot(row);
   Bitmap graph=Bitmap.createBitmap(1500,1000,Bitmap.Config.ARGB_8888);
   Canvas demo=new Canvas(graph);demo.drawColor(0xff020b1c);capture(a,demo,0);
   a.options.details();capture(a,demo,1);
   a.menus.close();
   Energy widget=new Energy(a);widget.layout(0,0,480,266);
   for(int j=0;j<3;j++){
     demo.save();demo.translate(1000,10+j*305);widget.update(new int[]{89,18,8}[j],false,90);widget.draw(demo);demo.restore();
   }
   try(FileOutputStream file=new FileOutputStream("graph.jpg")){graph.compress(Bitmap.CompressFormat.JPEG,90,file);}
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
   Assert.assertEquals("Si Onboard v2",Sounds.pack(a.p));
   a.soundMenu();a.menus.body.getChildAt(2).performClick();
   a.menus.body.getChildAt(2).performClick();
   Assert.assertEquals("Si Onboard v1",Sounds.name(a.p,2));
   Assert.assertEquals("content://five",Sounds.uri(a.p,7));
   a.menus.body.getChildAt(2).performClick();
   a.menus.body.getChildAt(4).performClick();
   Assert.assertEquals("Si Onboard v2",Sounds.name(a.p,2));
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