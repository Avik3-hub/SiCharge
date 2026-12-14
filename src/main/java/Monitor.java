package app.sicharge;
import android.app.*;
import android.content.*;
import android.os.*;
import android.media.*;
import android.net.Uri;
import android.speech.tts.TextToSpeech;
import java.util.*;

public class Monitor extends Service {
    final Handler timer=new Handler(Looper.getMainLooper());
    SharedPreferences p;
    MediaPlayer player;
    TextToSpeech voice;
    boolean reached, listening, preview;
    int threshold;
    long next;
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
          .setSmallIcon(android.R.drawable.ic_dialog_info)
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
        if(i!=null && "preview".equals(i.getAction())){
            preview=true;
            play(p.getInt("limit",90));
            timer.removeCallbacks(endPreview);
            timer.postDelayed(endPreview,12000);
        }else if(on){
            if(i!=null && "update".equals(i.getAction()) && reached)
                next=Math.min(next,SystemClock.elapsedRealtime()+interval());
            tick.run();
        }else stopSelf();
        return on?START_STICKY:START_NOT_STICKY;
    }
    final Runnable endPreview=()->{
        if(preview) silence();
        preview=false;
        if(!p.getBoolean("on",false))stopSelf();
    };
    long interval(){return 60000L*p.getInt("minutes",5);}
    void check(Intent i){
        timer.removeCallbacks(tick);
        if(i==null)return;
        int n=i.getIntExtra("level",-1)*100/Math.max(1,i.getIntExtra("scale",100));
        boolean plugged=i.getIntExtra("plugged",0)!=0;
        int limit=p.getInt("limit",90);
        if(!plugged || limit!=threshold){
            reached=false;
            next=0;
            threshold=limit;
            if(!preview)silence();
        }
        status(n+"%  ·  "+(plugged?"Питание подключено":"Ожидание подключения"));
        if(!plugged)return;
        reached |= n>=limit;
        if(!reached)return;
        int hour=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if(p.getBoolean("quiet",false) && (hour>=23 || hour<7)){
            if(!preview)silence();
            timer.postDelayed(tick,60000);
            return;
        }
        long now=SystemClock.elapsedRealtime();
        if(now>=next){
            preview=false;
            play(limit);
            next=now+interval();
        }
        timer.postDelayed(tick,Math.max(1,next-now));
    }
    void silence(){
        if(player!=null){player.release();player=null;}
        if(voice!=null){voice.stop();voice.shutdown();voice=null;}
    }
    void play(int limit){
        silence();
        float volume=p.getInt("volume",80)/100f;
        String uri=p.getString("uri",null);
        if(uri!=null){
            try{
                player=new MediaPlayer();
                player.setDataSource(this,Uri.parse(uri));
                player.setVolume(volume,volume);
                player.setOnPreparedListener(m->{if(player==m)m.start();});
                player.setOnErrorListener((m,a,b)->{if(player==m)speak(limit,volume);return true;});
                player.prepareAsync();
                return;
            }catch(Exception e){silence();}
        }
        speak(limit,volume);
    }
    void speak(int n,float volume){
        TextToSpeech[] instance=new TextToSpeech[1];
        voice=instance[0]=new TextToSpeech(this,result->timer.post(()->{
            if(voice==null || voice!=instance[0])return;
            Bundle opts=new Bundle();
            opts.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME,volume);
            int digit=n%10;
            String word=digit==1?"процент":digit>=2 && digit<=4?"процента":"процентов";
            if(result!=TextToSpeech.SUCCESS || voice.setLanguage(new Locale("ru","RU"))<0 ||
               voice.speak("Достигнут уровень заряда "+n+" "+word+". Можно отключить питание.",
                 TextToSpeech.QUEUE_FLUSH,opts,"charge")==TextToSpeech.ERROR){
                status("Нет русского голоса. Выберите аудиофайл.");
                new ToneGenerator(AudioManager.STREAM_MUSIC,(int)(volume*100)).startTone(ToneGenerator.TONE_PROP_BEEP,500);
            }
        }));
    }
    public void onDestroy(){
        if(listening)unregisterReceiver(receiver);
        timer.removeCallbacksAndMessages(null);
        silence();
        super.onDestroy();
    }
}