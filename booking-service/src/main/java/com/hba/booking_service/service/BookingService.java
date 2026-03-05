package com.hba.booking_service.service;

import com.hba.booking_service.client.InventoryServiceClient;
import com.hba.booking_service.entity.Customer;
import com.hba.booking_service.event.BookingEvent;
import com.hba.booking_service.repository.CustomerRepository;
import com.hba.booking_service.request.BookingRequest;
import com.hba.booking_service.response.BookingResponse;
import com.hba.booking_service.response.InventoryResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
@Slf4j
public class BookingService {

    private final CustomerRepository customerRepository;
    private final InventoryServiceClient inventoryServiceClient;
    private final KafkaTemplate<String, BookingEvent> kafkaTemplate;

    public BookingService(CustomerRepository customerRepository, InventoryServiceClient inventoryServiceClient, KafkaTemplate<String, BookingEvent> kafkaTemplate) {
        this.customerRepository = customerRepository;
        this.inventoryServiceClient = inventoryServiceClient;
        this.kafkaTemplate = kafkaTemplate;
    }

    //Rezervasyon Oluştur
    public BookingResponse createBooking(BookingRequest request) {
        //Kullanıcıyı kontrol et
        final Customer customer = customerRepository.findById(request.getUserId()).orElse(null);
        if (customer == null){
            throw new RuntimeException("User Not Found: "+request.getUserId().toString());
        }
        //Yeterli bilet varmı kontrol et
        final InventoryResponse inventoryResponse = inventoryServiceClient.getInventory(request.getEventId());
        log.info("Inventory Response: {}",inventoryResponse);
        if (inventoryResponse.getCapacity() < request.getTicketCount()){
            throw new RuntimeException(
                    String.format(
                            "Not Enough Inventory. Inventory Capacity: %d, Booking Ticket Count: %d",
                            inventoryResponse.getCapacity(),
                            request.getTicketCount()
                    ));
        }
        //Rezervasyon Oluşturma
        final BookingEvent bookingEvent = createBookingEvent(request, customer, inventoryResponse);

        kafkaTemplate.send("booking",bookingEvent);
        log.info("Booking send to Kafka: {}",bookingEvent);

        return BookingResponse.builder()
                .userId(bookingEvent.getUserId())
                .eventId(bookingEvent.getEventId())
                .ticketCount(bookingEvent.getTicketCount())
                .totalPrice(bookingEvent.getTotalPrice())
                .build();

    }

    private BookingEvent createBookingEvent(BookingRequest request, Customer customer, InventoryResponse inventoryResponse) {
        return BookingEvent.builder()
                .userId(customer.getId())
                .eventId(request.getEventId())
                .ticketCount(request.getTicketCount())
                .totalPrice(inventoryResponse.getTicketPrice().multiply(BigDecimal.valueOf(request.getTicketCount())))
                .build();
    }
}
