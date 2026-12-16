package dev.markus.dsh.web;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ContextMenuRulesTest {

    @Test
    public void linkOffersCopyAndBrowser() {
        assertEquals(Arrays.asList(ContextMenuRules.Action.COPY_LINK,
                        ContextMenuRules.Action.OPEN_BROWSER),
                ContextMenuRules.actionsFor(ContextMenuRules.Target.LINK));
    }

    @Test
    public void imageOffersCopyBrowserAndDownload() {
        List<ContextMenuRules.Action> expected = Arrays.asList(
                ContextMenuRules.Action.COPY_LINK,
                ContextMenuRules.Action.OPEN_BROWSER,
                ContextMenuRules.Action.DOWNLOAD_IMAGE);
        assertEquals(expected,
                ContextMenuRules.actionsFor(ContextMenuRules.Target.IMAGE));
        assertEquals(expected,
                ContextMenuRules.actionsFor(ContextMenuRules.Target.IMAGE_LINK));
    }

    @Test
    public void unknownTargetHasNoActions() {
        assertTrue(ContextMenuRules.actionsFor(null).isEmpty());
    }
}
