package exist;
import java.util.*;
import java.util.jar.*;
import java.io.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.PluginDescriptionFile;
import static exist.Rules.*;

public class Check {
    public static void main(String[] args) throws Exception {
        try(JarFile jar=new JarFile(args[0])){
            var meta=new PluginDescriptionFile(jar.getInputStream(jar.getJarEntry("plugin.yml")));
            assert meta.getAPIVersion().equals("1.21.11");
            var main=Class.forName(meta.getMain(),false,Check.class.getClassLoader());
            System.out.println(main.getDeclaredMethods().length+" methods resolved");
            assert meta.getCommands().keySet().equals(Set.of("exist","whisperghost","guess"));
            var cfg=new YamlConfiguration();
            cfg.load(new InputStreamReader(jar.getInputStream(jar.getJarEntry("config.yml"))));
            assert cfg.getInt("place")==180&&cfg.getInt("break")==300&&cfg.getInt("sign")==600;
            assert cfg.getInt("write")==60&&cfg.getInt("guess")==300;
            for(int i=0;i<10000;i++){
                int n=between(cfg.getInt("light.min"),cfg.getInt("light.max"));
                assert n>=60&&n<=600;
            }
            assert remaining(180000,0).equals("03:00");
            assert remaining(180000,179999).equals("00:01");
            assert remaining(180000,180000).equals("готово");
            assert !forbidden("Привет! Їжак Єнот Ґава і 123","Player_42");
            assert forbidden("Привeт","Player_42")&&forbidden("abc","Player_42")&&forbidden("Ａ","Player_42");
            var plain=net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText();
            for(int mask=0;mask<8;mask++){
                long b=(mask&1)*300000L,p=(mask&2)*90000L,t=(mask&4)*150000L;
                String line=plain.serialize(Hud.bar(0,b,p,t,false));
                assert line.contains("ʙы ʍожᴇᴛᴇ")== (mask!=7);
                assert line.contains("05:00")== (b>0);
                assert line.contains("03:00")== (p>0);
                assert line.contains("10:00")== (t>0);
                assert plain.serialize(Hud.bar(0,b,p,t,true)).contains("пиᴄᴀᴛь нᴀ ᴛᴀбᴧичᴋᴇ")== (t==0);
                System.out.println(line);
            }
            assert cfg.getString("language").equals("ru");
            var old=new YamlConfiguration();
            old.loadFromString("place: 21\nlight:\n  enabled: false\n");
            assert Msg.addDefault(old);
            old.loadFromString(old.saveToString());
            assert old.getInt("place")==21 && !old.getBoolean("light.enabled") && old.getString("language").equals("ru");
            for(String code:List.of("uk","en","ru","UA"," EN ")){
                old.set("language",code);
                assert !Msg.addDefault(old) && Msg.select(old.getString("language"));
                for(Msg msg:Msg.values())assert !msg.get().isBlank();
                String bar=plain.serialize(Hud.bar(0,0,0,600000,false));
                assert bar.contains("10:00") && bar.contains(Msg.CAN.get());
                if(code.trim().equalsIgnoreCase("en"))assert bar.contains("ʙʀᴇᴀᴋ") && remaining(0,0).equals("ready");
                if(code.startsWith("u")||code.equals("UA"))assert bar.contains("ламати");
                assert forbidden("test","Player_42")!=Msg.english();
                if(Msg.english()){
                    for(String msg:List.of("I'm Player_42!", "plAYer_42","P l a y e r _ 4 2","Player_\n42","Ｐｌａｙｅｒ＿４２","Player_4\u200B2","@Player_42","player_.42"))
                        assert forbidden(msg,"Player_42"):msg;
                    for(String msg:List.of("Meet me at the old house!", "The player is nearby.","My number is 42","Player_420"))
                        assert !forbidden(msg,"Player_42"):msg;
                    assert !forbidden("Anniversary party","Ann");
                    assert forbidden("It's Ann!","Ann");
                    assert !Msg.SECONDS.get().contains("Latin") && !Msg.REJECTED.get().contains("Latin");
                }
            }
            assert !Msg.select("xx") && Msg.DONE.get().equals("Готово.");
            System.out.println("Language and migration checks OK");
            String id=UUID.randomUUID().toString();
            var data=new YamlConfiguration();
            data.set(id+".active",true);data.set(id+".place",1234567890000L);
            var loaded=new YamlConfiguration();loaded.loadFromString(data.saveToString());
            assert loaded.getBoolean(id+".active")&&loaded.getLong(id+".place")==1234567890000L;
            System.out.println("OK");
        }
    }
}
