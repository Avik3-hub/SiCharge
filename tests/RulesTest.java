package app.sicharge;
class RulesTest {
    public static void main(String[] args){
        Rules r=new Rules();
        assert r.update(89,true,90,0,60000,true,false)==-1;
        assert r.update(90,true,90,1,60000,true,false)==0;
        assert r.update(89,true,90,100,60000,true,false)==-1;
        assert r.update(90,true,90,60001,60000,true,false)==1;
        assert r.update(90,true,90,120001,60000,false,false)==-1;
        assert r.update(90,false,90,120002,60000,true,false)==-1;
        assert r.delay(120002,60000,true,false)==0;
        assert r.update(90,true,90,120003,60000,true,true)==-1;
        assert r.update(90,true,90,120004,60000,true,false)==0;
        for(int n:new int[]{20,10,5}){
            assert r.update(n,false,90,0,60000,true,false)==n;
            assert r.update(n,false,90,1,60000,true,false)==-1;
        }
    }
}