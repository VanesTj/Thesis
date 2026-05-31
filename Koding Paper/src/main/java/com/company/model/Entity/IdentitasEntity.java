package com.company.model.Entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.util.Date;

@Entity
@Setter
@Getter
@ToString
@JsonIgnoreProperties
@Table(name = "IDENTITAS")
public class IdentitasEntity {
    @Id
    private String nama;
    private Integer umur;

}
