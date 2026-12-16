package app.sicharge;

import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.graphics.*;
import android.os.*;
import android.view.View;
import java.util.*;
import java.util.concurrent.*;
import java.text.SimpleDateFormat;

final class History extends SQLiteOpenHelper {
    static final ExecutorService io=Executors.newSingleThreadExecutor();
    static History instance;
    static synchronized History get(Context c){
        if(instance==null)instance=new History(c.getApplicationContext());
        return instance;
    }
    History(Context c){super(c,"charge.db",null,1);}
    public void onCreate(SQLiteDatabase db){
        db.execSQL("CREATE TABLE points(session INTEGER,stamp INTEGER,level INTEGER,current_ua INTEGER,status INTEGER)");
        db.execSQL("CREATE INDEX moments ON points(session,stamp)");
    }
    public void onUpgrade(SQLiteDatabase db,int before,int after){}
    static int current(Context c){
        try{return c.getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);}
        catch(RuntimeException unavailable){return Integer.MIN_VALUE;}
    }
    // Preserve raw readings in current_ua. Some firmware appears to return mA.
    static final String SCALE="currentInMa";
    static boolean modelUsesMa(String model){return "DCO-LX9".equalsIgnoreCase(model);}
    static boolean usesMa(Context c){
        return c.getSharedPreferences("settings",0).getBoolean(SCALE,modelUsesMa(Build.MODEL));
    }
    static float milliamps(int raw,boolean inMa){
        if(raw==Integer.MIN_VALUE)return Float.NaN;
        return inMa?raw:raw/1000f;
    }
    static String amps(Context c,int ua){
        return ua==Integer.MIN_VALUE?"нет данных":String.format(Locale.getDefault(),"%+.1f мА",milliamps(ua,usesMa(c)));
    }
    static String duration(long ms){long min=Math.max(0,ms/60000);return min/60+" ч "+min%60+" мин";}
    static String stamp(long time){return new SimpleDateFormat("dd.MM  HH:mm",Locale.getDefault()).format(new Date(time));}
    static String source(int type){
        switch(type){
            case 0:return "От аккумулятора";
            case 1:return "Сетевой адаптер";
            case 2:return "USB";
            case 4:return "Беспроводная";
            case 8:return "Док-станция";
            default:return "Внешнее питание";
        }
    }
    static String state(int status){
        switch(status){
            case 2:return "Заряжается";
            case 3:return "Разряжается";
            case 4:return "Зарядка остановлена";
            case 5:return "Полный заряд";
            default:return "Статус неизвестен";
        }
    }
    long session,last;
    int previous,mode;
    volatile boolean error;
    void record(Context c,boolean power,int n,int status){
        long now=System.currentTimeMillis();
        if(!power && session==0)return;
        boolean first=session==0;
        if(first)session=now;
        if(power && !first && previous==n && mode==status && now>=last && now-last<59000)return;
        long key=session;
        previous=n;mode=status;last=now;
        int ua=power?current(c):Integer.MIN_VALUE;
        if(!power)session=0;
        io.execute(()->{
            try{
                SQLiteDatabase db=getWritableDatabase();
                db.execSQL("INSERT INTO points VALUES (?,?,?,?,?)",new Object[]{key,now,n,ua,status});
                if(first)db.execSQL("DELETE FROM points WHERE session NOT IN (SELECT DISTINCT session FROM points ORDER BY session DESC LIMIT 10)");
                db.execSQL("DELETE FROM points WHERE rowid IN (SELECT rowid FROM points ORDER BY rowid DESC LIMIT -1 OFFSET 43200)");
                error=false;
            }catch(SQLiteException ex){error=true;}
        });
    }
    static final class Point {
        long time;int level,current,status;
        Point(Cursor c){time=c.getLong(1);level=c.getInt(2);current=c.getInt(3);status=c.getInt(4);}
    }
    static final class Session extends ArrayList<Point>{
        final long start;
        Session(long s){start=s;}
        String label(){
            Point end=get(size()-1);
            return stamp(start)+"   ·   "+get(0).level+" → "+end.level+"%\n"+duration(end.time-start);
        }
    }
    interface Receiver { void accept(List<Session> sessions); }
    void read(Receiver receiver){
        io.execute(()->{
            List<Session> result=new ArrayList<>();
            try(Cursor c=getReadableDatabase().rawQuery("SELECT * FROM points ORDER BY session DESC,stamp ASC",null)){
                Session row=null;
                while(c.moveToNext()){
                    if(row==null||row.start!=c.getLong(0)){row=new Session(c.getLong(0));result.add(row);}
                    row.add(new Point(c));
                }
            }catch(SQLiteException ex){error=true;}
            new Handler(Looper.getMainLooper()).post(()->receiver.accept(result));
        });
    }
    static final class Plot extends View {
        final Session data;
        final boolean amps,inMa;
        final Paint p=new Paint(1);
        float lo=Float.MAX_VALUE,hi=-Float.MAX_VALUE;
        Plot(Context c,Session data,boolean amps){
            super(c);inMa=usesMa(c);this.data=data;this.amps=amps;
            for(Point v:data){
                if(amps&&v.current==Integer.MIN_VALUE)continue;
                float n=value(v);lo=Math.min(n,lo);hi=Math.max(n,hi);
            }
            if(amps){lo=Math.min(0,lo);hi=Math.max(0,hi);}
            if(hi==lo){hi+=1;lo-=1;}
        }
        float value(Point v){return amps?milliamps(v.current,inMa):v.level;}
        protected void onDraw(Canvas c){
            float d=getResources().getDisplayMetrics().density,w=getWidth(),h=getHeight();
            float left=57*d,top=13*d,bottom=h-23*d;
            p.setTextSize(11*d);p.setStrokeWidth(d);p.setColor(0xff9ecaea);
            if(hi<lo)return;
            for(int j=0;j<=2;j++){
                float y=top+(bottom-top)*j/2;
                p.setColor(0xff30507b);c.drawLine(left,y,w-6*d,y,p);
                p.setColor(0xffb3d6fc);
                c.drawText(String.format(Locale.getDefault(),amps && hi-lo>=100?"%.0f":"%.1f",hi-(hi-lo)*j/2),0,y+4*d,p);
            }
            long start=data.get(0).time,span=Math.max(1,data.get(data.size()-1).time-start);
            SimpleDateFormat time=new SimpleDateFormat("HH:mm",Locale.getDefault());
            c.drawText(time.format(new Date(start)),left,h-4*d,p);
            c.drawText(time.format(new Date(start+span)),w-39*d,h-4*d,p);
            p.setStrokeWidth(1.7f*d);p.setColor(amps?0xffffb557:0xff23e6ff);
            float oldX=0,oldY=0;long prev=0;
            for(Point v:data){
                if(amps && v.current==Integer.MIN_VALUE){prev=0;continue;}
                float x=left+(w-left-6*d)*(v.time-start)/span;
                float y=top+(bottom-top)*(hi-value(v))/(hi-lo);
                if(prev!=0 && v.time-prev<180000)c.drawLine(oldX,oldY,x,y,p);
                c.drawCircle(x,y,1.5f*d,p);oldX=x;oldY=y;prev=v.time;
            }
        }
    }
}