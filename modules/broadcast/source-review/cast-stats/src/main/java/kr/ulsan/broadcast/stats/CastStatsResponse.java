package kr.ulsan.broadcast.stats;

import java.util.List;

/**
 * 송출 통계 (조회 응답). 세는 기준: 송출 1번 = 1건 (대상 단말 수와 무관).
 *
 * @param unit      year / month / day
 * @param from      첫 칸 (2026 / 2026-01 / 2026-11-01)
 * @param to        마지막 칸
 * @param buckets   칸마다 건수. 기간 안의 모든 칸이 빠짐없이 온다 (건수 0 포함)
 * @param voice     자동음성 요약
 * @param signboard 전광판 요약
 */
public record CastStatsResponse(String unit, String from, String to, List<Bucket> buckets, Voice voice,
                                Signboard signboard) {

    /** @param key 칸 이름 (from·to 와 같은 형식) */
    public record Bucket(String key, long voice, long signboard) {
    }

    /**
     * @param success 업체 접수 (ACCEPTED)
     * @param failed  업체 거부·통신 실패 (REJECTED · FAILED)
     * @param blocked 전송 안 함 (blocked 모드)
     * @param devices 방송된 단말 수 (접수된 송출의 대상, 중복 제외)
     */
    public record Voice(long total, long success, long failed, long blocked, long devices) {
    }

    /**
     * 전광판 결과는 보낸 이력과 같은 규칙: 실패 없음 SUCCESS · 일부만 실패 PARTIAL · 성공 없음 FAILED · 전부 BLOCKED · 아직 결과 없음 PENDING.
     *
     * @param devices 표출된 전광판 수 (전송 성공, 중복 제외)
     */
    public record Signboard(long total, long success, long partial, long failed, long blocked, long pending,
                            long devices) {
    }
}
