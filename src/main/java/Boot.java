package app.sicharge;
import android.content.*;
public class Boot extends BroadcastReceiver {
    public void onReceive(Context c,Intent intent){
        if(!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction()))return;
        SharedPreferences p=c.getSharedPreferences("settings",0);
        p.edit().remove("muted").remove("bootFailed").apply();
        if(p.getBoolean("on",false)&&p.getBoolean("boot",true)){
            try{c.startForegroundService(new Intent(c,Monitor.class).setAction("boot"));}
            catch(IllegalStateException|SecurityException blocked){p.edit().putBoolean("bootFailed",true).apply();}
        }
    }
}