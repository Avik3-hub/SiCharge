package app.sicharge;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import java.util.Random;

public final class Indicator extends Activity {
    private static Indicator visible;
    private static boolean requested;
    private boolean demo,registered;
    private Dot dot;
    private final BroadcastReceiver receiver=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){finish();}
    };
    static void hide(){
        requested=false;
        if(visible!=null)visible.finish();
    }
    static void start(Monitor service){
        if(!service.getSystemService(KeyguardManager.class).isKeyguardLocked())return;
        if(!Settings.canDrawOverlays(service)){
            service.log("Индикатор · нет разрешения поверх приложений");return;
        }
        try{
            requested=true;
            service.startActivity(new Intent(service,Indicator.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS));
            service.log("Запрошен световой индикатор");
        }catch(RuntimeException e){requested=false;service.log("Запуск индикатора отклонён");}
    }
    private boolean allowed(){
        return requested && Monitor.running && getSystemService(KeyguardManager.class).isKeyguardLocked()
            && getSharedPreferences("settings",0).getBoolean("dot",false);
    }
    protected void onCreate(Bundle state){
        super.onCreate(state);
        demo=getIntent().getBooleanExtra("demo",false);
        if(!demo){
            if(!allowed()){finish();return;}
            visible=this;
            if(Build.VERSION.SDK_INT>=27){setShowWhenLocked(true);setTurnScreenOn(true);}
            else getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED|
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
            IntentFilter f=new IntentFilter(Intent.ACTION_USER_PRESENT);
            f.addAction(Intent.ACTION_POWER_DISCONNECTED);
            f.addAction(Intent.ACTION_SCREEN_OFF);
            registerReceiver(receiver,f);registered=true;
            Events.add(this,"Индикатор открыт");
        }
        Window w=getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowManager.LayoutParams lp=w.getAttributes();
        lp.screenBrightness=.16f;
        w.setAttributes(lp);
        w.setStatusBarColor(Color.BLACK);w.setNavigationBarColor(Color.BLACK);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        dot=new Dot(this);
        dot.setContentDescription("Закрыть световой индикатор");
        dot.setOnClickListener(v->finish());
        setContentView(dot);
        if(demo)dot.postDelayed(this::finish,9000);
    }
    protected void onStop(){super.onStop();finish();}
    protected void onDestroy(){
        if(registered)unregisterReceiver(receiver);
        if(visible==this){visible=null;requested=false;Events.add(this,"Индикатор закрыт");}
        super.onDestroy();
    }
    static final class Dot extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Random random=new Random();
        long epoch=SystemClock.uptimeMillis(),cycle=-1;
        float x,y;
        Dot(Context c){super(c);setBackgroundColor(Color.BLACK);}
        protected void onDraw(Canvas canvas){
            Indicator host=(Indicator)getContext();
            if(host.isFinishing())return;
            if(!host.demo && !host.allowed()){host.finish();return;}
            long elapsed=SystemClock.uptimeMillis()-epoch;
            long time=elapsed%3000;
            float mm=getResources().getDisplayMetrics().density*160/25.4f;
            float size=Math.min(25*mm,Math.min(getWidth()*.37f,getHeight()*.7f));
            float r=Math.min(1.5f*mm,size/10);
            if(cycle!=elapsed/3000){
                cycle=elapsed/3000;
                float px=x,py=y;
                for(int i=0;i<16;i++){
                    x=getWidth()-3*mm-r-random.nextFloat()*(size-2*r);
                    y=2*mm+r+random.nextFloat()*(size*.75f-2*r);
                    if(Math.hypot(x-px,y-py)>r*3)break;
                }
                paint.setShader(new RadialGradient(x,y,r,
                    new int[]{0xffc7deff,0xff669cff,0xff316bff,0x993158ff,0x402044ff,0x001530ff},
                    new float[]{0f,.20f,.39f,.48f,.70f,1f},Shader.TileMode.CLAMP));
            }
            if(time<1300){
                paint.setAlpha((int)(255*Math.pow(Math.sin(Math.PI*time/1300),2)));
                canvas.drawCircle(x,y,r,paint);
                postInvalidateDelayed(40);
            }else postInvalidateDelayed(3000-time);
        }
    }
}