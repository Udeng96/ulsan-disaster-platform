package kr.ulsan.cap.platform;

import org.w3c.dom.Element;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 받은 재난정보(CAP {@code <alert>}) 중 수신·응답에 쓰는 값.
 *
 * @param identifier 통보문 식별자
 * @param sender     통보발령주체
 * @param sent       생성 시각 (원문 그대로, references 에 다시 쓴다)
 * @param status     Actual / Exercise / Test
 * @param msgType    Alert / Update / Cancel
 * @param scope      Public / Restricted / Private
 * @param problems   형식 검사에서 걸린 것. 비어 있으면 정상
 * @param xml        {@code <alert>} 원문
 */
public record CapAlert(String identifier, String sender, String sent, String status, String msgType,
                       String scope, List<String> problems, String xml) {

    private static final Set<String> STATUS = Set.of("Actual", "Exercise", "Test");
    private static final Set<String> MSG_TYPE = Set.of("Alert", "Update", "Cancel");
    private static final Set<String> SCOPE = Set.of("Public", "Restricted", "Private");
    /** 필수 code. 가이드라인 예시 일부의 "대한민국정보1.2" 오타도 받아 준다. */
    private static final Set<String> KR_CODE = Set.of("대한민국정부1.2", "대한민국정보1.2");

    public boolean valid() {
        return problems.isEmpty();
    }

    /** {@code <alert>} 요소를 읽고 형식을 검사한다 (별첨1 필수 항목). */
    static CapAlert from(Element alert) throws Exception {
        List<String> p = new ArrayList<>();
        String identifier = required(alert, "identifier", p);
        String sender = required(alert, "sender", p);
        String sent = required(alert, "sent", p);
        String status = oneOf(alert, "status", STATUS, p);
        String msgType = oneOf(alert, "msgType", MSG_TYPE, p);
        String scope = oneOf(alert, "scope", SCOPE, p);
        if (CapXml.children(alert, "code").stream().noneMatch(c -> KR_CODE.contains(c.getTextContent().trim()))) {
            p.add("code 에 대한민국정부1.2 없음");
        }
        if (CapXml.child(alert, "info") == null) {
            p.add("info 없음");
        }
        if ("Restricted".equals(scope) && CapXml.text(alert, "restriction") == null) {
            p.add("scope=Restricted 인데 restriction 없음");
        }
        if ("Private".equals(scope) && CapXml.text(alert, "addresses") == null) {
            p.add("scope=Private 인데 addresses 없음");
        }
        return new CapAlert(identifier, sender, sent, status, msgType, scope, List.copyOf(p), CapXml.toXml(alert));
    }

    private static String required(Element alert, String name, List<String> p) {
        String v = CapXml.text(alert, name);
        if (v == null || v.isEmpty()) {
            p.add(name + " 없음");
        }
        return v;
    }

    private static String oneOf(Element alert, String name, Set<String> allowed, List<String> p) {
        String v = required(alert, name, p);
        if (v != null && !v.isEmpty() && !allowed.contains(v)) {
            p.add(name + " 값 이상: " + v);
        }        return v;
    }
}
