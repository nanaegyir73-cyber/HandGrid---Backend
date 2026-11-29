package com.handygrid.booking.entity;

import com.handygrid.common.BaseEntity;
import com.handygrid.user.entity.User;
import jakarta.persistence.*;

@Entity
@Table(name = "bookings")
public class Booking extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "provider_id", nullable = false)
    private User provider;
    @Column(nullable = false, length = 30)
    private String status = "REQUESTED";

    public User getCustomer() {
        return customer;
    }

    public void setCustomer(User v) {
        customer = v;
    }

    public User getProvider() {
        return provider;
    }

    public void setProvider(User v) {
        provider = v;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String v) {
        status = v;
    }
}
