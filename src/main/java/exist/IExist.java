package exist;

import org.bukkit.*;
import org.bukkit.block.*;
import org.bukkit.block.data.*;
import org.bukkit.command.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.*;
import org.bukkit.util.Transformation;
import org.joml.*;
import java.lang.Math;
import java.util.*;
import java.io.*;
import java.util.concurrent.ConcurrentHashMap;
import io.papermc.paper.event.player.AsyncChatEvent;
import io.papermc.paper.event.player.PlayerOpenSignEvent;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.*;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import static exist.Rules.*;
import static org.bukkit.event.EventPriority.*;

public final class IExist extends JavaPlugin implements Listener {
    private final Set<UUID> hidden=ConcurrentHashMap.newKeySet();
    private final Map<UUID,Location> writing=new HashMap<>();
    private final Map<UUID,Location> last=new HashMap<>();
    private final Map<Scoreboard,Map<String,String>> teams=new HashMap<>();
    private final Set<BlockDisplay> shadows=new HashSet<>();
    private final Set<Block> dimmed=new HashSet<>();
    private final String teamId="iex_"+UUID.randomUUID().toString().substring(0,8);
    private YamlConfiguration state;
    private File file;
    private boolean dirty;
    private long now(){return System.currentTimeMillis();}
    private boolean ghost(Entity e){return e instanceof Player && hidden.contains(e.getUniqueId());}
    private int cfg(String k){return Math.clamp(getConfig().getInt(k),1,86400);}
    private String key(Player p,String k){return p.getUniqueId()+"."+k;}
    private long end(Player p,String k){return state.getLong(key(p,k));}
    private void startTimer(Player p,String k,int seconds){
        state.set(key(p,k),now()+seconds*1000L);
        dirty=true;
    }
    private void randomTimer(Player p,String k){
        int t=between(cfg(k+".min"),cfg(k+".max"));
        startTimer(p,k,k.equals("light")?Math.clamp(t,60,600):t);
    }
    private void save(){
        if(!dirty)return;
        try{state.save(file);dirty=false;}catch(IOException e){getLogger().severe(e.toString());}
    }
    private boolean loadSettings(){
        File config=new File(getDataFolder(),"config.yml");
        try{
            YamlConfiguration disk=new YamlConfiguration();
            disk.load(config);
            if(Msg.addDefault(disk))disk.save(config);
        }catch(Exception ex){
            getLogger().severe("config.yml — "+ex.getMessage());
            return false;
        }
        reloadConfig();
        String code=getConfig().getString("language","ru");
        if(!Msg.select(code))getLogger().warning("Unknown language '"+code+"'. Using ru. Supported languages: ru, uk, en.");
        return true;
    }
    @Override public void onEnable(){
        saveDefaultConfig();
        if(!loadSettings())throw new IllegalStateException("Invalid config.yml");
        file=new File(getDataFolder(),"state.yml");
        state=new YamlConfiguration();
        try{
            if(file.exists())state.load(file);
            for(String id:state.getKeys(false))
                if(state.getBoolean(id+".active"))hidden.add(UUID.fromString(id));
        }catch(Exception ex){throw new IllegalStateException(Msg.ERROR.get(),ex);}
        Bukkit.getPluginManager().registerEvents(this,this);
        refresh();
        Bukkit.getScheduler().runTaskTimer(this,this::effects,5,5);
        Bukkit.getScheduler().runTaskTimer(this,()->{
            for(Player p:Bukkit.getOnlinePlayers())if(ghost(p)&&getConfig().getBoolean("actionbar"))
                p.sendActionBar(timers(p,false));
            save();
        },20,20);
    }
    @Override public void onDisable(){
        save();
        shadows.forEach(Entity::remove);
        for(Block b:List.copyOf(dimmed))restoreLight(b);
        for(Player p:Bukkit.getOnlinePlayers())if(ghost(p))reveal(p);
        for(Scoreboard board:List.copyOf(teams.keySet()))clearBoard(board);
    }
    private void mask(Scoreboard board,Player p){
        var old=teams.computeIfAbsent(board,b->new HashMap<>());
        Team t=board.getTeam(teamId);
        if(t==null){
            t=board.registerNewTeam(teamId);
            t.setOption(Team.Option.NAME_TAG_VISIBILITY,Team.OptionStatus.NEVER);
            t.setOption(Team.Option.COLLISION_RULE,Team.OptionStatus.NEVER);
        }
        String n=p.getName();
        if(!t.hasEntry(n)){
            Team prev=board.getEntryTeam(n);
            old.put(n,prev==null?"":prev.getName());
            t.addEntry(n);
        }
    }
    private void unmask(Scoreboard b,String n){
        String prev=teams.get(b).remove(n);
        Team t=b.getTeam(teamId);
        if(t!=null&&t.removeEntry(n)&&prev!=null&&!prev.isEmpty()){
            Team old=b.getTeam(prev);
            if(old!=null)old.addEntry(n);
        }
    }
    private void clearBoard(Scoreboard b){
        for(String n:List.copyOf(teams.get(b).keySet()))unmask(b,n);
        Team t=b.getTeam(teamId);
        if(t!=null)t.unregister();
        teams.remove(b);
    }
    private void refresh(){
        Set<Scoreboard> boards=new HashSet<>();
        boards.add(Bukkit.getScoreboardManager().getMainScoreboard());
        for(Player v:Bukkit.getOnlinePlayers())boards.add(v.getScoreboard());
        for(Scoreboard b:List.copyOf(teams.keySet()))if(!boards.contains(b))clearBoard(b);
        for(Player p:Bukkit.getOnlinePlayers())if(ghost(p)){
            for(Scoreboard b:boards)mask(b,p);
            for(Player v:Bukkit.getOnlinePlayers()){
                if(ghost(v)){
                    if(v!=p)v.showPlayer(this,p);
                    v.unlistPlayer(p);
                }else v.hidePlayer(this,p);
            }
        }
    }
    private void reveal(Player p){
        for(Scoreboard b:teams.keySet())unmask(b,p.getName());
        for(Player v:Bukkit.getOnlinePlayers()){
            if(v!=p)v.showPlayer(this,p);
            if(v.canSee(p))v.listPlayer(p);
        }
        p.sendActionBar(Component.empty());
    }
    private void change(Player p,boolean active){
        UUID id=p.getUniqueId();
        if(active){
            hidden.add(id);
            randomTimer(p,"light");randomTimer(p,"shadow");
            for(Mob m:p.getWorld().getEntitiesByClass(Mob.class))if(p.equals(m.getTarget()))m.setTarget(null);
        }else{
            hidden.remove(id);writing.remove(id);last.remove(id);reveal(p);
        }
        state.set(key(p,"active"),active);
        dirty=true;save();refresh();
        if(active)p.showTitle(net.kyori.adventure.title.Title.title(Component.text(Msg.TITLE.get(),NamedTextColor.DARK_RED),Component.text(Msg.PROVE.get())));
        else p.sendMessage(Msg.BACK.get());
    }
    @EventHandler(priority=HIGHEST) public void join(PlayerJoinEvent e){
        if(ghost(e.getPlayer()))e.joinMessage(null);
        refresh();
        Bukkit.getScheduler().runTask(this,this::refresh);
    }
    @EventHandler public void respawn(PlayerRespawnEvent e){Bukkit.getScheduler().runTask(this,this::refresh);}
    @EventHandler public void world(PlayerChangedWorldEvent e){Bukkit.getScheduler().runTask(this,this::refresh);}
    @EventHandler(priority=HIGHEST) public void quit(PlayerQuitEvent e){
        Player p=e.getPlayer();
        if(ghost(p)){
            e.quitMessage(null);
            for(Scoreboard b:teams.keySet())unmask(b,p.getName());
        }
        writing.remove(p.getUniqueId());last.remove(p.getUniqueId());save();
        Bukkit.getScheduler().runTask(this,this::refresh);
    }
    @EventHandler(priority=HIGHEST) public void death(PlayerDeathEvent e){
        if(ghost(e.getEntity())||ghost(e.getEntity().getKiller()))e.deathMessage(null);
    }
    private boolean protectedTarget(Entity target){
        return target instanceof Player && !ghost(target);
    }
    private boolean ghostSource(Entity source){
        return ghost(source) || (source instanceof Projectile shot
            && shot.getShooter() instanceof Player owner && ghost(owner));
    }
    // Stop the attack before sword effects and knockback can be applied.
    @EventHandler(priority=HIGHEST,ignoreCancelled=true)
    public void melee(PrePlayerAttackEntityEvent e){
        if(protectedTarget(e.getAttacked()) && ghost(e.getPlayer()))e.setCancelled(true);
    }
    @EventHandler(priority=HIGHEST,ignoreCancelled=true)
    public void projectile(ProjectileHitEvent e){
        if(protectedTarget(e.getHitEntity()) && ghostSource(e.getEntity()))e.setCancelled(true);
    }
    // Includes sweep hits and indirect damage attributed to a player by Paper.
    @EventHandler(priority=HIGHEST,ignoreCancelled=true)
    public void damage(EntityDamageEvent e){
        if(!protectedTarget(e.getEntity()))return;
        var source=e.getDamageSource();
        if(ghostSource(source.getCausingEntity()) || ghostSource(source.getDirectEntity())
                || (e instanceof EntityDamageByEntityEvent hit && ghostSource(hit.getDamager())))
            e.setCancelled(true);
    }
    @EventHandler public void target(EntityTargetLivingEntityEvent e){if(ghost(e.getTarget()))e.setCancelled(true);}
    @EventHandler(priority=HIGHEST) public void advancement(PlayerAdvancementDoneEvent e){
        if(ghost(e.getPlayer()))e.message(null);
    }
    @SuppressWarnings("removal") // 1.21.11 removes both sample entries and the actual online count.
    @EventHandler public void ping(PaperServerListPingEvent e){
        var it=e.iterator();
        while(it.hasNext())if(ghost(it.next()))it.remove();
        e.getListedPlayers().removeIf(p->hidden.contains(p.id()));
    }
    private Component timers(Player p,boolean detailed){
        return Hud.bar(now(),end(p,"break"),end(p,"place"),end(p,"sign"),detailed);
    }
    private boolean ready(Player p,String k){
        long t=now(), deadline=end(p,k);
        if(deadline<=t)return true;
        p.sendMessage(Hud.waitFor(deadline,t));return false;
    }
    private static String plain(Component c){return PlainTextComponentSerializer.plainText().serialize(c);}
    private void speak(Player p,String text,Player recipient){
        if(!p.isOnline()||!ghost(p))return;
        if(forbidden(text,p.getName())){p.sendMessage(Msg.LATIN.get());return;}
        Component line=Component.text(recipient==null?"":Msg.PRIVATE.get(),NamedTextColor.GRAY)
            .append(Component.text("XXXXX").decorate(TextDecoration.OBFUSCATED))
            .append(Component.text(" » "+text,NamedTextColor.WHITE));
        for(Player v:Bukkit.getOnlinePlayers())if(ghost(v)&&(recipient==null||v==p||v==recipient))v.sendMessage(line);
    }
    @EventHandler(priority=HIGHEST,ignoreCancelled=true) public void chat(AsyncChatEvent e){
        Player p=e.getPlayer();
        if(!ghost(p))return;
        e.setCancelled(true);
        String msg=plain(e.message());
        Bukkit.getScheduler().runTask(this,()->speak(p,msg,null));
    }
    @EventHandler(priority=HIGHEST,ignoreCancelled=true) public void command(PlayerCommandPreprocessEvent e){
        String cmd=e.getMessage().substring(1).split("\\s+",2)[0].toLowerCase(Locale.ROOT);
        Player p=e.getPlayer();
        if(!hidden.isEmpty()&&Set.of("list","bukkit:list","minecraft:list").contains(cmd)){
            e.setCancelled(true);
            var names=Bukkit.getOnlinePlayers().stream().filter(v->!ghost(v)&&p.canSee(v)).map(Player::getName).toList();
            p.sendMessage(Msg.ONLINE.get()+names.size()+") — "+String.join(", ",names));
            return;
        }
        if(ghost(p)&&!Set.of("exist","gmsg","whisperghost").contains(cmd)){
            e.setCancelled(true);p.sendMessage(Msg.ALLOWED.get());
        }
    }
    @Override public List<String> onTabComplete(CommandSender s,Command c,String label,String[] a){
        if(c.getName().equals("exist")&&a.length==1)
            return (s.hasPermission("iexist.admin")?List.of("start","stop","timer","reload","status"):List.of("timer"))
                .stream().filter(k->k.startsWith(a[0])).toList();
        return List.of();
    }
    @Override public boolean onCommand(CommandSender s,Command c,String label,String[] a){
        if(c.getName().equals("whisperghost")){
            if(!(s instanceof Player p)||!ghost(p)||a.length==0){s.sendMessage(Msg.MSG.get());return true;}
            var hit=p.getWorld().rayTraceEntities(p.getEyeLocation(),p.getEyeLocation().getDirection(),16,0.15,x->x!=p&&ghost(x));
            if(hit!=null&&hit.getHitEntity() instanceof Player v&&p.hasLineOfSight(v))speak(p,String.join(" ",a),v);
            else p.sendMessage(Msg.AIM.get());
            return true;
        }
        if(c.getName().equals("guess")){
            if(!(s instanceof Player p)||ghost(p)||a.length!=1){s.sendMessage(Msg.GUESS.get());return true;}
            if(!ready(p,"guess"))return true;
            Player v=Bukkit.getPlayerExact(a[0]);
            if(v!=null&&ghost(v)){change(v,false);p.sendMessage(Msg.RIGHT.get());}
            else{startTimer(p,"guess",cfg("guess"));save();p.sendMessage(Msg.WRONG.get()+remaining(end(p,"guess"),now()));}
            return true;
        }
        String sub=a.length==0?"timer":a[0].toLowerCase(Locale.ROOT);
        if(sub.equals("timer")&&s instanceof Player p){s.sendMessage(ghost(p)?timers(p,true):Component.text(Msg.ATTEMPT.get()+remaining(end(p,"guess"),now())));return true;}
        if(!s.hasPermission("iexist.admin")){s.sendMessage(Msg.DENIED.get());return true;}
        if(sub.equals("reload")){s.sendMessage(loadSettings()?Msg.RELOAD.get():Msg.BAD_CONFIG.get());}
        else if(sub.equals("status"))s.sendMessage(Msg.COUNT.get()+hidden.size()+Msg.ACTIVE.get()+Bukkit.getOnlinePlayers().stream().filter(this::ghost).map(Player::getName).toList());
        else if(a.length==2&&(sub.equals("start")||sub.equals("stop"))){
            Player v=Bukkit.getPlayerExact(a[1]);
            if(v==null)s.sendMessage(Msg.OFFLINE.get());
            else if(ghost(v)==sub.equals("start"))s.sendMessage(Msg.SAME.get());
            else{change(v,!ghost(v));s.sendMessage(Msg.DONE.get());}
        }else s.sendMessage(Msg.HELP.get());
        return true;
    }
    private String placement(Block b){return Tag.ALL_SIGNS.isTagged(b.getType())?"sign":"place";}
    @EventHandler(priority=HIGHEST,ignoreCancelled=true) public void place(BlockPlaceEvent e){
        Player p=e.getPlayer();
        if(!ghost(p))return;
        if(e instanceof BlockMultiPlaceEvent multi&&multi.getReplacedBlockStates().size()>1){
            e.setCancelled(true);p.sendMessage(Msg.ONE.get());return;
        }
        if(!ready(p,placement(e.getBlockPlaced())))e.setCancelled(true);
    }
    @EventHandler(priority=MONITOR,ignoreCancelled=true) public void placed(BlockPlaceEvent e){
        Player p=e.getPlayer();
        if(!ghost(p)||!e.canBuild())return;
        String k=placement(e.getBlockPlaced());
        startTimer(p,k,cfg(k));
        if(k.equals("sign")){
            writing.put(p.getUniqueId(),e.getBlockPlaced().getLocation());
            startTimer(p,"write",cfg("write"));
            p.sendMessage(Msg.WRITE.get()+cfg("write")+Msg.SECONDS.get());
        }
    }
    @EventHandler(priority=HIGHEST,ignoreCancelled=true) public void destroy(BlockBreakEvent e){
        if(ghost(e.getPlayer())&&!ready(e.getPlayer(),"break"))e.setCancelled(true);
    }
    @EventHandler(priority=MONITOR,ignoreCancelled=true) public void destroyed(BlockBreakEvent e){
        if(ghost(e.getPlayer()))startTimer(e.getPlayer(),"break",cfg("break"));
        writing.values().remove(e.getBlock().getLocation());
    }
    @EventHandler(ignoreCancelled=true) public void open(PlayerOpenSignEvent e){
        if(ghost(e.getPlayer())&&e.getCause()!=PlayerOpenSignEvent.Cause.PLACE)e.setCancelled(true);
    }
    @EventHandler(priority=HIGHEST,ignoreCancelled=true) public void sign(SignChangeEvent e){
        Player p=e.getPlayer();
        if(!ghost(p))return;
        if(!e.getBlock().getLocation().equals(writing.remove(p.getUniqueId()))||now()>=end(p,"write")){
            e.setCancelled(true);p.sendMessage(Msg.EXPIRED.get());return;
        }
        if(forbidden(String.join("\n",e.lines().stream().map(IExist::plain).toList()),p.getName())){
            e.setCancelled(true);p.sendMessage(Msg.REJECTED.get());
        }
    }
    @EventHandler public void book(PlayerEditBookEvent e){if(ghost(e.getPlayer()))e.setCancelled(true);}
    @EventHandler(priority=HIGHEST) public void anvil(PrepareAnvilEvent e){
        if(!ghost(e.getView().getPlayer()))return;
        ItemStack item=e.getInventory().getItem(0),result=e.getResult();
        if(result!=null&&item!=null&&!Objects.equals(item.getItemMeta().displayName(),result.getItemMeta().displayName()))e.setResult(null);
    }
    @EventHandler(priority=HIGHEST,ignoreCancelled=true) public void empty(PlayerBucketEmptyEvent e){
        if(ghost(e.getPlayer())&&!ready(e.getPlayer(),"place"))e.setCancelled(true);
    }
    @EventHandler(priority=MONITOR,ignoreCancelled=true) public void emptied(PlayerBucketEmptyEvent e){
        if(ghost(e.getPlayer()))startTimer(e.getPlayer(),"place",cfg("place"));
    }
    @EventHandler(priority=HIGHEST,ignoreCancelled=true) public void fill(PlayerBucketFillEvent e){
        if(ghost(e.getPlayer())&&!ready(e.getPlayer(),"break"))e.setCancelled(true);
    }
    @EventHandler(priority=MONITOR,ignoreCancelled=true) public void filled(PlayerBucketFillEvent e){
        if(ghost(e.getPlayer()))startTimer(e.getPlayer(),"break",cfg("break"));
    }

