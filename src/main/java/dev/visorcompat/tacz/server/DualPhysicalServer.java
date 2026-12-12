package dev.visorcompat.tacz.server;

import com.tacz.guns.api.item.IGun;
import dev.visorcompat.tacz.*;
import dev.visorcompat.tacz.compat.GunDurabilityCompat;
import dev.visorcompat.tacz.network.*;
import dev.visorcompat.tacz.physical.*;
import dev.visorcompat.tacz.physical.Handling.Phase;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.vmstudio.visor.api.VisorAPI;
import org.vmstudio.visor.api.server.player.VRServerPlayer;
import java.util.*;

/** Per-slot, exact-stack Physical sessions selected by profile. Stowing preserves the gun's state. */
public final class DualPhysicalServer {
    private static final Map<UUID,Map<Integer,Session>> PLAYERS=new HashMap<>();
    private static final class Session extends PhysicalItemSession<ItemStack> {
        final String key;
        boolean down;
        HandOwnership.Claim claim;
        int pull,cue=-1;

        Session(int slot,ItemStack stack) {
            super(slot,stack,MagazineReservation.DUAL,PhysicalInventory.INSTANCE);
            key=Profiles.key(stack);
            if(phase==Phase.READY && !IGun.getIGunOrNull(stack).hasBulletInBarrel(stack))phase=Phase.NEED_RACK;
        }
    }
    private record Sample(Vector3f local,boolean pouch){}
    public static boolean supported(ServerPlayer p,ItemStack stack){
        return ServerDual.physicalRequested(p) && CompatNetwork.physical(p)
            && DualHandling.of(Profiles.get(stack))==DualHandling.PHYSICAL_MAGAZINE;
    }
    private static boolean current(ServerPlayer p,Session s){
        return s.owns(s.slot,p.getInventory().getItem(s.slot)) && !s.stack.isEmpty() && s.key.equals(Profiles.key(s.stack));
    }
    private static Session session(ServerPlayer p,int hand){
        var map=PLAYERS.get(p.getUUID());
        if(map==null)return null;
        var s=map.get(ServerDual.slot(p,hand));
        return s!=null && s.stack==ServerDual.stack(p,hand) && current(p,s) ? s : null;
    }
    public static boolean canFire(ServerPlayer p,int hand){var stack=ServerDual.stack(p,hand);if(!supported(p,stack))return true;var s=session(p,hand);var gun=IGun.getIGunOrNull(stack);return s!=null&&DualPhysicalMagazine.canFire(s.held,ActionState.locked(stack),GunDurabilityCompat.jammed(stack),new Chamber(gun.getCurrentAmmoCount(stack),gun.hasBulletInBarrel(stack)));}
    private static Sample sample(ServerPlayer p,int hand){
        if(!ServerDual.otherAvailable(p,hand)||!(VisorAPI.getVRPlayer(p) instanceof VRServerPlayer vr))return null;
        var gun=ServerDual.validated(p,hand);if(gun==null)return null;
        var pose=vr.getPoseData();var at=new Vector3f(hand==0?pose.getOffhand().getPosition():pose.getMainHand().getPosition());
        if(!PoseMath.finite(at)||at.distance(pose.getHmd().getPosition())>1.6f*gun.worldScale()||ServerPoses.blocked(p,pose.getHmd().getPositionVec3(),new net.minecraft.world.phys.Vec3(at)))return null;
        var forward=pose.getHmd().getRotation().transformDirection(new Vector3f(0,0,-1));
        return new Sample(Handling.local(gun,at),Handling.inPouch(at,pose.getHmd().getPosition(),forward,gun.worldScale(),ServerDual.calibration(p,hand)));
    }
    private static Vector3f point(int hand,Vector3f point){/* TaCZ geometry stays authored in both hands. */return point;}
    private static Handling.Target target(ServerPlayer p,int hand,Session s,Sample pose){
        var c=ServerDual.calibration(p,hand);var profile=Profiles.get(s.stack);
        // The dual magazine route has no support/selector ownership transitions.
        if(s.phase==Phase.NO_MAG&&pose.pouch())return Handling.Target.POUCH;
        if(s.phase!=Phase.READY&&s.phase!=Phase.NEED_RACK&&s.phase!=Phase.NO_MAG)return Handling.Target.NONE;
        if(ActionState.locked(s.stack)&&Handling.inside(pose.local(),point(hand,Handling.release(profile,c)),c,ZoneSizes.Zone.RELEASE))return Handling.Target.RELEASE;
        if(Handling.inside(pose.local(),point(hand,Handling.rack(profile,c)),c,ZoneSizes.Zone.RACK))return Handling.Target.RACK;
        return !s.removed()&&Handling.inside(pose.local(),point(hand,Handling.magazine(profile,c)),c,ZoneSizes.Zone.MAGAZINE)?Handling.Target.MAGAZINE:Handling.Target.NONE;
    }
    public static void tick(ServerPlayer p){
        if(!ServerDual.physicalRequested(p)||!CompatNetwork.physical(p)){clear(p);return;}
        var map=PLAYERS.computeIfAbsent(p.getUUID(),id->new HashMap<>());
        for(var it=map.values().iterator();it.hasNext();){var s=it.next();if(!current(p,s)){restore(s);it.remove();}}
        for(var s:map.values()){boolean held=false;for(int h=0;h<2;h++)held|=s.owns(ServerDual.slot(p,h), ServerDual.stack(p,h))&&ServerDual.held(p,h);if(!held){cancel(s);s.down=true;}}
        for(int hand=0;hand<2;hand++){
            var stack=ServerDual.stack(p,hand);if(!supported(p,stack))continue;
            int slot=ServerDual.slot(p,hand);
            var operator=ServerDual.operator(p,hand);
            // A cached hand assignment can outlive a hotbar change by a server tick.
            if(operator==null || !operator.valid() || operator.stack()!=stack)continue;
            var s=map.get(slot);
            if(s==null){operator.beginPhysicalHandling();s=new Session(slot,stack);map.put(slot,s);}
            var gun=IGun.getIGunOrNull(stack);
            if(s.shot){if(!s.removed()&&!gun.hasBulletInBarrel(stack)&&gun.getCurrentAmmoCount(stack)==0){ActionState.locked(stack,true);sync(p,s);}s.shot=false;}
            var pose=sample(p,hand);boolean down=ServerDual.grip(p,1-hand);
            int helperSlot=ServerDual.slot(p,1-hand);
            boolean changed=s.held && (s.claim==null || !s.claim.matches(hand,slot,helperSlot));
            if(pose==null||changed||ServerDual.gripCanceled(p,1-hand)){cancel(s);s.down=down;send(p,s);continue;}
            if(down&&!s.down){
                s.down=true;
                var target=target(p,hand,s,pose);
                s.begin(target,pose.local());
                if(s.held)s.claim=new HandOwnership.Claim(hand,slot,helperSlot);
                if(target==Handling.Target.RELEASE)releaseSlide(p,hand,s);
            }
            if(s.held){
                if(s.moveMagazine(pose.local())){s.cue=0;sync(p,s);}
                else if(Handling.racking(s.phase)){var move=ActionCycle.rack(s.pulled,pose.local().z-s.start.z,pose.local().x-s.start.x,pose.local().y-s.start.y);if(move==PumpCycle.Transition.OPEN){s.pulled=true;boolean live=gun.hasBulletInBarrel(stack);var jam=ServerJams.read(stack);if(jam.kind()!=Jam.Kind.NONE){var after=jam.pull(s.removed());stack.getOrCreateTag().putString(ServerJams.TYPE,after.kind().name());stack.getTag().putInt(ServerJams.LEFT,after.remaining());}gun.setBulletInBarrel(stack,false);s.cue=live?3:2;sync(p,s);}else if(move==PumpCycle.Transition.CLOSE)closeSlide(p,hand,s);}
            }
            if(!down&&s.down){
                s.down=false;
                if(s.held){
                    s.held=false;
                    s.claim=null;
                    if(s.phase==Phase.NEW_MAG){
                        var c=ServerDual.calibration(p,hand);
                        if(Handling.inside(pose.local(),point(hand,Handling.magazine(Profiles.get(stack),c)),c,ZoneSizes.Zone.MAGAZINE)
                            && insert(p,hand,s)){
                            s.inserted(ready(s));
                            s.cue=1;
                        }else s.finish(false);
                        if(session(p,hand)!=s)continue;
                        sync(p,s);
                    }else{
                        if(Handling.racking(s.phase)&&s.pulled)closeSlide(p,hand,s);
                        s.finish(ready(s));
                    }
                }
            }
            if(!s.held&&s.previous!=null&&ActionState.locked(stack)){var c=ServerDual.calibration(p,hand);if(ActionCycle.releaseSweep(s.previous,pose.local(),point(hand,Handling.release(Profiles.get(stack),c)),c.zones().release()))releaseSlide(p,hand,s);}
            if(!s.held&&(s.phase==Phase.READY||s.phase==Phase.NEED_RACK))s.phase=ready(s)?Phase.READY:Phase.NEED_RACK;
            s.pull=s.progress(pose.local(),14);
            s.previous=s.held?null:new Vector3f(pose.local());send(p,s);
        }
    }
    private static boolean insert(ServerPlayer p,int hand,Session s){
        return ServerDual.operator(p,hand).loadPhysicalMagazine(s,
            () -> session(p,hand)==s && supported(p,s.stack) ? ServerDual.slot(p,hand) : -1);
    }
    private static boolean ready(Session s){return IGun.getIGunOrNull(s.stack).hasBulletInBarrel(s.stack)&&!ActionState.locked(s.stack)&&!GunDurabilityCompat.jammed(s.stack);}
    private static void closeSlide(ServerPlayer p,int hand,Session s){if(!s.pulled)return;if(GunDurabilityCompat.jammed(s.stack)&&ServerJams.read(s.stack).remaining()==0&&GunDurabilityCompat.clearBound(p,s.stack))ServerJams.reconcile(p,s.stack);var gun=IGun.getIGunOrNull(s.stack);var next=new Chamber(gun.getCurrentAmmoCount(s.stack),gun.hasBulletInBarrel(s.stack));if(!s.removed()&&!GunDurabilityCompat.jammed(s.stack))next=next.feed();gun.setCurrentAmmoCount(s.stack,next.magazine());gun.setBulletInBarrel(s.stack,next.loaded());ActionState.locked(s.stack,false);s.pulled=false;s.cue=5;sync(p,s);}
    public static void use(ServerPlayer p,int hand){var s=session(p,hand);if(s!=null&&ServerDual.validated(p,hand)!=null)releaseSlide(p,hand,s);}
    private static void releaseSlide(ServerPlayer p,int hand,Session s){if(s.held||!ActionState.locked(s.stack)||GunDurabilityCompat.jammed(s.stack))return;var gun=IGun.getIGunOrNull(s.stack);var next=ActionCycle.release(new Chamber(gun.getCurrentAmmoCount(s.stack),gun.hasBulletInBarrel(s.stack)),true,!s.removed(),false);gun.setCurrentAmmoCount(s.stack,next.magazine());gun.setBulletInBarrel(s.stack,next.loaded());ActionState.locked(s.stack,false);if(!s.removed())s.phase=ready(s)?Phase.READY:Phase.NEED_RACK;s.cue=5;sync(p,s);}
    public static void shot(ServerPlayer p,int hand){var s=session(p,hand);if(s!=null)s.shot=true;}
    private static void cancel(Session s){
        if(s.held)s.finish(ready(s));
        s.claim=null;
        s.pull=0;
        s.previous=null;
    }
    private static void restore(Session s){PhysicalInventory.recover(s.stack,MagazineReservation.DUAL);}
    public static boolean recoverInventory(ServerPlayer p){
        boolean recovered=false;
        for(int i=0;i<p.getInventory().getContainerSize();i++){
            recovered|=PhysicalInventory.recover(p.getInventory().getItem(i),MagazineReservation.DUAL);
        }
        return recovered;
    }
    public static void clear(ServerPlayer p){
        var map=PLAYERS.remove(p.getUUID());
        if(map!=null)for(var s:map.values())restore(s);
        if(recoverInventory(p)||map!=null)p.inventoryMenu.broadcastChanges();
    }
    public static void clearAll(){for(var map:PLAYERS.values())for(var s:map.values())restore(s);PLAYERS.clear();}
    private static void sync(ServerPlayer p,Session s){
        if(!current(p,s))return;
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket(-2,0,s.slot,s.stack.copy()));
        p.inventoryMenu.broadcastChanges();
        if(s.cue>=0)send(p,s);
    }
    private static void send(ServerPlayer p,Session s){DualNetwork.physical(p,new DualNetwork.Physical(s.slot,s.key,s.phase.ordinal(),s.pull,s.cue));s.cue=-1;}
}
