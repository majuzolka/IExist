package exist;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import java.util.ArrayList;
import static net.kyori.adventure.text.Component.text;

final class Hud {
    private static final TextColor MINT=TextColor.color(0x72FFCF);
    private static final TextColor ICE=TextColor.color(0xCBD6FF);
    private static final TextColor GOLD=TextColor.color(0xFFD17A);
    private static final Component DOT=text(" • ",TextColor.color(0x8190AD));
    private static final Msg[] ACTION={Msg.BREAK,Msg.PLACE,Msg.SHORT};
    private static final Msg[] WAIT={Msg.BREAK,Msg.PLACE,Msg.SIGN};

    static Component bar(long now,long destroy,long place,long sign,boolean detailed){
        long[] until={destroy,place,sign};
        var ready=new ArrayList<String>();
        var waiting=new ArrayList<Component>();
        for(int i=0;i<until.length;i++){
            if(until[i]<=now)ready.add(i==2&&detailed?Msg.LONG.get():ACTION[i].get());
            else waiting.add(text(WAIT[i].get()+" ",ICE).append(text(Rules.remaining(until[i],now),GOLD)));
        }
        var line=Component.text();
        if(!ready.isEmpty()){
            line.append(text(Msg.CAN.get(),ICE));
            for(int i=0;i<ready.size();i++){
                if(i>0)line.append(DOT);
                line.append(text(ready.get(i),MINT));
            }
        }
        for(int i=0;i<waiting.size();i++){
            if(i>0||!ready.isEmpty())line.append(detailed?Component.newline():DOT);
            line.append(waiting.get(i));
        }
        return line.build();
    }
    static Component waitFor(long end,long now){
        return text(Msg.WAIT.get(),ICE).append(text(Rules.remaining(end,now),GOLD));
    }
}
