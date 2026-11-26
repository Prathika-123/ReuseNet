package com.reusenet.collection;

import com.reusenet.collection.events.WasteRequestCreated;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** ASYNCHRONOUS consumer: reacts to events from Waste Service without Waste Service waiting for us. */
@Component
public class RequestListener {
    private final CollectionService service;

    public RequestListener(CollectionService service) { this.service = service; }

    @RabbitListener(queues = RabbitConfig.REQUEST_QUEUE)
    public void onRequestCreated(WasteRequestCreated event) {
        service.createPickup(event);
    }
}
