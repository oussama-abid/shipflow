package dev.shipflow.tracking.stream;

import dev.shipflow.tracking.application.TimelineEntryRecorded;
import dev.shipflow.tracking.domain.TimelineEntry;
import dev.shipflow.tracking.persistence.TimelineEntryRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class TimelineStream {

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();
    private final TimelineEntryRepository timelineEntryRepository;

    public TimelineStream(TimelineEntryRepository timelineEntryRepository) {
        this.timelineEntryRepository = timelineEntryRepository;
    }

    public SseEmitter subscribe(Long lastEventId) {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(error -> emitters.remove(emitter));
        if (lastEventId != null) {
            for (TimelineEntry missed : timelineEntryRepository.findBySequenceGreaterThanOrderBySequenceAsc(lastEventId)) {
                send(emitter, TimelineEntryRecorded.from(missed));
            }
        }
        return emitter;
    }
    public void broadcast(TimelineEntryRecorded recorded) {
        for (SseEmitter emitter : emitters) {
            send(emitter, recorded);
        }
    }

    private void send(SseEmitter emitter, TimelineEntryRecorded recorded) {
        try {
            emitter.send(SseEmitter.event()
                .id(String.valueOf(recorded.sequence()))
                .name("timeline")
                .data(recorded));
        } catch (IOException | IllegalStateException e) {
            emitters.remove(emitter);
        }
    }
    @Scheduled(fixedRate = 15_000)
    public void heartbeat() {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().comment("heartbeat"));
            } catch (IOException | IllegalStateException e) {
                emitters.remove(emitter);
            }
        }
    }
}
