package kr.ulsan.cap.platform;

import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 전문 본문 XML 읽기·쓰기. 외부 엔티티·DTD 는 받지 않는다. */
final class CapXml {

    private CapXml() {
    }

    static Element parse(String xml) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(true);
        f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        f.setExpandEntityReferences(false);
        var builder = f.newDocumentBuilder();
        builder.setErrorHandler(null);   // 오류는 예외로만 받는다 (기본 처리기는 stderr 에 [Fatal Error] 를 찍음)
        return builder.parse(new InputSource(new StringReader(xml))).getDocumentElement();
    }

    /** 바로 아래 자식 중 이름(네임스페이스 무시)이 같은 첫 요소. */
    static Element child(Element parent, String name) {
        List<Element> all = children(parent, name);
        return all.isEmpty() ? null : all.get(0);
    }

    static List<Element> children(Element parent, String name) {
        List<Element> out = new ArrayList<>();
        if (parent == null) {
            return out;
        }
        NodeList nodes = parent.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            Node n = nodes.item(i);
            if (n instanceof Element e && name.equals(localName(e))) {
                out.add(e);
            }
        }
        return out;
    }

    /** 자식 요소의 글자(앞뒤 공백 제거). 없으면 null. */
    static String text(Element parent, String name) {
        Element e = child(parent, name);
        return e == null ? null : e.getTextContent().trim();
    }

    static String toXml(Element e) throws Exception {
        var t = TransformerFactory.newInstance().newTransformer();
        t.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
        StringWriter w = new StringWriter();
        t.transform(new DOMSource(e), new StreamResult(w));
        return w.toString();
    }
    /** {@code <data>} 본문. 값이 null 인 칸은 뺀다. {@code rawXml} 은 이미 XML 인 칸(capInfo)이다. */
    static String data(Map<String, String> fields, String rawName, String rawXml) {
        StringBuilder sb = new StringBuilder("<data>").append(elements(fields));
        if (rawXml != null) {
            sb.append('<').append(rawName).append('>').append(rawXml).append("</").append(rawName).append('>');
        }
        return sb.append("</data>").toString();
    }

    /** 칸마다 {@code <이름>값</이름>}. 값이 null 인 칸은 뺀다. */
    static String elements(Map<String, String> fields) {
        StringBuilder sb = new StringBuilder();
        fields.forEach((k, v) -> {
            if (v != null) {
                sb.append('<').append(k).append('>').append(escape(v)).append("</").append(k).append('>');
            }
        });
        return sb.toString();
    }

    static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String localName(Element e) {
        return e.getLocalName() != null ? e.getLocalName() : e.getTagName();
    }
}
