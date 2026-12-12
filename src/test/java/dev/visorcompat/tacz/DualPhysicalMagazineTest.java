package dev.visorcompat.tacz;
import dev.visorcompat.tacz.physical.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class DualPhysicalMagazineTest {
 @Test void firingGatesAreExplicit(){var chamber=new Chamber(5,true);assertFalse(DualPhysicalMagazine.canFire(true,false,false,chamber));assertFalse(DualPhysicalMagazine.canFire(false,true,false,chamber));assertFalse(DualPhysicalMagazine.canFire(false,false,true,chamber));}
}
