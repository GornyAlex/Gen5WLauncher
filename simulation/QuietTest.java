import com.gen5w.launcher.ipc.QuietFader;
public class QuietTest {
    public static class Amp implements QuietFader.Session {
        int f,b,last=-1,writes,polls,interrupt=-1,delay,waiting,next;
        boolean noSave,ignore,denied,external;
        Amp(int fade,int bal){f=fade;b=bal;}
        public int getSoundSetting(int type){
            if(denied)throw new SecurityException();
            if(type!=5 && type!=6)throw new AssertionError("unrelated read");
            return type==5?f:b;
        }
        public boolean setFadeBalance(int f2,int b2) {
            if(b2!=b || Math.abs(f-f2)!=1 || f2<0 || f2>20 || waiting>0)throw new AssertionError("not one step");
            writes++;
            if(ignore)return false;
            next=f2;waiting=delay+1;return true;
        }
        public boolean current(){return polls!=interrupt;}
        public int saved(){return last;}
        public boolean remember(int v){last=v;return !noSave;}
        public void sleep(int ms){
            polls++;if(waiting>0 && --waiting==0)f=next;
            if(external)b++;
        }
        void tap(String want){
            QuietFader.Result r=QuietFader.tap(this,this);
            if(!want.equals(r.label))throw new AssertionError(r.label+" "+r.detail);
        }
    }
    public static void main(String[] argv){
        for(int f=1;f<=20;f++)for(int b=0;b<=20;b++){
            Amp a=new Amp(f,b);a.delay=2;
            assert QuietFader.status(a).equals("OFF") && a.writes==0;
            a.tap("ON");assert a.f==0 && a.b==b && a.writes==f;
            Amp restart=new Amp(0,b); restart.last=a.last;
            assert QuietFader.status(restart).equals("ON") && restart.writes==0;
            restart.tap("OFF"); assert restart.f==f && restart.b==b && restart.last==-1;
            assert QuietFader.status(restart).equals("OFF") && restart.writes==f;
        }
        Amp a=new Amp(0,7); a.tap("OFF");assert a.f==10 && a.b==7;
        a=new Amp(7,8);a.tap("ON");a.f=14;a.b=18;a.tap("ON");a.tap("OFF");assert a.f==14 && a.b==18;
        a=new Amp(10,10);a.denied=true;assert QuietFader.status(a).equals("Check");a.tap("Check");assert a.writes==0;
        a=new Amp(10,10);a.noSave=true;a.tap("Check");assert a.writes==0;
        a=new Amp(10,10);a.ignore=true;a.tap("Check");assert a.writes==1;
        a=new Amp(10,10);a.external=true;a.tap("Check");assert a.writes==1;
        a=new Amp(10,10);a.interrupt=4;a.tap("Check");assert a.writes==4;
        for(int bad:new int[]{-1,21,255}){
            a=new Amp(bad,10);assert QuietFader.status(a).equals("Check");a.tap("Check");assert a.writes==0;
            a=new Amp(10,bad);a.tap("Check");assert a.writes==0;
        }
        System.out.println("Quiet: read-only OFF/ON/OFF and 420 position round trips including saved restore, manual, denial, ignored, external and interrupted writes OK");
    }
}
