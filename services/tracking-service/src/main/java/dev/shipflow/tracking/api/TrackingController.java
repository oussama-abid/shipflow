package dev.shipflow.tracking.api;

import dev.shipflow.tracking.application.TimelineService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/tracking")

public class TrackingController {

    private final TimelineService timelineService;

    public TrackingController(TimelineService timelineServiceService) {
        this.timelineService = timelineServiceService;
    }


    @GetMapping("/{trackingNumber}")
    public TrackingResponse getTimeline(@PathVariable String trackingNumber) {
        List<TimelineEntryResponse> timeline = timelineService.getTimeline(trackingNumber)
            .stream()
            .map(TimelineEntryResponse::from)
            .toList();
        return new TrackingResponse(trackingNumber, timeline);
    }

}