    // Send temporary visual changes to clients without changing blocks or triggering redstone updates.
    private BlockData dark(Block b){
        Material m=b.getType();
        String name=m.name();
        if(!(name.endsWith("TORCH")||name.endsWith("LANTERN")||name.contains("CANDLE")
                ||name.endsWith("FROGLIGHT")||m==Material.GLOWSTONE||m==Material.REDSTONE_LAMP
                ||m==Material.SHROOMLIGHT||name.endsWith("CAMPFIRE")||m==Material.END_ROD))return null;
        BlockData data=b.getBlockData();
        if(data.getLightEmission()==0)return null;
        if(data instanceof Lightable l){l.setLit(false);return data;}
        if(name.endsWith("TORCH")||m==Material.LANTERN||m==Material.SOUL_LANTERN||m==Material.END_ROD)
            return (data instanceof Waterlogged w&&w.isWaterlogged()?Material.WATER:Material.AIR).createBlockData();
        return Material.BLACK_CONCRETE.createBlockData();
    }
    private void broadcast(Block b,BlockData data){
        for(Player v:b.getWorld().getPlayers())
            if(v.getLocation().distanceSquared(b.getLocation())<64*64)v.sendBlockChange(b.getLocation(),data);
    }
    private void restoreLight(Block b){
        dimmed.remove(b);
        if(b.getWorld().isChunkLoaded(b.getX()>>4,b.getZ()>>4))broadcast(b,b.getBlockData());
    }
    private void flicker(Player p,Location pos){
        World w=p.getWorld();
        int r=Math.min(8,cfg("light.radius"));
        Map<Block,BlockData> choices=new HashMap<>();
        for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){
            int bx=pos.getBlockX()+x,bz=pos.getBlockZ()+z;
            if(!w.isChunkLoaded(bx>>4,bz>>4))continue;
            for(int y=-r;y<=r;y++){
                int by=pos.getBlockY()+y;
                if(x*x+y*y+z*z>r*r||by<w.getMinHeight()||by>=w.getMaxHeight())continue;
                Block b=w.getBlockAt(bx,by,bz);
                BlockData data=dark(b);
                if(data!=null&&!dimmed.contains(b))choices.put(b,data);
            }
        }
        if(choices.isEmpty())return;
        var list=new ArrayList<>(choices.keySet());
        Collections.shuffle(list);
        int count=between(1,Math.min(list.size(),cfg("light.count")));
        int ticks=between(cfg("light.min-ticks"),cfg("light.max-ticks"));
        for(Block b:list.subList(0,count)){
            dimmed.add(b);broadcast(b,choices.get(b));
            Bukkit.getScheduler().runTaskLater(this,()->restoreLight(b),ticks);
        }
        randomTimer(p,"light");
    }
    private void silhouette(Player p){
        int radius=cfg("shadow.radius");
        Location loc=p.getLocation();
        List<Player> viewers=p.getWorld().getPlayers().stream().filter(v->!ghost(v)
            &&v.getLocation().distanceSquared(loc)<=radius*(double)radius&&v.hasLineOfSight(p)).toList();
        if(viewers.isEmpty())return;
        loc.setPitch(0);loc.setYaw(0);
        // Head, torso, arms and legs in local coordinates.
        float[][] parts={{-.25f,1.42f,-.25f,.5f,.5f,.5f},{-.25f,.7f,-.13f,.5f,.72f,.26f},
            {-.46f,.7f,-.12f,.21f,.72f,.24f},{.25f,.7f,-.12f,.21f,.72f,.24f},
            {-.24f,0,-.12f,.22f,.7f,.24f},{.02f,0,-.12f,.22f,.7f,.24f}};
        float angle=(float)Math.toRadians(-p.getLocation().getYaw());
        for(float[] a:parts){
            BlockDisplay d=p.getWorld().spawn(loc,BlockDisplay.class,x->{
                x.setPersistent(false);x.setVisibleByDefault(false);
                x.setBlock(Material.BLACK_CONCRETE.createBlockData());
                x.setBrightness(new Display.Brightness(0,0));
                x.setTransformation(new Transformation(new Vector3f(a[0],a[1],a[2]).rotateY(angle),
                    new Quaternionf().rotateY(angle),new Vector3f(a[3],a[4],a[5]),new Quaternionf()));
            });
            shadows.add(d);
            for(Player v:viewers)v.showEntity(this,d);
            Bukkit.getScheduler().runTaskLater(this,()->{d.remove();shadows.remove(d);},cfg("shadow.ticks"));
        }
        randomTimer(p,"shadow");
    }
    private void effects(){
        if(hidden.isEmpty())return;
        for(Player p:Bukkit.getOnlinePlayers())if(ghost(p)){
            Location pos=p.getLocation().toBlockLocation();
            pos.setYaw(0);pos.setPitch(0);
            Location prev=last.put(p.getUniqueId(),pos);
            if(prev!=null&&!prev.equals(pos)&&getConfig().getBoolean("light.enabled")&&now()>=end(p,"light"))flicker(p,pos);
            if(getConfig().getBoolean("shadow.enabled")&&now()>=end(p,"shadow"))silhouette(p);
        }
    }
}
