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
    boolean listening,preview,wasPowered,initialized,muted;
    static boolean running;
    final Splash splash=new Splash(this);
    int lastWidget=-1;
    final Runnable sample=()->{
        if(listening)this.tick.run();
    };
    void log(String event){Events.add(this,event);}
    String blockReason(){
        AudioManager audio=getSystemService(AudioManager.class);
        if(p.getBoolean("calls",true) && audio.getMode()!=AudioManager.MODE_NORMAL)return "режим связи / звонка "+audio.getMode();
        if(p.getBoolean("bluetooth",false)){
            for(AudioDeviceInfo device:audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)){
                switch(device.getType()){
                    case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP:
                    case AudioDeviceInfo.TYPE_BLUETOOTH_SCO:
                    case AudioDeviceInfo.TYPE_BLE_HEADSET:
                    case AudioDeviceInfo.TYPE_BLE_SPEAKER:
                    case AudioDeviceInfo.TYPE_BLE_BROADCAST:
                    case AudioDeviceInfo.TYPE_HEARING_AID:return "Bluetooth-аудио";
                }
            }
        }
        return null;
    }
    void ramp(MediaPlayer m,float volume,long began){
        if(player!=m)return;
        float part=Math.min(1,(SystemClock.uptimeMillis()-began)/1200f);
        float gain=volume*(.12f+.88f*part);
        m.setVolume(gain,gain);
        if(part<1)timer.postDelayed(()->ramp(m,volume,began),40);
    }
    final Runnable guard=new Runnable(){
        public void run(){
            if(player==null||preview)return;
            String reason=blockReason();
            if(reason!=null){log("Звук прерван · "+reason);silence();}
            else timer.postDelayed(this,350);
        }
    };
    final int[] classic={R.raw.classic_charge_80,R.raw.classic_charge_90,R.raw.classic_charge_100,R.raw.classic_charge_limit,
        R.raw.classic_reminder,R.raw.classic_low_20,R.raw.classic_low_10,R.raw.classic_critical};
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
        Notification.Builder builder=new Notification.Builder(this,"monitor").setOnlyAlertOnce(true)
          .setSmallIcon(R.drawable.notice)
          .setContentTitle("SiCharge").setContentText(text).setOngoing(true)
          .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE));
        if(wasPowered && rules.reached && !muted && p.getBoolean("repeat",true)){
            PendingIntent pause=PendingIntent.getService(this,13,new Intent(this,Monitor.class).setAction("mute"),PendingIntent.FLAG_IMMUTABLE);
            builder.addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this,R.drawable.stop),"Больше не напоминать",pause).build());
        }
        startForeground(1,builder.build());
    }
    public int onStartCommand(Intent i,int flags,int id){
        boolean on=p.getBoolean("on",false);
        status(on?"Контроль заряда включён":"Прослушивание");
        if(on && !listening){
            rules.restore(p.getInt("lastLevel",-1),i==null || !"enable".equals(i.getAction()));
            log((i==null?"Служба перезапущена":"Контроль запущен")+
                (rules.previous<0?" · первое измерение":" · ранее "+rules.previous+"%"));
            registerReceiver(receiver,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            listening=true;running=true;muted=p.getBoolean("muted",false);
        }
        String action=i==null?"":String.valueOf(i.getAction());
        if(on && "mute".equals(action)){
            muted=true;p.edit().putBoolean("muted",true).apply();
            silence();preview=false;
        }
        if("stop".equals(action)){
            silence();preview=false;timer.removeCallbacks(endPreview);
            if(!on)stopSelf();
            return on?START_STICKY:START_NOT_STICKY;
        }
        if(on)tick.run();
        if("preview".equals(action)||action.startsWith("sample")||action.startsWith("listen")){
            preview=true;
            if(action.equals("sampleClassic"))play(classic[Sounds.limit(p)],null);
            else if(action.equals("sampleModern"))play(sounds[Sounds.limit(p)],null);
            else if(action.startsWith("sample"))play((Sounds.classic(p)?classic:sounds)[Integer.parseInt(action.substring(6))],null);
            else if(action.startsWith("listen"))assigned(Integer.parseInt(action.substring(6)));
            else assigned(Sounds.limit(p));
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
    void assigned(int index){
        log((preview?"Проверка · ":"Сигнал · ")+Sounds.LABELS[index]+" · "+(Sounds.uri(p,index)==null?Sounds.pack(p):"своя запись"));
        play((Sounds.classic(p)?classic:sounds)[index],Sounds.uri(p,index));
    }
    void check(Intent i){
        if(i==null)return;
        int level=i.getIntExtra("level",-1),scale=i.getIntExtra("scale",100);
        if(level<0 || scale<=0)return;
        int n=level*100/scale;
        timer.removeCallbacks(tick);
        boolean plugged=i.getIntExtra("plugged",0)!=0;
        int old=rules.previous;
        if(!initialized || n!=old || plugged!=wasPowered){
            log(n+"% · "+(plugged?"питание подключено":"от аккумулятора"));
            if(n!=old)p.edit().putInt("lastLevel",n).apply();
        }
        int limit=p.getInt("limit",90);
        Calendar clock=Calendar.getInstance();
        int minute=clock.get(Calendar.HOUR_OF_DAY)*60+clock.get(Calendar.MINUTE);
        boolean quiet=p.getBoolean("quiet",false)&&Rules.inside(minute,p.getInt("from",1380),p.getInt("to",420));
        if(!plugged && muted){muted=false;p.edit().remove("muted").apply();}
        if(initialized && plugged && !wasPowered)splash.show(n,limit);
        if(!plugged||!p.getBoolean("splash",false))splash.hide();
        initialized=true;
        boolean repeat=p.getBoolean("repeat",true)&&!muted;
        History.get(this).record(this,plugged,n,i.getIntExtra("status",1));
        timer.removeCallbacks(sample);
        if(plugged){
            long since=System.currentTimeMillis()-History.get(this).last;
            timer.postDelayed(sample,Math.max(1000,60000-Math.max(0,since)));
        }
        if(lastWidget!=n){
            lastWidget=n;
            try{ChargeWidget.draw(this,n,false);}catch(RuntimeException e){android.util.Log.w("SiCharge","Widget unavailable",e);}
        }
        if(!preview && (wasPowered!=plugged || limit!=rules.threshold || quiet))silence();
        wasPowered=plugged;

        long now=SystemClock.elapsedRealtime(), interval=p.getInt("minutes",5)*60000L;
        String reason=quiet?"тихие часы":muted?"повторы отключены":blockReason();
        boolean suppress=reason!=null;
        int low=Rules.crossed(old,n);
        if(low!=Rules.NONE){
            String skip=plugged?"подключено питание":!p.getBoolean("low"+low,true)?"предупреждение выключено":reason;
            log("Порог "+low+"% · "+(skip==null?"достигнут":"пропуск · "+skip));
        }
        if(plugged && n>=limit && !rules.reached && suppress)log("Порог "+limit+"% · "+reason);
        boolean light=p.getBoolean("dot",false);
        boolean showDot=light && plugged && n>=limit && (!rules.reached || limit!=rules.threshold);
        if(!plugged || !light || limit!=rules.threshold)Indicator.hide();
        int signal=rules.update(n,plugged,limit,now,interval,repeat,suppress);
        status(n+"%  ·  "+(muted?"Без повторов до отключения":plugged?"Питание подключено":"Работа от аккумулятора"));
        if(signal!=Rules.NONE && (plugged || p.getBoolean("low"+signal,true))){
            preview=false;
            if(plugged)assigned(signal==Rules.LIMIT?Sounds.limit(p):4);
            else assigned(signal==20?5:signal==10?6:7);
        }
        if(showDot)Indicator.start(this);
        long wait=muted?0:rules.delay(now,interval,repeat,suppress);
        if(wait>0)timer.postDelayed(tick,wait);
    }
    void silence(){
        timer.removeCallbacks(guard);
        if(player!=null){player.release();player=null;report(false);}
    }
    void play(int resource,String uri){
        silence();

        try{
            player=new MediaPlayer();
            player.setWakeMode(this,PowerManager.PARTIAL_WAKE_LOCK);
            player.setDataSource(this,uri==null?Uri.parse("android.resource://"+getPackageName()+"/"+resource):Uri.parse(uri));
            float volume=p.getInt("volume",80)/100f;
            boolean fade=p.getBoolean("fade",false);
            player.setVolume(fade?volume*.12f:volume,fade?volume*.12f:volume);
            player.setOnPreparedListener(m->{
                if(player!=m)return;
                String reason=preview?null:blockReason();
                if(reason!=null){log("Пропуск · "+reason);silence();return;}
                try{m.start();}catch(IllegalStateException e){log("Ошибка запуска звука");fallback(resource,uri);return;}
                report(true);
                AudioManager audio=getSystemService(AudioManager.class);
                AudioDeviceInfo route=m.getRoutedDevice();
                log("Плеер запущен · "+p.getInt("volume",80)+"% · мультимедиа "+
                    audio.getStreamVolume(AudioManager.STREAM_MUSIC)+"/"+audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)+
                    (route==null?"":" · тип выхода "+route.getType()));
                if(fade)ramp(m,volume,SystemClock.uptimeMillis());
                if(!preview)timer.postDelayed(guard,350);
            });
            player.setOnCompletionListener(m->{if(player==m){log("Запись завершена");silence();}});
            player.setOnErrorListener((m,a,b)->{if(player==m){log("Ошибка плеера "+a+"/"+b);fallback(resource,uri);}return true;});
            player.prepareAsync();
        }catch(Exception e){log("Ошибка звука · "+e.getClass().getSimpleName());fallback(resource,uri);}
    }
    void fallback(int resource,String uri){
        silence();
        if(uri!=null){log("Переход на встроенную запись");play(resource,null);}
        else status("Не удалось воспроизвести запись");
    }
    public void onDestroy(){
        if(listening)log("Контроль остановлен");
        running=false;splash.hide();Indicator.hide();
        if(listening){unregisterReceiver(receiver);History.get(this).session=0;}
        if(!p.getBoolean("on",false))p.edit().remove("muted").apply();
        timer.removeCallbacksAndMessages(null);
        silence();
        super.onDestroy();
    }
}