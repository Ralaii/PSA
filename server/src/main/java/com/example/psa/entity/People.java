package com.example.psa.entity;

import com.example.psa.enums.CivilStatus;
import com.example.psa.enums.Gender;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "people")
@Setter
@Getter
public class People {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    @Column(name = "middle_name")
    private String middleName;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Enumerated(EnumType.STRING)
    private Gender gender;

    @Enumerated(EnumType.STRING)
    @Column(name = "civil_status")
    private CivilStatus civilStatus;

    @Column(name = "pagibig_number")    private String pagibigNum;
    @Column(name = "philhealth_number") private String philhealthNum;
    @Column(name = "philsys_number")    private String philsysNum;
    @Column(name = "tin_number")         private String tinNum;
    @Column(name = "telephone_number")  private String telephoneNum;
    @Column(name = "phone_number")      private String phoneNum;

    @Column(unique = true)
    private String email;

    @Column(name = "name_ext")
    private String nameExt;

    @Column(name = "alt_email")
    private String altEmail;

    @Column(name = "online_references", columnDefinition = "text")
    private String onlineReferences;

    @OneToMany(mappedBy = "people", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PeopleAddress> addresses = new ArrayList<>();

    @OneToMany(mappedBy = "people", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PeopleEducation> education = new ArrayList<>();

    @LastModifiedDate @Column(name = "updated_at")
    private Instant updatedAt;

    @LastModifiedBy @Column(name = "updated_by")
    private String updatedBy;

    @OneToMany(mappedBy = "people", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PeopleWorkHistory> workHistories = new ArrayList<>();
}
