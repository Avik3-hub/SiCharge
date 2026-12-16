package app.sicharge;

import android.content.Context;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class Events {
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("events",0);}
    static String read(Context c){return prefs(c).getString("recent","");}
    static synchronized void add(Context c,String event){
        String stamp=new SimpleDateFormat("dd.MM HH:mm:ss",Locale.ROOT).format(new Date());
        String lines=stamp+"  "+event+"\n"+read(c);
        int end=-1;
        for(int n=0;n<200;n++){
            end=lines.indexOf('\n',end+1);
            if(end<0)break;
        }
        prefs(c).edit().putString("recent",end<0?lines:lines.substring(0,end+1)).apply();
    }
}