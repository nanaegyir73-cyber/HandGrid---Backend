package com.handygrid.booking;

import com.handygrid.booking.dto.*;
import com.handygrid.booking.entity.*;
import com.handygrid.location.*;
import com.handygrid.location.entity.CustomerAddress;
import com.handygrid.user.UserRepository;
import com.handygrid.user.entity.User;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BookingService {
    private final BookingRepository bookings;
    private final BookingLocationSnapshotRepository snapshots;
    private final CustomerAddressRepository addresses;
    private final UserRepository users;
    private final LocationManagementService locations;

    public BookingService(BookingRepository b, BookingLocationSnapshotRepository s, CustomerAddressRepository a, UserRepository u, LocationManagementService l) {
        bookings = b;
        snapshots = s;
        addresses = a;
        users = u;
        locations = l;
    }

    @Transactional
    public BookingLocationResponse createWithAddress(String email, CreateBookingLocationRequest req) {
        User customer = users.findByEmailIgnoreCase(email).orElseThrow(() -> nf("Customer account was not found"));
        User provider = users.findById(req.providerId()).orElseThrow(() -> nf("Provider was not found"));
        if (provider.getRoles().stream().noneMatch(r -> "PROVIDER".equalsIgnoreCase(r.getCode())))
            throw bad("Selected account is not a provider");
        CustomerAddress a = addresses.findByIdAndUserId(req.addressId(), customer.getId()).orElseThrow(() -> nf("Saved address was not found"));
        if (a.getCityRecord() == null) throw bad("Saved address must have a valid geographical location");
        locations.validateCoverage(provider.getId(), a.getCityRecord().getId(), a.getArea());
        Booking b = new Booking();
        b.setCustomer(customer);
        b.setProvider(provider);
        b.setStatus("REQUESTED");
        b = bookings.save(b);
        BookingLocationSnapshot s = new BookingLocationSnapshot();
        s.setBooking(b);
        s.setSourceAddressId(a.getId());
        s.setLabel(a.getLabel());
        s.setAddressLine1(a.getAddressLine1());
        s.setAddressLine2(a.getAddressLine2());
        s.setArea(a.getArea());
        s.setCity(a.getCity());
        s.setRegion(a.getRegion());
        s.setCountryCode(a.getCountryCode());
        s.setPostalCode(a.getPostalCode());
        s.setLatitude(a.getLatitude());
        s.setLongitude(a.getLongitude());
        s = snapshots.save(s);
        return BookingLocationResponse.from(b, s);
    }

    @Transactional(readOnly = true)
    public BookingLocationResponse getAuthorizedLocation(String email, Long bookingId) {
        User u = users.findByEmailIgnoreCase(email).orElseThrow(() -> nf("Account was not found"));
        BookingLocationSnapshot s = snapshots.findAuthorized(bookingId, u.getId()).orElseThrow(() -> nf("Booking location was not found"));
        return BookingLocationResponse.from(s.getBooking(), s);
    }

    private static ResponseStatusException nf(String s) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, s);
    }

    private static ResponseStatusException bad(String s) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, s);
    }
}
