package app.sicharge;
import android.app.*;
import android.content.*;
import android.os.*;
import android.media.*;
import android.net.Uri;

import java.util.*;

public class Monitor extends Service {
    final Handler timer=new Handler(Looper.getMainLooper());
    SharedPreferences p;
    MediaPlayer player;
    interface Listener { void change(boolean playing); }
    static Listener listener;
    static boolean playing;
    static void report(boolean state){
        playing=state;
        if(listener!=null)listener.change(state);
    }
    final Rules rules=new Rules();
    boolean listening,preview,wasPowered;
    final int[] sounds={R.raw.charge_80,R.raw.charge_90,R.raw.charge_100,R.raw.charge_limit,
        R.raw.reminder,R.raw.low_20,R.raw.low_10,R.raw.critical};
    final Runnable tick=()->check(registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED)));
    final BroadcastReceiver receiver=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){check(i);}
    };
    public IBinder onBind(Intent i){return null;}
    public void onCreate(){
        super.onCreate();
        p=getSharedPreferences("settings",0);
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("monitor","Контроль заряда",NotificationManager.IMPORTANCE_LOW));
    }
    void status(String text){
        startForeground(1,new Notification.Builder(this,"monitor")
          .setSmallIcon(R.drawable.notice)
          .setContentTitle("SiCharge").setContentText(text).setOngoing(true)
          .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE)).build());
    }
    public int onStartCommand(Intent i,int flags,int id){
        boolean on=p.getBoolean("on",false);
        status(on?"Контроль заряда включён":"Прослушивание");
        if(on && !listening){
            registerReceiver(receiver,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            listening=true;
        }
        String action=i==null?"":String.valueOf(i.getAction());
        if("stop".equals(action)){
            silence();preview=false;timer.removeCallbacks(endPreview);
            if(!on)stopSelf();
            return on?START_STICKY:START_NOT_STICKY;
        }
        if(on)tick.run();
        if("preview".equals(action)||action.startsWith("sample")){
            preview=true;
            if(action.startsWith("sample"))play(sounds[Integer.parseInt(action.substring(6))],false);
            else play(limitSound(),true);
            timer.removeCallbacks(endPreview);
            timer.postDelayed(endPreview,12000);
        }else if(!on)stopSelf();
        return on?START_STICKY:START_NOT_STICKY;
    }
    final Runnable endPreview=()->{
        if(preview)silence();
        preview=false;
        if(!p.getBoolean("on",false))stopSelf();
    };
    int limitSound(){
        switch(p.getInt("limit",90)){
            case 80:return sounds[0];
            case 90:return sounds[1];
            case 100:return sounds[2];
            default:return sounds[3];
        }
    }
    void check(Intent i){
        if(i==null)return;
        int level=i.getIntExtra("level",-1),scale=i.getIntExtra("scale",100);
        if(level<0 || scale<=0)return;
        int n=level*100/scale;
        timer.removeCallbacks(tick);
        boolean plugged=i.getIntExtra("plugged",0)!=0;
        int limit=p.getInt("limit",90);
        int hour=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        boolean quiet=p.getBoolean("quiet",false)&&(hour>=23||hour<7);
        boolean repeat=p.getBoolean("repeat",true);
        if(!preview && (wasPowered!=plugged || limit!=rules.threshold || quiet))silence();
        wasPowered=plugged;
        status(n+"%  ·  "+(plugged?"Питание подключено":"Работа от аккумулятора"));
        long now=SystemClock.elapsedRealtime(), interval=p.getInt("minutes",5)*60000L;
        int signal=rules.update(n,plugged,limit,now,interval,repeat,quiet);
        if(signal!=Rules.NONE && (plugged || p.getBoolean("low"+signal,true))){
            preview=false;
            if(plugged)play(signal==Rules.LIMIT?limitSound():sounds[4],signal==Rules.LIMIT);
            else play(signal==20?sounds[5]:signal==10?sounds[6]:sounds[7],false);
        }
        long wait=rules.delay(now,interval,repeat,quiet);
        if(wait>0)timer.postDelayed(tick,wait);
    }
    void silence(){
        if(player!=null){player.release();player=null;report(false);}
    }
    void play(int resource,boolean custom){
        silence();
        String uri=custom?p.getString("uri",null):null;
        try{
            player=new MediaPlayer();
            player.setWakeMode(this,PowerManager.PARTIAL_WAKE_LOCK);
            player.setDataSource(this,uri==null?Uri.parse("android.resource://"+getPackageName()+"/"+resource):Uri.parse(uri));
            float volume=p.getInt("volume",80)/100f;
            player.setVolume(volume,volume);
            player.setOnPreparedListener(m->{if(player==m){m.start();report(true);}});
            player.setOnCompletionListener(m->{if(player==m)silence();});
            player.setOnErrorListener((m,a,b)->{if(player==m)fallback(resource,uri);return true;});
            player.prepareAsync();
        }catch(Exception e){fallback(resource,uri);}
    }
    void fallback(int resource,String uri){
        silence();
        if(uri!=null)play(resource,false);
        else status("Не удалось воспроизвести запись");
    }
    public void onDestroy(){
        if(listening)unregisterReceiver(receiver);
        timer.removeCallbacksAndMessages(null);
        silence();
        super.onDestroy();
    }
}