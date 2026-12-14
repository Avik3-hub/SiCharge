package app.sicharge;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.widget.RemoteViews;

public class ChargeWidget extends AppWidgetProvider {
    static int last=-1;
    public void onUpdate(Context c,AppWidgetManager manager,int[] ids){
        Intent i=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if(i!=null)draw(c,i.getIntExtra("level",0)*100/Math.max(1,i.getIntExtra("scale",100)),true);
    }
    static void draw(Context c,int n,boolean force){
        if(!force && n==last)return;
        AppWidgetManager manager=AppWidgetManager.getInstance(c);
        if(manager==null)return;
        int[] ids=manager.getAppWidgetIds(new ComponentName(c,ChargeWidget.class));
        if(ids.length==0){last=n;return;}
        Energy view=new Energy(c);view.update(n,false,100);view.layout(0,0,480,266);
        Bitmap art=Bitmap.createBitmap(480,266,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(art);canvas.drawColor(0xff020b1c);view.draw(canvas);
        RemoteViews remote=new RemoteViews(c.getPackageName(),R.layout.charge_widget);
        remote.setImageViewBitmap(R.id.battery_widget,art);
        remote.setContentDescription(R.id.battery_widget,"SiCharge • "+n+"%");
        remote.setOnClickPendingIntent(R.id.battery_widget,PendingIntent.getActivity(c,0,
            new Intent(c,Main.class),PendingIntent.FLAG_IMMUTABLE));
        manager.updateAppWidget(ids,remote);last=n;
    }
}