package mk.onlinegarage.service;

import lombok.extern.slf4j.Slf4j;
import mk.onlinegarage.model.Order;
import org.springframework.stereotype.Service;

@Service @Slf4j
public class NotificationService {
    public void send(Order order, String type) { log.info("E-mail (simulated): {} for order {}", type, order.getId()); }
}
