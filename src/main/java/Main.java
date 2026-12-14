package app.sicharge;
import android.app.*;
import android.content.*;
import android.os.*;
import android.widget.*;

public class Main extends Activity {
    LinearLayout box;
    SharedPreferences p;
    void button(String title,Runnable run){
        Button b=new Button(this);
        b.setText(title);
        b.setAllCaps(false);
        b.setOnClickListener(v->run.run());
        box.addView(b);
    }
    void option(String label,String key){
        CheckBox b=new CheckBox(this);
        b.setText(label);
        b.setChecked(p.getBoolean(key,true));
        b.setOnCheckedChangeListener((v,on)->{p.edit().putBoolean(key,on).apply();refresh();});
        box.addView(b);
    }
    void slider(String label,String key,int min,int max,int def,String unit){
        TextView t=new TextView(this);
        t.setTextSize(18);
        t.setPadding(0,32,0,12);
        box.addView(t);
        SeekBar s=new SeekBar(this);
        s.setMin(min);
        s.setMax(max);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int n,boolean user){
                t.setText(label+n+unit);
                if(user)p.edit().putInt(key,n).apply();
            }
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){refresh();}
        });
        s.setProgress(p.getInt(key,def));
        t.setText(label+s.getProgress()+unit);
        box.addView(s);
    }
    void start(String action){startForegroundService(new Intent(this,Monitor.class).setAction(action));}
    void refresh(){if(p.getBoolean("on",false))start("update");}
    public void onCreate(Bundle state){
        super.onCreate(state);
        p=getSharedPreferences("settings",0);
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},2);
        ScrollView scroll=new ScrollView(this);
        box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int d=(int)(22*getResources().getDisplayMetrics().density);
        box.setPadding(d,d,d,d);
        scroll.addView(box);
        scroll.setBackgroundColor(0xff141619);
        setContentView(scroll);
        TextView title=new TextView(this);
        title.setText("SiCharge");
        title.setTextColor(0xffffb452);
        title.setTextSize(34);
        box.addView(title);
        Switch enabled=new Switch(this);
        enabled.setText("Контроль аккумулятора");
        enabled.setTextSize(18);
        enabled.setPadding(0,d,0,d);
        enabled.setChecked(p.getBoolean("on",false));
        enabled.setOnCheckedChangeListener((v,on)->{
            p.edit().putBoolean("on",on).apply();
            if(on)start("enable");else stopService(new Intent(this,Monitor.class));
        });
        box.addView(enabled);
        refresh();
        slider("Порог   ","limit",50,100,90," %");
        option("Повторять до отключения питания","repeat");
        slider("Повтор через   ","minutes",1,60,5," мин");
        slider("Громкость мультимедиа × ","volume",1,100,80," %");
        CheckBox quiet=new CheckBox(this);
        quiet.setText("Тихие часы с 23:00 до 07:00");
        quiet.setChecked(p.getBoolean("quiet",false));
        quiet.setOnCheckedChangeListener((v,on)->{p.edit().putBoolean("quiet",on).apply();refresh();});
        box.addView(quiet);
        option("Предупреждать при 20%","low20");
        option("Предупреждать при 10%","low10");
        option("Предупреждать при 5%","low5");
        button("Прослушать выбранный порог",()->start("preview"));
        button("Выбрать свою запись",()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType("audio/*"),1));
        button("Вернуть Si Onboard v2",()->{p.edit().remove("uri").apply();start("preview");});
        button("Все записи Si Onboard v2",()->{
            String[] labels={"Заряд 80%","Заряд 90%","Полный заряд","Другой порог","Повтор","Осталось 20%","Осталось 10%","Критический заряд"};
            new AlertDialog.Builder(this).setTitle("Проверка звука")
                .setItems(labels,(dialog,i)->start("sample"+i)).show();
        });
    }
    protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==1 && result==RESULT_OK && data!=null && data.getData()!=null){
            try{
                getContentResolver().takePersistableUriPermission(data.getData(),Intent.FLAG_GRANT_READ_URI_PERMISSION);
                p.edit().putString("uri",data.getData().toString()).apply();
                start("preview");
            }catch(SecurityException e){Toast.makeText(this,"Выберите локальный файл",Toast.LENGTH_LONG).show();}
        }
    }
}