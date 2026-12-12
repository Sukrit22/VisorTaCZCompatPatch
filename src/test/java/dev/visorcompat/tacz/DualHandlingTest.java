package dev.visorcompat.tacz;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static dev.visorcompat.tacz.DualHandling.*;
import static org.junit.jupiter.api.Assertions.*;

class DualHandlingTest {
    private String bundled() throws Exception {
        try (var in=getClass().getResourceAsStream("/gun-profiles.toml")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test void everyBundledDisplayMatchesTheRollout() {
        assertEquals(70, Profiles.ids().size());
        for (var id : Profiles.ids()) {
            var expected = switch (id) {
                case "tacz:glock_17" -> PHYSICAL_MAGAZINE;
                case "tacz:m700" -> CYCLE_ASSIST;
                default -> BUTTON;
            };
            assertEquals(expected, of(Profiles.byId(id)), id);
        }
    }

    @Test void fallbackDisplaysNeverInheritDefaultDisplayCapabilities() {
        var p=Profiles.byId("tacz:glock_17");
        assertEquals(BUTTON, of(PackButtonFallback.resolve(p,false,true,"pistol")));
        assertEquals(BUTTON, of(PackButtonFallback.resolve(p,true,false)));
        assertEquals(BUTTON, of(null));
    }

    @Test void oldOverridesInheritOnlyForMatchingIdAndVariant() throws Exception {
        String source=bundled();
        var base=DescriptorProfiles.parse(source);
        String old=source.replace("dual_handling = \"physical_magazine\"","")
                         .replace("dual_handling = \"cycle_assist\"","");
        var inherited=DescriptorProfiles.parse(old,base);
        assertEquals(PHYSICAL_MAGAZINE,inherited.get("tacz:glock_17").dualHandling());
        assertEquals(CYCLE_ASSIST,inherited.get("tacz:m700").dualHandling());
        assertEquals(BUTTON,DescriptorProfiles.parse(old.replace("tacz:glock_17","pack:demo"),base)
            .get("pack:demo").dualHandling());
        assertEquals(BUTTON,resolve(null,WeaponProfile.Mechanism.BUTTON,base.get("tacz:glock_17")));
        assertEquals(CYCLE_ASSIST,resolve(null,WeaponProfile.Mechanism.BOLT,null));
    }

    @Test void explicitOverrideCanOptOutOrUseMatchingPackVariant() throws Exception {
        String source=bundled();
        var base=DescriptorProfiles.parse(source);
        var custom=DescriptorProfiles.parse(source.replace("tacz:glock_17","pack:demo"),base);
        assertEquals(PHYSICAL_MAGAZINE,custom.get("pack:demo").dualHandling());
        var disabled=DescriptorProfiles.parse(source.replace("physical_magazine","button")
            .replace("cycle_assist","button"),base);
        assertEquals(BUTTON,disabled.get("tacz:glock_17").dualHandling());
        assertEquals(BUTTON,disabled.get("tacz:m700").dualHandling());
    }

    @Test void invalidRoutesAreRejectedDuringParsing() throws Exception {
        String source=bundled();
        for (String invalid : new String[]{"\"typo\"","\"cycle_assist\"","true","[1]"}) {
            assertThrows(IllegalArgumentException.class, () ->
                DescriptorProfiles.parse(source.replace("\"physical_magazine\"", invalid)));
        }
        assertThrows(IllegalArgumentException.class, () ->
            DescriptorProfiles.parse(source.replace("\"cycle_assist\"","\"physical_magazine\"")));
    }
}
