package com.eseict.ulsan.owlweb.ingest;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * owl(행정망 연계모듈) 연결 상태 조회 — 관리자 화면 「(전파) 상황전파」 카드용.
 *
 * <ul>
 *   <li>{@code GET /owl/status} — {@code {"connected", "since", "lastCheckAt"}}.
 *       주의·장애 판정은 호출하는 쪽(관리자 모듈)이 한다.</li>
 * </ul>
 * (공통 prefix {@code /owl} 은 server.servlet.context-path)
 */
@RestController
@RequiredArgsConstructor
public class OwlStatusController {

    private final OwlConnectionStatus status;

    @GetMapping("/status")
    public OwlConnectionStatus.Snapshot status() {
        return status.snapshot();
    }
}
