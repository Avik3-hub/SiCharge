package app.sicharge;
import android.app.KeyguardManager;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.animation.ValueAnimator;

final class Splash {
    final Monitor service;
    Energy view;
    Splash(Monitor s){service=s;}
    void show(int n,int limit){
        hide();
        if(!service.p.getBoolean("splash",false)||!Settings.canDrawOverlays(service)
            ||!service.getSystemService(PowerManager.class).isInteractive()
            ||service.getSystemService(KeyguardManager.class).isKeyguardLocked())return;
        android.util.DisplayMetrics metrics=service.getResources().getDisplayMetrics();
        int w=(int)Math.min(320*metrics.density,metrics.widthPixels*.84);
        WindowManager.LayoutParams lp=new WindowManager.LayoutParams(w,(int)(w*.59),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;lp.y=(int)(metrics.density*32);lp.alpha=.78f;
        Energy v=new Energy(service);
        GradientDrawable bg=new GradientDrawable();bg.setColor(0xff020b1c);bg.setCornerRadius(metrics.density*22);
        v.setBackground(bg);v.setClipToOutline(true);
        v.active=true;v.intro=true;v.animateEnabled=service.p.getBoolean("motion",true);
        v.update(n,true,limit);
        try{
            service.getSystemService(WindowManager.class).addView(v,lp);view=v;
            if(v.animateEnabled&&ValueAnimator.areAnimatorsEnabled()){
                v.setAlpha(0f);v.animate().alpha(1).setDuration(250).start();
            }
            service.timer.postDelayed(()->{if(view==v)hide();},3000);
        }catch(WindowManager.BadTokenException|SecurityException|IllegalStateException unavailable){view=null;}
    }
    void hide(){
        if(view!=null){
            view.active=false;
            try{service.getSystemService(WindowManager.class).removeView(view);}
            catch(IllegalArgumentException ignored){}
            view=null;
        }
    }
}