package app.sicharge;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

class Energy extends View {
    int percent=-1,limit=90;
    boolean power,active,intro,animateEnabled=true;
    long opened=-1;
    final Shader amber=new LinearGradient(0,0,290,145,0xfffc6711,0xffffda40,Shader.TileMode.CLAMP);
    final Shader red=new LinearGradient(0,0,290,145,0xffab0039,0xffff5244,Shader.TileMode.CLAMP);
    final Bitmap glass;
    final Paint p=new Paint(3);
    final Path path=new Path();
    final RectF rect=new RectF();
    final Typeface bold=Typeface.create("sans-serif",Typeface.BOLD);
    final Shader fill=new LinearGradient(0,0,290,145,
        new int[]{0xff144bd4,0xff009aff,0xff12eaff,0xff0564fd},null,Shader.TileMode.CLAMP);
    final Shader edge=new LinearGradient(0,0,0,146,
        new int[]{0xffe6ffff,0x8061e8ff,0xff14efff},null,Shader.TileMode.CLAMP);
    final Shader aura=new RadialGradient(443,464,369,new int[]{0x800078ff,0x000068ff},null,Shader.TileMode.CLAMP);
    final Shader shine=new RadialGradient(94,59,103,new int[]{0xad74ffff,0x7816ebff,0x0000adff},null,Shader.TileMode.CLAMP);
    final Shader fade=new LinearGradient(0,0,0,887,new int[]{0xff020b1c,0x00020b1c,0x00020b1c,0xff020b1c},new float[]{0,.12f,.88f,1},Shader.TileMode.CLAMP);
    final Shader side=new LinearGradient(0,0,240,0,0xff020b1c,0x00020b1c,Shader.TileMode.CLAMP);
    Energy(Context c){super(c);glass=BitmapFactory.decodeResource(getResources(),R.drawable.glass);}
    void update(int n,boolean plugged,int target){
        percent=n; power=plugged; limit=target;
        setContentDescription("Текущий заряд "+n+"%"+(power?", питание подключено":""));
        invalidate();
    }
    void pen(int color,float width){
        p.setShader(null);p.setColor(color);
        p.setStyle(width==0?Paint.Style.FILL:Paint.Style.STROKE);p.setStrokeWidth(width);
    }
    void trace(Canvas c,float x,float y,float length,int dir){
        pen(0x9952afff,0.65f);
        path.reset();path.moveTo(x,y);path.rLineTo(length,0);path.rLineTo(22,-22*dir);path.rLineTo(21,0);
        c.drawPath(path,p);c.drawCircle(x+length+43,y-22*dir,1.8f,p);
    }
    void arc(Canvas c,float t,int seed,float h){
        path.reset();
        
        for(int i=0;i<=52;i++){
            float x=8+i*5.13f;
            float jitter=(float)(Math.sin(i*37.8+seed*9+t*2.7)*.043+Math.cos(i*13.8+t*4+seed)*.031);
            float y=h*(.93f-.016f*i+jitter+.045f*(float)Math.sin(i*.44+seed+t));
            y=Math.max(3,Math.min(h-3,y));
            if(i==0)path.moveTo(x,y);else path.lineTo(x,y);
            if(i%9==4){
                float sign=i%2==0?1:-1;
                path.rLineTo(-6,sign*8);path.rLineTo(-9,sign*2);path.rLineTo(-7,sign*11);
                path.rLineTo(-11,sign*4);path.moveTo(x,y);
            }

        }
        pen(0x471fffff,14);c.drawPath(path,p);
        pen(0x8c60ffff,5);c.drawPath(path,p);
        pen(0xecffffff,1.8f);c.drawPath(path,p);
    }
    protected void onDraw(Canvas c){
        float w=getWidth(),h=getHeight();
        boolean canMove=active&&animateEnabled&&isShown()&&ValueAnimator.areAnimatorsEnabled();
        boolean motion=canMove&&power;
        float amount=percent;
        if(intro && percent>=0){
            if(opened<0)opened=SystemClock.uptimeMillis();
            float k=(SystemClock.uptimeMillis()-opened)/720f;
            if(canMove && k<1){amount*=1-(1-k)*(1-k);postInvalidateDelayed(32);}
            else intro=false;
        }
        float t=motion?(SystemClock.uptimeMillis()%60000)*.00314f:0;
        boolean full=power&&percent>=limit;
        float pulse=full?(float)(.5+.5*Math.sin(t)):.4f;
        c.save();
        float sx=w/330f,sy=h/250f;
        c.translate(w*.754f,h*.495f);
        c.scale(sx*.354f,sy*.28f);
        c.translate(-443,-443);
        rect.set(0,0,887,887);pen(Color.WHITE,0);
        c.drawBitmap(glass,null,rect,p);
        p.setShader(side);c.drawRect(rect,p);p.setShader(fade);c.drawRect(rect,p);
        p.setShader(aura);p.setAlpha((int)(90+140*pulse));c.drawRect(rect,p);
        for(int i=0;i<4;i++){
            float fraction=Math.max(0,Math.min(1,amount/25f-i));
            if(fraction==0)continue;
            float height=100*fraction;
            c.save();c.translate(329,699-119*i-height);c.scale(.81f,1);c.scale(1,height/146f);
            pen(Color.WHITE,0);p.setShader(percent<=10?red:percent<=20?amber:fill);p.setAlpha((int)(180+75*pulse));
            c.drawRoundRect(0,0,282,146,21,24,p);
            if(percent>20){p.setShader(shine);c.drawRoundRect(0,0,282,146,21,24,p);}
            if(fraction>.16f){
                c.save();c.clipRect(4,4,278,142);
                arc(c,full?0:t,i,146);c.restore();
            }
            pen(Color.WHITE,4);p.setShader(edge);c.drawRoundRect(0,0,282,146,21,24,p);
            pen(0x85e2ffff,2);c.drawLine(18,6,260,6,p);
            c.restore();
        }
        c.restore();
        c.save();c.scale(sx,sy);
        trace(c,-5,40,44,1);trace(c,-5,52,57,1);
        trace(c,-4,207,67,1);trace(c,-4,220,82,1);trace(c,106,198,23,1);trace(c,91,185,26,1);
        c.restore();
        c.save();c.translate(w*.027f,h*.526f);
        pen(0xfff5faff,0);p.setTypeface(bold);p.setTextSize(w*.251f);p.setLetterSpacing(-.025f);
        String digits=percent<0?"—":String.valueOf(percent);
        if(percent==100)p.setTextSize(w*.193f);
        c.drawText(digits,0,0,p);float x=p.measureText(digits);
        p.setTextSize(w*.16f);c.drawText("%",x+w*.012f,0,p);
        p.setLetterSpacing(0);p.setTypeface(Typeface.DEFAULT);p.setTextSize(w*.050f);
        c.drawText("Текущий заряд",1,h*.134f,p);c.restore();
        if(motion)postInvalidateDelayed(40);
    }
}

class Wave extends View {
    boolean playing,active,animateEnabled=true;
    final Paint p=new Paint(1);
    Wave(Context c){super(c);p.setStrokeCap(Paint.Cap.ROUND);}
    protected void onDraw(Canvas c){
        boolean animate=active&&animateEnabled&&playing&&isShown()&&ValueAnimator.areAnimatorsEnabled();
        double t=animate?SystemClock.uptimeMillis()*.012:0;
        float step=getWidth()/44f,mid=getHeight()/2f;
        p.setStrokeWidth(step*.52f);
        for(int i=0;i<44;i++){
            float len=(float)(mid*(.05+.87*Math.abs(Math.sin(.17*i+t*.25)*Math.sin(3.83*i+t))));
            p.setColor(i%3==0?0xff169dff:0xff2de7ff);
            c.drawLine((i+.5f)*step,mid-len,(i+.5f)*step,mid+len,p);
        }
        if(animate)postInvalidateDelayed(40);
    }
}