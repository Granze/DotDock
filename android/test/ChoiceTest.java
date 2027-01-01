package it.granze.duetto;
import static it.granze.duetto.Choice.Status;
public class ChoiceTest {
    static int n;
    static void expect(Object a,Object b){if(!a.equals(b)) throw new AssertionError(a+" != "+b);n++;}
    public static void main(String[] args) {
        expect(Choice.binding(-1,-1,0),Status.NEED_PROFILE);
        expect(Choice.binding(-1,15,0),Status.REPLACED);
        expect(Choice.binding(12,15,1),Status.REPLACED);
        expect(Choice.binding(15,15,1),Status.READY);
        expect(Choice.binding(20,-1,1),Status.NEED_BIND);
        expect(Choice.binding(15,15,2),Status.AMBIGUOUS);
        expect(Choice.binding(-1,-1,1),Status.UNAVAILABLE);
        expect(Choice.dotName("Call")==null,true);
        expect(Choice.count(false,null),1);
        expect(Choice.count(true,null),2);
        expect(Choice.count(true,false),1);
        expect(Choice.count(false,true),2);
        expect(Choice.enabled(0,1),true);
        expect(Choice.enabled(1,1),false);
        expect(Choice.enabled(1,2),true);
        expect(Choice.enabled(-1,2),false);
        expect(Choice.enabled(2,2),false);
        expect(Choice.callerName("Personale","Nora"),"Nora");
        expect(Choice.callerName("Lavoro","Emma"),"Emma");
        expect(Choice.callerName("Nora","ChatGPT"),"Nora");
        expect(Choice.callerName("Nora",null),"Nora");
        expect(Choice.callerName("Nora","  Leo  "),"Leo");
        expect(Choice.callerName("Nora","Dot"),"Nora");
        expect(Choice.callerName("Nora","Chiama"),"Nora");
        expect(Choice.callerName("Nora","a@b.c"),"Nora");
        expect(Choice.callerName("Nora","a\nb"),"Nora");
        expect(Choice.callerName("Nora","Léa Marie"),"Léa Marie");
        expect(Choice.callerName("Nora","https://example.com"),"Nora");
        expect(Choice.setupComplete(-1,-1),false);
        expect(Choice.setupComplete(0,-1),false);
        expect(Choice.setupComplete(0,0),true);
        expect(Choice.setupComplete(10,0),false);
        expect(Choice.setupComplete(10,10),true);
        expect(Choice.setupComplete(11,10),false);
        expect(Choice.sameAvatar(0,"Nora",0,"Nora"),true);
        expect(Choice.sameAvatar(12,"Nora",12,"Nora"),true);
        expect(Choice.sameAvatar(0,"Nora",12,"Nora"),false);
        expect(Choice.sameAvatar(0,"Nora",0,"Emma"),false);
        expect(Choice.sameAvatar(-1,"Nora",-1,"Nora"),false);
        expect(Choice.sameAvatar(0,"ChatGPT",0,"ChatGPT"),false);
        System.out.println("OK: "+n+" verifiche");
    }
}
