package com.reusenet.waste;

import com.reusenet.waste.events.PickupStatusChanged;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class StatusListener {
    private final WasteService service;

    public StatusListener(WasteService service) { this.service = service; }

    @RabbitListener(queues = RabbitConfig.STATUS_QUEUE)
    public void onStatusChanged(PickupStatusChanged event) {
        service.updateStatus(event.requestId(), event.status());
    }
}
