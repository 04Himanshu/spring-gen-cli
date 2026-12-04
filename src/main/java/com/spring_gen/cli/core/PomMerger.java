package com.spring_gen.cli.core;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Safely injects Maven dependencies into a generated {@code pom.xml} if not already present.
 */
public class PomMerger {

    /**
     * Adds a dependency to {@code pomFile} if {@code groupId:artifactId} does not already exist.
     */
    public void addDependencyIfMissing(Path pomFile, String groupId, String artifactId, String version) throws IOException {
        if (!Files.exists(pomFile)) {
            throw new IOException("pom.xml not found at: " + pomFile);
        }

        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            Document doc = factory.newDocumentBuilder().parse(pomFile.toFile());
            doc.getDocumentElement().normalize();

            NodeList depsNodes = doc.getElementsByTagName("dependencies");
            Element dependenciesEl;
            if (depsNodes.getLength() > 0) {
                dependenciesEl = (Element) depsNodes.item(0);
            } else {
                dependenciesEl = doc.createElement("dependencies");
                doc.getDocumentElement().appendChild(dependenciesEl);
            }

            if (hasDependency(dependenciesEl, groupId, artifactId)) {
                return;
            }

            Element dep = doc.createElement("dependency");
            appendTextElement(doc, dep, "groupId", groupId);
            appendTextElement(doc, dep, "artifactId", artifactId);
            if (version != null && !version.isBlank()) {
                appendTextElement(doc, dep, "version", version);
            }
            dependenciesEl.appendChild(dep);

            Transformer transformer = TransformerFactory.newInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "4");
            transformer.transform(new DOMSource(doc), new StreamResult(pomFile.toFile()));
        } catch (ParserConfigurationException | SAXException | TransformerException e) {
            throw new IOException("Failed to update pom.xml: " + e.getMessage(), e);
        }
    }

    private boolean hasDependency(Element dependenciesEl, String groupId, String artifactId) {
        NodeList items = dependenciesEl.getElementsByTagName("dependency");
        for (int i = 0; i < items.getLength(); i++) {
            Element dep = (Element) items.item(i);
            String g = getChildText(dep, "groupId");
            String a = getChildText(dep, "artifactId");
            if (groupId.equals(g) && artifactId.equals(a)) {
                return true;
            }
        }
        return false;
    }

    private String getChildText(Element parent, String tag) {
        NodeList list = parent.getElementsByTagName(tag);
        return list.getLength() > 0 ? list.item(0).getTextContent().trim() : "";
    }

    private void appendTextElement(Document doc, Element parent, String tag, String value) {
        Element el = doc.createElement(tag);
        el.setTextContent(value);
        parent.appendChild(el);
    }
}
