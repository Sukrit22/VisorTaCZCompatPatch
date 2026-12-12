package dev.visorcompat.tacz;

/** One mutually exclusive dual route per resolved display. */
public enum DualHandling {
    BUTTON, PHYSICAL_MAGAZINE, CYCLE_ASSIST;

    static DualHandling resolve(String setting, WeaponProfile.Mechanism variant, DescriptorProfiles.Data bundled) {
        if (setting == null) {
            if (bundled != null && bundled.profile().mechanism() == variant) return bundled.dualHandling();
            // Existing schema-1 BOLT profiles previously inherited the shortcut.
            return variant == WeaponProfile.Mechanism.BOLT ? CYCLE_ASSIST : BUTTON;
        }
        var route = switch (setting) {
            case "button" -> BUTTON;
            case "physical_magazine" -> PHYSICAL_MAGAZINE;
            case "cycle_assist" -> CYCLE_ASSIST;
            default -> throw new IllegalArgumentException("Unknown dual_handling: " + setting);
        };
        if ((route == PHYSICAL_MAGAZINE && variant != WeaponProfile.Mechanism.MAGAZINE)
                || (route == CYCLE_ASSIST && variant != WeaponProfile.Mechanism.BOLT)) {
            throw new IllegalArgumentException("Incompatible dual_handling " + setting + " for " + variant);
        }
        return route;
    }

    public static DualHandling of(WeaponProfile profile) {
        var data = profile == null ? null : DescriptorProfiles.details(profile);
        return data == null ? BUTTON : data.dualHandling();
    }
}
