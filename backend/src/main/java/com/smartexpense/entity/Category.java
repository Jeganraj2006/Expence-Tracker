package com.smartexpense.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "categories",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "name", "type"}))
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TransactionType type;

    /** Discretionary (flexible) spending vs mandatory (fixed) spending. Only meaningful for EXPENSE. */
    @Column(nullable = false)
    private boolean discretionary;

    /** 0..1 - how easily spending in this category can be reduced (used by the savings optimizer). */
    @Column(nullable = false)
    private double elasticity;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public TransactionType getType() { return type; }
    public void setType(TransactionType type) { this.type = type; }
    public boolean isDiscretionary() { return discretionary; }
    public void setDiscretionary(boolean discretionary) { this.discretionary = discretionary; }
    public double getElasticity() { return elasticity; }
    public void setElasticity(double elasticity) { this.elasticity = elasticity; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
}
