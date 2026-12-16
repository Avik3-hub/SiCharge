package app.sicharge;

import android.content.SharedPreferences;
import java.util.*;

final class Sounds {
    static final int ALL=8, REQUEST=100;
    static final String[] LABELS={"Заряд 80%","Заряд 90%","Полный заряд","Другой порог","Повтор","Осталось 20%","Осталось 10%","Критический заряд"};
    static final String[] KEYS={"charge80","charge90","full","other","repeat","low20","low10","critical"};
    static boolean classic(SharedPreferences p){return p.getBoolean("classic",false);}
    static String pack(SharedPreferences p){return classic(p)?"Si Onboard v1":"Si Onboard v2";}
    static int limit(SharedPreferences p){
        switch(p.getInt("limit",90)){
            case 80:return 0;
            case 90:return 1;
            case 100:return 2;
            default:return 3;
        }
    }
    static String uri(SharedPreferences p,int i){
        return p.getString("audio."+KEYS[i],i<4?p.getString("uri",null):null);
    }
    static String name(SharedPreferences p,int i){
        return uri(p,i)==null?pack(p):p.getString("name."+KEYS[i],"Своя запись");
    }
    static Set<String> used(SharedPreferences p){
        Set<String> set=new HashSet<>();
        for(int i=0;i<ALL;i++)if(uri(p,i)!=null)set.add(uri(p,i));
        return set;
    }
    static void set(SharedPreferences p,int target,String uri,String name){
        SharedPreferences.Editor e=p.edit();
        if(p.contains("uri")){
            for(int i=0;i<4;i++)e.putString("audio."+KEYS[i],uri(p,i));
            e.remove("uri");
        }
        for(int i=0;i<ALL;i++)if(target==ALL || target==i){
            e.putString("audio."+KEYS[i],uri);
            e.putString("name."+KEYS[i],uri==null?null:name);
        }
        e.apply();
    }
}