package kr.ulsan.broadcast.stats;

import java.util.List;

/**
 * 송출 통계 상세 (조회 응답). 건수는 그 단말·지역이 대상에 든 송출 횟수.
 *
 * @param tab  facility(단말·전광판별) / site(행정동별)
 * @param type ALL / VOICE / SIGNBOARD
 */
public record CastStatsDetailResponse(String unit, String from, String to, String tab, String type,
                                      List<Row> rows) {

    /**
     * 한 줄. tab=facility 면 id·name 이 단말(음성 terminal_code / 전광판 host), tab=site 면 site 와 devices 만.
     *
     * @param type    VOICE / SIGNBOARD
     * @param id      단말 코드 / 전광판 host (site 탭은 null)
     * @param name    단말·전광판 이름 (site 탭은 null)
     * @param site    행정동 이름. 모르면 "미지정"
     * @param devices site 탭만 — 그 행정동에서 대상이 된 단말 수
     * @param count   송출 건수
     * @param success 성공 (음성 접수 / 전광판 전송 성공). site 탭은 null
     * @param failed  실패 (음성 거부·통신 실패 / 전광판 전송 실패). site 탭은 null
     */
    public record Row(String type, String id, String name, String site, Long devices, long count, Long success,
                      Long failed) {
    }
}
