package app.sicharge;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;
import static android.view.ViewGroup.LayoutParams.*;

final class Options {
    final Main a;
    final Menus ui;
    final Handler timer=new Handler(Looper.getMainLooper());
    boolean awaiting;
    String awaitingKey="splash";
    Options(Main activity){a=activity;ui=a.menus;}
    SharedPreferences prefs(){return a.p;}
    int dp(int n){return a.dp(n);}
    TextView note(String msg){
        TextView t=a.text(msg,15);t.setTextColor(0xffbbdcff);
        t.setPadding(dp(6),dp(10),dp(6),dp(8));ui.body.addView(t);return t;
    }
    void option(String label,String key,boolean def){
        LinearLayout row=a.group(false);ui.body.addView(row);row.setMinimumHeight(dp(50));
        TextView t=a.text(label,15);t.setPadding(dp(6),dp(4),dp(8),dp(4));
        a.add(row,t,0,WRAP_CONTENT,1);
        Switch sw=a.toggle(key,label,def);row.addView(sw);
        row.setOnClickListener(v->sw.toggle());
        if(key.equals("motion"))sw.setOnCheckedChangeListener((v,on)->{
            prefs().edit().putBoolean(key,on).apply();a.motion();a.refresh();
        });
        if(key.equals("splash")||key.equals("dot")){
            if(!Settings.canDrawOverlays(a))sw.setChecked(false);
            sw.setOnCheckedChangeListener((v,on)->{
                if(on&&!Settings.canDrawOverlays(a)){
                    sw.setChecked(false);awaitingKey=key;overlayPermission();return;
                }
                prefs().edit().putBoolean(key,on).apply();a.refresh();
            });
        }
    }
    void show(){
        ui.panel("Настройки",R.drawable.gear,false);
        option("Запуск после перезагрузки","boot",true);
        option("Плавное нарастание звука","fade",false);
        option("Без оповещений при звонках","calls",true);
        option("Без звука с Bluetooth-аудио","bluetooth",false);
        option("Анимация","motion",true);
        option("Заставка при подключении","splash",false);
        option("Точка при завершении зарядки","dot",false);
        option("Эффект «Сверхновая»","dotNova",true);
        option("Автояркость точки","dotAuto",true);
        note("Отключите «Сверхновую» для обычной пульсации. Автояркость зависит от освещения.");
        note("На заблокированном телефоне точка мигает даже в тихие часы. Экран остаётся включённым и расходует энергию. Коснитесь экрана, чтобы закрыть.");
        ui.item("Показать точку на 9 секунд",R.drawable.play,false,()->
            a.startActivity(new Intent(a,Indicator.class).putExtra("demo",true)));
        ui.item("Тихие часы",R.drawable.moon,false,this::hours);
        ui.item("Проверка фоновой работы",R.drawable.gear,false,this::background);
        ui.item("История обновлений",R.drawable.repeat,false,this::showReleaseNotes);
        ui.item("Аккумулятор и история",R.drawable.notice,false,this::details);
        ui.show();
    }
    void overlayPermission(){
        boolean dot="dot".equals(awaitingKey);
        ui.panel(dot?"Световой индикатор":"Заставка",R.drawable.notice,false);
        note(dot?"При достижении порога SiCharge покажет голубую точку поверх блокировки.":"При подключении питания SiCharge на 3 секунды покажет заряд поверх приложений. Только при работающем контроле и разблокированном экране.");
        note("Для этого разрешите SiCharge показ поверх других приложений. Без разрешения остальные функции продолжат работать.");
        ui.item("Открыть настройки",R.drawable.gear,false,()->{
            awaiting=true;
            if(!launch(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+a.getPackageName()))))awaiting=false;
        });
        ui.item("Отмена",R.drawable.stop,false,this::show);
        ui.show();
    }
    boolean launch(Intent intent){
        try{a.startActivity(intent);return true;}
        catch(ActivityNotFoundException|SecurityException ex){
            Toast.makeText(a,"Этот раздел настроек недоступен",Toast.LENGTH_SHORT).show();return false;
        }
    }
    void returned(){
        if(awaiting){
            awaiting=false;
            prefs().edit().putBoolean(awaitingKey,Settings.canDrawOverlays(a)).apply();
            a.refresh();
            show();
        }
    }
    void journal(){
        ui.panel("Журнал событий",R.drawable.notice,false);
        String entries=Events.read(a);
        note("Последние 200 событий, новые сверху. Журнал хранится на телефоне.");
        if(!entries.isEmpty())ui.item("Скопировать журнал",R.drawable.folder,false,()->{
            a.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("SiCharge",entries));
            Toast.makeText(a,"Журнал скопирован",Toast.LENGTH_SHORT).show();
        });
        note(entries.isEmpty()?"Пока нет событий":entries).setTextIsSelectable(true);
        ui.show();
    }
    void background(){
        ui.panel("Работа в фоне",R.drawable.gear,false);
        NotificationManager m=a.getSystemService(NotificationManager.class);
        NotificationChannel channel=m.getNotificationChannel("monitor");
        boolean ok=m.areNotificationsEnabled() && (channel==null||channel.getImportance()!=0);
        boolean exempt=a.getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(a.getPackageName());
        note("Контроль  ·  "+(Monitor.running?"работает":"остановлен")+
            "\nУведомления  ·  "+(ok?"разрешены":"заблокированы")+
            "\nОптимизация батареи  ·  "+(exempt?"отключена":"включена")+
            "\nПоверх приложений  ·  "+(Settings.canDrawOverlays(a)?"разрешено":"нет разрешения"));
        if(prefs().getBoolean("bootFailed",false))note("Система заблокировала последний запуск после перезагрузки.");
        note("Отдельные ограничения автозапуска производителя здесь не видны.");
        ui.item("Журнал событий",R.drawable.notice,false,this::journal);
        ui.item("Оптимизация батареи",R.drawable.notice,false,ui::batteryTip);
        ui.item("Уведомления",R.drawable.bell,false,()->launch(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,a.getPackageName())));
        ui.item("К настройкам SiCharge",R.drawable.gear,false,this::show);
        ui.show();
    }
    static String time(int minute){return String.format(Locale.getDefault(),"%02d:%02d",minute/60,minute%60);}
    void updateHours(){
        a.quietLabel.setText("Тихие часы\n"+time(prefs().getInt("from",1380))+" – "+time(prefs().getInt("to",420))+"  ›");
    }
    void hours(){
        ui.panel("Тихие часы",R.drawable.moon,false);
        int[] values={prefs().getInt("from",1380),prefs().getInt("to",420)};
        note("Без автоматических оповещений в выбранное время. Используется местное время телефона.");
        for(int i=0;i<2;i++){
            int index=i;
            String label=i==0?"Начало":"Окончание";
            TextView t=ui.button(label+"    "+time(values[i]),false);
            ui.body.addView(t);
            a.add(ui.body,new Space(a),1,dp(8),0);
            t.setOnClickListener(v->timePicker(index,values,t,label));
        }
        CheckBox enable=new CheckBox(a);enable.setText("Включить тихие часы");enable.setTextColor(a.white);
        enable.setChecked(prefs().getBoolean("quiet",false));ui.body.addView(enable);
        TextView save=ui.button("Сохранить",true);ui.body.addView(save);
        save.setOnClickListener(v->{
            if(values[0]==values[1]){Toast.makeText(a,"Укажите разное время начала и окончания",Toast.LENGTH_SHORT).show();return;}
            prefs().edit().putInt("from",values[0]).putInt("to",values[1]).putBoolean("quiet",enable.isChecked()).apply();
            a.quietSwitch.setChecked(enable.isChecked());updateHours();a.refresh();ui.close();
        });
        ui.show();
    }
    void timePicker(int index,int[] values,TextView target,String label){
        Dialog dialog=new Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar);
        dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        LinearLayout panel=a.group(true);panel.setPadding(dp(16),dp(14),dp(16),dp(14));
        panel.setBackground(a.shape(0xff102b4b,0xff051228,20,0xff215786));
        panel.addView(a.text(label,19));
        LinearLayout numbers=a.group(false);numbers.setGravity(Gravity.CENTER);panel.addView(numbers);
        NumberPicker h=new NumberPicker(a),m=new NumberPicker(a);
        for(NumberPicker n:new NumberPicker[]{h,m}){
            n.setMaxValue(n==h?23:59);n.setMinValue(0);
            n.setFormatter(v->String.format(Locale.getDefault(),"%02d",v));
            n.setValue(n==h?values[index]/60:values[index]%60);
            n.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            n.setContentDescription(n==h?"Часы":"Минуты");
            if(Build.VERSION.SDK_INT>=29)n.setTextColor(a.cyan);
            if(n==m)numbers.addView(a.text(" : ",23));
            a.add(numbers,n,dp(91),dp(155),0);
        }
        TextView done=ui.button("Готово",true);panel.addView(done);
        done.setOnClickListener(v->{values[index]=h.getValue()*60+m.getValue();target.setText(label+"    "+time(values[index]));dialog.dismiss();});
        dialog.setContentView(panel);dialog.show();clock=dialog;
    }
    Dialog clock;
    void dispose(){timer.removeCallbacksAndMessages(null);if(clock!=null)clock.dismiss();}
    void details(){
        ui.panel("Аккумулятор",R.drawable.notice,false);
        TextView data=note("");
        ui.item("История зарядок",R.drawable.repeat,false,this::sessions);
        ui.item("График последней зарядки",R.drawable.notice,false,()->load(true));
        option("Поправка тока ×1000",History.SCALE,History.modelUsesMa(Build.MODEL));
        note("Включи, если телефон передаёт ток в мА вместо мкА. Поправка действует и на историю.");
        note("Положительный ток означает заряд, отрицательный — разряд. Данные предоставляет телефон.");
        ui.show();
        Dialog current=ui.dialog;
        new Runnable(){
            public void run(){
                if(!current.isShowing()||a.isDestroyed())return;
                if(a.energy.active){
                    Intent i=a.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                    if(i!=null){
                        long start=History.get(a).session;
                        int temp=i.getIntExtra("temperature",Integer.MIN_VALUE);
                        int mv=i.getIntExtra("voltage",0);
                        data.setText(History.source(i.getIntExtra("plugged",0))+"  ·  "+a.energy.percent+"%\n"+
                          History.state(i.getIntExtra("status",1))+"\n\nТемпература   "+(temp==Integer.MIN_VALUE?"—":String.format(Locale.getDefault(),"%.1f °C",temp/10f))+
                          "\nНапряжение   "+(mv>0?mv+" мВ":"—")+"\nТок   "+History.amps(a,History.current(a))+
                          "\nПод наблюдением   "+(start==0?"—":History.duration(System.currentTimeMillis()-start)));
                    }
                }
                timer.postDelayed(this,2000);
            }
        }.run();
    }
    void sessions(){load(false);}
    void load(boolean latest){
        ui.panel("История зарядок",R.drawable.repeat,false);
        TextView hint=note("Загрузка…");ui.show();
        Dialog current=ui.dialog;
        History db=History.get(a);
        db.read(rows->{
            if(!current.isShowing()||a.isDestroyed())return;
            if(db.error)hint.setText("История недоступна");
            else if(rows.isEmpty())hint.setText("Пока нет данных. Включите контроль аккумулятора и подключите питание.");
            else if(latest){plot(rows.get(0));return;}
            else{
                hint.setText("Последние 10 сеансов наблюдения. Нажмите на запись для просмотра графика.");
                for(History.Session row:rows)ui.item(row.label(),R.drawable.notice,false,()->plot(row));
            }
        });
    }
    void plot(History.Session row){
        ui.panel("Графики зарядки",R.drawable.notice,false);
        note(row.label());
        note("Заряд, %");
        a.add(ui.body,new History.Plot(a,row,false),MATCH_PARENT,dp(128),0);
        boolean current=false;
        for(History.Point point:row)if(point.current!=Integer.MIN_VALUE)current=true;
        note(current?"Ток батареи, мА":"Ток батареи недоступен");
        if(current)a.add(ui.body,new History.Plot(a,row,true),MATCH_PARENT,dp(128),0);
        note("Измерений: "+row.size()+". Пропуски от трёх минут показаны разрывами.");
        ui.item("К истории",R.drawable.repeat,false,this::sessions);
        ui.show();
    }

    private void showReleaseNotes() {
        android.app.Activity host = a;
        android.text.SpannableStringBuilder notes = new android.text.SpannableStringBuilder();
        try (java.io.BufferedReader reader = new java.io.BufferedReader(
                new java.io.InputStreamReader(host.getAssets().open("updates.txt"), "UTF-8"))) {
            String row;
            while ((row = reader.readLine()) != null) {
                int split = row.indexOf('\t');
                if (split <= 0) continue;
                if (notes.length() > 0) notes.append("\n\n");
                int start = notes.length();
                notes.append(row.substring(0, split));
                notes.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD),
                        start, notes.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                notes.append("\n").append(row.substring(split + 1));
            }
        } catch (java.io.IOException ignored) {
            notes.append("История недоступна в этой сборке.");
        }
        new android.app.AlertDialog.Builder(host).setTitle("История обновлений")
            .setMessage(notes).setPositiveButton("Закрыть", null).show();
    }
}
