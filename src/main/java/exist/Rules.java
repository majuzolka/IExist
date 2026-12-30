package exist;

import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;
import java.util.Locale;

final class Rules {
    private static final Pattern LATIN = Pattern.compile("\\p{IsLatin}");
    private static final Pattern PARTS = Pattern.compile("[a-z0-9_]+");
    private static String normalized(String text) {
        return java.text.Normalizer.normalize(text,java.text.Normalizer.Form.NFKC)
            .toLowerCase(Locale.ROOT).replaceAll("[\\p{Cf}\\p{M}]", "");
    }
    static boolean forbidden(String text,String username) {
        if(!Msg.english())return LATIN.matcher(text).find();
        String name=normalized(username);
        if(name.isEmpty())return false;
        String input=normalized(text);
        // Check whole words and adjacent fragments, including separate sign lines.
        // A player named Ann can still say "lantern" or "anniversary".
        var words=PARTS.matcher(input);
        var recent=new java.util.ArrayDeque<String>();
        int length=0;
        while(words.find()){
            String word=words.group();
            recent.addLast(word);
            length+=word.length();
            while(length>name.length())length-=recent.removeFirst().length();
            if(length==name.length() && String.join("",recent).equals(name))return true;
        }
        return false;
    }
    static int between(int lo,int hi) {
        return ThreadLocalRandom.current().nextInt(lo,Math.max(lo,hi)+1);
    }
    static String remaining(long end,long now) {
        long t=(end-now+999)/1000;
        return end<=now ? Msg.READY.get() : String.format(Locale.ROOT,"%02d:%02d",t/60,t%60);
    }
}
