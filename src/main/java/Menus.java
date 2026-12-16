package app.sicharge;

import android.app.Dialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import static android.view.ViewGroup.LayoutParams.*;

final class Menus {
    final Main a;
    Dialog dialog;
    LinearLayout body;
    ImageView selected,pending;
    Menus(Main activity){a=activity;}
    int dp(int n){return a.dp(n);}
    void close(){
        if(dialog!=null)dialog.dismiss();
        dialog=null;
        selected=pending=null;
    }
    void playback(boolean playing){
        if(playing && pending!=null){selected=pending;pending=null;}
        if(selected!=null){
            selected.setImageResource(playing?R.drawable.stop:R.drawable.play);
            if(!playing)selected=null;
        }
    }
    void panel(String label,int icon,boolean nested){
        close();
        dialog=new Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(true);
        Window win=dialog.getWindow();
        win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        win.setDimAmount(.64f);
        LinearLayout shell=a.group(true);
        shell.setBackground(a.shape(0xff102b4b,0xff051228,21,0xff215786));
        shell.setPadding(dp(13),dp(10),dp(13),dp(14));
        LinearLayout head=a.group(false);
        a.add(shell,head,MATCH_PARENT,WRAP_CONTENT,0);
        ImageView glyph=a.icon(icon);glyph.setColorFilter(a.cyan);
        a.add(head,glyph,dp(24),dp(24),0);
        TextView title=a.text(label,19);title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(dp(9),dp(4),0,dp(4));
        a.add(head,title,0,WRAP_CONTENT,1);
        TextView exit=a.text(nested?"‹":"×",nested?34:27);
        exit.setTextColor(a.cyan);exit.setGravity(Gravity.CENTER);
        exit.setContentDescription(nested?"Назад":"Закрыть");
        exit.setOnClickListener(v->{if(nested)sound();else close();});
        a.add(head,exit,dp(44),dp(46),0);
        ScrollView scroll=new ScrollView(a);
        body=a.group(true);scroll.addView(body);
        a.add(shell,scroll,MATCH_PARENT,WRAP_CONTENT,1);
        dialog.setContentView(shell);
        if(nested)dialog.setOnKeyListener((d,key,event)->{
            if(key!=KeyEvent.KEYCODE_BACK)return false;
            if(event.getAction()==KeyEvent.ACTION_UP)sound();
            return true;
        });
    }
    void show(){
        dialog.show();
        int width=Math.min(dp(420),a.getResources().getDisplayMetrics().widthPixels-dp(32));
        dialog.getWindow().setLayout(width,WRAP_CONTENT);
    }
    void surface(View view,boolean focus){
        GradientDrawable bg=focus?a.shape(0xff105783,0xff073459,13,a.cyan)
            :a.shape(0xff112e50,0xff0a213c,13,0xff214366);
        view.setBackground(new RippleDrawable(ColorStateList.valueOf(0x4430deff),bg,null));
        view.setFocusable(true);
    }
    void item(String name,int icon,boolean sample,Runnable action){
        LinearLayout line=a.group(false);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(MATCH_PARENT,WRAP_CONTENT);
        lp.topMargin=dp(7);body.addView(line,lp);
        line.setMinimumHeight(dp(sample?50:60));line.setPadding(dp(12),dp(6),dp(12),dp(6));
        surface(line,false);
        ImageView symbol=a.icon(icon);symbol.setColorFilter(a.cyan);
        a.add(line,symbol,dp(21),dp(21),0);
        TextView nameView=a.text(name,16);nameView.setPadding(dp(11),0,dp(5),0);
        a.add(line,nameView,0,WRAP_CONTENT,1);
        ImageView button=a.icon(R.drawable.play);
        if(sample){
            button.setPadding(dp(8),dp(8),dp(8),dp(8));
            button.setBackground(a.shape(0xff1069a0,0xff0a2e51,22,0xff27ceff));
            a.add(line,button,dp(32),dp(32),0);
        }else{
            TextView arrow=a.text("›",24);arrow.setTextColor(a.cyan);line.addView(arrow);
        }
        line.setOnClickListener(v->{
            if(sample){
                if(selected==button && Monitor.playing){a.start("stop");return;}
                if(selected!=null)selected.setImageResource(R.drawable.play);
                pending=button;
            }
            action.run();
        });

    }
    void batteryTip(){
        panel("Работа в фоне",R.drawable.notice,false);
        TextView note=a.text("Чтобы напоминания приходили вовремя при выключенном экране, можно отключить оптимизацию батареи для SiCharge. Это может увеличить расход заряда.",16);
        note.setPadding(dp(6),dp(10),dp(6),dp(10));
        body.addView(note);
        TextView hint=a.text("В системном списке найдите SiCharge и исключите его из оптимизации.",15);
        hint.setTextColor(0xffacd8f8);
        hint.setPadding(dp(6),0,dp(6),dp(16));
        body.addView(hint);
        TextView open=button("Открыть настройки",true);
        TextView skip=button("Пропустить",false);
        a.add(body,open,MATCH_PARENT,WRAP_CONTENT,0);
        a.add(body,new Space(a),1,dp(8),0);
        a.add(body,skip,MATCH_PARENT,WRAP_CONTENT,0);
        skip.setOnClickListener(v->close());
        open.setOnClickListener(v->{
            close();
            if(launch(new Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)))return;
            if(launch(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.fromParts("package",a.getPackageName(),null))))return;
            Toast.makeText(a,"Найдите оптимизацию батареи в настройках телефона",Toast.LENGTH_LONG).show();
        });
        show();
    }
    private boolean launch(Intent settings){
        try{a.startActivity(settings);return true;}
        catch(android.content.ActivityNotFoundException | SecurityException unavailable){return false;}
    }
    void sound(){
        panel("Звук оповещения",R.drawable.volume,false);
        item("Все записи "+Sounds.pack(a.p),R.drawable.play,false,this::samples);
        item("Выбрать свою запись",R.drawable.folder,false,this::assignments);
        item("Выбрать озвучку",R.drawable.volume,false,this::voices);
        item("Вернуть "+Sounds.pack(a.p),R.drawable.repeat,false,()->confirm(true));
        show();
    }
    void voices(){
        panel("Выбрать озвучку",R.drawable.volume,true);
        TextView note=a.text("Для сравнения прозвучит «"+Sounds.LABELS[Sounds.limit(a.p)]+"». Свои записи сохранятся.",15);
        note.setPadding(dp(6),dp(8),dp(6),dp(12));body.addView(note);
        voice(true,"Si Onboard v1","Лёгкое эхо, тихий сигнал");
        voice(false,"Si Onboard v2","Больше эха, яркий сигнал");
        show();
    }
    void voice(boolean classic,String name,String description){
        boolean active=Sounds.classic(a.p)==classic;
        item(name+"\n"+description,R.drawable.volume,true,
            ()->a.start(classic?"sampleClassic":"sampleModern"));
        TextView choose=button(active?"✓ Выбрано":"Выбрать "+name,active);
        choose.setEnabled(!active);
        choose.setOnClickListener(v->{
            a.p.edit().putBoolean("classic",classic).apply();
            a.updateTrack();sound();
        });
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(MATCH_PARENT,WRAP_CONTENT);
        lp.topMargin=dp(5);body.addView(choose,lp);
    }
    void confirm(boolean reset){
        if(!reset && Sounds.used(a.p).isEmpty()){pick(Sounds.ALL);return;}
        panel(reset?"Вернуть "+Sounds.pack(a.p)+"?":"Один звук для всех",R.drawable.volume,false);
        TextView note=a.text(reset?"Все восемь событий снова будут использовать встроенные записи.":"Выбранный файл заменит назначения всех восьми событий. Потом можно изменить каждое отдельно.",15);
        note.setPadding(dp(6),dp(8),dp(6),dp(12));body.addView(note);
        item(reset?"Вернуть все записи":"Выбрать файл",reset?R.drawable.repeat:R.drawable.folder,false,()->{
            if(reset){a.assign(Sounds.ALL,null,null);assignments();}
            else pick(Sounds.ALL);
        });
        item("Отмена",R.drawable.stop,false,()->{if(reset)sound();else assignments();});
        show();
    }
    void pick(int target){
        close();
        a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
          .addCategory(Intent.CATEGORY_OPENABLE).setType("audio/*"),Sounds.REQUEST+target);
    }
    void assignments(){
        panel("Свои записи",R.drawable.folder,true);
        item("Один звук для всех",R.drawable.volume,false,()->confirm(false));
        surface(body.getChildAt(0),true);
        for(int i=0;i<Sounds.ALL;i++){
            int index=i;
            LinearLayout line=a.group(false);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(MATCH_PARENT,WRAP_CONTENT);
            lp.topMargin=dp(6);body.addView(line,lp);
            line.setMinimumHeight(dp(57));line.setPadding(dp(5),dp(4),dp(5),dp(4));
            surface(line,false);
            ImageView listen=a.icon(R.drawable.play);listen.setColorFilter(a.cyan);
            listen.setPadding(dp(11),dp(11),dp(11),dp(11));
            listen.setContentDescription("Прослушать • "+Sounds.LABELS[i]);
            listen.setOnClickListener(v->{
                if(selected==listen && Monitor.playing){a.start("stop");return;}
                if(selected!=null)selected.setImageResource(R.drawable.play);
                pending=listen;a.start("listen"+index);
            });
            a.add(line,listen,dp(44),dp(46),0);
            LinearLayout info=a.group(true);a.add(line,info,0,WRAP_CONTENT,1);
            info.addView(a.text(Sounds.LABELS[i],15));
            TextView filename=a.text(Sounds.name(a.p,i),13);
            filename.setSingleLine(true);filename.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
            filename.setTextColor(0xff97c7eb);info.addView(filename);
            line.setOnClickListener(v->pick(index));
            ImageView change=a.icon(R.drawable.folder);change.setColorFilter(a.cyan);
            change.setPadding(dp(10),dp(10),dp(10),dp(10));
            a.add(line,change,dp(40),dp(40),0);
            if(Sounds.uri(a.p,i)!=null){
                TextView reset=a.text("×",24);reset.setGravity(Gravity.CENTER);
                reset.setContentDescription("Вернуть встроенный звук • "+Sounds.LABELS[i]);
                reset.setOnClickListener(v->{a.assign(index,null,null);assignments();});
                a.add(line,reset,dp(44),dp(46),0);
            }
        }
        show();
    }
    void samples(){
        panel("Проверка звука",R.drawable.volume,true);
        String[] labels=Sounds.LABELS;
        for(int i=0;i<labels.length;i++){
            int index=i;
            item(labels[i],i==4?R.drawable.repeat:i<4?R.drawable.notice:R.drawable.bell,true,
                ()->a.start("sample"+index));
        }
        show();
    }
    TextView button(String title,boolean focus){
        TextView b=a.text(title,16);b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(48));b.setPadding(dp(4),dp(4),dp(4),dp(4));
        surface(b,focus);return b;
    }
    void interval(TextView value){
        panel("Интервал повтора",R.drawable.repeat,false);
        LinearLayout controls=a.group(false);
        controls.setPadding(0,dp(12),0,dp(5));body.addView(controls);
        TextView minus=button("−",false),plus=button("+",false),number=a.text("",26);
        minus.setContentDescription("Уменьшить на минуту");plus.setContentDescription("Увеличить на минуту");
        for(TextView v:new TextView[]{minus,plus}){v.setTextSize(25);v.setTextColor(a.cyan);}
        number.setGravity(Gravity.CENTER);number.setTypeface(Typeface.DEFAULT_BOLD);
        number.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        a.add(controls,minus,dp(50),WRAP_CONTENT,0);a.add(controls,number,0,WRAP_CONTENT,1);
        a.add(controls,plus,dp(50),WRAP_CONTENT,0);
        SeekBar bar=a.energyBar();bar.setMin(1);bar.setMax(60);
        bar.setContentDescription("Интервал в минутах");
        bar.setProgressTintList(ColorStateList.valueOf(a.cyan));
        bar.setThumbTintList(ColorStateList.valueOf(0xffa4edff));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(0xff47668b));
        a.add(body,bar,MATCH_PARENT,dp(48),0);
        Runnable update=()->{
            int n=bar.getProgress();number.setText(n+" мин");
            minus.setEnabled(n>1);plus.setEnabled(n<60);
            minus.setAlpha(n>1?1f:.35f);plus.setAlpha(n<60?1f:.35f);
        };
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int n,boolean user){update.run();}
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
        });
        bar.setProgress(a.p.getInt("minutes",5));update.run();
        minus.setOnClickListener(v->bar.incrementProgressBy(-1));
        plus.setOnClickListener(v->bar.incrementProgressBy(1));
        LinearLayout actions=a.group(false);actions.setPadding(0,dp(8),0,0);body.addView(actions);
        TextView cancel=button("Отмена",false),save=button("Сохранить",true);
        a.add(actions,cancel,0,WRAP_CONTENT,1);a.add(actions,new Space(a),dp(10),1,0);
        a.add(actions,save,0,WRAP_CONTENT,1);
        cancel.setOnClickListener(v->close());
        save.setOnClickListener(v->{
            int n=bar.getProgress();value.setText(n+" мин  ›");
            a.p.edit().putInt("minutes",n).apply();close();a.refresh();
        });
        show();
    }
}