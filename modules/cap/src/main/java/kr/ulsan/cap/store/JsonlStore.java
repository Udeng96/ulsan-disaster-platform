package kr.ulsan.cap.store;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToLongFunction;

/**
 * 번호를 매겨 한 줄씩 쌓는 파일 보관소 (JSON Lines). DB 없이 재기동해도 번호·내용을 잇는다.
 * {@code keepDays} 지난 줄은 {@link #prune()} 로 지운다. 기록을 메모리에 보관한다.
 */
public class JsonlStore<T> {

    private static final Logger log = LoggerFactory.getLogger(JsonlStore.class);

    private final Path file;
    private final Class<T> type;
    private final ObjectMapper mapper;
    private final ToLongFunction<T> seqOf;
    private final Function<T, LocalDateTime> timeOf;
    private final List<T> items = new ArrayList<>();
    private long lastSeq;

    public JsonlStore(Path file, Class<T> type, ObjectMapper mapper, ToLongFunction<T> seqOf,
                      Function<T, LocalDateTime> timeOf) {
        this.file = file;
        this.type = type;
        this.mapper = mapper;
        this.seqOf = seqOf;
        this.timeOf = timeOf;
        load();
    }

    /** 다음 번호. */
    public synchronized long nextSeq() {
        return ++lastSeq;
    }

    public synchronized void add(T item) {
        items.add(item);
        lastSeq = Math.max(lastSeq, seqOf.applyAsLong(item));
        try {
            Files.writeString(file, mapper.writeValueAsString(item) + "\n", StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException("보관 파일 쓰기 실패: " + file, e);
        }
    }

    /** {@code after} 보다 번호가 큰 것, 번호 순으로 최대 {@code limit} 개. */
    public synchronized List<T> after(long after, int limit) {
        return items.stream().filter(i -> seqOf.applyAsLong(i) > after).limit(limit).toList();
    }

    public synchronized List<T> all() {
        return List.copyOf(items);
    }

    /** {@code before} 보다 오래된 줄을 지우고 파일을 다시 쓴다. 지운 개수. */
    public synchronized int prune(LocalDateTime before) {
        int size = items.size();
        items.removeIf(i -> timeOf.apply(i).isBefore(before));
        int removed = size - items.size();
        if (removed > 0) {
            rewrite();
        }
        return removed;
    }

    private void load() {
        try {
            Files.createDirectories(file.getParent());
            if (!Files.exists(file)) {
                return;
            }
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (line.isBlank()) {
                    continue;
                }
                try {
                    T item = mapper.readValue(line, type);
                    items.add(item);
                    lastSeq = Math.max(lastSeq, seqOf.applyAsLong(item));
                } catch (Exception e) {
                    log.warn("[CAP] 보관 파일 줄 읽기 실패 ({}): {}", file.getFileName(), e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("보관 파일 읽기 실패: " + file, e);
        }
    }

    private void rewrite() {
        try {
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            StringBuilder sb = new StringBuilder();
            for (T item : items) {
                sb.append(mapper.writeValueAsString(item)).append('\n');
            }
            Files.writeString(tmp, sb.toString(), StandardCharsets.UTF_8);
            Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException("보관 파일 정리 실패: " + file, e);
        }
    }

}
