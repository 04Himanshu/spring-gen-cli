package com.spring_gen.cli.core;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Safely injects Maven dependencies into a generated {@code pom.xml} if not already present.
 */
public class PomMerger {

    public record DependencyCoordinate(
            String groupId,
            String artifactId,
            String version,
            String scope,
            boolean optional
    ) {}

    /**
     * Adds a dependency to {@code pomFile} if {@code groupId:artifactId} does not already exist.
     */
    public void addDependencyIfMissing(Path pomFile, String groupId, String artifactId, String version) throws IOException {
        addDependencyIfMissing(pomFile, new DependencyCoordinate(groupId, artifactId, version, null, false));
    }

    /**
     * Adds a dependency with optional scope/optionality to {@code pomFile} if not already present.
     *
     * @return {@code true} if the dependency was added, {@code false} if it already existed
     */
    public boolean addDependencyIfMissing(Path pomFile, DependencyCoordinate coord) throws IOException {
        if (!Files.exists(pomFile)) {
            throw new IOException("pom.xml not found at: " + pomFile);
        }

        try {
            String originalContent = Files.readString(pomFile, StandardCharsets.UTF_8);
            DocumentBuilderFactory factory = createSecureDocumentBuilderFactory();
            Document doc = factory.newDocumentBuilder()
                    .parse(new ByteArrayInputStream(originalContent.getBytes(StandardCharsets.UTF_8)));
            doc.getDocumentElement().normalize();

            NodeList depsNodes = doc.getElementsByTagName("dependencies");
            if (depsNodes.getLength() > 0) {
                Element dependenciesEl = (Element) depsNodes.item(0);
                if (hasDependency(dependenciesEl, coord.groupId(), coord.artifactId())) {
                    return false;
                }
            }

            String updatedContent = insertDependencyPreservingFormatting(originalContent, coord);
            Files.writeString(pomFile, updatedContent, StandardCharsets.UTF_8);
            return true;
        } catch (ParserConfigurationException | SAXException e) {
            throw new IOException("Failed to update pom.xml: " + e.getMessage(), e);
        }
    }

    private String insertDependencyPreservingFormatting(String content, DependencyCoordinate coord) throws IOException {
        String nl = content.contains("\r\n") ? "\r\n" : "\n";
        Matcher closingDepsMatcher = Pattern.compile("([ \\t]*)</dependencies>").matcher(content);
        if (closingDepsMatcher.find()) {
            String depsIndent = closingDepsMatcher.group(1);
            String depIndent = depsIndent + "\t";
            if (!depsIndent.contains("\t")) {
                depIndent = depsIndent + "    ";
            }
            // Match existing <dependency> indentation if present
            Matcher existingDepIndent = Pattern.compile("(?m)^([ \\t]+)<dependency>").matcher(content);
            if (existingDepIndent.find()) {
                depIndent = existingDepIndent.group(1);
            }
            String childIndent = depIndent + (depIndent.contains("\t") ? "\t" : "    ");
            String block = formatDependencyBlock(coord, depIndent, childIndent, nl);
            int insertPos = closingDepsMatcher.start();
            String prefix = content.substring(0, insertPos);
            if (!prefix.endsWith("\n")) {
                block = nl + block;
            }
            return prefix + block + content.substring(insertPos);
        }

        Matcher closingProjectMatcher = Pattern.compile("([ \\t]*)</project>").matcher(content);
        if (closingProjectMatcher.find()) {
            String projectIndent = closingProjectMatcher.group(1);
            String depsIndent = projectIndent + "    ";
            String depIndent = depsIndent + "    ";
            String childIndent = depIndent + "    ";
            String block = depsIndent + "<dependencies>" + nl
                    + formatDependencyBlock(coord, depIndent, childIndent, nl)
                    + depsIndent + "</dependencies>" + nl;
            int insertPos = closingProjectMatcher.start();
            return content.substring(0, insertPos) + block + content.substring(insertPos);
        }

        throw new IOException("Could not find </dependencies> or </project> in pom.xml");
    }

