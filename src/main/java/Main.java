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
                if(on)start("enable");else stopService(new Intent(this,Monitor.class));
            }else refresh();
        });
        return sw;
    }
    void slider(int image,String name,String key,int min,int max,int def){
        LinearLayout l=card(),r=row(l,image,name,30);
        TextView value=text("",16);r.addView(value);
        SeekBar s=new SeekBar(this){
            final Paint brush=new Paint(1);
            protected synchronized void onDraw(Canvas c){
                int left=getPaddingLeft(),right=getWidth()-getPaddingRight();
                float pos=left+(right-left)*(getProgress()-getMin())/(float)(getMax()-getMin());
                float y=getHeight()/2f,r=dp(3.6f);
                brush.setColor(0xff304768);
                c.drawRoundRect(left,y-r,right,y+r,r,r,brush);
                brush.setColor(cyan);
                c.drawRoundRect(left,y-r,pos,y+r,r,r,brush);
                brush.setColor(0x3300cbff);c.drawCircle(pos,y,dp(13),brush);
                brush.setColor(0xff00c8ff);c.drawCircle(pos,y,dp(10),brush);
                brush.setColor(0xffecffff);c.drawCircle(pos,y,dp(8.5f),brush);
                brush.setColor(0xffa4edff);c.drawCircle(pos,y,dp(7),brush);
            }
        };
        s.setPadding(dp(16),0,dp(16),0);s.setBackground(null);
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
                    if("limit".equals(key))energy.update(energy.percent,energy.power,n);
                }
            }
            public void onStartTrackingTouch(SeekBar bar){}
            public void onStopTrackingTouch(SeekBar bar){refresh();}
        });
        add(l,s,MATCH_PARENT,dp(compact?32:36),0);
    }
    void interval(TextView value){
        NumberPicker picker=new NumberPicker(this);
        picker.setMinValue(1);picker.setMaxValue(60);picker.setWrapSelectorWheel(false);
        picker.setValue(p.getInt("minutes",5));
        new AlertDialog.Builder(this).setTitle("Повтор через, мин").setView(picker)
          .setNegativeButton("Отмена",null).setPositiveButton("Сохранить",(d,i)->{
              picker.clearFocus();int n=picker.getValue();value.setText(n+" мин  ›");
              p.edit().putInt("minutes",n).apply();refresh();
          }).show();
    }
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
    void soundMenu(){
        String[] options={"Все записи Si Onboard v2","Выбрать свою запись","Вернуть Si Onboard v2"};
        new AlertDialog.Builder(this).setTitle("Звук оповещения").setItems(options,(dialog,i)->{
            if(i==0){
                String[] labels={"Заряд 80%","Заряд 90%","Полный заряд","Другой порог","Повтор","Осталось 20%","Осталось 10%","Критический заряд"};
                new AlertDialog.Builder(this).setTitle("Проверка звука")
                    .setItems(labels,(d,j)->start("sample"+j)).show();
            }else if(i==1)startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("audio/*"),1);
            else {p.edit().remove("uri").apply();track.setText("Si Onboard v2");start("preview");}
        }).show();
    }
    void player(){
        LinearLayout l=card(),r=group(false);r.setMinimumHeight(dp(66));l.addView(r);
        play=icon(R.drawable.play);play.setPadding(dp(14),dp(14),dp(14),dp(14));
        play.setBackground(shape(0xff1477af,0xff08213d,32,cyan));play.setOnClickListener(v->start("preview"));
        add(r,play,dp(52),dp(52),0);
        LinearLayout center=group(true);center.setPadding(dp(14),0,dp(9),0);add(r,center,0,WRAP_CONTENT,1);
        track=text(p.contains("uri")?"Своя запись":"Si Onboard v2",16);center.addView(track);
        wave=new Wave(this);add(center,wave,MATCH_PARENT,dp(25),0);
        ImageView gear=icon(R.drawable.gear);gear.setPadding(dp(12),dp(12),dp(12),dp(12));
        gear.setContentDescription("Настройки звука");gear.setOnClickListener(v->soundMenu());
        add(r,gear,dp(48),dp(48),0);
    }
    void playing(boolean now){
        wave.playing=now;wave.invalidate();
        play.setImageResource(now?R.drawable.stop:R.drawable.play);
        play.setContentDescription(now?"Остановить":"Прослушать выбранный порог");
        play.setOnClickListener(v->start(Monitor.playing?"stop":"preview"));
    }
    void start(String action){startForegroundService(new Intent(this,Monitor.class).setAction(action));}
    void refresh(){if(p.getBoolean("on",false))start("update");}
    public void onCreate(Bundle state){
        super.onCreate(state);p=getSharedPreferences("settings",0);
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},2);
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);
        compact=getResources().getConfiguration().screenHeightDp<860;
        box=group(true);
        int gutter=Math.max(dp(14),(getResources().getDisplayMetrics().widthPixels-dp(510))/2);
        box.setPadding(gutter,dp(3),gutter,dp(4));scroll.addView(box);setContentView(scroll);
        LinearLayout title=group(false);title.setMinimumHeight(dp(49));box.addView(title);
        TextView brand=text("SiCharge",29);brand.setTypeface(Typeface.DEFAULT_BOLD);
        brand.setPadding(dp(6),0,0,0);add(title,brand,0,WRAP_CONTENT,1);
        title.addView(toggle("on","Контроль аккумулятора",false));
        energy=new Energy(this);
        int height=Math.max(175,Math.min(290,getResources().getConfiguration().screenHeightDp-(compact?577:610)));
        add(box,energy,MATCH_PARENT,dp(height),0);
        slider(R.drawable.bell,"Порог оповещения","limit",50,100,90);
        LinearLayout repeat=row(card(),R.drawable.repeat,"Повтор",44);
        TextView value=text(p.getInt("minutes",5)+" мин  ›",16);
        value.setPadding(dp(5),0,dp(13),0);repeat.addView(value);
        repeat.setOnClickListener(v->interval(value));
        repeat.addView(toggle("repeat","Повторять до отключения питания",true));
        slider(R.drawable.volume,"Громкость","volume",1,100,80);
        LinearLayout night=row(card(),R.drawable.moon,"Тихие часы\n23:00 – 07:00",50);
        night.addView(toggle("quiet","Тихие часы",false));
        LinearLayout low=card();row(low,R.drawable.notice,"Низкий заряд",36);
        LinearLayout r=group(false);r.setPadding(0,dp(3),0,dp(4));low.addView(r);
        for(int n:new int[]{20,10,5})chip(r,n);
        player();refresh();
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
    }
    protected void onPause(){
        unregisterReceiver(battery);Monitor.listener=null;energy.active=wave.active=false;super.onPause();
    }
    protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==1 && result==RESULT_OK && data!=null && data.getData()!=null){
            try{
                getContentResolver().takePersistableUriPermission(data.getData(),Intent.FLAG_GRANT_READ_URI_PERMISSION);
                p.edit().putString("uri",data.getData().toString()).apply();
                track.setText("Своя запись");start("preview");
            }catch(SecurityException e){Toast.makeText(this,"Выберите локальный файл",Toast.LENGTH_LONG).show();}
        }
    }
}