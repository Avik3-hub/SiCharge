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
   try(FileOutputStream file=new FileOutputStream("screen.jpg")){img.compress(Bitmap.CompressFormat.JPEG,93,file);}
   Assert.assertTrue(a.energy.getWidth()>0);
   Assert.assertTrue(a.box.getChildAt(a.box.getChildCount()-1).getBottom()<=view.getHeight());
   a.energy.update(50,true,90);view.draw(c);
   a.energy.update(90,true,90);view.draw(c);
   a.playing(true);view.draw(c);
  }
 }
}