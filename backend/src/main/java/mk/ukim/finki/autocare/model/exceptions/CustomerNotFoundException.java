package mk.ukim.finki.autocare.model.exceptions;

import java.util.Map;

public class CustomerNotFoundException extends NotFoundException {

    public CustomerNotFoundException(Long id) {
        super("CUSTOMER_NOT_FOUND", "Клиентот не е пронајден.", Map.of("customerId", id));
    }
}
