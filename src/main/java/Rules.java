package app.sicharge;

final class Rules {
    static final int NONE=-1, LIMIT=0, REPEAT=1;
    static boolean inside(int now,int from,int to){
        return from<to ? now>=from && now<to : from>to && (now>=from || now<to);
    }
    int previous=-1, threshold;
    boolean reached, announced;
    long last;

    static int crossed(int old,int level){
        for(int n:new int[]{5,10,20})if(old>n && level<=n)return n;
        return NONE;
    }
    void restore(int saved,boolean enabled){
        previous=enabled && saved>=0 && saved<=100?saved:NONE;
    }
    int update(int level,boolean power,int limit,long now,long interval,boolean repeat,boolean quiet) {
        int old=previous;
        previous=level;
        if(!power || threshold!=limit){
            threshold=limit;
            reached=false;
            announced=false;
        }
        if(!power)return quiet?NONE:crossed(old,level);
        reached |= level>=limit;
        if(!reached || quiet)return NONE;
        if(announced && (!repeat || now-last<interval))return NONE;
        int result=announced?REPEAT:LIMIT;
        announced=true;
        last=now;
        return result;
    }
    long delay(long now,long interval,boolean repeat,boolean quiet){
        if(!reached)return 0;
        if(quiet)return 60000;
        return repeat?Math.max(1,last+interval-now):0;
    }
}