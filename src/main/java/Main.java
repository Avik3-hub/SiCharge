package app.sicharge;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import static android.view.ViewGroup.LayoutParams.*;

public class Main extends Activity {
    SharedPreferences p;
    LinearLayout box;
    Energy energy;
    Wave wave;
    TextView track;
    ImageView play;
    final int white=0xfff5faff,cyan=0xff24e6ff;
    boolean compact;
    TextView quietLabel;
    Switch quietSwitch;
    Options options;
    void motion(){
        boolean enabled=p.getBoolean("motion",true);
        energy.animateEnabled=wave.animateEnabled=enabled;
        energy.invalidate();wave.invalidate();box.invalidate();
        for(SeekBar bar:bars)bar.invalidate();
    }
    final java.util.List<SeekBar> bars=new java.util.ArrayList<>();
    int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    LinearLayout group(boolean vertical){
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(vertical?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    void add(LinearLayout parent,View child,int width,int height,float weight){
        parent.addView(child,new LinearLayout.LayoutParams(width,height,weight));
    }
    TextView text(String title,float size){
        TextView t=new TextView(this);
        t.setText(title);t.setTextColor(white);t.setTextSize(size);t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }
    GradientDrawable shape(int a,int b,int radius,int border){
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});
        g.setCornerRadius(dp(radius));
        if(border!=0)g.setStroke(dp(1),border);
        return g;
    }
    LinearLayout card(){
        LinearLayout l=group(true);
        l.setBackground(shape(0xff0d213d,0xff07162c,16,0));
        l.setPadding(dp(13),dp(compact?3:6),dp(13),dp(compact?3:6));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(MATCH_PARENT,WRAP_CONTENT);
        lp.bottomMargin=dp(compact?8:10);box.addView(l,lp);
        return l;
    }
    ImageView icon(int res){
        ImageView v=new ImageView(this);v.setImageResource(res);return v;
    }
    LinearLayout row(LinearLayout parent,int drawable,String label,int minHeight){
        LinearLayout r=group(false);r.setMinimumHeight(dp(minHeight));
        add(parent,r,MATCH_PARENT,WRAP_CONTENT,0);
        add(r,icon(drawable),dp(23),dp(23),0);
        TextView t=text(label,16);t.setPadding(dp(11),0,dp(4),0);
        add(r,t,0,WRAP_CONTENT,1);
        return r;
    }
    Switch toggle(String key,String label,boolean def){
        Switch sw=new Switch(this);
        sw.setContentDescription(label);sw.setChecked(p.getBoolean(key,def));
        sw.setThumbDrawable(shape(white,0xffc5e0ff,18,0));
        ((GradientDrawable)sw.getThumbDrawable()).setSize(dp(21),dp(21));
        GradientDrawable bg=shape(0xff1abfff,0xff0375e3,20,0);
        bg.setSize(dp(46),dp(25));
        StateListDrawable trackBg=new StateListDrawable();
        trackBg.addState(new int[]{android.R.attr.state_checked},bg);
        GradientDrawable off=shape(0xff38516e,0xff243a56,20,0);
        off.setSize(dp(46),dp(25));trackBg.addState(new int[]{},off);
        sw.setThumbDrawable(new InsetDrawable(sw.getThumbDrawable(),dp(2)));sw.setTrackDrawable(trackBg);sw.setSwitchMinWidth(dp(46));sw.setSplitTrack(false);
        sw.setMinHeight(dp(44));sw.setOnCheckedChangeListener((v,on)->{
            p.edit().putBoolean(key,on).apply();
            if("on".equals(key)){
                if(on)start("enable");else {p.edit().remove("lastLevel").apply();stopService(new Intent(this,Monitor.class));}
            }else refresh();
        });
        return sw;
    }
    int barCount;
    SeekBar energyBar(){
        final long offset=Math.min(2,barCount++)*2800L;
        SeekBar s=new SeekBar(this){
            final Paint brush=new Paint(1);
            final Path bolt=new Path();
            final Runnable redraw=this::invalidate;
            final Rect visible=new Rect();
            public void onWindowFocusChanged(boolean focused){
                super.onWindowFocusChanged(focused);
                removeCallbacks(redraw);
                if(focused)invalidate();
            }
            protected void onDetachedFromWindow(){
                removeCallbacks(redraw);super.onDetachedFromWindow();
            }
            void spark(Canvas c,float start,float end,float y,float r){
                removeCallbacks(redraw);
                if(!p.getBoolean("motion",true)||!hasWindowFocus() || !isShown() || !getLocalVisibleRect(visible)
                    || !android.animation.ValueAnimator.areAnimatorsEnabled() || end-start<dp(15))return;
                long phase=(SystemClock.uptimeMillis()+offset)%8400;
                if(phase>=850){postDelayed(redraw,8400-phase);return;}
                postDelayed(redraw,32);
                float tail=Math.min(dp(82),(end-start)*.78f);
                float x=start+(end-start+tail)*phase/850f;
                c.save();c.clipRect(start,y-r,end,y+r);
                bolt.reset();bolt.moveTo(x-tail,y);
                for(int j=1;j<=24;j++){
                    float noise=(float)(.73*Math.sin(j*12.98+phase*.032)+.23*Math.sin(j*4.6-phase*.043));
                    bolt.lineTo(x-tail+j*tail/24,y+noise*r);
                }
                brush.setStyle(Paint.Style.STROKE);
                brush.setStrokeJoin(Paint.Join.ROUND);
                brush.setStrokeWidth(dp(5));brush.setColor(0x88146dff);c.drawPath(bolt,brush);
                brush.setStrokeWidth(dp(1.3f));brush.setColor(0xffffffff);c.drawPath(bolt,brush);
                brush.setStyle(Paint.Style.FILL);c.drawCircle(x,y,dp(2),brush);c.restore();
            }
            protected synchronized void onDraw(Canvas c){
                int left=getPaddingLeft(),right=getWidth()-getPaddingRight();
                float pos=left+(right-left)*(getProgress()-getMin())/(float)(getMax()-getMin());
                float y=getHeight()/2f,r=dp(3.6f);
                brush.setColor(0xff304768);
                c.drawRoundRect(left,y-r,right,y+r,r,r,brush);
                brush.setColor(cyan);
                c.drawRoundRect(left,y-r,pos,y+r,r,r,brush);
                spark(c,left,pos,y,r);
                brush.setColor(0x3300cbff);c.drawCircle(pos,y,dp(13),brush);
                brush.setColor(0xff00c8ff);c.drawCircle(pos,y,dp(10),brush);
                brush.setColor(0xffecffff);c.drawCircle(pos,y,dp(8.5f),brush);
                brush.setColor(0xffa4edff);c.drawCircle(pos,y,dp(7),brush);
            }
        };
        s.setPadding(dp(16),0,dp(16),0);s.setBackground(null);
        if(barCount<=2)bars.add(s);
        return s;
    }
    void slider(int image,String name,String key,int min,int max,int def){
        LinearLayout l=card(),r=row(l,image,name,30);
        TextView value=text("",16);r.addView(value);
        SeekBar s=energyBar();
        s.setMin(min);s.setMax(max);s.setProgress(p.getInt(key,def));
        s.setContentDescription(name);value.setText(s.getProgress()+"%");
        s.setProgressTintList(ColorStateList.valueOf(cyan));
        s.setProgressBackgroundTintList(ColorStateList.valueOf(0xff405578));
        s.setThumbTintList(ColorStateList.valueOf(0xffa5f8ff));
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int n,boolean user){
                value.setText(n+"%");
                if(user){
                    p.edit().putInt(key,n).apply();
                    if("limit".equals(key)){energy.update(energy.percent,energy.power,n);updateTrack();}
                }
            }
            public void onStartTrackingTouch(SeekBar bar){}
            public void onStopTrackingTouch(SeekBar bar){refresh();}
        });
        add(l,s,MATCH_PARENT,dp(compact?32:36),0);
    }
    final Menus menus=new Menus(this);
    void interval(TextView value){menus.interval(value);}
    void chip(LinearLayout r,int n){
        String key="low"+n;
        CheckBox b=new CheckBox(this);b.setButtonDrawable((Drawable)null);b.setGravity(Gravity.CENTER);
        b.setTextSize(16);b.setTextColor(white);b.setPadding(0,0,0,0);
        CompoundButton.OnCheckedChangeListener change=(button,on)->{
            button.setText((on?"✓  ":"")+n+"%");
            button.setBackground(on?shape(0xff073e62,0xff062447,11,cyan):shape(0xff10213a,0xff0d1d35,11,0xff39516d));
            if(p.getBoolean(key,true)!=on){p.edit().putBoolean(key,on).apply();refresh();}
        };
        b.setChecked(p.getBoolean(key,true));change.onCheckedChanged(b,b.isChecked());
        b.setOnCheckedChangeListener(change);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(44),1);
        if(n!=20)lp.leftMargin=dp(10);r.addView(b,lp);
    }
    void soundMenu(){menus.sound();}
    void player(){
        LinearLayout l=card(),r=group(false);r.setMinimumHeight(dp(66));l.addView(r);
        play=icon(R.drawable.play);play.setPadding(dp(14),dp(14),dp(14),dp(14));
        play.setBackground(shape(0xff1477af,0xff08213d,32,cyan));
        add(r,play,dp(52),dp(52),0);
        LinearLayout center=group(true);center.setPadding(dp(14),0,dp(9),0);add(r,center,0,WRAP_CONTENT,1);
        track=text("",16);updateTrack();center.addView(track);
        wave=new Wave(this);add(center,wave,MATCH_PARENT,dp(25),0);
        ImageView gear=icon(R.drawable.gear);gear.setPadding(dp(12),dp(12),dp(12),dp(12));
        gear.setContentDescription("Настройки звука");gear.setOnClickListener(v->soundMenu());
        add(r,gear,dp(48),dp(48),0);
    }
    void playing(boolean now){
        menus.playback(now);
        wave.playing=now;wave.invalidate();
        play.setImageResource(now?R.drawable.stop:R.drawable.play);
        play.setContentDescription(now?"Остановить":"Прослушать выбранный порог");
        play.setOnClickListener(v->start(Monitor.playing?"stop":"preview"));
    }
    void start(String action){startForegroundService(new Intent(this,Monitor.class).setAction(action));}
    void refresh(){if(p.getBoolean("on",false))start("update");}
    private boolean waitingForNotifications;
    private static final String BATTERY_TIP="batteryTipChecked";
    private void checkBatteryTip(){
        if(waitingForNotifications || isFinishing() || isDestroyed() ||
           p.getBoolean(BATTERY_TIP,false))return;
        PowerManager power=getSystemService(PowerManager.class);
        if(power==null)return;
        boolean exempt=power.isIgnoringBatteryOptimizations(getPackageName());
        p.edit().putBoolean(BATTERY_TIP,true).apply();
        if(!exempt)menus.batteryTip();
    }
    protected void onPostResume(){
        super.onPostResume();
        checkBatteryTip();
    }
    public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==2){
            waitingForNotifications=false;
            if(energy!=null && energy.active)checkBatteryTip();
        }
    }
    public void onCreate(Bundle state){
        super.onCreate(state);options=new Options(this);p=getSharedPreferences("settings",0);
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0){
            waitingForNotifications=true;
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},2);
        }
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);
        compact=getResources().getConfiguration().screenHeightDp<860;
        box=group(true);
        int gutter=Math.max(dp(14),(getResources().getDisplayMetrics().widthPixels-dp(510))/2);
        box.setPadding(gutter,dp(3),gutter,dp(4));scroll.addView(box);setContentView(scroll);
        LinearLayout title=group(false);title.setMinimumHeight(dp(49));box.addView(title);
        TextView brand=text("SiCharge",29);brand.setTypeface(Typeface.DEFAULT_BOLD);
        brand.setPadding(dp(6),0,0,0);add(title,brand,0,WRAP_CONTENT,1);
        title.addView(toggle("on","Контроль аккумулятора",false));
        ImageView settings=icon(R.drawable.gear);
        settings.setPadding(dp(11),dp(11),dp(11),dp(11));settings.setContentDescription("Настройки SiCharge");
        settings.setOnClickListener(v->options.show());add(title,settings,dp(46),dp(46),0);
        energy=new Energy(this);
        energy.setOnClickListener(v->options.details());
        energy.intro=true;
        int height=Math.max(175,Math.min(290,getResources().getConfiguration().screenHeightDp-(compact?563:606)));
        add(box,energy,MATCH_PARENT,dp(height),0);
        slider(R.drawable.bell,"Порог оповещения","limit",50,100,90);
        LinearLayout repeat=row(card(),R.drawable.repeat,"Повтор",44);
        TextView value=text(p.getInt("minutes",5)+" мин  ›",16);
        value.setPadding(dp(5),0,dp(13),0);repeat.addView(value);
        repeat.setOnClickListener(v->interval(value));
        repeat.addView(toggle("repeat","Повторять до отключения питания",true));
        slider(R.drawable.volume,"Громкость","volume",1,100,80);
        LinearLayout night=row(card(),R.drawable.moon,"Тихие часы\n23:00 – 07:00",50);
        quietLabel=(TextView)night.getChildAt(1);
        options.updateHours();
        night.setOnClickListener(v->options.hours());
        quietSwitch=toggle("quiet","Тихие часы",false);night.addView(quietSwitch);
        LinearLayout low=card();row(low,R.drawable.notice,"Низкий заряд",36);
        LinearLayout r=group(false);r.setPadding(0,dp(3),0,dp(4));low.addView(r);
        for(int n:new int[]{20,10,5})chip(r,n);
        player();motion();refresh();
    }
    final BroadcastReceiver battery=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){
            int n=i.getIntExtra("level",-1),scale=i.getIntExtra("scale",100);
            if(n>=0 && scale>0)energy.update(n*100/scale,i.getIntExtra("plugged",0)!=0,p.getInt("limit",90));
        }
    };
    protected void onResume(){
        super.onResume();energy.active=wave.active=true;Monitor.listener=this::playing;playing(Monitor.playing);
        registerReceiver(battery,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        options.returned();
    }
    protected void onPause(){
        unregisterReceiver(battery);Monitor.listener=null;energy.active=wave.active=false;super.onPause();
    }
    protected void onDestroy(){
        menus.close();options.dispose();
        super.onDestroy();
    }
    void updateTrack(){
        if(track!=null)track.setText(Sounds.uri(p,Sounds.limit(p))==null?Sounds.pack(p):"Своя запись");
    }
    void assign(int target,String uri,String name){
        java.util.Set<String> old=Sounds.used(p);
        Sounds.set(p,target,uri,name);
        old.removeAll(Sounds.used(p));
        for(String unused:old){
            try{getContentResolver().releasePersistableUriPermission(android.net.Uri.parse(unused),Intent.FLAG_GRANT_READ_URI_PERMISSION);}
            catch(SecurityException ignored){}
        }
        updateTrack();
    }
    protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        int target=request-Sounds.REQUEST;
        if(target<0 || target>Sounds.ALL)return;
        if(result==RESULT_OK && data!=null && data.getData()!=null){
            android.net.Uri uri=data.getData();
            try{
                getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);
                String name="Своя запись";
                String column=android.provider.OpenableColumns.DISPLAY_NAME;
                try(android.database.Cursor cursor=getContentResolver().query(uri,new String[]{column},null,null,null)){
                    if(cursor!=null && cursor.moveToFirst() && !cursor.isNull(0))name=cursor.getString(0);
                }catch(RuntimeException ignored){}
                assign(target,uri.toString(),name);
                start("listen"+(target==Sounds.ALL?Sounds.limit(p):target));
            }catch(SecurityException e){Toast.makeText(this,"Выберите локальный файл",Toast.LENGTH_LONG).show();}
        }
        menus.assignments();
    }
}