package com.eseict.ulsan.server.dto;

import com.eseict.ulsan.server.domain.Verdict;

import java.time.Instant;
import java.util.List;

/** 서버 상세 조회 응답. 관측되지 않은 값은 null로 전달한다. */
public record ServerDetailResponse(
        int seq,
        String host,
        boolean hostConfirmed,
        String name,
        String shortName,
        String ip,
        String networkName,
        String measureMode,
        Verdict verdict,
        String verdictLabel,
        String uptimeText,
        /** 마지막 재시작 = 읽은 시각 − 가동 시간 (분 단위). 가동을 못 읽으면 null */
        Instant restartedAt,
        List<ResourceResponse> resources,
        String keyLabel,
        String keyValue,
        String keyAux,
        Verdict keyVerdict,
        String lastActivityText,
        Verdict lastActivityVerdict,
        String connectionText,
        Verdict connectionVerdict,
        String throughputText,
        Instant measuredAt,
        Instant collectedAt,
        String source,
        Verdict staleness,
        List<String> reasons,
        LedgerResponse ledger,
        SpecResponse spec) {
}
