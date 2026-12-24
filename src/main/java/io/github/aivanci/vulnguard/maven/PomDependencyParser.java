package io.github.aivanci.vulnguard.maven;

import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.ErrorHandler;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the direct dependencies of a pom.xml without running Maven.
 *
 * <p>Versions written as {@code ${property}} are resolved from the POM's own {@code <properties>},
 * {@code project.version} and {@code project.groupId}. Versions that come from a parent POM or an
 * imported BOM cannot be known from this file alone, so those dependencies are reported as
 * unresolved instead of being dropped. Dependencies inside {@code <dependencyManagement>},
 * plugins and profiles are ignored.
 */
@Component
public class PomDependencyParser {

    private static final Pattern PROPERTY_REFERENCE = Pattern.compile("\\$\\{([^}]+)}");
    private static final String DEFAULT_SCOPE = "compile";

    public PomDependencies parse(String pomXml) {
        Element project = parseXml(pomXml).getDocumentElement();
        Map<String, String> properties = collectProperties(project);

        List<MavenDependency> resolved = new ArrayList<>();
        List<UnresolvedDependency> unresolved = new ArrayList<>();
        for (Element dependency : directDependencies(project)) {
            classify(dependency, properties, resolved, unresolved);
        }
        return new PomDependencies(resolved, unresolved);
    }

    private static void classify(Element dependency, Map<String, String> properties,
                                 List<MavenDependency> resolved, List<UnresolvedDependency> unresolved) {
        String groupId = substitute(childText(dependency, "groupId").orElse(""), properties);
        String artifactId = substitute(childText(dependency, "artifactId").orElse(""), properties);
        Optional<String> declaredVersion = childText(dependency, "version");

        if (declaredVersion.isEmpty()) {
            unresolved.add(new UnresolvedDependency(groupId, artifactId, "version managed by a parent POM or BOM"));
            return;
        }
        String version = substitute(declaredVersion.get(), properties);
        if (PROPERTY_REFERENCE.matcher(version).find()) {
            unresolved.add(new UnresolvedDependency(groupId, artifactId, "property not defined in this POM: " + version));
            return;
        }
        String scope = childText(dependency, "scope").orElse(DEFAULT_SCOPE);
        resolved.add(new MavenDependency(groupId, artifactId, version, scope));
    }

    private static Map<String, String> collectProperties(Element project) {
        Map<String, String> properties = new HashMap<>();
        childElement(project, "properties").ifPresent(element -> addPropertyElements(element, properties));
        projectVersion(project).ifPresent(version -> properties.put("project.version", version));
        projectGroupId(project).ifPresent(groupId -> properties.put("project.groupId", groupId));
        return properties;
    }

    private static void addPropertyElements(Element propertiesElement, Map<String, String> properties) {
        for (Element property : childElements(propertiesElement)) {
            properties.put(property.getLocalName(), property.getTextContent().trim());
        }
    }

    private static Optional<String> projectVersion(Element project) {
        return childText(project, "version")
                .or(() -> childElement(project, "parent").flatMap(parent -> childText(parent, "version")));
    }

    private static Optional<String> projectGroupId(Element project) {
        return childText(project, "groupId")
                .or(() -> childElement(project, "parent").flatMap(parent -> childText(parent, "groupId")));
    }

    private static List<Element> directDependencies(Element project) {
        return childElement(project, "dependencies")
                .map(PomDependencyParser::childElements)
                .orElse(List.of());
    }

    /**
     * Replaces known {@code ${name}} references. Unknown references are left as they are,
     * so the caller can detect them.
     */
    private static String substitute(String value, Map<String, String> properties) {
        Matcher matcher = PROPERTY_REFERENCE.matcher(value);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String replacement = properties.getOrDefault(matcher.group(1), matcher.group());
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    private static Optional<Element> childElement(Element parent, String localName) {
        return childElements(parent).stream()
                .filter(child -> localName.equals(child.getLocalName()))
                .findFirst();
    }

    private static Optional<String> childText(Element parent, String localName) {
        return childElement(parent, localName)
                .map(element -> element.getTextContent().trim())
                .filter(text -> !text.isEmpty());
    }

    private static List<Element> childElements(Element parent) {
        List<Element> children = new ArrayList<>();
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element) {
                children.add(element);
            }
        }
        return children;
    }

    private static Document parseXml(String xml) {
        try {
            return createSecureDocumentBuilder().parse(new InputSource(new StringReader(xml)));
        } catch (SAXException | IOException e) {
            throw new InvalidPomException("Not a readable pom.xml: " + e.getMessage(), e);
        }
    }

    /**
     * The POM text comes from an untrusted caller, so DOCTYPE declarations are rejected outright.
     * That blocks XML external entity (XXE) and entity-expansion attacks.
     */
    private static DocumentBuilder createSecureDocumentBuilder() {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setErrorHandler(new ThrowingErrorHandler());
            return builder;
        } catch (ParserConfigurationException e) {
            throw new IllegalStateException("XML parser does not support secure configuration", e);
        }
    }

    /**
     * Turns parse errors into exceptions instead of the default printing to stderr.
     */
    private static final class ThrowingErrorHandler implements ErrorHandler {

        @Override
        public void warning(SAXParseException exception) {
            // Warnings do not make the POM unreadable.
        }

        @Override
        public void error(SAXParseException exception) throws SAXException {
            throw exception;
        }

        @Override
        public void fatalError(SAXParseException exception) throws SAXException {
            throw exception;
        }
    }
}
