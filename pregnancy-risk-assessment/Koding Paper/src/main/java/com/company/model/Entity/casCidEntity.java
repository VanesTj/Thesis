package com.company.model.Entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Setter
@Getter
@ToString
@JsonIgnoreProperties
@Table(name = "CAS_CID")
public class casCidEntity {
    @Id
    private String casId;
    private String cidId;
}
