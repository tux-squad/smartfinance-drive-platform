package com.smartfinance.smartfinancedriveplatform.partners.infrastructure.persistence.jpa.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity mapping the 'demo_requests' table.
 */
@Entity
@Table(name = "demo_requests")
@Getter
@Setter
@NoArgsConstructor
public class DemoRequestJPAEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "contact_name", nullable = false, length = 120)
    private String contactName;

    @Column(name = "dealership_name", nullable = false, length = 150)
    private String dealershipName;

    @Column(name = "dealership_type", nullable = false, length = 50)
    private String dealershipType;

    @Column(name = "email", nullable = false, length = 150)
    private String email;

    @Column(name = "phone", length = 25)
    private String phone;

    @Column(name = "plan_id")
    private Long planId;

    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "PENDING";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
