package com.hba.booking_service.controller;

import com.hba.booking_service.request.BookingRequest;
import com.hba.booking_service.response.BookingResponse;
import com.hba.booking_service.service.BookingService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    //Endpoint sadece JSON veri alıp JSON çıktı üretir.
    @PostMapping(path = "/booking", consumes = "application/json", produces = "application/json")
    public BookingResponse createBooking(@RequestBody BookingRequest request){
        return bookingService.createBooking(request);
    }
}
