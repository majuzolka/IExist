# Run the actual event handler bodies with minimal test doubles, without a server.
from pathlib import Path
import re,subprocess,tempfile
s=Path("src/main/java/exist/IExist.java").read_text()
handlers=re.sub(r"@EventHandler.*","",s[s.index("    private boolean protectedTarget"):s.index("    @EventHandler public void target")])
code="""
class Combat {
    interface Entity {}
    record Player(boolean hidden) implements Entity {}
    record Projectile(Object getShooter) implements Entity {}
    boolean ghost(Entity e){return e instanceof Player p && p.hidden;}
    record Source(Entity getCausingEntity,Entity getDirectEntity){}
    static class Event {
        boolean cancelled;
        Entity target,source;
        Event(Entity a,Entity b){source=a;target=b;}
        void setCancelled(boolean value){cancelled=value;}
    }
    static class PrePlayerAttackEntityEvent extends Event{
        PrePlayerAttackEntityEvent(Player a,Entity b){super(a,b);}
        Player getPlayer(){return (Player)source;}
        Entity getAttacked(){return target;}
    }
    static class ProjectileHitEvent extends Event{
        ProjectileHitEvent(Projectile a,Entity b){super(a,b);}
        Projectile getEntity(){return (Projectile)source;}
        Entity getHitEntity(){return target;}
    }
    static class EntityDamageEvent extends Event{
        EntityDamageEvent(Entity a,Entity b){super(a,b);}
        Entity getEntity(){return target;}
        Source getDamageSource(){return new Source(null,source);}
    }
    static class EntityDamageByEntityEvent extends EntityDamageEvent{
        EntityDamageByEntityEvent(Entity a,Entity b){super(a,b);}
        Entity getDamager(){return source;}
    }
"""+handlers+"""
    public static void main(String[] args){
        Combat c=new Combat();
        Player g=new Player(true),n=new Player(false);
        for(Player a:new Player[]{g,n})for(Entity b:new Entity[]{g,n,new Entity(){}}){
            boolean block=a==g && b==n;
            var m=new PrePlayerAttackEntityEvent(a,b);c.melee(m);assert m.cancelled==block;
            var arrow=new Projectile(a);
            var h=new ProjectileHitEvent(arrow,b);c.projectile(h);assert h.cancelled==block;
            for(Entity src:new Entity[]{a,arrow}){
                var d=new EntityDamageByEntityEvent(src,b);c.damage(d);assert d.cancelled==block;
            }
        }
        var env=new EntityDamageEvent(null,n);c.damage(env);assert !env.cancelled;
        System.out.println("25 combat checks OK");
    }
}
"""
with tempfile.TemporaryDirectory() as tmp:
    p=Path(tmp)/"Combat.java"
    p.write_text(code)
    subprocess.run(["java","-m","jdk.compiler/com.sun.tools.javac.Main",str(p)],check=True)
    subprocess.run(["java","-ea","-cp",tmp,"Combat"],check=True)
