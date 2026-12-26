package kr.ulsan.cap.store;

import java.time.LocalDateTime;

/** 수신 메시지의 순번과 시각, 파싱 결과를 담는 레코드. 실제 데이터는 포함되지 않는다. */
public record AlertRecord(long seq, LocalDateTime receivedAt, String transMsgId, String transMsgSeq,
                          String identifier, String note, boolean broken, String interpretation, String raw) {
}
