package dev.markus.dsh.integrations;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

public class ShareManifestTest {

    private static Path manifestPath() {
        Path path = Paths.get("src/main/AndroidManifest.xml");
        if (!Files.exists(path)) {
            path = Paths.get("app/src/main/AndroidManifest.xml");
        }
        return path;
    }

    private static Element shareActivity(Document document) {
        NodeList activities = document.getElementsByTagName("activity");
        for (int index = 0; index < activities.getLength(); index++) {
            Element activity = (Element) activities.item(index);
            if (".integrations.ShareReceiveActivity".equals(
                    activity.getAttribute("android:name"))) {
                return activity;
            }
        }
        return null;
    }

    private static Set<String> mimeTypes(Element activity, String actionName) {
        Set<String> result = new HashSet<>();
        NodeList children = activity.getChildNodes();
        for (int index = 0; index < children.getLength(); index++) {
            Node child = children.item(index);
            if (!(child instanceof Element) || !"intent-filter".equals(
                    ((Element) child).getTagName())) {
                continue;
            }
            Element filter = (Element) child;
            boolean matchesAction = false;
            NodeList filterChildren = filter.getChildNodes();
            for (int item = 0; item < filterChildren.getLength(); item++) {
                Node node = filterChildren.item(item);
                if (!(node instanceof Element) || !"action".equals(
                        ((Element) node).getTagName())) {
                    continue;
                }
                if (actionName.equals(((Element) node).getAttribute("android:name"))) {
                    matchesAction = true;
                    break;
                }
            }
            if (!matchesAction) {
                continue;
            }
            for (int item = 0; item < filterChildren.getLength(); item++) {
                Node node = filterChildren.item(item);
                if (node instanceof Element && "data".equals(
                        ((Element) node).getTagName())) {
                    result.add(((Element) node).getAttribute("android:mimeType"));
                }
            }
        }
        return result;
    }

    @Test
    public void sendMultipleFilterUsesTheSameSupportedTypesAsSend() throws Exception {
        Document document = DocumentBuilderFactory.newInstance()
                .newDocumentBuilder().parse(manifestPath().toFile());
        Element activity = shareActivity(document);
        assertNotNull("ShareReceiveActivity ausente no manifesto", activity);
        Set<String> send = mimeTypes(activity, "android.intent.action.SEND");
        Set<String> sendMultiple = mimeTypes(
                activity, "android.intent.action.SEND_MULTIPLE");
        assertFalse("SEND_MULTIPLE não pode aceitar qualquer tipo",
                sendMultiple.contains("*/*"));
        assertEquals("SEND_MULTIPLE deve aceitar os mesmos tipos que SEND",
                send, sendMultiple);
    }
}
