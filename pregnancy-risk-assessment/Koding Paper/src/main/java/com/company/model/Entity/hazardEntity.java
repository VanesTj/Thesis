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
@Table(name = "HAZARD")
public class hazardEntity {
    @Id
    private String casId;
    private String hazardCd;
    private String substanceName;

}
