package com.erp.manufacturing.production.routing;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "routing")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Routing {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "routing_seq_gen")
    @SequenceGenerator(name = "routing_seq_gen", sequenceName = "routing_seq", allocationSize = 1)
    @Column(name = "routing_id", nullable = false)
    private Long routingId;

    @Column(name = "finished_product_item_id", nullable = false)
    private Long finishedProductItemId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "version", length = 20)
    private String version;

    @Column(name = "created_date", updatable = false)
    private LocalDateTime createdDate;

    @Column(name = "last_modified_date")
    private LocalDateTime lastModifiedDate;

    @OneToMany(mappedBy = "routing", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RoutingOperation> operations;

    @PrePersist
    protected void onCreate() {
        createdDate = LocalDateTime.now();
        lastModifiedDate = LocalDateTime.now();
        if (version == null) {
            version = "1.0";
        }
    }

    @PreUpdate
    protected void onUpdate() {
        lastModifiedDate = LocalDateTime.now();
    }
}
