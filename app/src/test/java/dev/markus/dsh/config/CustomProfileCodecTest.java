package dev.markus.dsh.config;

import java.util.HashMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;





public class CustomProfileCodecTest {

    private static CustomProfile profile(String name, Map<String, String> values) {
        return new CustomProfile(7, name, ProfileSettings.from(values));
    }

    @Test
    public void roundTripPreservesNameAndSettings() {
        Map<String, String> values = new HashMap<>();
        values.put("theme", "2");
        values.put("moduleSidebar", "true");
        values.put("sideOrder", "reload,mute,gear,empty,empty,empty,empty,empty");
        CustomProfile original = profile("Trabalho (noite) & café", values);

        CustomProfile decoded = CustomProfileCodec.decode(7,
                CustomProfileCodec.encode(original));

        assertEquals("Trabalho (noite) & café", decoded.name());
        assertEquals(original.settings(), decoded.settings());
        assertEquals(7, decoded.id());
    }

    @Test
    public void sparseSettingsSurviveRoundTrip() {
        Map<String, String> values = new HashMap<>();
        values.put(ProfileSettings.KEY_THEME, "1");
        values.put("notAProfileKey", "ignored");
        CustomProfile original = profile("Claro", values);

        CustomProfile decoded = CustomProfileCodec.decode(1,
                CustomProfileCodec.encode(original));

        assertEquals(1, decoded.settings().values().size());
        assertEquals("1", decoded.settings().get(ProfileSettings.KEY_THEME));
    }

    @Test
    public void unknownSettingKeyIsIgnoredOnDecode() {
        String encoded = "version=1\n"
                + "name=Antigo\n"
                + "setting.theme=2\n"
                + "setting.campoDoFuturo=abc\n";

        CustomProfile decoded = CustomProfileCodec.decode(3, encoded);

        assertEquals("Antigo", decoded.name());
        assertEquals(1, decoded.settings().values().size());
        assertNull(decoded.settings().get("campoDoFuturo"));
    }

    @Test
    public void rejectsUnknownVersionMissingNameAndEmptySettings() {
        String valid = "version=1\nname=Noite\nsetting.theme=2\n";
        assertNull(CustomProfileCodec.decode(1, "version=2\nname=Noite\nsetting.theme=2\n"));
        assertNull(CustomProfileCodec.decode(1, "version=1\nsetting.theme=2\n"));
        assertNull(CustomProfileCodec.decode(1, "version=1\nname=Noite\n"));
        assertNull(CustomProfileCodec.decode(1, "version=1\nname=   \nsetting.theme=2\n"));
        assertNull(CustomProfileCodec.decode(1, "versao\\u00"));
        assertNull(CustomProfileCodec.decode(1, ""));
        assertEquals("Noite", CustomProfileCodec.decode(1, valid).name());
    }

    @Test
    public void rejectsTooLongName() {
        String name = "1234567890123456789012345678901";
        String encoded = "version=1\nname=" + name + "\nsetting.theme=2\n";
        assertNull(CustomProfileCodec.decode(1, encoded));
    }

    @Test
    public void roundTripKeepsAccentColorAndOlderProfilesStayAccepted() {
        Map<String, String> values = new HashMap<>();
        values.put(ProfileSettings.KEY_ACCENT, "3");
        CustomProfile decoded = CustomProfileCodec.decode(7,
                CustomProfileCodec.encode(profile("Rosa", values)));
        assertEquals("3", decoded.settings().get(ProfileSettings.KEY_ACCENT));

        CustomProfile old = CustomProfileCodec.decode(8,
                "version=1\nname=Antigo\nsetting.theme=2\n");
        assertEquals("2", old.settings().get(ProfileSettings.KEY_THEME));
        assertNull(old.settings().get(ProfileSettings.KEY_ACCENT));
    }

    @Test
    public void roundTripKeepsDynamicAccentColor() {
        Map<String, String> values = new HashMap<>();
        values.put(ProfileSettings.KEY_ACCENT, "5");
        CustomProfile decoded = CustomProfileCodec.decode(9,
                CustomProfileCodec.encode(profile("Dinâmica", values)));
        assertEquals("5", decoded.settings().get(ProfileSettings.KEY_ACCENT));
    }

    @Test
    public void oldAccessSnapshotDateIsNormalizedOnDecode() {
        AccessProfile access = new AccessProfile(1L, "PC", "http://192.0.2.10:3080",
                java.util.Collections.emptyList(), "usuario", "v1:abc:def", false);
        AccessProfileSnapshot snapshot = new AccessProfileSnapshot(
                java.util.Collections.singletonList(access), 1L);
        String oldSnapshot = "#Thu Dec 31 14:14:45 BRT 2026\n"
                + AccessProfileSnapshotCodec.encodeStored(snapshot);
        Map<String, String> values = new HashMap<>();
        values.put(ProfileSettings.KEY_THEME, "2");
        values.put(ProfileSettings.KEY_ACCESS_PROFILES, oldSnapshot);

        CustomProfile decoded = CustomProfileCodec.decode(7,
                CustomProfileCodec.encode(profile("Antigo", values)));

        assertEquals(AccessProfileSnapshotCodec.encodeStored(snapshot),
                decoded.settings().get(ProfileSettings.KEY_ACCESS_PROFILES));
    }
}
