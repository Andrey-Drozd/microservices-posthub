package com.posthub.iamservice.model.entity;

import com.posthub.iamservice.service.model.IamServiceUserRole;
import com.posthub.iamservice.utils.enum_converter.UseRoleTypeConvertor;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "roles", schema = "v1_iam_service")
@Getter
@Setter
@NoArgsConstructor
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false)
    private String name;

    @Column(name = "user_system_role", nullable = false, updatable = false)
    @Convert(converter = UseRoleTypeConvertor.class)
    private IamServiceUserRole userSystemRole;

    @Column(nullable = false)
    private Boolean active;

    @Column(name = "created_by", nullable = false)
    private String createdBy;

    @ManyToMany(
            fetch = FetchType.LAZY,
            mappedBy = "roles",
            cascade = CascadeType.MERGE
    )
    private Set<User> users = new HashSet<>();
}