    private String formatDependencyBlock(DependencyCoordinate coord, String depIndent, String childIndent, String nl) {
        StringBuilder sb = new StringBuilder();
        sb.append(depIndent).append("<dependency>").append(nl);
        sb.append(childIndent).append("<groupId>").append(escapeXml(coord.groupId())).append("</groupId>").append(nl);
        sb.append(childIndent).append("<artifactId>").append(escapeXml(coord.artifactId())).append("</artifactId>").append(nl);
        if (coord.version() != null && !coord.version().isBlank()) {
            sb.append(childIndent).append("<version>").append(escapeXml(coord.version())).append("</version>").append(nl);
        }
        if (coord.scope() != null && !coord.scope().isBlank()) {
            sb.append(childIndent).append("<scope>").append(escapeXml(coord.scope())).append("</scope>").append(nl);
        }
        if (coord.optional()) {
            sb.append(childIndent).append("<optional>true</optional>").append(nl);
        }
        sb.append(depIndent).append("</dependency>").append(nl);
        return sb.toString();
    }

    private String escapeXml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    /**
     * Parses {@code <dependency>} entries from a {@code pom.xml} string.
     */
    public List<DependencyCoordinate> parseDependencies(String pomXml) throws IOException {
        try {
            DocumentBuilderFactory factory = createSecureDocumentBuilderFactory();
            Document doc = factory.newDocumentBuilder()
                    .parse(new ByteArrayInputStream(pomXml.getBytes(StandardCharsets.UTF_8)));
            doc.getDocumentElement().normalize();

            List<DependencyCoordinate> result = new ArrayList<>();
            NodeList depsNodes = doc.getElementsByTagName("dependencies");
            if (depsNodes.getLength() == 0) {
                return result;
            }

            Element dependenciesEl = (Element) depsNodes.item(0);
            NodeList items = dependenciesEl.getElementsByTagName("dependency");
            for (int i = 0; i < items.getLength(); i++) {
                Element dep = (Element) items.item(i);
                String groupId = getChildText(dep, "groupId");
                String artifactId = getChildText(dep, "artifactId");
                if (!groupId.isEmpty() && !artifactId.isEmpty()) {
                    String version = getChildText(dep, "version");
                    String scope = getChildText(dep, "scope");
                    boolean optional = "true".equalsIgnoreCase(getChildText(dep, "optional"));
                    result.add(new DependencyCoordinate(groupId, artifactId, version, scope, optional));
                }
            }
            return result;
        } catch (ParserConfigurationException | SAXException e) {
            throw new IOException("Failed to parse pom.xml: " + e.getMessage(), e);
        }
    }

    /**
     * Reads the Spring Boot parent version from {@code pomFile}, or returns {@code defaultVersion} if absent.
     */
    public String readSpringBootVersion(Path pomFile, String defaultVersion) throws IOException {
        if (!Files.exists(pomFile)) {
            throw new IOException("pom.xml not found at: " + pomFile);
        }
        try {
            DocumentBuilderFactory factory = createSecureDocumentBuilderFactory();
            Document doc = factory.newDocumentBuilder().parse(pomFile.toFile());
            doc.getDocumentElement().normalize();

            NodeList parentNodes = doc.getElementsByTagName("parent");
            if (parentNodes.getLength() > 0) {
                Element parentEl = (Element) parentNodes.item(0);
                String version = getChildText(parentEl, "version");
                if (!version.isEmpty()) {
                    return version;
                }
            }
            return defaultVersion;
        } catch (ParserConfigurationException | SAXException e) {
            throw new IOException("Failed to read pom.xml: " + e.getMessage(), e);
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

    private DocumentBuilderFactory createSecureDocumentBuilderFactory() throws ParserConfigurationException {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        return factory;
    }

    private String getChildText(Element parent, String tag) {
        NodeList list = parent.getElementsByTagName(tag);
        return list.getLength() > 0 ? list.item(0).getTextContent().trim() : "";
    }
}
