package com.reusenet.waste;

import com.reusenet.waste.events.WasteRequestCreated;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class WasteService {
    private static final Logger log = LoggerFactory.getLogger(WasteService.class);

    private final WasteRequestRepository repo;
    private final RabbitTemplate rabbit;

    public WasteService(WasteRequestRepository repo, RabbitTemplate rabbit) {
        this.repo = repo;
        this.rabbit = rabbit;
    }

    public WasteRequest create(WasteRequest r) {
        WasteRequest saved = repo.save(r);   // 1. the request is safely stored first
        tryPublish(saved);                   // 2. then the event is sent (best effort)
        return saved;
    }

    private void tryPublish(WasteRequest r) {
        try {
            rabbit.convertAndSend(RabbitConfig.EXCHANGE, "waste.request.created",
                    new WasteRequestCreated(r.getId(), r.getRequester(), r.getWasteType().name(),
                            r.getQuantityKg(), r.getAddress(), r.getLatitude(), r.getLongitude()));
            r.setPublished(true);
            repo.save(r);
        } catch (AmqpException e) {
            log.warn("Broker unavailable, request {} will be re-published later", r.getId());
        }
    }

    /** Simple outbox: if the broker was down, unpublished requests are retried. Consumers must be idempotent. */
    @Scheduled(fixedDelay = 10_000)
    public void republishPending() {
        repo.findByPublishedFalse().forEach(this::tryPublish);
    }

    public void updateStatus(Long requestId, String status) {
        repo.findById(requestId).ifPresent(r -> {
            r.setStatus(RequestStatus.valueOf(status));
            repo.save(r);
        });
    }
}
