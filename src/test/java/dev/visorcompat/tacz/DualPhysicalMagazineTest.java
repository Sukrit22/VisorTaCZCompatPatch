package dev.visorcompat.tacz;
import dev.visorcompat.tacz.physical.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class DualPhysicalMagazineTest {
 @Test void helperHandRequiresOtherGunStowed(){assertTrue(DualPhysicalMagazine.free(true,false,true));assertFalse(DualPhysicalMagazine.free(true,true,true));assertFalse(DualPhysicalMagazine.free(false,false,true));assertFalse(DualPhysicalMagazine.free(true,false,false));}
 @Test void milestoneAndFiringGatesAreExplicit(){assertTrue(DualPhysicalMagazine.supported("tacz:glock_17"));assertFalse(DualPhysicalMagazine.supported("tacz:cz75"));var chamber=new Chamber(5,true);assertFalse(DualPhysicalMagazine.canFire(true,false,false,chamber));assertFalse(DualPhysicalMagazine.canFire(false,true,false,chamber));assertFalse(DualPhysicalMagazine.canFire(false,false,true,chamber));}
}
