package com.zingme.online.roles.model;

import com.zingme.online.users.model.Users;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "roles")
@Getter
@Setter
public class Roles {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, unique = true)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "createdBy")
    private Users createBy;

//    @ManyToMany(mappedBy = "allowedRoles")
//    private Set<Groups> groups = new HashSet<>();

    @ManyToMany(mappedBy = "roles")
    private Set<Users> users = new HashSet<>();

}