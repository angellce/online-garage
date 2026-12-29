package mk.onlinegarage.service;

import java.util.UUID;
import org.springframework.stereotype.Component;

public interface CardGateway {
    String APPROVE = "DEMO_APPROVE";

    record Result(boolean approved, String transactionId) {}
    Result authorize(int amount, String token);

    @Component
    class SimulatedCPay implements CardGateway {
        @Override public Result authorize(int amount, String token) {
            boolean ok = APPROVE.equals(token);
            return new Result(ok, ok ? "SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase() : null);
        }
    }
}
